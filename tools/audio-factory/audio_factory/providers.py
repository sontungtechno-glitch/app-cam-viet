"""Step 5–7: speech synthesis providers.

VbeeProvider follows api-docs.vbee.vn (checked 2026-12-04):
* POST {api_base}/v1/tts, headers `Authorization: Bearer <token>`, `App-Id: <id>`.
* mode=sync (Realtime API): text ≤ 300 chars, body is the audio stream (mp3|wav|pcm).
* mode=async (Batch API): returns requestId; GET /v1/tts/requests/{id} until COMPLETED,
  then download `audioLink` (link expires after ~3 min, audio kept 3 days).
Errors: 401 UNAUTHORIZED, 400 BAD_REQUEST (also "insufficient credits"),
429 TTS_CCR_MAX_LIMIT_REACHED, 5xx.

MockProvider makes a deterministic tone "speech" WAV so the whole pipeline can be
tested without an API key or network. Mock audio must never reach the release registry.
"""
from __future__ import annotations

import io
import json
import math
import random
import struct
import time
import urllib.error
import urllib.request
import wave
from dataclasses import dataclass


class ProviderError(Exception):
    def __init__(self, message: str, fatal: bool = False):
        super().__init__(message)
        self.fatal = fatal  # stop the whole batch (auth, credits, bad voice)


@dataclass
class SynthesisResult:
    audio: bytes
    fmt: str
    request_id: str = ""


class MockProvider:
    name = "mock"

    def __init__(self, sample_rate: int = 48000):
        self.sample_rate = sample_rate
        self.calls = 0

    def synthesize(self, text: str, speed: float, voice_code: str) -> SynthesisResult:
        self.calls += 1
        rng = random.Random(voice_code + text)
        base = 110 if "male" in voice_code and "female" not in voice_code else 190
        sr = self.sample_rate
        frames: list[float] = []

        def silence(seconds: float) -> None:
            frames.extend(0.0005 * rng.uniform(-1, 1) for _ in range(int(sr * seconds)))

        level = rng.uniform(0.08, 0.6)  # uneven level on purpose: loudness step must fix it
        silence(rng.uniform(0.2, 0.5))  # leading silence: trimming step must remove it
        for token in text.split():
            word = token.strip(".,!?;:…")
            if word:
                f0 = base + (sum(map(ord, word)) % 80)
                n = int(sr * 0.26 / speed)
                for k in range(n):
                    env = math.sin(math.pi * k / n)
                    t = k / sr
                    frames.append(level * env * (0.7 * math.sin(2 * math.pi * f0 * t)
                                                 + 0.3 * math.sin(2 * math.pi * 2.01 * f0 * t)))
            silence((0.35 if token[-1] in ".!?…" else 0.18 if token[-1] in ",;:" else 0.06) / speed)
        silence(rng.uniform(0.4, 0.8))
        buf = io.BytesIO()
        with wave.open(buf, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(sr)
            w.writeframes(b"".join(struct.pack("<h", max(-32767, min(32767, int(x * 32767)))) for x in frames))
        return SynthesisResult(buf.getvalue(), "wav", f"mock-{self.calls}")


class VbeeProvider:
    name = "vbee"

    def __init__(self, cfg, secrets: dict[str, str], opener=None, sleep=time.sleep):
        self.app_id = secrets.get("VBEE_APP_ID", "")
        self.token = secrets.get("VBEE_ACCESS_TOKEN", "")
        # VBEE_AUTH=proxy: a cloud environment's network secret adds "Authorization: Bearer …" outside
        # the machine, so the token never exists here.
        self.proxy_auth = secrets.get("VBEE_AUTH", "") == "proxy"
        if not self.app_id or not (self.token or self.proxy_auth):
            raise ProviderError("VBEE_APP_ID / VBEE_ACCESS_TOKEN missing (environment or --env-file)", fatal=True)
        self.base = cfg.get("synthesis", "api_base", "https://api.vbee.vn").rstrip("/")
        self.mode = cfg.get("synthesis", "mode", "sync")
        self.fmt = cfg.get("synthesis", "output_format", "wav")
        self.sample_rate = int(cfg.get("synthesis", "sample_rate", 0))
        self.webhook = cfg.get("synthesis", "webhook_url", "")
        self.timeout = float(cfg.get("synthesis", "timeout_s", 60))
        self.retries = int(cfg.get("synthesis", "max_retries", 4))
        self.min_interval = 60.0 / max(1, int(cfg.get("synthesis", "requests_per_minute", 30)))
        self._open = opener or urllib.request.urlopen
        self._sleep = sleep
        self._last = 0.0
        if self.mode == "async" and not self.webhook:
            raise ProviderError("synthesis.webhook_url is required by Vbee in async mode", fatal=True)

    # -- HTTP -----------------------------------------------------------
    def _request(self, method: str, url: str, body: dict | None = None):
        wait = self._last + self.min_interval - time.monotonic()
        if wait > 0:
            self._sleep(wait)
        self._last = time.monotonic()
        data = json.dumps(body).encode("utf-8") if body is not None else None
        headers = {"App-Id": self.app_id, "Content-Type": "application/json"}
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        req = urllib.request.Request(url, data=data, method=method, headers=headers)
        return self._open(req, timeout=self.timeout)

    def _with_retries(self, fn):
        delay = 2.0
        for attempt in range(self.retries + 1):
            try:
                return fn()
            except urllib.error.HTTPError as e:
                detail = _error_text(e)
                if e.code == 401:
                    raise ProviderError(f"Vbee 401 UNAUTHORIZED: {detail}", fatal=True) from None
                if e.code == 400:
                    low = detail.lower()
                    fatal = any(w in low for w in ("credit", "voice", "not supported", "package"))
                    raise ProviderError(f"Vbee 400 BAD_REQUEST: {detail}", fatal=fatal) from None
                if e.code not in (429, 500, 502, 503, 504) or attempt == self.retries:
                    raise ProviderError(f"Vbee HTTP {e.code}: {detail}") from None
            except (urllib.error.URLError, TimeoutError, ConnectionError, OSError) as e:
                if attempt == self.retries:
                    raise ProviderError(f"Vbee network error: {e}") from None
            self._sleep(delay)
            delay *= 2
        raise AssertionError("unreachable")

    # -- API --------------------------------------------------------------
    def _body(self, text: str, speed: float, voice_code: str, mode: str) -> dict:
        body = {"text": text, "voiceCode": voice_code, "mode": mode, "outputFormat": self.fmt, "speed": speed}
        if self.sample_rate:  # 0 = let Vbee use the highest rate the voice supports
            body["sampleRate"] = self.sample_rate
        if mode == "async":
            body["webhookUrl"] = self.webhook
        return body

    def synthesize(self, text: str, speed: float, voice_code: str) -> SynthesisResult:
        if not voice_code:
            raise ProviderError("empty voice_code", fatal=True)
        if self.mode == "async" or len(text) > 300:
            return self._synthesize_async(text, speed, voice_code)

        def call():
            with self._request("POST", f"{self.base}/v1/tts", self._body(text, speed, voice_code, "sync")) as r:
                ctype = r.headers.get("Content-Type", "")
                payload = r.read()
            if "json" in ctype:
                raise ProviderError(f"Vbee returned JSON instead of audio: {payload[:300]!r}")
            if len(payload) < 100:
                raise ProviderError("Vbee returned an empty audio stream")
            return SynthesisResult(payload, self.fmt)

        return self._with_retries(call)

    def _synthesize_async(self, text: str, speed: float, voice_code: str) -> SynthesisResult:
        def submit():
            with self._request("POST", f"{self.base}/v1/tts", self._body(text, speed, voice_code, "async")) as r:
                return json.loads(r.read())

        resp = self._with_retries(submit)
        request_id = resp.get("requestId") or resp.get("result", {}).get("requestId")
        if not request_id:
            raise ProviderError(f"Vbee async: no requestId in {resp}")
        deadline = time.monotonic() + 300
        while True:
            def poll():
                with self._request("GET", f"{self.base}/v1/tts/requests/{request_id}") as r:
                    return json.loads(r.read())

            st = self._with_retries(poll)
            status = st.get("status")
            if status == "COMPLETED" and st.get("audioLink"):
                link = st["audioLink"]

                def download():
                    with self._open(urllib.request.Request(link), timeout=self.timeout) as r:
                        return r.read()

                return SynthesisResult(self._with_retries(download), self.fmt, request_id)
            if status == "FAILED" or "error" in st:
                raise ProviderError(f"Vbee request {request_id} failed: {st}")
            if time.monotonic() > deadline:
                raise ProviderError(f"Vbee request {request_id} still {status} after 5 minutes")
            self._sleep(3)


def _error_text(e: urllib.error.HTTPError) -> str:
    try:
        body = json.loads(e.read() or b"{}")
        err = body.get("error", body)
        return f"{err.get('code', '')} {err.get('message', '')}".strip() or str(e)
    except Exception:
        return str(e)
