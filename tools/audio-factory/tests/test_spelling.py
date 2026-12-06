import json
import unittest

from audio_factory import spelling as sp


def says(word):
    return " | ".join(" - ".join(s.say for s in sp.spell_syllable(low)) for _, low in sp.syllables_of(word))


class SpellingTest(unittest.TestCase):
    def test_kindergarten_examples(self):
        self.assertEqual(says("anh trai"), "a - nhờ - anh | trờ - ai - trai")
        self.assertEqual(says("bà"), "bờ - a - ba - huyền - bà")
        self.assertEqual(says("cảm ơn"), "cờ - am - cam - hỏi - cảm | ơ - nờ - ơn")
        self.assertEqual(says("Việt Nam"), "vờ - iêt - viêt - nặng - việt | nờ - am - nam")

    def test_special_onsets_and_letters(self):
        self.assertEqual(says("gì"), "di - i - gi - huyền - gì")
        self.assertEqual(says("giường"), "di - ương - giương - huyền - giường")
        self.assertEqual(says("quả"), "quờ - a - qua - hỏi - quả")
        self.assertEqual(says("ly"), "lờ - i - ly")
        self.assertEqual(says("ăn"), "á - nờ - ăn")
        self.assertEqual(says("nghìn"), "ngờ - in - nghin - huyền - nghìn")

    def test_no_onset(self):
        self.assertEqual(says("áo"), "ao - sắc - áo")
        self.assertEqual(says("ở"), "ơ - hỏi - ở")
        self.assertEqual(says("ốm"), "ô - mờ - ôm - sắc - ốm")
        self.assertEqual(says("a lô"), "a | lờ - ô - lô")

    def test_split_and_foreign(self):
        self.assertEqual(says("Campuchia"), "cờ - am - cam | pờ - u - pu | chờ - i - chi | a")
        self.assertIsNone(sp.syllables_of("tiếng Khmer"))
        self.assertEqual(says("tên bạn là gì?"), "tờ - ên - tên | bờ - an - ban - nặng - bạn | lờ - a - la - huyền - là | di - i - gi - huyền - gì")

    def test_file_is_up_to_date_and_covers_vocab(self):
        self.assertEqual(sp.main(["--check"]), 0)
        data = json.loads(sp.OUT_JSON.read_text(encoding="utf-8"))
        spelled = {w["vocab"] for w in data["words"]}
        for v in sp.load_vocab():
            if sp.syllables_of(v["word_vi"]) is not None:
                self.assertIn(v["id"], spelled)


if __name__ == "__main__":
    unittest.main()
