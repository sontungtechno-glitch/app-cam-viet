import io
import json
import unittest
import urllib.error
from pathlib import Path

from audio_factory.config import Config
from audio_factory.providers import MockProvider, ProviderError, VbeeProvider

ROOT = Path(__file__).resolve().parent.parent


VOICE = "hn_female_test"


def cfg():
    c = Config.load(ROOT / "audio_factory.toml")
    c.set("synthesis", "mode", "sync")
    c.set("synthesis", "requests_per_minute", 60000)
    return c


SECRETS = {"VBEE_APP_ID": "app", "VBEE_ACCESS_TOKEN": "s3cr3t-T0K"}


class FakeResponse(io.BytesIO):
    def __init__(self, body: bytes, ctype: str):
        super().__init__(body)
        self.headers = {"Content-Type": ctype}

    def __enter__(self):
        return self

    def __exit__(self, *a):
        return False


def http_error(code: int, body: dict):
    return urllib.error.HTTPError("https://api.vbee.vn/v1/tts", code, "err", {}, io.BytesIO(json.dumps(body).encode()))


class VbeeProviderTest(unittest.TestCase):
    def test_sync_request_shape_and_audio(self):
        seen = []

        def opener(req, timeout):
            seen.append(req)
            return FakeResponse(b"RIFF" + b"\0" * 400, "audio/wav")

        p = VbeeProvider(cfg(), SECRETS, opener=opener, sleep=lambda s: None)
        res = p.synthesize("Xin chào.", 0.9, VOICE)
        self.assertEqual(res.fmt, "wav")
        req = seen[0]
        self.assertEqual(req.full_url, "https://api.vbee.vn/v1/tts")
        self.assertEqual(req.get_header("Authorization"), "Bearer s3cr3t-T0K")
        self.assertEqual(req.get_header("App-id"), "app")
        body = json.loads(req.data)
        self.assertEqual(body, {"text": "Xin chào.", "voiceCode": "hn_female_test", "mode": "sync",
                                "outputFormat": "wav", "speed": 0.9})

    def test_proxy_auth_sends_no_token(self):
        seen = []

        def opener(req, timeout):
            seen.append(req)
            return FakeResponse(b"\0" * 400, "audio/wav")

        p = VbeeProvider(cfg(), {"VBEE_APP_ID": "app", "VBEE_AUTH": "proxy"}, opener=opener, sleep=lambda s: None)
        p.synthesize("Chào.", 1.0, VOICE)
        self.assertIsNone(seen[0].get_header("Authorization"))
        self.assertEqual(seen[0].get_header("App-id"), "app")

    def test_retries_on_429_then_succeeds(self):
        calls = []

        def opener(req, timeout):
            calls.append(1)
            if len(calls) < 3:
                raise http_error(429, {"error": {"code": "TTS_CCR_MAX_LIMIT_REACHED", "message": "busy"}})
            return FakeResponse(b"\0" * 400, "audio/wav")

        p = VbeeProvider(cfg(), SECRETS, opener=opener, sleep=lambda s: None)
        p.synthesize("Chào.", 1.0, VOICE)
        self.assertEqual(len(calls), 3)

    def test_401_is_fatal(self):
        def opener(req, timeout):
            raise http_error(401, {"error": {"code": "UNAUTHORIZED", "message": "bad token"}})

        p = VbeeProvider(cfg(), SECRETS, opener=opener, sleep=lambda s: None)
        with self.assertRaises(ProviderError) as e:
            p.synthesize("Chào.", 1.0, VOICE)
        self.assertTrue(e.exception.fatal)
        self.assertNotIn("s3cr3t-T0K", str(e.exception))

    def test_unsupported_package_is_fatal(self):
        def opener(req, timeout):
            raise http_error(400, {"error": {"code": "BAD_REQUEST", "message": "This feature is not supported in user package"}})

        p = VbeeProvider(cfg(), SECRETS, opener=opener, sleep=lambda s: None)
        with self.assertRaises(ProviderError) as e:
            p.synthesize("Chào.", 1.0, VOICE)
        self.assertTrue(e.exception.fatal)

    def test_json_body_is_an_error(self):
        p = VbeeProvider(cfg(), SECRETS, opener=lambda r, timeout: FakeResponse(b'{"error":{}}', "application/json"),
                         sleep=lambda s: None)
        with self.assertRaises(ProviderError):
            p.synthesize("Chào.", 1.0, VOICE)

    def test_async_polls_until_completed(self):
        answers = iter([
            FakeResponse(b'{"requestId":"r1","status":"PROCESSING"}', "application/json"),
            FakeResponse(b'{"requestId":"r1","status":"PROCESSING"}', "application/json"),
            FakeResponse(b'{"requestId":"r1","status":"COMPLETED","audioLink":"https://cdn/x.wav"}', "application/json"),
            FakeResponse(b"\0" * 500, "audio/wav"),
        ])
        c = cfg()
        c.set("synthesis", "mode", "async")
        c.set("synthesis", "webhook_url", "https://example.org/hook")
        p = VbeeProvider(c, SECRETS, opener=lambda r, timeout: next(answers), sleep=lambda s: None)
        res = p.synthesize("Chào.", 1.0, VOICE)
        self.assertEqual(res.request_id, "r1")
        self.assertEqual(len(res.audio), 500)

    def test_async_download_retries_after_reset(self):
        calls = {"n": 0}

        def opener(req, timeout):
            if req.full_url.startswith("https://cdn/"):
                calls["n"] += 1
                if calls["n"] == 1:
                    raise urllib.error.URLError(ConnectionResetError(104, "Connection reset by peer"))
                return FakeResponse(b"\0" * 500, "audio/wav")
            if req.get_method() == "POST":
                return FakeResponse(b'{"requestId":"r1","status":"PROCESSING"}', "application/json")
            return FakeResponse(b'{"requestId":"r1","status":"COMPLETED","audioLink":"https://cdn/x.wav"}', "application/json")

        c = cfg()
        c.set("synthesis", "mode", "async")
        c.set("synthesis", "webhook_url", "https://example.org/hook")
        p = VbeeProvider(c, SECRETS, opener=opener, sleep=lambda s: None)
        self.assertEqual(len(p.synthesize("Chào.", 1.0, VOICE).audio), 500)
        self.assertEqual(calls["n"], 2)

    def test_needs_voice_and_secrets(self):
        p = VbeeProvider(cfg(), SECRETS, opener=lambda r, timeout: None, sleep=lambda s: None)
        with self.assertRaises(ProviderError):
            p.synthesize("Chào.", 1.0, "")
        with self.assertRaises(ProviderError):
            VbeeProvider(cfg(), {})


class MockProviderTest(unittest.TestCase):
    def test_deterministic(self):
        m = MockProvider()
        self.assertEqual(m.synthesize("Chào bạn.", 1, "mock_female").audio, m.synthesize("Chào bạn.", 1, "mock_female").audio)
        self.assertNotEqual(m.synthesize("Chào bạn.", 1, "mock_female").audio, m.synthesize("Chào bạn.", 1, "mock_male").audio)


if __name__ == "__main__":
    unittest.main()
