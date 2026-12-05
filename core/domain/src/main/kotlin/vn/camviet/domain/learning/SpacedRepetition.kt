package vn.camviet.domain.learning

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Spaced-repetition state of one item (mirrors progress DB table item_memory). */
data class MemoryState(
    val ease: Double = SpacedRepetition.START_EASE,
    val intervalDays: Int = 0,
    val dueAt: Long = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
)

/**
 * SM-2 variant with a binary grade (right on first try or not), tuned for short
 * mobile sessions: 1 day → 3 days → interval × ease. A miss comes back in 10 minutes.
 */
object SpacedRepetition {
    const val START_EASE = 2.5
    const val MIN_EASE = 1.3
    const val MAX_EASE = 3.0
    const val DAY_MS = 24 * 60 * 60 * 1000L
    const val RELEARN_MS = 10 * 60 * 1000L
    const val MAX_INTERVAL_DAYS = 365

    fun review(state: MemoryState?, correct: Boolean, now: Long): MemoryState {
        val s = state ?: MemoryState()
        return if (correct) {
            val reps = s.reps + 1
            val interval = when (reps) {
                1 -> 1
                2 -> 3
                else -> min(MAX_INTERVAL_DAYS, max(s.intervalDays + 1, (s.intervalDays * s.ease).roundToInt()))
            }
            s.copy(ease = min(MAX_EASE, s.ease + 0.05), intervalDays = interval, dueAt = now + interval * DAY_MS, reps = reps)
        } else {
            s.copy(
                ease = max(MIN_EASE, s.ease - 0.2),
                intervalDays = 0,
                dueAt = now + RELEARN_MS,
                reps = 0,
                lapses = s.lapses + 1,
            )
        }
    }
}
