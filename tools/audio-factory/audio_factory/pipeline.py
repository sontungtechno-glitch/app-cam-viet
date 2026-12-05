"""Plan (dry run) and generate: script items -> masters -> release files -> registry."""
from __future__ import annotations

import datetime as dt
import hashlib
import json
import subprocess
from dataclasses import dataclass, field
from pathlib import Path

from . import __version__, audio
from .normalize import Lexicon, Normalized, normalize
from .providers import ProviderError
from .registry import Registry, shard
from .script import ScriptItem, validate


@dataclass
class Voice:
    name: str        # female | male (registry column `voice`)
    voice_code: str  # Vbee voiceCode
    voice_id: str    # stable label written to the registry
    speed: float


@dataclass
class Job:
    item: ScriptItem
    voice: Voice
    norm: Normalized
    action: str  # generate | up_to_date | blocked | invalid | conflict | rejected
    reason: str = ""
    key: str = ""
    slow_key: str = ""
    cached: bool = False
    slow_cached: bool = False


@dataclass
class Plan:
    jobs: list[Job]
    provider_name: str
    voices: list[Voice]
    problems: list[str] = field(default_factory=list)

    def by(self, action: str) -> list[Job]:
        return [j for j in self.jobs if j.action == action]

    @property
    def api_calls(self) -> int:
        return sum((not j.cached) + (bool(j.slow_key) and not j.slow_cached) for j in self.by("generate"))

    @property
    def api_chars(self) -> int:
        total = 0
        for j in self.by("generate"):
            total += 0 if j.cached else len(j.norm.spoken)
            total += len(j.norm.spoken) if j.slow_key and not j.slow_cached else 0
        return total


def master_key(provider: str, voice_code: str, voice_id: str, cfg, spoken: str, speed: float, take: int) -> str:
    """Same text + voice + settings -> same master: never pay twice for a clip."""
    settings = {"provider": provider, "voice_code": voice_code, "voice_id": voice_id, "speed": speed,
                "sample_rate": cfg.get("synthesis", "sample_rate"), "format": cfg.get("synthesis", "output_format"),
                "text": spoken, "take": take}
    return hashlib.sha256(json.dumps(settings, ensure_ascii=False, sort_keys=True).encode()).hexdigest()[:32]


def master_path(masters_dir: Path, voice_id: str, key: str) -> Path:
    return masters_dir / voice_id / key[:2] / f"{key}.wav"


def make_plan(items: list[ScriptItem], registry: Registry, cfg, provider_name: str, voices: list[Voice],
              masters_dir: Path, audio_dir: Path, allow_draft: bool = False, take: int = 1) -> Plan:
    lexicon = Lexicon.load(cfg.lexicon_path)
    max_chars = 100_000 if cfg.get("synthesis", "mode") == "async" else 300
    slow_on = bool(cfg.get("slow", "enabled", False))
    slow_speed = float(cfg.get("slow", "speed", 0.75))
    plan = Plan([], provider_name, voices, validate(items))
    bad_ids = {p.split(":")[0] for p in plan.problems}
    for it in items:
        norm = normalize(it.text_vi, lexicon, max_chars)
        for v in voices:
            plan.jobs.append(_job(it, v, norm, registry, cfg, provider_name, masters_dir, audio_dir, allow_draft,
                                  take, bad_ids, plan.problems, slow_on, slow_speed))
    return plan


def _job(it, v: Voice, norm, registry, cfg, provider_name, masters_dir, audio_dir, allow_draft, take, bad_ids,
         problems, slow_on, slow_speed) -> Job:
    row = registry.get(it.audio_id, v.name)
    job = Job(it, v, norm, "generate")
    job.key = master_key(provider_name, v.voice_code, v.voice_id, cfg, norm.spoken, v.speed, take)
    if slow_on:
        job.slow_key = master_key(provider_name, v.voice_code, v.voice_id, cfg, norm.spoken,
                                  round(v.speed * slow_speed, 2), take)
    if it.audio_id in bad_ids or not norm.ok:
        job.action, job.reason = "invalid", "; ".join(
            [p for p in problems if p.startswith(it.audio_id)] + [str(i) for i in norm.issues if i.level == "error"])
    elif not it.approved and not allow_draft:
        job.action, job.reason = "blocked", f"source text status '{it.status}' (needs approved)"
    elif row and row.get("review_status") == "approved" and row.get("text_vi") != it.text_vi:
        job.action, job.reason = "conflict", (f"text changed after approval: give it a new ID "
                                              f"(_v{it.version + 1}) instead of overwriting")
    elif row and row.get("master_key") == job.key and row.get("review_status") == "rejected":
        job.action, job.reason = "rejected", ("rejected before with the same text and settings: fix the "
                                              f"lexicon/text, or ask Vbee for a new take: --ids {it.audio_id} "
                                              f"--voice {v.name} --take 2")
    elif row and row.get("master_key") == job.key and row.get("review_status") not in ("", "planned") \
            and _file_ok(audio_dir, row) and (not slow_on or row.get("file_slow")):
        job.action, job.reason = "up_to_date", row.get("review_status", "")
    job.cached = master_path(masters_dir, v.voice_id, job.key).exists()
    job.slow_cached = bool(job.slow_key) and master_path(masters_dir, v.voice_id, job.slow_key).exists()
    return job


def _file_ok(audio_dir: Path, row: dict) -> bool:
    f = audio_dir / row.get("file", "")
    return bool(row.get("file")) and f.exists() and audio.sha256(f) == row.get("sha256")


def _now() -> str:
    return dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat()


def _synth_master(provider, job: Job, key: str, speed: float, masters_dir: Path, stats: dict) -> Path:
    voice_id = job.voice.voice_id
    path = master_path(masters_dir, voice_id, key)
    if path.exists():
        stats["cache_hits"] += 1
        return path
    res = provider.synthesize(job.norm.spoken, speed, job.voice.voice_code)
    stats["api_calls"] += 1
    stats["api_chars"] += len(job.norm.spoken)
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = path.with_suffix(f".{res.fmt}") if res.fmt != "wav" else path
    raw.write_bytes(res.audio)
    if raw != path:  # keep the provider original, plus a WAV for processing
        audio._run(["ffmpeg", "-hide_banner", "-y", "-i", str(raw), "-c:a", "pcm_s24le", str(path)])
    path.with_suffix(".json").write_text(json.dumps({
        "key": key, "audio_id_first_used": job.item.audio_id, "text_vi": job.item.text_vi,
        "text_spoken": job.norm.spoken, "provider": provider.name, "voice": job.voice.name,
        "voice_id": voice_id, "voice_code": job.voice.voice_code, "speed": speed, "request_id": res.request_id,
        "format": res.fmt, "created_at": _now(), "sha256": audio.sha256(raw),
    }, ensure_ascii=False, indent=2), encoding="utf-8")
    return path


def run(plan: Plan, provider, registry: Registry, cfg, masters_dir: Path, audio_dir: Path, work_dir: Path) -> dict:
    stats = {"generated": 0, "qc_failed": 0, "errors": 0, "api_calls": 0, "api_chars": 0, "cache_hits": 0}
    results: list[dict] = []
    slow_factor = float(cfg.get("slow", "speed", 0.75))
    ext = cfg.get("encode", "extension", "opus")
    tmp = work_dir / "tmp"
    for job in plan.by("generate"):
        it, v = job.item, job.voice
        rel = f"{v.name}/{shard(it.audio_id)}/{it.audio_id}_{v.name}.{ext}"
        entry = {"audio_id": it.audio_id, "voice": v.name, "key": job.key, "text_spoken": job.norm.spoken}
        try:
            master = _synth_master(provider, job, job.key, v.speed, masters_dir, stats)
            audio.process(master, audio_dir / rel, cfg, tmp)
            q = audio.qc(audio_dir / rel, master, job.norm.syllables, v.speed, cfg)
            rel_slow, q_slow = "", None
            if job.slow_key:
                slow_speed = round(v.speed * slow_factor, 2)
                rel_slow = f"{v.name}/{shard(it.audio_id)}/{it.audio_id}_{v.name}.slow.{ext}"
                smaster = _synth_master(provider, job, job.slow_key, slow_speed, masters_dir, stats)
                audio.process(smaster, audio_dir / rel_slow, cfg, tmp)
                q_slow = audio.qc(audio_dir / rel_slow, smaster, job.norm.syllables, slow_speed, cfg)
        except ProviderError as e:
            stats["errors"] += 1
            results.append({**entry, "result": "error", "detail": str(e)})
            if e.fatal:
                results.append({"audio_id": "*", "voice": "", "result": "stopped",
                                "detail": "fatal provider error, batch stopped"})
                break
            continue
        except Exception as e:  # one bad clip (network, ffmpeg) must not stop a paid batch
            stats["errors"] += 1
            results.append({**entry, "result": "error", "detail": f"{type(e).__name__}: {e}"})
            continue
        errors = q.errors + ([f"slow: {x}" for x in q_slow.errors] if q_slow else [])
        warnings = q.warnings + [str(i) for i in job.norm.issues] + ([f"slow: {x}" for x in q_slow.warnings] if q_slow else [])
        status = "generated" if not errors else "rejected"
        stats["generated" if not errors else "qc_failed"] += 1
        registry.upsert({
            "audio_id": it.audio_id, "voice": v.name, "text_vi": it.text_vi, "source_ref": it.source_ref,
            "voice_id": v.voice_id,
            "version": it.version, "duration_ms": q.duration_ms, "file": rel, "review_status": status,
            "tts_provider": plan.provider_name, "text_spoken": job.norm.spoken,
            "sha256": audio.sha256(audio_dir / rel), "loudness_lufs": q.lufs, "true_peak_db": q.true_peak,
            "master_key": job.key, "file_slow": rel_slow, "generated_at": _now(), "reviewer": "auto-qc" if errors else "",
            "reviewed_at": _now() if errors else "",
            "notes": ("auto-qc: " + "; ".join(errors)) if errors else "; ".join(warnings),
        })
        results.append({**entry, "result": status, "duration_ms": q.duration_ms, "lufs": q.lufs,
                        "true_peak": q.true_peak, "errors": errors, "warnings": warnings})
        registry.save()  # save after every clip: a crash never loses paid work
    return {"stats": stats, "results": results}


def write_manifest(masters_dir: Path, cfg, plan: Plan, outcome: dict) -> Path:
    ts = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    terms = cfg.get("compliance", "terms_snapshot", "")
    terms_path = Path(terms).expanduser() if terms else None
    try:
        commit = subprocess.run(["git", "rev-parse", "HEAD"], capture_output=True, text=True,
                                cwd=cfg.path.parent).stdout.strip()
    except OSError:
        commit = ""
    manifest = {
        "batch": ts, "tool_version": __version__, "git_commit": commit, "provider": plan.provider_name,
        "voices": {v.name: {"voice_id": v.voice_id, "voice_code": v.voice_code, "speed": v.speed,
                            "approved_by": cfg.voices().get(v.name, {}).get("approved_by", ""),
                            "approved_on": cfg.voices().get(v.name, {}).get("approved_on", "")}
                   for v in plan.voices},
        "synthesis": {k: v for k, v in cfg.data.get("synthesis", {}).items()},
        "slow": cfg.data.get("slow", {}), "loudness": cfg.data.get("loudness", {}), "encode": cfg.data.get("encode", {}),
        "compliance": {
            "plan_name": cfg.get("compliance", "plan_name", ""),
            "terms_snapshot": str(terms_path or ""),
            "terms_snapshot_sha256": audio.sha256(terms_path) if terms_path and terms_path.exists() else "",
            "invoices": cfg.get("compliance", "invoices", []),
        },
        "stats": outcome["stats"], "results": outcome["results"],
    }
    path = masters_dir / "batches" / f"{ts}-{plan.provider_name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    return path
