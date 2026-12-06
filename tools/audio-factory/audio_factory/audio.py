"""Step 9–10: trim silence, normalise loudness, encode, measure, quality checks (ffmpeg)."""
from __future__ import annotations

import hashlib
import json
import re
import shutil
import subprocess
from dataclasses import dataclass, field
from pathlib import Path


def require_ffmpeg() -> None:
    for tool in ("ffmpeg", "ffprobe"):
        if not shutil.which(tool):
            raise SystemExit(f"{tool} not found: install ffmpeg (with libopus)")


def _run(args: list[str]) -> str:
    p = subprocess.run(args, capture_output=True, text=True)
    if p.returncode != 0:
        raise RuntimeError(f"{' '.join(args[:6])}… failed: {p.stderr[-800:]}")
    return p.stderr


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 16), b""):
            h.update(chunk)
    return h.hexdigest()


def probe(path: Path) -> dict:
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration:stream=sample_rate,channels",
                          "-of", "json", str(path)], capture_output=True, text=True, check=True).stdout
    d = json.loads(out)
    s = (d.get("streams") or [{}])[0]
    return {"duration_ms": round(float(d["format"]["duration"]) * 1000),
            "sample_rate": int(s.get("sample_rate", 0)), "channels": int(s.get("channels", 0))}


@dataclass
class Measure:
    lufs: float
    true_peak: float
    peak: float
    max_silence_s: float


def measure(path: Path, silence_db: float = -45, silence_min_s: float = 0.5) -> Measure:
    """Integrated loudness (EBU R128), true peak, sample peak, longest silence.

    R128 gating works on 400 ms blocks, so a one-word clip is looped to ≥ 3 s for the
    loudness reading; peak and silence are read on the clip itself."""
    dur = probe(path)["duration_ms"] / 1000
    loops = max(0, int(3.0 / max(dur, 0.05)))
    loud = _run(["ffmpeg", "-hide_banner", "-nostats", "-stream_loop", str(loops), "-i", str(path),
                 "-af", "ebur128=peak=true", "-f", "null", "-"])
    summary = loud[loud.rfind("Summary:"):]
    err = _run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(path), "-af",
                f"astats=measure_overall=Peak_level:measure_perchannel=none,"
                f"silencedetect=noise={silence_db}dB:d={silence_min_s}", "-f", "null", "-"])
    lufs = _num(r"I:\s*(-?[\d.]+|-inf)\s*LUFS", summary)
    tp = _num(r"True peak:\s*Peak:\s*(-?[\d.]+|-inf)", summary)
    peak = _num(r"Peak level dB:\s*(-?[\d.]+|-inf)", err)
    silences = [float(x) for x in re.findall(r"silence_duration:\s*([\d.]+)", err)]
    return Measure(lufs, tp, peak, max(silences, default=0.0))


def _num(pattern: str, text: str) -> float:
    m = re.search(pattern, text)
    if not m:
        return float("-inf")
    return float("-inf") if m.group(1) == "-inf" else float(m.group(1))


def _trim_filter(threshold_db: float) -> str:
    one = f"silenceremove=start_periods=1:start_threshold={threshold_db}dB:start_silence=0.02:detection=peak"
    return f"{one},areverse,{one},areverse"


def process(master: Path, out: Path, cfg, work: Path) -> dict:
    """master (any format) -> trimmed, loudness-normalised, padded, encoded release file."""
    L = lambda k, d=None: cfg.get("loudness", k, d)
    E = lambda k, d=None: cfg.get("encode", k, d)
    work.mkdir(parents=True, exist_ok=True)
    sr = int(E("sample_rate", 48000))
    trimmed = work / (out.stem + ".trim.wav")
    _run(["ffmpeg", "-hide_banner", "-y", "-i", str(master), "-af", _trim_filter(L("silence_threshold_db", -50)),
          "-ac", "1", "-ar", str(sr), "-c:a", "pcm_s24le", str(trimmed)])
    m = measure(trimmed)
    target, tp = float(L("target_lufs", -16.0)), float(L("true_peak_db", -1.5))
    gain = 0.0 if m.lufs == float("-inf") else target - m.lufs
    lead, tail = int(L("lead_ms", 100)), int(L("tail_ms", 250))
    ceiling = tp - 0.5  # leave headroom for the encoder
    out.parent.mkdir(parents=True, exist_ok=True)

    def encode(g: float) -> None:
        limit = 10 ** (ceiling / 20)
        chain = (f"volume={g:.2f}dB,alimiter=limit={limit:.4f}:level=false:attack=2:release=50,"
                 f"adelay={lead}:all=1,apad=pad_dur={tail / 1000:.3f}")
        _run(["ffmpeg", "-hide_banner", "-y", "-i", str(trimmed), "-af", chain, "-ac", "1", "-ar", str(sr),
              "-c:a", E("codec", "libopus"), "-b:a", f"{int(E('bitrate_kbps', 24))}k", "-vbr", "on",
              "-application", "audio", "-map_metadata", "-1", str(out)])

    encode(gain)
    # Short clips: R128 gating, padding and the limiter shift the result, and Opus can
    # overshoot the limiter on hard plosives. Correct peak first, then loudness, a few times.
    for _ in range(10):
        got = measure(out)
        if got.lufs == float("-inf"):
            break
        if got.true_peak > tp:
            ceiling -= (got.true_peak - tp) + 0.1
        elif abs(got.lufs - target) > 0.3:
            gain += target - got.lufs
        else:
            break
        encode(gain)
    trimmed.unlink(missing_ok=True)
    return {"gain_db": round(gain, 2), "input_lufs": m.lufs}


@dataclass
class QcResult:
    duration_ms: int
    lufs: float
    true_peak: float
    errors: list[str] = field(default_factory=list)
    warnings: list[str] = field(default_factory=list)

    @property
    def ok(self) -> bool:
        return not self.errors


def qc(release: Path, master: Path | None, syllables: int, speed: float, cfg) -> QcResult:
    Q = lambda k, d=None: cfg.get("qc", k, d)
    L = lambda k, d=None: cfg.get("loudness", k, d)
    info = probe(release)
    m = measure(release, silence_min_s=float(Q("max_internal_silence_s", 1.5)))
    r = QcResult(info["duration_ms"], round(m.lufs, 1), round(m.true_peak, 1))
    if info["channels"] != 1:
        r.errors.append(f"channels={info['channels']} (need mono)")
    if r.duration_ms < int(Q("min_duration_ms", 250)):
        r.errors.append(f"too short: {r.duration_ms} ms")
    # EBU R128 integrated loudness is not reliable below ~1 s (400 ms gating blocks, padding,
    # limiter ceiling on one-syllable words), so single words get a wider window.
    tol = float(L("tolerance_lu", 1.0)) + (1.5 if r.duration_ms < 1000 else 0)
    if m.lufs == float("-inf") or abs(m.lufs - float(L("target_lufs", -16))) > tol:
        r.errors.append(f"loudness {m.lufs:.1f} LUFS, target {L('target_lufs')} ± {tol}")
    if m.true_peak > float(L("true_peak_db", -1.5)) + 0.5:
        r.errors.append(f"true peak {m.true_peak:.1f} dBTP > {L('true_peak_db')}")
    if m.max_silence_s >= float(Q("max_internal_silence_s", 1.5)):
        r.errors.append(f"silence of {m.max_silence_s:.1f} s inside the clip")
    speech_s = max(0.05, (r.duration_ms - int(L("lead_ms", 100)) - int(L("tail_ms", 250))) / 1000)
    rate = syllables / speech_s / speed
    if not (float(Q("min_syllables_per_s", 0.8)) <= rate <= float(Q("max_syllables_per_s", 7.0))):
        r.errors.append(f"{rate:.1f} syllables/s for {syllables} syllables: truncated or wrong text?")
    if master is not None:
        mm = measure(master)
        if mm.peak >= -0.1:
            r.warnings.append(f"master peaks at {mm.peak:.2f} dBFS: possible clipping, listen carefully")
    return r
