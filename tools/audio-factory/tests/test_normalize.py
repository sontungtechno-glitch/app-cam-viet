import unittest

from audio_factory.normalize import Lexicon, check_syllable, normalize


class NormalizeTest(unittest.TestCase):
    def test_single_word_gets_terminal_punctuation(self):
        self.assertEqual(normalize("xin chào").spoken, "xin chào.")

    def test_dash_between_turns_is_sentence_pause(self):
        self.assertEqual(normalize("Xin lỗi! – Không sao.").spoken, "Xin lỗi! Không sao.")

    def test_dash_between_words_is_comma_pause(self):
        self.assertEqual(normalize("mẹ – mũ – cả").spoken, "mẹ, mũ, cả.")

    def test_nfc_whitespace_and_quotes(self):
        decomposed = "Việt   Nam"
        self.assertEqual(normalize(f"“{decomposed}”").spoken, "Việt Nam.")

    def test_space_before_punctuation_removed(self):
        self.assertEqual(normalize("Vâng , chào chị ạ !").spoken, "Vâng, chào chị ạ!")

    def test_digits_are_errors(self):
        n = normalize("Mười 10 nghìn đồng.")
        self.assertFalse(n.ok)
        self.assertIn("digits", [i.code for i in n.issues])

    def test_unknown_name_warns_and_lexicon_fixes(self):
        n = normalize("Tôi tên là Sokha.")
        self.assertTrue(n.ok)
        self.assertEqual([i.code for i in n.issues], ["name"])
        lex = Lexicon({"Sokha": "Xô-kha", "Phnôm Pênh": "Phnôm Pênh"})
        n = normalize("Tôi tên là Sokha. Tôi ở Phnôm Pênh.", lex)
        self.assertEqual(n.issues, [])
        self.assertEqual(n.spoken, "Tôi tên là Xô-kha. Tôi ở Phnôm Pênh.")

    def test_lexicon_matches_whole_words_only(self):
        self.assertEqual(Lexicon({"Dara": "Đa-ra"}).apply("Darak Dara"), "Darak Đa-ra")

    def test_syllables(self):
        for ok in ["nghiêng", "khuya", "quốc", "giường", "ạ", "ừ", "thoại", "Pênh", "gì", "gìn"]:
            self.assertIsNone(check_syllable(ok), ok)
        self.assertIsNotNone(check_syllable("Sokha"))
        self.assertEqual(check_syllable("hoàá"), "more than one tone mark")

    def test_too_long(self):
        self.assertIn("too_long", [i.code for i in normalize("ba " * 120).issues])

    def test_unsupported_characters(self):
        self.assertIn("characters", [i.code for i in normalize("Chào @bạn").issues])


if __name__ == "__main__":
    unittest.main()
