# Đánh vần từ vựng (spelling.json)

Every vocabulary word has a "Đánh vần" (spell it out) button on its card. It uses the method that Vietnamese first grade uses: the app reads each part of a syllable, then puts the parts together, then reads the whole word.
Example: **anh trai** → "a - nhờ - anh", "trờ - ai - trai", "anh trai".
There is no separate Pronunciation screen (PO decision, 2026-12-06). Unit 0 teaches letters and single sounds; the single sounds are joined to the words through this button.

## Made by a tool, not by hand
`tools/audio-factory`: `python -m audio_factory.spelling` reads `content/units/*.yaml` and writes
- `spelling.json`, one entry per vocab id (`words[]`: `vocab`, `word_vi`, `syllables[].steps[] {show, say, audio}`, `whole`)
- `tools/audio-factory/approvals/vi_spelling.csv`, the audio script for the clips that did not exist yet.

`--check` fails when the file is out of date (for example after a new word is added). Clip ids are never renumbered: a later run keeps the ids already in the script and appends new ones.
Words with a syllable that is not Vietnamese (e.g. "tiếng Khmer") are not spelled.

## Spelling rules
| Case | Steps | Example |
|---|---|---|
| Onset + rhyme | onset, rhyme, syllable | trờ - ai - trai |
| No onset, one vowel + final | vowel, final, syllable | a - nhờ - anh |
| No onset, vowel group | syllable (rhyme read as one block) | ao - sắc - áo |
| Has a tone mark | …toneless syllable, tone name, syllable | bờ - a - ba - huyền - bà |
| Several syllables | each syllable's steps, then the whole word | cảm ơn |

Letters: ă → "á", â → "ớ", y → "i", gi → "di", c/k → "cờ", qu → "quờ", g/gh → "gờ", ng/ngh → "ngờ"; gì = gi + ì.

## Audio
- A spoken string that already has a clip reuses it: Pronunciation clips `aud_vi_2000xx` first, then the clip of a vocabulary word with the same text. The last step of a one-syllable word and the whole word use the word's own clip.
- New clips: `aud_vi_200176_v1` onward, both voices, `kind = pron_step`.
- Short clips and rhymes that are not words on their own ("iêt", "uê", "uyt", "ich") need a native listener to confirm the TTS reads them right. Fix a wrong one with `--take 2` (new take) or `lexicon.csv`.

## In the app
Nothing plays when the panel opens: the learner presses Play. Steps play in order with a 0.6 s pause and the step being read is highlighted; tapping one step replays only that step. Slow mode (0.75×) of the lesson applies. No illustrations. Learner guidance is in Khmer (`labels.tip_km`).
