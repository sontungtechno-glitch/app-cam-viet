package vn.camviet.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CvScriptTest {
    @Test fun detectsKhmer() {
        assertTrue(CvScripts.containsKhmer("សួស្ដី"))
        assertTrue(CvScripts.containsKhmer("Xin chào ស"))
        assertFalse(CvScripts.containsKhmer("Xin chào, Ẫ ỡ"))
        assertFalse(CvScripts.containsKhmer(""))
    }

    @Test fun pureTextIsOneRun() {
        assertEquals(listOf(CvScriptRun(CvScript.Khmer, 0, 6)), CvScripts.runs("សួស្ដី"))
        assertEquals(listOf(CvScriptRun(CvScript.Latin, 0, 9)), CvScripts.runs("Xin chào!"))
    }

    @Test fun mixedTextSplitsAtScriptChangeAndKeepsNeutralsWithPreviousRun() {
        val text = "ខ្ញុំ: Xin chào"
        val runs = CvScripts.runs(text)
        assertEquals(2, runs.size)
        assertEquals(CvScript.Khmer, runs[0].script)
        assertEquals(CvScript.Latin, runs[1].script)
        assertEquals(text.indexOf('X'), runs[1].start)
        assertEquals(text.length, runs[1].end)
        assertEquals(0, runs[0].start)
    }

    @Test fun decomposedVietnameseMarksStayLatin() {
        val nfd = "ẫ" // â + combining tilde
        assertEquals(listOf(CvScriptRun(CvScript.Latin, 0, 3)), CvScripts.runs(nfd))
    }

    @Test fun zwspInsideKhmerDoesNotSplit() {
        assertEquals(1, CvScripts.runs("ខ្ញុំ​រៀន").size)
    }

    @Test fun neutralOnlyIsOneLatinRun() {
        assertEquals(listOf(CvScriptRun(CvScript.Latin, 0, 3)), CvScripts.runs("123"))
    }
}
