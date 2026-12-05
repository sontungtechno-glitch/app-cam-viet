# Mục Phát âm (pronunciation_a0.json)

This is a separate section for learning sounds. It uses the "đánh vần" method that Vietnamese kindergartens use: the app reads each part of a syllable, then puts the parts together.
Example: **anh trai** → "a - nhờ - anh", "trờ - ai - trai", "anh trai".
The section has no illustrations. Everything a learner sees (titles, tips, meanings) is in Khmer.
Vietnamese appears only as the material being learned.

## Structure
- `section`: the section title and review status. Vietnamese is approved. Khmer is a draft and needs review by a native speaker.
- `groups[]` (prg_01..06):
  1. vowels
  2. consonants
  3. the six tones
  4. final sounds
  5. sounds that are easy to confuse
  6. two-syllable words

  Each group has `title_km` and `tip_km` (the explanation for the learner); the `_vi` fields are for the team.
- `items[]` (prn_000001..): `word_vi`, `meaning_km`, `syllables[]`, `whole`.
  - `syllables[].steps[]`: `{show, say, audio}`. `show` is the text shown on screen, `say` is what the voice reads, and `audio` is the clip ID.
  - `whole`: the whole word. It is null when the word has one syllable, because the last step is already the whole word.
  - For a pair of easily confused words (group 5), `word_vi` is "đa – da": each word is spelled out separately, then the pair is read together.

## Spelling rules
| Case | Steps | Example |
|---|---|---|
| Onset + rhyme | onset, rhyme, syllable | trờ - ai - trai |
| No onset, has a final | nucleus, final, syllable | a - nhờ - anh |
| Has a tone mark | …toneless syllable, tone name, syllable | bờ - a - ba - huyền - bà |
| Several syllables | each syllable's steps, then the whole word | cảm ơn |

How the letters are spoken: ă → "á", â → "ớ", y → "i", gi → "di", c/k → "cờ", qu → "quờ", g/gh → "gờ", ng/ngh → "ngờ".

## What the app needs
- **Nothing plays on its own** when the screen opens. The learner presses Play.
  Then the app plays each step in order with a short pause (about 0.6 s), highlighting the `show` of the step being read. Tapping a step replays only that step.
- A "Read again" button and a "Read slowly" button (speed 0.75).
- No images. Show the Khmer meaning (`meaning_km`) under the word.

## Audio
- 175 clips: `aud_vi_200001_v1` .. `aud_vi_200175_v1`. Identical spoken strings share one clip.
- The audio script is `vi_pronunciation.csv` in content-handoff, in the same format as `tools/audio-factory/approvals`.
- Short clips (a single letter, such as "a" or "bờ") need a check that the TTS voice reads them correctly. Use `lexicon.csv` to correct any that are wrong.
