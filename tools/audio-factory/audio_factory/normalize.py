"""Step 2–4 of the factory: Unicode/punctuation normalisation and a spelling lint.

The text shown in the app (`text_vi`) is never changed. The factory derives the
*spoken* text that is sent to Vbee from it, with the same rules for every clip:

* Unicode NFC, collapsed whitespace, typographic quotes removed.
* A spaced dash between two turns ("Xin lỗi! – Không sao.") becomes a sentence
  pause; between words ("ba – bà") it becomes a comma pause.
* Every clip ends with terminal punctuation (single words get a falling tone).
* Digits are rejected: write numbers as words in the content.
* Words in the pronunciation lexicon are replaced by their spoken form
  (proper names such as Sokha).
* Every token must be a well-formed Vietnamese syllable, or be listed in the
  lexicon; otherwise it is reported so a human decides how it is read.
"""
from __future__ import annotations

import csv
import re
import unicodedata
from dataclasses import dataclass, field
from pathlib import Path

TONE_MARKS = {"̀", "́", "̃", "̉", "̣"}  # huyền sắc ngã hỏi nặng
_ONSET = r"(?:ngh|ng|nh|ch|gh|gi|kh|ph|qu|th|tr|b|c|d|đ|g|h|k|l|m|n|p|r|s|t|v|x)?"
_NUCLEUS = r"(?:[aăâeêioôơuưy]{1,3})"
_CODA = r"(?:ch|ng|nh|c|m|n|p|t)?"
SYLLABLE = re.compile(rf"^{_ONSET}{_NUCLEUS}{_CODA}$")
# 'gi' + coda ("gìn"), 'qu' + vowel are covered by the generic pattern above.
ALLOWED_PUNCT = set(".,!?;:'-()… ")
TERMINAL = (".", "!", "?", "…")
SPACED_DASH = re.compile(r"\s+[–—-]\s+")
QUOTES = dict.fromkeys(map(ord, "\"“”„«»‘’`"), None)


@dataclass
class Issue:
    level: str  # "error" blocks generation, "warning" needs a human look
    code: str
    message: str

    def __str__(self) -> str:
        return f"{self.level}:{self.code}: {self.message}"


@dataclass
class Normalized:
    original: str
    spoken: str
    issues: list[Issue] = field(default_factory=list)

    @property
    def ok(self) -> bool:
        return not any(i.level == "error" for i in self.issues)

    @property
    def syllables(self) -> int:
        return max(1, len(re.findall(r"[^\W\d_]+", self.spoken)))


@dataclass
class Lexicon:
    """written form -> spoken form. Spoken may equal written ("accept as is")."""

    entries: dict[str, str] = field(default_factory=dict)

    @classmethod
    def load(cls, path: Path | None) -> "Lexicon":
        if not path or not path.exists():
            return cls()
        with path.open(encoding="utf-8-sig", newline="") as f:
            rows = [r for r in csv.DictReader(f) if (r.get("written") or "").strip()]
        return cls({unicodedata.normalize("NFC", r["written"].strip()):
                    unicodedata.normalize("NFC", (r.get("spoken") or r["written"]).strip()) for r in rows})

    def apply(self, text: str) -> str:
        for written in sorted(self.entries, key=len, reverse=True):
            text = re.sub(rf"(?<![^\W\d_]){re.escape(written)}(?![^\W\d_])", self.entries[written], text)
        return text

    def mask(self, text: str) -> str:
        """Blank out lexicon words so the spelling lint skips them."""
        for written in sorted(self.entries, key=len, reverse=True):
            text = re.sub(rf"(?<![^\W\d_]){re.escape(written)}(?![^\W\d_])", " ", text)
        return text


def strip_tone(syllable: str) -> tuple[str, int]:
    """Return the syllable without tone marks (vowel quality kept) and the tone-mark count."""
    decomposed = unicodedata.normalize("NFD", syllable)
    tones = sum(1 for ch in decomposed if ch in TONE_MARKS)
    base = "".join(ch for ch in decomposed if ch not in TONE_MARKS)
    return unicodedata.normalize("NFC", base), tones


def check_syllable(token: str) -> str | None:
    """None if `token` is a plausible Vietnamese syllable, else the reason."""
    base, tones = strip_tone(token.lower())
    if tones > 1:
        return "more than one tone mark"
    if not SYLLABLE.match(base):
        return "not a Vietnamese syllable"
    return None


def _replace_dash(text: str) -> str:
    def sub(m: re.Match) -> str:
        before = text[: m.start()].rstrip()
        return " " if before.endswith(TERMINAL) else ", "

    return SPACED_DASH.sub(sub, text)


def normalize(text: str, lexicon: Lexicon | None = None, max_chars: int = 300) -> Normalized:
    lexicon = lexicon or Lexicon()
    issues: list[Issue] = []
    t = unicodedata.normalize("NFC", text).translate(QUOTES)
    t = re.sub(r"\s+", " ", t).strip()
    t = t.replace("...", "…")
    t = _replace_dash(t)
    t = re.sub(r"\s+([,.!?;:…])", r"\1", t)  # no space before punctuation
    t = re.sub(r"([,;:])(?=\S)", r"\1 ", t)  # one space after a comma
    t = re.sub(r",\s*,", ",", t)

    if not t:
        issues.append(Issue("error", "empty", "text is empty"))
        return Normalized(text, t, issues)
    if re.search(r"\d", t):
        issues.append(Issue("error", "digits", "write numbers as words (một, hai, mười nghìn…)"))

    lint_text = lexicon.mask(t)
    for word in re.findall(r"[^\W\d_]+(?:-[^\W\d_]+)*", lint_text):
        for part in word.split("-"):
            reason = check_syllable(part)
            if reason == "more than one tone mark":
                issues.append(Issue("error", "spelling", f"'{part}': {reason}"))
            elif reason:
                kind = "name" if word[0].isupper() else "spelling"
                issues.append(Issue("warning", kind,
                                    f"'{word}': {reason}; add it to lexicon.csv with how it should be read"))
                break
        if word.isupper() and len(word) > 1:
            issues.append(Issue("warning", "abbreviation", f"'{word}': abbreviation, spell it out or add to lexicon"))

    bad = sorted({ch for ch in t if not (ch.isalpha() or ch.isdigit() or ch in ALLOWED_PUNCT)})
    if bad:
        issues.append(Issue("error", "characters", f"unsupported characters: {' '.join(bad)}"))

    spoken = lexicon.apply(t)
    if not spoken.endswith(TERMINAL):
        spoken = spoken.rstrip(",;:") + "."
    if len(spoken) > max_chars:
        issues.append(Issue("error", "too_long", f"{len(spoken)} characters > {max_chars} (Vbee realtime limit)"))
    return Normalized(text, spoken, issues)
