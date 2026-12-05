package vn.camviet.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.camviet.domain.learning.VocabCard

class LibrarySearchTest {
    private fun entry(vi: String, km: String) = DictionaryEntry(VocabCard("id", vi, km, null, "n", null), "Bài")

    @Test fun `fold drops tone marks and đ`() {
        assertEquals("xoai", LibraryViewModel.fold("Xoài"))
        assertEquals("di cho", LibraryViewModel.fold("Đi chợ"))
    }

    @Test fun `search matches Vietnamese without marks and Khmer as typed`() {
        val e = entry("quả xoài", "ផ្លែស្វាយ")
        assertTrue(LibraryViewModel.matches(e, "xoai"))
        assertTrue(LibraryViewModel.matches(e, "ស្វាយ"))
        assertTrue(LibraryViewModel.matches(e, "  "))
        assertFalse(LibraryViewModel.matches(e, "cam"))
    }
}
