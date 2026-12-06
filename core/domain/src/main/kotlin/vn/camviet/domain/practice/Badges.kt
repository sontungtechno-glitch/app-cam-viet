package vn.camviet.domain.practice

/** Everything the badges are computed from, read from progress.db and the settings file only. */
data class AchievementFacts(
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    /** Words of completed lessons. */
    val learnedWords: Int = 0,
    val streakDays: Int = 0,
    /** Listening drills finished (last 90 days of study events). */
    val listeningSessions: Int = 0,
    /** Listening drills with every answer right on the first try. */
    val perfectListening: Int = 0,
    /** Review sessions finished (last 90 days). */
    val reviewSessions: Int = 0,
    /** Phrasebook situations opened at least once. */
    val situationsOpened: Int = 0,
    /** Levels (lvl_a0, lvl_a1…) whose every lesson is completed. */
    val levelsDone: Set<String> = emptySet(),
)

/**
 * Achievement badges shown in "Tôi" and on the home hub. Once earned a badge is kept for good
 * (saved in the settings file), even if the fact behind it later drops (streak broken, old events pruned).
 * Khmer wording is a draft for the native-speaker review (T2-02).
 */
enum class Badge(
    val id: String,
    val vi: String,
    val km: String,
    val ruleVi: String,
    val ruleKm: String,
    val target: Int,
    /** Key of a practice icon. */
    val icon: String,
    val metric: (AchievementFacts) -> Int,
) {
    FIRST_LESSON("first_lesson", "Bước đầu tiên", "ជំហានដំបូង", "Học xong 1 bài", "រៀនចប់ ១ មេរៀន", 1, "sprout", { it.completedLessons }),
    FIVE_LESSONS("five_lessons", "Chăm chỉ", "ឧស្សាហ៍", "Học xong 5 bài", "រៀនចប់ ៥ មេរៀន", 5, "book", { it.completedLessons }),
    ALL_LESSONS("all_lessons", "Về đích A0", "ដល់ទីបញ្ចប់ A0", "Học xong mọi bài A0", "រៀនចប់គ្រប់មេរៀន A0", 0, "trophy",
        { if ("lvl_a0" in it.levelsDone) 1 else 0 }),
    LEVEL_A1("level_a1", "Về đích A1", "ដល់ទីបញ្ចប់ A1", "Học xong mọi bài A1", "រៀនចប់គ្រប់មេរៀន A1", 0, "trophy",
        { if ("lvl_a1" in it.levelsDone) 1 else 0 }),
    LEVEL_A2("level_a2", "Về đích A2", "ដល់ទីបញ្ចប់ A2", "Học xong mọi bài A2", "រៀនចប់គ្រប់មេរៀន A2", 0, "trophy",
        { if ("lvl_a2" in it.levelsDone) 1 else 0 }),
    WORDS_30("words_30", "30 từ đầu tiên", "ពាក្យ ៣០ ដំបូង", "Biết 30 từ", "ស្គាល់ ៣០ ពាក្យ", 30, "notebook", { it.learnedWords }),
    WORDS_80("words_80", "Kho từ vựng", "ឃ្លាំងពាក្យ", "Biết 80 từ", "ស្គាល់ ៨០ ពាក្យ", 80, "notebook", { it.learnedWords }),
    STREAK_3("streak_3", "Lửa 3 ngày", "ភ្លើង ៣ ថ្ងៃ", "Học 3 ngày liền", "រៀន ៣ ថ្ងៃជាប់គ្នា", 3, "flame", { it.streakDays }),
    STREAK_7("streak_7", "Lửa 7 ngày", "ភ្លើង ៧ ថ្ងៃ", "Học 7 ngày liền", "រៀន ៧ ថ្ងៃជាប់គ្នា", 7, "flame", { it.streakDays }),
    LISTENER("listener", "Đôi tai chăm", "ត្រចៀកឧស្សាហ៍", "Luyện nghe 5 lượt", "ហាត់ស្ដាប់ ៥ ដង", 5, "headphones", { it.listeningSessions }),
    SHARP_EARS("sharp_ears", "Tai thính", "ត្រចៀកស្រួច", "Luyện nghe đúng hết 1 lượt", "ហាត់ស្ដាប់ត្រូវទាំងអស់ ១ ដង", 1, "ear", { it.perfectListening }),
    REVIEWER("reviewer", "Nhớ lâu", "ចាំយូរ", "Ôn tập 5 lượt", "រំលឹក ៥ ដង", 5, "review", { it.reviewSessions }),
    TALKER("talker", "Tự tin giao tiếp", "ទំនុកចិត្តក្នុងការសន្ទនា", "Mở đủ 5 tình huống giao tiếp", "បើក ៥ ស្ថានភាពសន្ទនា", 5, "chat", { it.situationsOpened });

    /** The number shown under the badge ("3/5"); 1 for a yes/no badge. */
    val goal: Int get() = if (target == 0) 1 else target

    fun progress(f: AchievementFacts): Int = metric(f).coerceIn(0, goal)
    fun reached(f: AchievementFacts): Boolean = metric(f) >= goal

    companion object {
        fun byId(id: String): Badge? = entries.firstOrNull { it.id == id }
    }
}

/** One badge as shown: earned (with time) or the progress towards it. */
data class BadgeState(val badge: Badge, val earnedAt: Long?, val progress: Int) {
    val earned: Boolean get() = earnedAt != null
}

object BadgeRules {
    /** Badges reached now that are not saved yet, with [now] as their time. */
    fun newlyEarned(facts: AchievementFacts, saved: Map<String, Long>, now: Long): Map<String, Long> =
        Badge.entries.filter { it.id !in saved && it.reached(facts) }.associate { it.id to now }

    /** Every badge in display order: earned first (newest first), then the closest to being earned. */
    fun states(facts: AchievementFacts, earned: Map<String, Long>): List<BadgeState> =
        Badge.entries.map { BadgeState(it, earned[it.id], it.progress(facts)) }
            .sortedWith(compareBy<BadgeState>({ !it.earned }, { -(it.earnedAt ?: 0L) }, { -it.progress.toDouble() / it.badge.goal }, { it.badge.ordinal }))

    /** "id:millis" strings for the settings file, and back. Unknown or broken entries are dropped. */
    fun encode(earned: Map<String, Long>): Set<String> = earned.map { (id, at) -> "$id:$at" }.toSet()

    fun decode(values: Set<String>): Map<String, Long> = values.mapNotNull { v ->
        val id = v.substringBefore(':')
        val at = v.substringAfter(':', "").toLongOrNull()
        if (Badge.byId(id) != null && at != null) id to at else null
    }.toMap()
}
