"""content/audio_registry.csv: one row per release clip.

The first eight columns are read by tools/content-builder (do not rename them);
the rest are Audio Factory bookkeeping (CONTENT_SCHEMA AudioAsset).
"""
from __future__ import annotations

import csv
import os
import tempfile
from pathlib import Path

BUILDER_FIELDS = ["audio_id", "text_vi", "source_ref", "voice_id", "version", "duration_ms", "file", "review_status"]
EXTRA_FIELDS = ["tts_provider", "text_spoken", "sha256", "loudness_lufs", "true_peak_db", "master_key",
                "file_slow", "generated_at", "reviewer", "reviewed_at", "notes"]
FIELDS = BUILDER_FIELDS + EXTRA_FIELDS

# planned → generated → pron_checked → qa_passed → approved; any → rejected.
STATUSES = ["planned", "generated", "pron_checked", "qa_passed", "approved", "rejected"]
NEXT = {"generated": "pron_checked", "pron_checked": "qa_passed", "qa_passed": "approved"}


class Registry:
    def __init__(self, path: Path):
        self.path = path
        self.rows: dict[str, dict[str, str]] = {}
        self.extra_header: list[str] = []
        if path.exists():
            with path.open(encoding="utf-8-sig", newline="") as f:
                reader = csv.DictReader(f)
                self.extra_header = [h for h in (reader.fieldnames or []) if h not in FIELDS]
                for r in reader:
                    row = {k: (r.get(k) or "") for k in FIELDS + self.extra_header}
                    self.rows[row["audio_id"]] = row

    def get(self, audio_id: str) -> dict[str, str] | None:
        return self.rows.get(audio_id)

    def upsert(self, row: dict[str, str]) -> None:
        current = self.rows.get(row["audio_id"], {k: "" for k in FIELDS + self.extra_header})
        current.update({k: ("" if v is None else str(v)) for k, v in row.items()})
        self.rows[row["audio_id"]] = current

    def save(self) -> None:
        header = FIELDS + self.extra_header
        self.path.parent.mkdir(parents=True, exist_ok=True)
        fd, tmp = tempfile.mkstemp(dir=self.path.parent, prefix=".audio_registry.", suffix=".csv")
        with os.fdopen(fd, "w", encoding="utf-8", newline="") as f:
            w = csv.DictWriter(f, fieldnames=header, lineterminator="\n")
            w.writeheader()
            for audio_id in sorted(self.rows):
                w.writerow({k: self.rows[audio_id].get(k, "") for k in header})
        os.replace(tmp, self.path)


def shard(audio_id: str) -> str:
    """Same 2-digit shard as tools/content-builder Ids.shard."""
    digits = audio_id.split("_")[2] if audio_id.count("_") >= 3 else "00"
    return digits[-2:].rjust(2, "0")
