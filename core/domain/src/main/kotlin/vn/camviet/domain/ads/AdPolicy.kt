package vn.camviet.domain.ads

/** Screens of the app. Ads are allowed only where P-008 / ARCHITECTURE §6.4 allow. */
enum class Screen(val bannerAllowed: Boolean) {
    HOME(true),
    LESSON_LIST(true),
    LESSON_RESULT(true),
    SETTINGS(false),
    LESSON(false),
    LISTENING(false),
    QUIZ(false),
    REVIEW(false),
    ONBOARDING(false),
}

/**
 * Interstitial frequency cap (P-008): only after a completed lesson, at most
 * once every [lessonsPerAd] completed lessons and at least [minGapMillis]
 * between two interstitials; never on app open.
 */
class InterstitialPolicy(
    private val lessonsPerAd: Int = 3,
    private val minGapMillis: Long = 3 * 60_000L,
) {
    data class State(val lessonsSinceLastAd: Int = 0, val lastShownAt: Long? = null)

    fun onLessonCompleted(state: State): State = state.copy(lessonsSinceLastAd = state.lessonsSinceLastAd + 1)

    fun canShow(state: State, now: Long, screen: Screen, adsAllowedByConsent: Boolean): Boolean {
        if (!adsAllowedByConsent) return false
        if (screen != Screen.LESSON_RESULT) return false
        if (state.lessonsSinceLastAd < lessonsPerAd) return false
        val last = state.lastShownAt ?: return true
        return now - last >= minGapMillis
    }

    fun onShown(state: State, now: Long): State = State(lessonsSinceLastAd = 0, lastShownAt = now)
}
