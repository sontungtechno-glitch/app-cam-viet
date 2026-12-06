package vn.camviet.domain.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpellingTest {
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "content/spelling").isDirectory }
    private val book = SpellingBook.parse(File(root, "content/spelling/spelling.json").readText())
    private val registry: Set<String> = File(root, "content/audio_registry.csv").readLines().drop(1).map { it.substringBefore(',') }.toSet()

    @Test fun `anh trai is spelled like in first grade`() {
        val w = book.words.first { it.wordVi == "anh trai" }
        assertEquals(listOf(listOf("a", "nhờ", "anh"), listOf("trờ", "ai", "trai")), w.syllables.map { s -> s.steps.map { it.say } })
        assertEquals("anh trai", w.whole?.say)
    }

    @Test fun `one-syllable word ends on its own clip and has no whole step`() {
        val w = book.words.first { it.wordVi == "bà" }
        assertEquals(listOf("bờ", "a", "ba", "huyền", "bà"), w.syllables.single().steps.map { it.say })
        assertNull(w.whole)
        assertEquals("aud_vi_000024_v1", w.syllables.single().steps.last().audio)
    }

    @Test fun `every step has a clip id in the registry`() {
        assertTrue(book.words.size > 250)
        val missing = book.audioIds - registry
        assertTrue("clips not in audio_registry.csv: ${missing.take(10)}", missing.isEmpty())
    }

    @Test fun `resolve keeps the playing order and marks missing clips`() {
        val w = book.words.first { it.wordVi == "anh trai" }
        val first = w.syllables.first().steps.first().audio
        val ref = AudioRef.single(first, "pack_core", "audio/x.opus", "x", 1, 500)
        val spelled = book.resolve(setOf(w.vocab, "voc_999999"), mapOf(first to ref)).getValue(w.vocab)
        assertEquals(listOf("a", "nh", "anh", "tr", "ai", "trai", "anh trai"), spelled.sequence.map { it.show })
        assertNotNull(spelled.sequence.first().audio)
        assertNull(spelled.sequence[1].audio)
        assertTrue(spelled.playable)
        assertEquals(1, book.resolve(setOf(w.vocab, "voc_999999"), emptyMap()).size)
    }
}
