"""Step 1: collect the Vietnamese text that needs audio.

Sources:
* content/units/*.yaml           vocab: word_vi + audio + review_status
* content/units/extended/*.yaml  knowledge-point examples and dialogue lines (`audio` field);
                                 approved when the file's `review.vi` is `approved`
* a script CSV (handoff format: audio_id,text_vi,source_ref,kind,context_track,status)

Only approved Vietnamese text may be sent to Vbee. Audio is Vietnamese only, so the
Khmer review status (T2-02) does not gate audio.
"""
from __future__ import annotations

import csv
import re
from dataclasses import dataclass
from pathlib import Path

AUDIO_ID = re.compile(r"^aud_vi_(\d{6})_v(\d+)$")
SCRIPT_FIELDS = ["audio_id", "text_vi", "source_ref", "kind", "context_track", "status"]


@dataclass
class ScriptItem:
    audio_id: str
    text_vi: str
    source_ref: str
    kind: str
    context_track: str
    status: str  # review status of the Vietnamese source text

    @property
    def approved(self) -> bool:
        return self.status == "approved"

    @property
    def version(self) -> int:
        m = AUDIO_ID.match(self.audio_id)
        return int(m.group(2)) if m else 0


def from_csv(path: Path) -> list[ScriptItem]:
    with path.open(encoding="utf-8-sig", newline="") as f:
        return [ScriptItem(*(r.get(k, "").strip() for k in SCRIPT_FIELDS)) for r in csv.DictReader(f)]


def write_csv(items: list[ScriptItem], path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="") as f:
        w = csv.writer(f, lineterminator="\n")
        w.writerow(SCRIPT_FIELDS)
        for i in items:
            w.writerow([i.audio_id, i.text_vi, i.source_ref, i.kind, i.context_track, i.status])


def from_content(content_dir: Path) -> list[ScriptItem]:
    try:
        import yaml
    except ImportError as e:  # pragma: no cover
        raise SystemExit("PyYAML is required to read content/units: pip install -r requirements.txt") from e

    items: list[ScriptItem] = []
    units = content_dir / "units"
    for f in sorted(units.glob("*.yaml")):
        doc = yaml.safe_load(f.read_text(encoding="utf-8")) or {}
        for v in doc.get("vocab") or []:
            if v.get("audio"):
                items.append(ScriptItem(v["audio"], str(v.get("word_vi", "")), v.get("id", ""), "vocab",
                                        v.get("context_track", "all"), v.get("review_status", "draft")))
    for f in sorted((units / "extended").glob("*.yaml")):
        doc = yaml.safe_load(f.read_text(encoding="utf-8")) or {}
        status = (doc.get("review") or {}).get("vi", "draft")
        for lesson in doc.get("lessons") or []:
            for kp in lesson.get("knowledge_points") or []:
                for var in kp.get("variants") or []:
                    if var.get("audio"):
                        items.append(ScriptItem(var["audio"], str(var.get("example_vi", "")), kp.get("id", ""),
                                                "example", var.get("context_track", "all"), status))
            for dlg in lesson.get("dialogues") or []:
                for line in dlg.get("lines") or []:
                    if line.get("audio"):
                        items.append(ScriptItem(line["audio"], str(line.get("text_vi", "")), dlg.get("id", ""),
                                                "dialogue", dlg.get("context_track", "all"), status))
    return items


def validate(items: list[ScriptItem]) -> list[str]:
    """Structural problems: bad IDs, one ID with two texts."""
    problems: list[str] = []
    seen: dict[str, str] = {}
    for i in items:
        if not AUDIO_ID.match(i.audio_id):
            problems.append(f"{i.audio_id}: audio_id must look like aud_vi_000123_v1")
        if i.audio_id in seen and seen[i.audio_id] != i.text_vi:
            problems.append(f"{i.audio_id}: used for two different texts ('{seen[i.audio_id]}' / '{i.text_vi}')")
        seen.setdefault(i.audio_id, i.text_vi)
    return problems


def dedupe(items: list[ScriptItem]) -> list[ScriptItem]:
    out: dict[str, ScriptItem] = {}
    for i in items:
        out.setdefault(i.audio_id, i)
    return sorted(out.values(), key=lambda i: i.audio_id)


def load_approvals(folder: Path) -> dict[str, str]:
    """approvals/*.csv: Vietnamese text approved for audio, audio_id -> exact approved text.

    Audio is Vietnamese only, so it is approved separately from the Khmer review (T2-02).
    An approval only counts while the content still has exactly the approved text."""
    out: dict[str, str] = {}
    for f in sorted(folder.glob("*.csv")):
        with f.open(encoding="utf-8-sig", newline="") as fh:
            for r in csv.DictReader(fh):
                if (r.get("status") or "").strip() == "approved":
                    out[r["audio_id"].strip()] = r["text_vi"].strip()
    return out


def apply_approvals(items: list[ScriptItem], approvals: dict[str, str]) -> list[ScriptItem]:
    for i in items:
        if approvals.get(i.audio_id) == i.text_vi:
            i.status = "approved"
    return items
