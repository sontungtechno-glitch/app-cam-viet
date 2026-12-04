"""End-to-end with the mock provider (needs ffmpeg with libopus)."""
import csv
import os
import re
import shutil
import tempfile
import unittest
from unittest import mock
from pathlib import Path

from audio_factory import cli
from audio_factory.registry import Registry

ROOT = Path(__file__).resolve().parent.parent
HAS_FFMPEG = bool(shutil.which("ffmpeg") and shutil.which("ffprobe"))

SCRIPT = [
    ("aud_vi_000001_v1", "xin chào", "voc_000001", "vocab", "all", "approved"),
    ("aud_vi_000004_v1", "vâng", "voc_000004", "vocab", "all", "approved"),
    ("aud_vi_100019_v1", "Xin lỗi! – Không sao.", "kp_a0_003_01", "example", "all", "approved"),
    ("aud_vi_100009_v1", "Tôi tên là Sokha.", "kp_a0_002_01", "example", "all", "draft"),
    ("aud_vi_100202_v1", "số 091", "kp_a0_006_01", "example", "all", "approved"),
]


@unittest.skipUnless(HAS_FFMPEG, "ffmpeg not installed")
class PipelineTest(unittest.TestCase):
    def setUp(self):
        self.tmp = Path(tempfile.mkdtemp())
        conf = (ROOT / "audio_factory.toml").read_text(encoding="utf-8")
        conf = conf.replace('content_dir = "../../content"', f'content_dir = "{self.tmp / "content"}"')
        conf = conf.replace('masters_dir = "~/CamViet/audio_masters"', f'masters_dir = "{self.tmp / "masters"}"')
        conf = conf.replace('work_dir = "build"', f'work_dir = "{self.tmp / "work"}"')
        conf = conf.replace('lexicon = "lexicon.csv"', f'lexicon = "{ROOT / "lexicon.csv"}"')
        self.config = self.tmp / "audio_factory.toml"
        self.config.write_text(conf, encoding="utf-8")
        self.script = self.tmp / "script.csv"
        self._write_script(SCRIPT)
        self.out = self.tmp / "mock-content"

    def tearDown(self):
        shutil.rmtree(self.tmp, ignore_errors=True)

    def _write_script(self, rows):
        with self.script.open("w", encoding="utf-8", newline="") as f:
            w = csv.writer(f)
            w.writerow(["audio_id", "text_vi", "source_ref", "kind", "context_track", "status"])
            w.writerows(rows)

    def run_cli(self, *args):
        return cli.main(["--config", str(self.config), *args])

    def generate(self, *extra):
        return self.run_cli("generate", "--provider", "mock", "--script", str(self.script), "--out", str(self.out), *extra)

    def test_end_to_end(self):
        self.assertEqual(self.generate(), 0)
        reg = Registry(self.out / "audio_registry.csv")
        # approved + valid only: drafts are blocked, digits are invalid; one row per (audio_id, voice)
        ids = ["aud_vi_000001_v1", "aud_vi_000004_v1", "aud_vi_100019_v1"]
        self.assertEqual(sorted(reg.rows), [(i, v) for i in ids for v in ("female", "male")])
        row = reg.get("aud_vi_100019_v1", "female")
        male = reg.get("aud_vi_100019_v1", "male")
        self.assertEqual(row["review_status"], "generated")
        self.assertEqual(row["text_spoken"], "Xin lỗi! Không sao.")
        self.assertEqual(row["file"], "female/19/aud_vi_100019_v1_female.opus")
        self.assertEqual(male["file"], "male/19/aud_vi_100019_v1_male.opus")
        self.assertEqual(row["voice_id"], "mock_female_v0")
        self.assertNotEqual(row["sha256"], male["sha256"])
        self.assertEqual(row["version"], "1")
        self.assertAlmostEqual(float(row["loudness_lufs"]), -16.0, delta=1.0)
        self.assertTrue((self.out / "audio" / row["file"]).exists())
        self.assertTrue(list((self.tmp / "work" / "mock-masters" / "batches").glob("*.json")))

        # second run: nothing to do
        first_sha = row["sha256"]
        self.assertEqual(self.generate(), 0)
        self.assertEqual(Registry(self.out / "audio_registry.csv").get("aud_vi_100019_v1", "female")["sha256"], first_sha)

        # review flow: order enforced, rejection needs a note
        content = ["--content", str(self.out)]
        self.assertEqual(self.run_cli("review", *content, "--ids", "aud_vi_000001_v1", "--status", "approved",
                                      "--reviewer", "Lan"), 1)
        for st in ("pron_checked", "qa_passed", "approved"):  # both voices at once
            self.assertEqual(self.run_cli("review", *content, "--ids", "aud_vi_000001_v1", "--status", st,
                                          "--reviewer", "Lan"), 0)
        self.assertEqual(Registry(self.out / "audio_registry.csv").get("aud_vi_000001_v1", "male")["review_status"],
                         "approved")
        self.assertEqual(self.run_cli("review", *content, "--ids", "aud_vi_000004_v1", "--status", "rejected",
                                      "--reviewer", "Lan"), 1)
        self.assertEqual(self.run_cli("review", *content, "--ids", "aud_vi_000004_v1", "--voice", "male",
                                      "--status", "rejected", "--reviewer", "Lan", "--notes", "sai thanh"), 0)
        reg = Registry(self.out / "audio_registry.csv")
        self.assertEqual(reg.get("aud_vi_000004_v1", "male")["review_status"], "rejected")
        self.assertEqual(reg.get("aud_vi_000004_v1", "female")["review_status"], "generated")
        self.assertEqual(self.run_cli("verify", *content, "--deep"), 0)

        # text change after approval must use a new version id
        changed = [list(r) for r in SCRIPT]
        changed[0][1] = "xin chào bạn"
        self._write_script(changed)
        self.assertEqual(self.generate(), 0)
        self.assertEqual(Registry(self.out / "audio_registry.csv").get("aud_vi_000001_v1", "female")["text_vi"], "xin chào")

        # a file edited by hand is caught
        f = self.out / "audio" / row["file"]
        f.write_bytes(f.read_bytes() + b"x")
        self.assertEqual(self.run_cli("verify", *content), 1)

    def test_drafts_only_with_mock(self):
        self.assertEqual(self.generate("--allow-draft", "--ids", "aud_vi_100009_v1"), 0)
        row = Registry(self.out / "audio_registry.csv").get("aud_vi_100009_v1", "male")
        self.assertEqual(row["text_spoken"], "Tôi tên là Xô-kha.")

    def test_approvals_overlay_needs_exact_text(self):
        from audio_factory import script
        items = [script.ScriptItem("aud_vi_000001_v1", "xin chào", "voc_000001", "vocab", "all", "draft"),
                 script.ScriptItem("aud_vi_000002_v1", "cảm ơn bạn", "voc_000002", "vocab", "all", "draft")]
        script.apply_approvals(items, {"aud_vi_000001_v1": "xin chào", "aud_vi_000002_v1": "cảm ơn"})
        self.assertEqual([i.status for i in items], ["approved", "draft"])

    def test_one_voice_only(self):
        self.assertEqual(self.generate("--voice", "male", "--ids", "aud_vi_000001_v1"), 0)
        reg = Registry(self.out / "audio_registry.csv")
        self.assertEqual(list(reg.rows), [("aud_vi_000001_v1", "male")])

    def test_rows_without_voice_column_are_female(self):
        self.out.mkdir(parents=True)
        (self.out / "audio_registry.csv").write_text(
            "audio_id,text_vi,source_ref,voice_id,version,duration_ms,file,review_status\n"
            "aud_vi_000001_v1,xin chào,voc_000001,x,1,0,a.opus,planned\n", encoding="utf-8")
        self.assertIsNotNone(Registry(self.out / "audio_registry.csv").get("aud_vi_000001_v1", "female"))
        with self.assertRaises(SystemExit):
            self.run_cli("generate", "--provider", "vbee", "--allow-draft", "--script", str(self.script))

    def test_mock_never_writes_real_content(self):
        with self.assertRaises(SystemExit):
            self.run_cli("generate", "--provider", "mock", "--script", str(self.script), "--out", str(self.tmp / "content"))

    def test_vbee_stops_without_key(self):
        clean = {k: v for k, v in os.environ.items() if not k.startswith("VBEE_")}
        with mock.patch.dict(os.environ, clean, clear=True):
            self.assertEqual(self.run_cli("generate", "--provider", "vbee", "--script", str(self.script),
                                          "--env-file", str(self.tmp / "none.env")), 2)

    def test_vbee_stops_without_voice(self):
        conf = self.config.read_text(encoding="utf-8")
        self.config.write_text(re.sub(r'voice_code = "[^"]*"', 'voice_code = ""', conf), encoding="utf-8")
        self.assertEqual(self.run_cli("generate", "--provider", "vbee", "--script", str(self.script),
                                      "--env-file", str(self.tmp / "none.env")), 2)


if __name__ == "__main__":
    unittest.main()
