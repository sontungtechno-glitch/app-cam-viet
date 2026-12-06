package vn.camviet.domain.practice

import vn.camviet.domain.learning.AudioRef

/** A dialogue of a lesson, for "Nghe hội thoại" (listen to the whole conversation). */
data class ListenDialogue(
    val id: String,
    val lessonTitleVi: String,
    val lessonTitleKm: String,
    val scenario: String,
    val lines: List<Line>,
    /** Scene illustration, if any. */
    val image: vn.camviet.domain.learning.ImageRef? = null,
) {
    data class Line(val speaker: String, val vi: String, val km: String, val audio: AudioRef?)
}

/** Which lessons a listening drill draws from. */
data class ListeningPool(
    val items: List<ListenItem>,
    val dialogues: List<ListenDialogue>,
    /** True when the items come from the lessons the learner has opened, false for the whole course. */
    val fromStudiedLessons: Boolean,
)

/**
 * Data of the practice screens (listening, phrasebook, badges). Implemented in :app on the local
 * databases and the settings file; no method may use the network.
 */
interface PracticeRepository {
    /** Recorded words and sentences: of the lessons started so far, or of the whole course if too few. */
    suspend fun listeningPool(): ListeningPool

    /** audio_id → clip, for the ids that were packed. */
    suspend fun audio(ids: Set<String>): Map<String, AudioRef>

    /** Learner's context (student / worker / all) track key. */
    suspend fun contextTrack(): String

    /** Saves a finished listening drill as a study event (counts for the streak). */
    suspend fun recordListening(total: Int, correct: Int, at: Long)

    suspend fun markSituationOpened(situationId: String)

    suspend fun achievementFacts(now: Long): AchievementFacts

    /** Badge id → time earned. */
    suspend fun earnedBadges(): Map<String, Long>

    suspend fun saveBadges(earned: Map<String, Long>)

    /** Computes facts, saves badges reached for the first time and returns them with all states. */
    suspend fun refreshBadges(now: Long): BadgeUpdate {
        val facts = achievementFacts(now)
        val saved = earnedBadges()
        val fresh = BadgeRules.newlyEarned(facts, saved, now)
        if (fresh.isNotEmpty()) saveBadges(saved + fresh)
        return BadgeUpdate(BadgeRules.states(facts, saved + fresh), fresh.keys.mapNotNull(Badge::byId))
    }
}

data class BadgeUpdate(val states: List<BadgeState>, val newlyEarned: List<Badge>)
