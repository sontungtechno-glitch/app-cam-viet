package vn.camviet.domain.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPolicyTest {
    private val p = InterstitialPolicy()

    @Test fun `needs three completed lessons and a result screen`() {
        var s = InterstitialPolicy.State()
        repeat(2) { s = p.onLessonCompleted(s) }
        assertFalse(p.canShow(s, 0, Screen.LESSON_RESULT, true))
        s = p.onLessonCompleted(s)
        assertTrue(p.canShow(s, 0, Screen.LESSON_RESULT, true))
        assertFalse(p.canShow(s, 0, Screen.QUIZ, true))
        assertFalse(p.canShow(s, 0, Screen.HOME, true))
        assertFalse(p.canShow(s, 0, Screen.LESSON_RESULT, adsAllowedByConsent = false))
    }

    @Test fun `three minutes between two interstitials`() {
        var s = p.onShown(InterstitialPolicy.State(), now = 0)
        repeat(3) { s = p.onLessonCompleted(s) }
        assertFalse(p.canShow(s, 179_000, Screen.LESSON_RESULT, true))
        assertTrue(p.canShow(s, 180_000, Screen.LESSON_RESULT, true))
    }

    @Test fun `no banner in learning screens`() {
        listOf(Screen.LESSON, Screen.LISTENING, Screen.QUIZ, Screen.REVIEW).forEach { assertFalse(it.bannerAllowed) }
    }
}
