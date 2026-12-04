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
}
