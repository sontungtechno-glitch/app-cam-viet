"""Đánh vần (spelling-out) steps for every vocabulary word, the way Vietnamese first grade teaches it.

    anh trai  ->  "a - nhờ - anh", "trờ - ai - trai", "anh trai"
    bà        ->  "bờ - a - ba - huyền - bà"

Writes content/spelling/spelling.json (read by the app, one entry per vocab id) and the audio
script approvals/vi_spelling.csv for the clips that do not exist yet. Spoken strings that already
have a clip (the Pronunciation clips aud_vi_2000xx, or a vocabulary word with the same text) reuse
it; new clips continue the đánh vần range at aud_vi_200176.

Run from tools/audio-factory:  python -m audio_factory.spelling [--check]
"""
from __future__ import annotations

import argparse
import csv
import json
import re
import sys
import unicodedata
from dataclasses import dataclass
from pathlib import Path

HERE = Path(__file__).resolve().parent.parent
CONTENT = HERE.parent.parent / "content"
OUT_JSON = CONTENT / "spelling" / "spelling.json"
OUT_SCRIPT = HERE / "approvals" / "vi_spelling.csv"
FIRST_NEW_ID = 200176
APPROVED_BY = "AI reviewer (PO giao, 2026-12-06)"
APPROVED_ON = "2026-12-06"
NOTE = "Đánh vần: đọc rõ, tách riêng, không thêm từ"

TONES = {"̀": "huyền", "́": "sắc", "̉": "hỏi", "̃": "ngã", "̣": "nặng"}
# Longest first. Name = how the onset is called when spelling.
ONSETS = [
    ("ngh", "ngờ"), ("ng", "ngờ"), ("nh", "nhờ"), ("ch", "chờ"), ("tr", "trờ"), ("th", "thờ"),
    ("ph", "phờ"), ("kh", "khờ"), ("gh", "gờ"), ("gi", "di"), ("qu", "quờ"),
    ("b", "bờ"), ("c", "cờ"), ("k", "cờ"), ("d", "dờ"), ("đ", "đờ"), ("g", "gờ"), ("h", "hờ"),
    ("l", "lờ"), ("m", "mờ"), ("n", "nờ"), ("p", "pờ"), ("r", "rờ"), ("s", "sờ"), ("t", "tờ"),
    ("v", "vờ"), ("x", "xờ"),
]
FINALS = [("ng", "ngờ"), ("nh", "nhờ"), ("ch", "chờ"), ("c", "cờ"), ("m", "mờ"), ("n", "nờ"), ("p", "pờ"), ("t", "tờ")]
VOWELS = set("aăâeêioôơuưy")
# A vowel letter on its own is called like this when spelling.
LETTER_SAY = {"ă": "á", "â": "ớ", "y": "i"}
# Words written as one block that hold several syllables.
SPLIT = {"campuchia": ["cam", "pu", "chi", "a"]}
# Valid Vietnamese rhyme nuclei (toneless). Anything else (Khmer, wifi…) is not spelled.
NUCLEI = {
    "a", "ă", "â", "e", "ê", "i", "o", "ô", "ơ", "u", "ư", "y",
    "ai", "ao", "au", "ay", "âu", "ây", "eo", "êu", "ia", "iu", "iê", "oa", "oă", "oe", "oi", "ôi", "ơi",
    "ua", "uâ", "uê", "ui", "uô", "uơ", "uy", "ưa", "ưi", "ưu", "ươ", "yê",
    "iêu", "yêu", "oai", "oay", "oao", "oeo", "uôi", "ươi", "ươu", "uya", "uyê", "uây", "uyu",
}


def strip_tone(s: str) -> tuple[str, str | None]:
    d = unicodedata.normalize("NFD", s)
    tone = next((TONES[ch] for ch in d if ch in TONES), None)
    return unicodedata.normalize("NFC", "".join(ch for ch in d if ch not in TONES)), tone


@dataclass
class Step:
    show: str
    say: str


def split_syllable(base: str) -> tuple[str, str, str] | None:
    """Toneless syllable -> (onset, nucleus, final). None if it is not a Vietnamese syllable."""
    onset = ""
    for o, _ in ONSETS:
        if base.startswith(o):
            onset = o
            break
    rest = base[len(onset):]
    if onset == "gi" and not any(ch in VOWELS for ch in rest):
        rest = "i" + rest            # gì = gi + ì, gìn = gi + in
    elif onset == "qu" and not rest:
        return None
    if not rest:
        return None
    final = ""
    for f, _ in FINALS:
        if rest.endswith(f) and rest != f:
            final = f
            break
    nucleus = rest[: len(rest) - len(final)]
    if not nucleus or any(ch not in VOWELS for ch in nucleus) or nucleus not in NUCLEI:
        return None
    return onset, nucleus, final


def spell_syllable(syl: str) -> list[Step] | None:
    """Steps for one syllable (lower case, tone marks kept). None if not a Vietnamese syllable."""
    base, tone = strip_tone(syl)
    parts = split_syllable(base)
    if parts is None:
        return None
    onset, nucleus, final = parts
    steps: list[Step] = []
    if onset:
        rhyme = base[len(onset):]
        if onset == "gi" and not any(c in VOWELS for c in rhyme):
            rhyme = "i" + rhyme
        steps.append(Step(onset, dict(ONSETS)[onset]))
        steps.append(Step(rhyme, LETTER_SAY.get(rhyme, rhyme)))
    elif final and len(nucleus) == 1:
        steps.append(Step(nucleus, LETTER_SAY.get(nucleus, nucleus)))
        steps.append(Step(final, dict(FINALS)[final]))
    # else: no onset and a vowel cluster (ai, uông…): the rhyme is read as one block.
    if steps or tone:
        steps.append(Step(base, base))
    if tone:
        steps.append(Step(tone, tone))   # shown as the tone name, e.g. "huyền"
        steps.append(Step(syl, syl))
    if not steps:
        steps.append(Step(base, base))   # "a" in Campuchia
    return steps


WORD = re.compile(r"[^\W\d_]+", re.UNICODE)


def syllables_of(word_vi: str) -> list[tuple[str, str]] | None:
    """(shown, lower) per syllable; None if any syllable is not Vietnamese."""
    out: list[tuple[str, str]] = []
    for tok in WORD.findall(unicodedata.normalize("NFC", word_vi)):
        low = tok.lower()
        if low in SPLIT:
            pieces, pos = [], 0
            for p in SPLIT[low]:
                pieces.append((tok[pos:pos + len(p)], p))
                pos += len(p)
            out += pieces
        else:
            out.append((tok, low))
    if not out:
        return None
    for _, low in out:
        if spell_syllable(low) is None:
            return None
    return out


def load_vocab() -> list[dict]:
    import yaml
    words = []
    for f in sorted((CONTENT / "units").glob("*.yaml")):
        d = yaml.safe_load(f.read_text(encoding="utf-8"))
        for v in d.get("vocab", []) or []:
            words.append({"id": v["id"], "word_vi": v["word_vi"], "meaning_km": v["meaning_km"],
                          "audio": v.get("audio"), "unit": d["unit"]["id"]})
    return words


def existing_clips() -> tuple[dict[str, str], int]:
    """Spoken text (lower case) -> clip id, from vocabulary and Pronunciation clips; highest 2xxxxx number."""
    by_text: dict[str, str] = {}
    top = FIRST_NEW_ID - 1
    reg = CONTENT / "audio_registry.csv"
    rows = list(csv.DictReader(reg.open(encoding="utf-8")))
    for script in (HERE / "approvals").glob("*.csv"):
        if script.name != OUT_SCRIPT.name:
            rows += [r | {"source_ref": r.get("source_ref", "")} for r in csv.DictReader(script.open(encoding="utf-8"))]
    for r in rows:
        aid, text, src = r["audio_id"], r["text_vi"], r.get("source_ref", "")
        m = re.match(r"^aud_vi_(\d{6})_v\d+$", aid)
        if m and m.group(1).startswith("2"):
            top = max(top, int(m.group(1)))
        # Single words and đánh vần clips only: a sentence clip ("Không.") has sentence intonation.
        if src == "pronunciation" or src.startswith("voc_") or src.startswith("spelling"):
            key = text.strip().rstrip("?.!").lower()
            if key and not re.search(r"[,;:!?.]", key):
                # Prefer the đánh vần clip (read in isolation) over a vocabulary clip.
                if key not in by_text or src == "pronunciation":
                    by_text[key] = aid
    return by_text, top


def build(previous: dict[str, str] | None = None) -> tuple[dict, list[dict], list[str]]:
    vocab = load_vocab()
    clips, top = existing_clips()
    # Keep ids handed out by an earlier run (IDs are never reused or renumbered).
    for text, aid in (previous or {}).items():
        clips.setdefault(text, aid)
        top = max(top, int(aid[7:13]))
    new: list[dict] = []
    skipped: list[str] = []

    def clip(say: str, ref: str) -> str:
        nonlocal top
        key = say.lower()
        if key not in clips:
            top += 1
            aid = f"aud_vi_{top:06d}_v1"
            clips[key] = aid
            new.append({"audio_id": aid, "text_vi": say, "source_ref": ref})
        return clips[key]

    words = []
    for v in vocab:
        syls = syllables_of(v["word_vi"])
        if syls is None:
            skipped.append(f'{v["id"]} {v["word_vi"]}')
            continue
        entry_syls = []
        for i, (shown, low) in enumerate(syls):
            steps = spell_syllable(low)
            last = len(syls) == 1
            out = []
            for j, s in enumerate(steps):
                show = shown if j == len(steps) - 1 else s.show
                # One-syllable word: its last step is the word itself, read by the word's own clip.
                if last and j == len(steps) - 1 and v["audio"]:
                    aid = v["audio"]
                else:
                    aid = clip(s.say, "spelling")
                out.append({"show": show, "say": s.say, "audio": aid})
            entry_syls.append({"text": shown, "steps": out})
        whole = None
        if len(syls) > 1:
            whole = {"show": v["word_vi"], "say": v["word_vi"], "audio": v["audio"] or clip(v["word_vi"], v["id"])}
        words.append({"vocab": v["id"], "word_vi": v["word_vi"], "syllables": entry_syls, "whole": whole})
    data = {
        "version": 1,
        "review": {"vi": "approved", "km": "draft_needs_native_review", "audio": "generated_needs_native_listening"},
        "labels": {
            "button_km": "ប្រកប", "button_vi": "Đánh vần",
            "tip_km": "ចុច ▶ ដើម្បីស្ដាប់ការប្រកបម្ដងមួយជំហាន។ ចុចលើជំហានណាមួយ ដើម្បីស្ដាប់វាម្ដងទៀត។",
            "tip_vi": "Bấm ▶ để nghe đánh vần từng bước. Bấm vào một bước để nghe lại bước đó.",
        },
        "words": words,
    }
    return data, new, skipped


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--check", action="store_true", help="fail if the files on disk are out of date")
    a = ap.parse_args(argv)
    previous = {}
    if OUT_SCRIPT.exists():
        previous = {r["text_vi"].lower(): r["audio_id"] for r in csv.DictReader(OUT_SCRIPT.open(encoding="utf-8"))}
    data, new, skipped = build(previous)
    # Rows already in the script stay (with their ids); new rows are appended.
    rows = []
    if OUT_SCRIPT.exists():
        rows = list(csv.DictReader(OUT_SCRIPT.open(encoding="utf-8")))
    known = {r["audio_id"] for r in rows}
    for n in new:
        if n["audio_id"] not in known:
            rows.append({"audio_id": n["audio_id"], "text_vi": n["text_vi"], "source_ref": n["source_ref"],
                         "kind": "pron_step", "context_track": "all", "status": "approved",
                         "approved_by": APPROVED_BY, "approved_on": APPROVED_ON, "note": NOTE})
    json_text = json.dumps(data, ensure_ascii=False, indent=1) + "\n"
    fields = ["audio_id", "text_vi", "source_ref", "kind", "context_track", "status", "approved_by", "approved_on", "note"]
    if a.check:
        ok = OUT_JSON.exists() and OUT_JSON.read_text(encoding="utf-8") == json_text and not [n for n in new if n["audio_id"] not in known]
        print("spelling: up to date" if ok else "spelling: out of date, run python -m audio_factory.spelling")
        return 0 if ok else 1
    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json_text, encoding="utf-8")
    with OUT_SCRIPT.open("w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fields, lineterminator="\n")
        w.writeheader()
        w.writerows(rows)
    steps = sum(len(s["steps"]) for w_ in data["words"] for s in w_["syllables"])
    print(f"words spelled: {len(data['words'])}, steps: {steps}, clips in script: {len(rows)}")
    if skipped:
        print("not spelled (not Vietnamese syllables): " + "; ".join(skipped))
    return 0


if __name__ == "__main__":
    sys.exit(main())
