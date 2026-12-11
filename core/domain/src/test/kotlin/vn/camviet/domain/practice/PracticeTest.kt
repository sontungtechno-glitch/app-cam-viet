package vn.camviet.domain.practice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.ImageRef
import java.io.File
import kotlin.random.Random

class PhrasebookFileTest {
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "content/phrasebook").isDirectory }
    private val books = File(root, "content/phrasebook").listFiles { f -> f.extension == "json" }!!.sortedBy { it.name }
        .associate { it.name to Phrasebook.parse(it.readText()) }
    private val book = books.getValue("phrasebook_a0.json")

    @Test fun everyPhraseIsComplete() {
        assertTrue(book.situations.size >= 6)
        val ids = book.phrases.map { it.id }
        assertEquals("phrase ids are unique", ids.size, ids.toSet().size)
        assertEquals("situation ids are unique", book.situations.size, book.situations.map { it.id }.toSet().size)
        for (p in book.phrases) {
            assertTrue(p.id, p.id.matches(Regex("phr_\\d{6}")))
            assertTrue(p.id, p.vi.isNotBlank() && p.km.isNotBlank())
            assertTrue(p.id, p.km.any { it in 'ក'..'៿' })
            assertTrue(p.id, p.contextTrack in setOf("all", "student", "worker"))
        }
        // Khmer stays a draft until a native speaker signs it off.
        assertEquals("draft_needs_native_review", book.review.km)
    }

    @Test fun everyLevelFileIsComplete() {
        assertTrue("A0, A1 and A2", books.size >= 3)
        val all = books.values.flatMap { it.phrases }
        assertEquals("phrase ids are unique across levels", all.size, all.map { it.id }.toSet().size)
        for ((name, b) in books) {
            assertEquals(name, "phrasebook_" + b.level.removePrefix("lvl_") + ".json", name)
            assertTrue(name, b.phrases.all { it.vi.isNotBlank() && it.km.isNotBlank() && it.contextTrack in setOf("all", "student", "worker") })
        }
        val icons = setOf("headphones", "ear", "wave", "smile", "heart", "basket", "school", "briefcase", "signpost", "cross", "medical",
            "sprout", "book", "notebook", "flame", "trophy", "review", "chat")
        val tones = setOf("teal", "gold", "indigo", "green", "red", "plum")
        for (s in books.values.flatMap { it.situations }) {
            assertTrue("${s.id}: icon ${s.icon}", s.icon in icons)
            assertTrue("${s.id}: tone ${s.tone}", s.tone in tones)
        }
    }

    @Test fun cultureFilesParse() {
        val files = File(root, "content/culture").listFiles { f -> f.extension == "json" }!!.sortedBy { it.name }
        val corners = files.map { CultureCorner.parse(it.readText()) }
        assertEquals(listOf("lvl_a0", "lvl_a1", "lvl_a2"), corners.map { it.level })
        val notes = corners.flatMap { it.notes }
        assertEquals("one scene per unit", notes.size, notes.map { it.unit }.toSet().size)
        assertTrue(notes.all { it.titleVi.isNotBlank() && it.textVi.isNotBlank() && it.imageKey.matches(Regex("[a-z0-9_]+")) })
    }

    @Test fun clipsExistAndSayTheSameSentence() {
        val registry = File(root, "content/audio_registry.csv").readLines().drop(1)
            .map { csvFields(it) }.associate { it[0] to it[1] }
        for ((name, b) in books) for (p in b.phrases) {
            val a = p.audio ?: continue
            val text = registry[a]
            // A0 is recorded; a higher level may name clips that are not recorded yet (text only until then).
            if (name == "phrasebook_a0.json") assertNotNull("${p.id}: $a not in audio_registry.csv", text)
            if (text != null) assertEquals("${p.id}: clip $a says something else", norm(p.vi), norm(text))
        }
    }

    /** Minimal CSV: commas inside double quotes stay in the field. */
    private fun csvFields(line: String): List<String> {
        val out = mutableListOf<String>(); val cur = StringBuilder(); var quoted = false
        for (ch in line) when {
            ch == '"' -> quoted = !quoted
            ch == ',' && !quoted -> { out += cur.toString(); cur.clear() }
            else -> cur.append(ch)
        }
        out += cur.toString()
        return out
    }

    private fun norm(s: String) = vn.camviet.domain.learning.Answers.normalize(s.trim('"'))
}

class ListeningDrillTest {
    private fun clip(id: String) = AudioRef.single(id, "pack_core", "audio/$id.opus", "00", 1, 500)
    private fun word(id: String, vi: String, km: String, img: Boolean = true) =
        ListenItem(id, ListenItem.Kind.WORD, vi, km, clip(id), if (img) ImageRef("pack_core", "img/$id.webp") else null)
    private fun sentence(id: String, vi: String, km: String) = ListenItem(id, ListenItem.Kind.SENTENCE, vi, km, clip(id))

    private val words = listOf(
        word("w1", "ba", "បី"), word("w2", "bà", "យាយ"), word("w3", "bá", "ក"), word("w4", "cá", "ត្រី"),
        word("w5", "mẹ", "ម្ដាយ"), word("w6", "mũ", "មួក"), word("w7", "nhà", "ផ្ទះ"), word("w8", "phở", "ផឺ"),
        word("w9", "cơm", "បាយ", img = false), word("w10", "sữa", "ទឹកដោះគោ"), word("w11", "đi", "ទៅ"), word("w12", "ngủ", "គេង"),
    )
    private val sentences = listOf(
        sentence("s1", "Tôi đi học.", "ខ្ញុំទៅរៀន។"), sentence("s2", "Tôi đi làm.", "ខ្ញុំទៅធ្វើការ។"),
        sentence("s3", "Chào bạn! Bạn tên là gì?", "សួស្តី! តើអ្នកឈ្មោះអ្វី?"), sentence("s4", "Cảm ơn nhiều!", "អរគុណច្រើន!"),
        sentence("s5", "Mẹ tôi là giáo viên.", "ម្ដាយខ្ញុំជាគ្រូបង្រៀន។"),
    )

    @Test fun everyChoiceQuestionHasTheAnswerAndDistinctOptions() {
        repeat(30) { seed ->
            val qs = ListeningDrill(Random(seed)).build(words + sentences, ListenMode.MIXED)
            assertEquals(10, qs.size)
            for (q in qs) {
                if (q.type == ListenQuestion.Type.ORDER_WORDS) {
                    assertEquals(ListenQuestion.tokensOf(q.item.vi.lowercase()).sorted(), q.tokens.map { it.lowercase() }.sorted())
                    assertTrue(q.tokens.none { it.first().isUpperCase() })
                    assertTrue(q.isCorrect(ListenQuestion.tokensOf(q.item.vi).joinToString(" ")))
                    val t = ListenQuestion.tokensOf(q.item.vi)
                    if (t[0] != t[1]) assertFalse(q.isCorrect((listOf(t[1], t[0]) + t.drop(2)).joinToString(" ")))
                } else {
                    assertTrue(q.options.any { it.id == q.correctId })
                    assertEquals(q.options.size, q.options.map { it.text.lowercase() }.toSet().size)
                    assertTrue(q.options.size >= 3)
                }
                if (q.type == ListenQuestion.Type.PICK_PICTURE) assertTrue(q.options.all { it.image != null })
            }
        }
    }

    @Test fun wordsOnlyAndSoundAlikeDistractors() {
        val qs = ListeningDrill(Random(3)).build(words + sentences, ListenMode.WORDS, size = 8)
        assertTrue(qs.all { it.item.kind == ListenItem.Kind.WORD })
        // "ba" is drilled against the other tones of "ba" first.
        val ba = (0 until 50).asSequence().flatMap { ListeningDrill(Random(it)).build(words, ListenMode.WORDS, 12) }
            .first { it.item.id == "w1" && it.type == ListenQuestion.Type.PICK_WORD }
        assertTrue(ba.options.map { it.text }.containsAll(listOf("bà", "bá")))
    }

    @Test fun sessionScoresFirstAnswers() {
        val qs = ListeningDrill(Random(1)).build(words, ListenMode.WORDS, size = 3)
        val s = ListeningSession(qs)
        assertEquals(true, s.answer(qs[0].correctId!!)); s.next()
        assertEquals(false, s.answer(qs[1].options.first { it.id != qs[1].correctId }.id))
        assertEquals("second answer ignored", false, s.answer(qs[1].correctId!!)); s.next()
        s.answer(qs[2].correctId!!); s.next()
        assertTrue(s.done)
        assertEquals(2, s.correct)
        assertEquals(67, s.scorePercent)
        assertFalse(s.perfect)
    }

    @Test fun orderAnswerIgnoresPunctuationNotTones() {
        assertTrue(ListenQuestion.sameSentence("tôi đi học", "Tôi đi học."))
        assertFalse(ListenQuestion.sameSentence("tôi đi hóc", "Tôi đi học."))
        assertEquals(listOf("Chào", "bạn", "Bạn", "tên", "là", "gì"), ListenQuestion.tokensOf("Chào bạn! Bạn tên là gì?"))
    }
}

class BadgeRulesTest {
    @Test fun earnedOnceAndKept() {
        val facts = AchievementFacts(completedLessons = 1, totalLessons = 12, learnedWords = 8, streakDays = 3, perfectListening = 1)
        val first = BadgeRules.newlyEarned(facts, emptyMap(), now = 100)
        assertEquals(setOf("first_lesson", "streak_3", "sharp_ears"), first.keys)
        // Streak broken later: the badge stays, nothing new.
        assertTrue(BadgeRules.newlyEarned(facts.copy(streakDays = 0), first, now = 200).isEmpty())
        val states = BadgeRules.states(facts.copy(streakDays = 0), first)
        assertTrue(states.take(3).all { it.earned })
        assertEquals(Badge.entries.size, states.size)
        assertEquals(1, states.first { it.badge == Badge.FIVE_LESSONS }.progress)
    }

    @Test fun levelBadges() {
        assertFalse(Badge.ALL_LESSONS.reached(AchievementFacts()))
        val a0 = AchievementFacts(completedLessons = 12, totalLessons = 36, levelsDone = setOf("lvl_a0"))
        assertTrue(Badge.ALL_LESSONS.reached(a0))
        assertFalse(Badge.LEVEL_A1.reached(a0))
        assertTrue(Badge.LEVEL_A1.reached(a0.copy(levelsDone = setOf("lvl_a0", "lvl_a1"))))
        assertFalse(Badge.LEVEL_A2.reached(a0.copy(levelsDone = setOf("lvl_a0", "lvl_a1"))))
        assertTrue(Badge.LEVEL_A2.reached(a0.copy(levelsDone = setOf("lvl_a0", "lvl_a1", "lvl_a2"))))
    }

    @Test fun encodeDecode() {
        val m = mapOf("listener" to 5L, "talker" to 7L)
        assertEquals(m, BadgeRules.decode(BadgeRules.encode(m) + "unknown:1" + "talker"))
        assertNull(Badge.byId("nope"))
    }
}
