package vn.camviet.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioRulesTest {
    @Test fun `play modes`() {
        assertEquals(0.75f, PlayMode.SLOW.speed)
        assertEquals(3, PlayMode.REPEAT.times)
        assertEquals(1, PlayMode.NORMAL.times)
    }

    @Test fun `only local uris are playable`() {
        assertEquals("asset:///audio/01/a.opus", "asset:///audio/01/a.opus".requireLocal())
        assertEquals("file:/data/x.opus", "file:/data/x.opus".requireLocal())
        assertNull("https://cdn.example.com/a.opus".requireLocal())
        assertNull("http://x/a.opus".requireLocal())
    }

    @Test fun `plays the chosen voice, falls back to the other, or nothing`() {
        val f = vn.camviet.domain.learning.AudioFile(vn.camviet.domain.learning.Voice.FEMALE, "pack_core", "audio/01/a_f.opus", "1", 1, 1)
        val m = vn.camviet.domain.learning.AudioFile(vn.camviet.domain.learning.Voice.MALE, "pack_voice_male", "audio/01/a_m.opus", "2", 1, 1)
        val ref = vn.camviet.domain.learning.AudioRef("aud_vi_000001_v1", listOf(f, m))
        val all = AudioSourceResolver { "asset:///${it.path}" }
        assertEquals(m, all.pick(ref, vn.camviet.domain.learning.Voice.MALE)!!.first)
        // Male pack not downloaded yet (or file corrupt): female plays.
        val femaleOnly = AudioSourceResolver { if (it.voice == vn.camviet.domain.learning.Voice.FEMALE) "asset:///${it.path}" else null }
        assertEquals(f, femaleOnly.pick(ref, vn.camviet.domain.learning.Voice.MALE)!!.first)
        assertNull(AudioSourceResolver { null }.pick(ref, vn.camviet.domain.learning.Voice.FEMALE))
    }
}
