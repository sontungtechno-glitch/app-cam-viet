"""Command line: python -m audio_factory <command> (run from tools/audio-factory)."""
from __future__ import annotations

import argparse
import csv
import datetime as dt
import json
import sys
from pathlib import Path

from . import audio, pipeline, script
from .config import Config, load_secrets
from .normalize import Lexicon, normalize
from .providers import MockProvider, ProviderError, VbeeProvider
from .registry import NEXT, STATUSES, Registry

HERE = Path(__file__).resolve().parent.parent
DEFAULT_ENV = Path("~/.config/camviet/vbee.env").expanduser()


def _items(args, cfg: Config) -> list[script.ScriptItem]:
    items = script.from_csv(Path(args.script)) if args.script else script.from_content(cfg.content_dir)
    if args.ids:
        wanted = set(",".join(args.ids).split(","))
        items = [i for i in items if i.audio_id in wanted]
    items = script.dedupe(script.apply_approvals(items, script.load_approvals(HERE / "approvals")))
    return items[: args.limit] if args.limit else items


# ---------------------------------------------------------------- check
def cmd_check(args, cfg: Config) -> int:
    items = _items(args, cfg)
    lex = Lexicon.load(cfg.lexicon_path)
    problems = script.validate(items)
    lines = [f"# Kiểm tra văn bản audio ({len(items)} câu)", ""]
    n_err = n_warn = 0
    for p in problems:
        lines.append(f"- ❌ {p}")
        n_err += 1
    changed = []
    for it in items:
        n = normalize(it.text_vi, lex)
        for i in n.issues:
            lines.append(f"- {'❌' if i.level == 'error' else '⚠️'} `{it.audio_id}` “{it.text_vi}”: {i.code}: {i.message}")
            n_err += i.level == "error"
            n_warn += i.level == "warning"
        if n.spoken.rstrip(".") != it.text_vi.rstrip("."):
            changed.append(f"| `{it.audio_id}` | {it.text_vi} | {n.spoken} |")
    approved = sum(i.approved for i in items)
    lines[2:2] = [f"Đã duyệt: {approved} · chưa duyệt: {len(items) - approved} · lỗi: {n_err} · cảnh báo: {n_warn}", ""]
    if changed:
        lines += ["", "## Văn bản gửi Vbee khác văn bản hiển thị", "", "| audio_id | Hiển thị | Gửi Vbee |", "|---|---|---|"] + changed
    text = "\n".join(lines) + "\n"
    if args.out:
        Path(args.out).write_text(text, encoding="utf-8")
    print(text)
    return 1 if n_err else 0


def cmd_extract(args, cfg: Config) -> int:
    items = _items(args, cfg)
    script.write_csv(items, Path(args.out))
    print(f"{len(items)} rows -> {args.out}")
    return 0


# ---------------------------------------------------------------- plan / generate
def _voices(args, cfg: Config, mock: bool, strict: bool) -> list[pipeline.Voice]:
    conf = cfg.voices()
    names = list(conf) if args.voice == "all" else [args.voice]
    unknown = [n for n in names if n not in conf]
    if unknown:
        raise SystemExit(f"no [voices.{unknown[0]}] in {cfg.path.name}")
    out = []
    for n in names:
        c = conf[n]
        speed = float(c.get("speed", 1.0))
        if mock:
            out.append(pipeline.Voice(n, f"mock_{n}", f"mock_{n}_v0", speed))
        elif c.get("voice_code") and c.get("voice_id"):
            out.append(pipeline.Voice(n, c["voice_code"], c["voice_id"], speed))
        elif strict and args.voice != "all":
            raise SystemExit(f"[voices.{n}] voice_code / voice_id are empty: set the PO-approved voice first")
        elif not strict:
            out.append(pipeline.Voice(n, "", f"{n}_voice_not_set", speed))
    return out


def _setup(args, cfg: Config, strict: bool):
    if args.provider == "mock":
        content_out = Path(args.out or cfg.work_dir / "mock-content").resolve()
        if content_out == cfg.content_dir.resolve():
            raise SystemExit("mock audio must never be written to the real content/ folder")
        provider = MockProvider(int(cfg.get("synthesis", "sample_rate", 0)) or 48000)
        return provider, _voices(args, cfg, True, strict), content_out, cfg.work_dir / "mock-masters"
    if args.allow_draft:
        raise SystemExit("--allow-draft is only for --provider mock: Vbee audio is made from approved text only")
    return None, _voices(args, cfg, False, strict), cfg.content_dir, cfg.masters_dir


def _print_plan(plan: pipeline.Plan) -> None:
    print(f"provider={plan.provider_name} voices=" + ", ".join(f"{v.name}:{v.voice_id}@{v.speed}" for v in plan.voices))
    for action in ("generate", "up_to_date", "blocked", "invalid", "conflict", "rejected"):
        jobs = plan.by(action)
        if not jobs:
            continue
        print(f"\n{action}: {len(jobs)}")
        for j in jobs[:12] if action in ("blocked", "up_to_date") else jobs:
            extra = " (cache)" if action == "generate" and j.cached else ""
            print(f"  {j.item.audio_id} [{j.voice.name}]  {j.norm.spoken!r}{extra}  {j.reason}")
        if action in ("blocked", "up_to_date") and len(jobs) > 12:
            print(f"  … {len(jobs) - 12} more")
    for p in plan.problems:
        print(f"problem: {p}")
    print(f"\nAPI calls needed: {plan.api_calls} · characters to send: {plan.api_chars}")


def cmd_plan(args, cfg: Config) -> int:
    _, voices, content, masters = _setup(args, cfg, strict=False)
    reg = Registry(content / "audio_registry.csv")
    plan = pipeline.make_plan(_items(args, cfg), reg, cfg, args.provider, voices, masters,
                              content / "audio", args.allow_draft, args.take)
    _print_plan(plan)
    return 0


def cmd_generate(args, cfg: Config) -> int:
    audio.require_ffmpeg()
    provider, voices, content, masters = _setup(args, cfg, strict=True)
    if not voices:
        print("stop: no voice has voice_code + voice_id in audio_factory.toml ([voices.female], [voices.male])",
              file=sys.stderr)
        return 2
    if args.provider == "vbee":
        try:
            provider = VbeeProvider(cfg, load_secrets(Path(args.env_file).expanduser()))
        except ProviderError as e:
            print(f"stop: {e}", file=sys.stderr)
            return 2
        if not args.skip_compliance_check:
            missing = []
            if not cfg.get("compliance", "plan_name"):
                missing.append("compliance.plan_name (paid Vbee plan)")
            terms = cfg.get("compliance", "terms_snapshot", "")
            if not terms or not Path(terms).expanduser().exists():
                missing.append("compliance.terms_snapshot (file with today's Vbee terms)")
            if missing:
                print("stop (D-011): record before making release audio: " + ", ".join(missing), file=sys.stderr)
                return 2
    content.mkdir(parents=True, exist_ok=True)
    reg = Registry(content / "audio_registry.csv")
    plan = pipeline.make_plan(_items(args, cfg), reg, cfg, args.provider, voices, masters,
                              content / "audio", args.allow_draft, args.take)
    if args.force:  # re-process from cached masters (no API cost unless a master is missing)
        for j in plan.by("up_to_date") + [j for j in plan.by("rejected")
                                          if (reg.get(j.item.audio_id, j.voice.name) or {}).get("notes", "").startswith("auto-qc")]:
            j.action = "generate"
    _print_plan(plan)
    if not plan.by("generate"):
        print("nothing to generate")
        return 0
    if args.provider == "vbee" and plan.api_calls and not args.yes:
        print("\nThis spends Vbee credits. Re-run with --yes to generate.")
        return 0
    outcome = pipeline.run(plan, provider, reg, cfg, masters, content / "audio", cfg.work_dir)
    manifest = pipeline.write_manifest(masters, cfg, plan, outcome)
    report = _write_report(cfg, plan, outcome, manifest)
    s = outcome["stats"]
    print(f"\ngenerated={s['generated']} qc_failed={s['qc_failed']} errors={s['errors']} "
          f"api_calls={s['api_calls']} chars={s['api_chars']} cache_hits={s['cache_hits']}")
    print(f"registry: {content / 'audio_registry.csv'}\nmanifest: {manifest}\nreport:   {report}")
    return 1 if s["errors"] or s["qc_failed"] else 0


def _write_report(cfg: Config, plan: pipeline.Plan, outcome: dict, manifest: Path) -> Path:
    s = outcome["stats"]
    lines = [f"# Audio Factory · {manifest.stem}", "",
             f"Provider `{plan.provider_name}` · " + ", ".join(f"{v.name} `{v.voice_id}` ×{v.speed}" for v in plan.voices), "",
             f"- Tạo đạt QC: {s['generated']}", f"- QC không đạt: {s['qc_failed']}", f"- Lỗi: {s['errors']}",
             f"- Gọi API: {s['api_calls']} ({s['api_chars']} ký tự) · dùng lại bản gốc: {s['cache_hits']}",
             f"- Bị chặn (chưa duyệt): {len(plan.by('blocked'))} · văn bản lỗi: {len(plan.by('invalid'))}"
             f" · xung đột: {len(plan.by('conflict'))}", "",
             "| audio_id | Giọng | Kết quả | ms | LUFS | dBTP | Ghi chú |", "|---|---|---|---|---|---|---|"]
    for r in outcome["results"]:
        note = "; ".join(r.get("errors", []) + r.get("warnings", [])) or r.get("detail", "")
        lines.append(f"| `{r['audio_id']}` | {r.get('voice', '')} | {r['result']} | {r.get('duration_ms', '')} | {r.get('lufs', '')} | "
                     f"{r.get('true_peak', '')} | {note} |")
    for j in plan.by("invalid") + plan.by("conflict"):
        lines.append(f"| `{j.item.audio_id}` | {j.voice.name} | {j.action} | | | | {j.reason} |")
    path = cfg.work_dir / "reports" / f"{manifest.stem}.md"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return path


# ---------------------------------------------------------------- sample (listening test)
def cmd_sample(args, cfg: Config) -> int:
    """A few clips at several speeds per voice, for the PO to choose voice and speed. Not for release."""
    audio.require_ffmpeg()
    items = _items(args, cfg)[: args.limit or 5]
    speeds = [float(x) for x in args.speeds.split(",")]
    voices = _voices(args, cfg, args.provider == "mock", strict=True)
    if args.provider == "mock":
        provider = MockProvider()
    else:
        voices = [v for v in voices if v.voice_code]
        if args.voice_code:
            if args.voice == "all":
                raise SystemExit("--voice-code needs --voice female or --voice male")
            voices = [pipeline.Voice(args.voice, args.voice_code, args.voice_code, 1.0)]
        if not voices:
            print("stop: set voice_code in [voices.*] or pass --voice-code <Vbee voice code>", file=sys.stderr)
            return 2
        calls = len(items) * len(speeds) * len(voices)
        if not args.yes:
            print(f"{calls} Vbee calls ({sum(len(i.text_vi) for i in items) * len(speeds) * len(voices)} characters). "
                  f"Re-run with --yes.")
            return 0
        provider = VbeeProvider(cfg, load_secrets(Path(args.env_file).expanduser()))
    lex = Lexicon.load(cfg.lexicon_path)
    out = cfg.work_dir / "samples"
    for v in voices:
        for it in items:
            spoken = normalize(it.text_vi, lex).spoken
            for sp in speeds:
                res = provider.synthesize(spoken, sp, v.voice_code)
                raw = out / "raw" / f"{v.name}_{it.audio_id}_{sp}.{res.fmt}"
                raw.parent.mkdir(parents=True, exist_ok=True)
                raw.write_bytes(res.audio)
                dst = out / v.name / f"{it.audio_id}_speed{sp}.opus"
                audio.process(raw, dst, cfg, cfg.work_dir / "tmp")
                mp3 = out / "listen" / f"{v.name}_{it.audio_id}_speed{sp}.mp3"
                mp3.parent.mkdir(parents=True, exist_ok=True)
                audio._run(["ffmpeg", "-hide_banner", "-y", "-i", str(dst), "-c:a", "libmp3lame", "-b:a", "128k", str(mp3)])
                print(f"{mp3}  {spoken}")
    print(f"\nListen in {out} and set [voices.*] speed in audio_factory.toml.")
    return 0


# ---------------------------------------------------------------- review
SHEET_FIELDS = ["audio_id", "voice", "text_vi", "text_spoken", "file", "duration_ms", "review_status",
                "new_status", "reviewer", "notes"]


def _content(args, cfg: Config) -> Path:
    return Path(args.content).resolve() if args.content else cfg.content_dir


def cmd_review_sheet(args, cfg: Config) -> int:
    content = _content(args, cfg)
    reg = Registry(content / "audio_registry.csv")
    rows = [r for r in reg.rows.values() if r["review_status"] == args.status]
    with open(args.out, "w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=SHEET_FIELDS, lineterminator="\n")
        w.writeheader()
        for r in rows:
            w.writerow({**{k: r.get(k, "") for k in SHEET_FIELDS}, "file": str(content / "audio" / r["file"]),
                        "new_status": NEXT.get(r["review_status"], ""), "reviewer": "", "notes": ""})
    print(f"{len(rows)} clips -> {args.out}. Fill new_status ({'/'.join(STATUSES[2:])}), reviewer, notes; "
          f"then: review --sheet {args.out}")
    return 0


def cmd_review(args, cfg: Config) -> int:
    content = _content(args, cfg)
    reg = Registry(content / "audio_registry.csv")
    if args.sheet:
        with open(args.sheet, encoding="utf-8-sig", newline="") as f:
            changes = [(r["audio_id"], (r.get("voice") or "female").strip(), (r.get("new_status") or "").strip(), (r.get("reviewer") or "").strip(),
                        (r.get("notes") or "").strip()) for r in csv.DictReader(f)]
    else:
        if not (args.ids and args.status and args.reviewer):
            raise SystemExit("review needs --sheet, or --ids + --status + --reviewer")
        voices = list(cfg.voices()) if args.voice == "all" else [args.voice]
        changes = [(i, v, args.status, args.reviewer, args.notes or "")
                   for i in ",".join(args.ids).split(",") for v in voices if reg.get(i, v)]
    errors, done = [], 0
    now = dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat()
    if not changes:
        errors.append("no matching clips in the registry")
    for audio_id, voice, new, reviewer, notes in changes:
        if not new:
            continue
        row = reg.get(audio_id, voice)
        if not row:
            errors.append(f"{audio_id} [{voice}]: not in registry")
            continue
        audio_id = f"{audio_id} [{voice}]"
        cur = row["review_status"]
        if new == "rejected":
            if not notes:
                errors.append(f"{audio_id}: rejected needs a note (what is wrong)")
                continue
        elif NEXT.get(cur) != new:
            errors.append(f"{audio_id}: {cur} -> {new} not allowed (next step is {NEXT.get(cur, 'none')})")
            continue
        if not reviewer:
            errors.append(f"{audio_id}: reviewer is empty")
            continue
        if row.get("tts_provider") == "mock" and new == "approved" and content == cfg.content_dir:
            errors.append(f"{audio_id}: mock audio cannot be approved")
            continue
        reg.upsert({"audio_id": row["audio_id"], "voice": voice, "review_status": new, "reviewer": reviewer, "reviewed_at": now,
                    "notes": notes or row.get("notes", "")})
        done += 1
    reg.save()
    for e in errors:
        print(f"error: {e}", file=sys.stderr)
    print(f"{done} updated, {len(errors)} errors")
    return 1 if errors else 0


# ---------------------------------------------------------------- verify
def cmd_verify(args, cfg: Config) -> int:
    content = _content(args, cfg)
    reg = Registry(content / "audio_registry.csv")
    real = content == cfg.content_dir
    errors, warnings = [], []
    conf = cfg.voices()
    for name in {r["voice"] for r in reg.rows.values()}:
        if name not in conf:
            errors.append(f"registry has voice '{name}' that is not in [voices.*] of the config")
        ids = {r["voice_id"] for r in reg.rows.values() if r["voice"] == name and r["review_status"] == "approved"}
        if len(ids) > 1:
            errors.append(f"approved {name} clips use several voice_id: {sorted(ids)}")
    for r in reg.rows.values():
        a, st = f"{r['audio_id']} [{r['voice']}]", r["review_status"]
        cfg_voice = conf.get(r["voice"], {}).get("voice_id", "")
        m = script.AUDIO_ID.match(r["audio_id"])
        if not m:
            errors.append(f"{a}: bad audio_id")
            continue
        if r["version"] != str(int(m.group(2))):
            errors.append(f"{a}: version column {r['version']} != id suffix")
        if st not in STATUSES:
            errors.append(f"{a}: unknown review_status {st}")
        if real and r.get("tts_provider") == "mock":
            errors.append(f"{a}: mock audio in the release registry")
        if st == "approved" and cfg_voice and r["voice_id"] != cfg_voice:
            warnings.append(f"{a}: approved with voice {r['voice_id']}, config voice is {cfg_voice}")
        if st in ("planned", ""):
            continue
        f = content / "audio" / r["file"]
        if not f.exists():
            (errors if st == "approved" else warnings).append(f"{a}: missing file audio/{r['file']}")
            continue
        if r.get("sha256") and audio.sha256(f) != r["sha256"]:
            errors.append(f"{a}: sha256 mismatch (file changed outside the factory)")
        if args.deep:
            d = audio.probe(f)["duration_ms"]
            if abs(d - int(r["duration_ms"] or 0)) > 30:
                errors.append(f"{a}: duration {d} ms != registry {r['duration_ms']}")
    counts = {s: sum(r["review_status"] == s for r in reg.rows.values()) for s in STATUSES}
    per_voice = {v: sum(r["voice"] == v for r in reg.rows.values()) for v in sorted({r["voice"] for r in reg.rows.values()})}
    print(json.dumps({"rows": len(reg.rows), "voices": per_voice, **counts}, ensure_ascii=False))
    for w in warnings:
        print(f"warning: {w}")
    for e in errors:
        print(f"error: {e}")
    return 1 if errors else 0


# ---------------------------------------------------------------- main
def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(prog="audio_factory", description="Vbee Audio Factory (ARCHITECTURE §9)")
    p.add_argument("--config", default=str(HERE / "audio_factory.toml"))
    sub = p.add_subparsers(dest="cmd", required=True)

    def selection(sp):
        sp.add_argument("--script", help="script CSV instead of content/units (handoff format)")
        sp.add_argument("--ids", action="append", help="only these audio_id (comma separated, repeatable)")
        sp.add_argument("--limit", type=int)

    sp = sub.add_parser("check", help="lint + normalise text (drafts included), no audio")
    selection(sp)
    sp.add_argument("--out")
    sp = sub.add_parser("extract", help="write the script CSV from content/units")
    selection(sp)
    sp.add_argument("--out", required=True)
    for name in ("plan", "generate"):
        sp = sub.add_parser(name, help="dry run" if name == "plan" else "make audio and update the registry")
        selection(sp)
        sp.add_argument("--provider", choices=["vbee", "mock"], default="vbee")
        sp.add_argument("--allow-draft", action="store_true", help="mock only: include unapproved text")
        sp.add_argument("--out", help="mock only: content folder to write (default build/mock-content)")
        sp.add_argument("--voice", default="all", help="female, male or all (default: every configured voice)")
        sp.add_argument("--take", type=int, default=1, help="ask for a new take of the selected clips")
        if name == "generate":
            sp.add_argument("--yes", action="store_true", help="confirm spending Vbee credits")
            sp.add_argument("--force", action="store_true", help="re-process up-to-date and auto-QC-rejected clips from cached masters")
            sp.add_argument("--env-file", default=str(DEFAULT_ENV))
            sp.add_argument("--skip-compliance-check", action="store_true")
    sp = sub.add_parser("sample", help="listening test: a few clips at several speeds per voice")
    selection(sp)
    sp.add_argument("--provider", choices=["vbee", "mock"], default="vbee")
    sp.add_argument("--voice", default="all")
    sp.add_argument("--voice-code", help="try a Vbee voice code that is not in the config yet (needs --voice)")
    sp.add_argument("--speeds", default="0.85,0.9,1.0")
    sp.add_argument("--yes", action="store_true")
    sp.add_argument("--env-file", default=str(DEFAULT_ENV))
    sp = sub.add_parser("review-sheet", help="export clips for listening review")
    sp.add_argument("--status", default="generated")
    sp.add_argument("--out", required=True)
    sp.add_argument("--content")
    sp = sub.add_parser("review", help="record review results")
    sp.add_argument("--sheet")
    sp.add_argument("--ids", action="append")
    sp.add_argument("--status", choices=STATUSES[2:])
    sp.add_argument("--voice", default="all", help="female, male or all")
    sp.add_argument("--reviewer")
    sp.add_argument("--notes")
    sp.add_argument("--content")
    sp = sub.add_parser("verify", help="check registry against files")
    sp.add_argument("--content")
    sp.add_argument("--deep", action="store_true", help="also re-measure durations")
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    cfg = Config.load(Path(args.config))
    return {"check": cmd_check, "extract": cmd_extract, "plan": cmd_plan, "generate": cmd_generate, "sample": cmd_sample,
            "review-sheet": cmd_review_sheet, "review": cmd_review, "verify": cmd_verify}[args.cmd](args, cfg)
