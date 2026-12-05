from __future__ import annotations

import os
import tomllib
from dataclasses import dataclass
from pathlib import Path
from typing import Any


@dataclass
class Config:
    data: dict[str, Any]
    path: Path

    @classmethod
    def load(cls, path: Path) -> "Config":
        with path.open("rb") as f:
            return cls(tomllib.load(f), path.resolve())

    def get(self, section: str, key: str, default: Any = None) -> Any:
        return self.data.get(section, {}).get(key, default)

    def set(self, section: str, key: str, value: Any) -> None:
        self.data.setdefault(section, {})[key] = value

    def path_of(self, key: str) -> Path:
        raw = os.path.expanduser(str(self.get("paths", key)))
        p = Path(raw)
        return p if p.is_absolute() else (self.path.parent / p).resolve()

    @property
    def default_voice(self) -> str:
        return self.data.get("default_voice", "female")

    def voices(self) -> dict[str, dict[str, Any]]:
        """voice (female|male) -> {voice_code, voice_id, speed, ...}; default voice first."""
        v = self.data.get("voices", {})
        order = sorted(v, key=lambda k: (k != self.default_voice, k))
        return {k: v[k] for k in order}

    @property
    def content_dir(self) -> Path:
        return self.path_of("content_dir")

    @property
    def masters_dir(self) -> Path:
        # Cloud sessions keep masters on the project's shared folder: AUDIO_FACTORY_MASTERS_DIR overrides.
        env = os.environ.get("AUDIO_FACTORY_MASTERS_DIR")
        return Path(os.path.expanduser(env)) if env else self.path_of("masters_dir")

    @property
    def work_dir(self) -> Path:
        return self.path_of("work_dir")

    @property
    def lexicon_path(self) -> Path:
        return self.path_of("lexicon")


def load_secrets(env_file: Path | None) -> dict[str, str]:
    """VBEE_APP_ID / VBEE_ACCESS_TOKEN from the environment, else from a KEY=VALUE file."""
    values: dict[str, str] = {}
    if env_file and env_file.exists():
        for line in env_file.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#") and "=" in line:
                k, v = line.split("=", 1)
                values[k.strip()] = v.strip().strip('"').strip("'")
    for k in ("VBEE_APP_ID", "VBEE_ACCESS_TOKEN", "VBEE_AUTH"):
        if os.environ.get(k):
            values[k] = os.environ[k]
    return values
