package vn.camviet.contentbuilder

/**
 * Content DB schema. v1 = levels, units, lessons, vocab, assets, id history.
 * v2 adds lesson objectives, knowledge points + examples, dialogues and authored
 * questions (units/extended/, CONTENT_SCHEMA §8–9). v3 splits audio into audio_asset (one row
 * per clip) and audio_file (one row per clip and voice: female/male). v4 adds dialogue.image_id (scene illustration). MUST match the Room entities in :core:content
 * (checked in CI by ContentDatabaseOpenTest, which opens a built DB with Room).
 */
object ContentSchema {
    const val VERSION = 4

    val ddl = listOf(
        "CREATE TABLE meta (key TEXT NOT NULL, value TEXT NOT NULL, PRIMARY KEY(key))",
        "CREATE TABLE level (level_id TEXT NOT NULL, title_km TEXT NOT NULL, title_vi TEXT NOT NULL, ord INTEGER NOT NULL, PRIMARY KEY(level_id))",
        "CREATE TABLE unit (unit_id TEXT NOT NULL, level_id TEXT NOT NULL, title_km TEXT NOT NULL, title_vi TEXT NOT NULL, ord INTEGER NOT NULL, topic_tags TEXT NOT NULL, PRIMARY KEY(unit_id))",
        "CREATE TABLE lesson (lesson_id TEXT NOT NULL, unit_id TEXT NOT NULL, ord INTEGER NOT NULL, title_km TEXT NOT NULL, title_vi TEXT NOT NULL, context_track TEXT NOT NULL, content_version INTEGER NOT NULL, PRIMARY KEY(lesson_id))",
        "CREATE TABLE lesson_item (lesson_id TEXT NOT NULL, ord INTEGER NOT NULL, item_type TEXT NOT NULL, item_id TEXT NOT NULL, PRIMARY KEY(lesson_id, ord))",
        "CREATE TABLE vocab (vocab_id TEXT NOT NULL, word_vi TEXT NOT NULL, meaning_km TEXT NOT NULL, note TEXT, pos TEXT NOT NULL, audio_id TEXT, image_id TEXT, context_track TEXT NOT NULL, PRIMARY KEY(vocab_id))",
        "CREATE TABLE audio_asset (audio_id TEXT NOT NULL, text_vi TEXT NOT NULL, source_ref TEXT NOT NULL, version INTEGER NOT NULL, PRIMARY KEY(audio_id))",
        "CREATE TABLE audio_file (audio_id TEXT NOT NULL, voice TEXT NOT NULL, voice_id TEXT NOT NULL, path TEXT NOT NULL, sha256 TEXT NOT NULL, bytes INTEGER NOT NULL, duration_ms INTEGER NOT NULL, pack TEXT NOT NULL, PRIMARY KEY(audio_id, voice))",
        "CREATE TABLE image_asset (image_id TEXT NOT NULL, path TEXT NOT NULL, sha256 TEXT NOT NULL, alt_km TEXT NOT NULL, alt_vi TEXT NOT NULL, pack TEXT NOT NULL, PRIMARY KEY(image_id))",
        "CREATE TABLE asset_file (path TEXT NOT NULL, pack TEXT NOT NULL, sha256 TEXT NOT NULL, bytes INTEGER NOT NULL, PRIMARY KEY(path))",
        "CREATE TABLE id_redirect (old_id TEXT NOT NULL, new_id TEXT NOT NULL, PRIMARY KEY(old_id))",
        "CREATE TABLE id_tombstone (id TEXT NOT NULL, removed_in TEXT NOT NULL, PRIMARY KEY(id))",
        // ---- v2 ----
        "CREATE TABLE lesson_objective (lesson_id TEXT NOT NULL, ord INTEGER NOT NULL, text_vi TEXT NOT NULL, text_km TEXT NOT NULL, PRIMARY KEY(lesson_id, ord))",
        "CREATE TABLE knowledge_point (kp_id TEXT NOT NULL, lesson_id TEXT NOT NULL, ord INTEGER NOT NULL, type TEXT NOT NULL, explanation_vi TEXT NOT NULL, explanation_km TEXT NOT NULL, PRIMARY KEY(kp_id))",
        "CREATE TABLE kp_example (kp_id TEXT NOT NULL, ord INTEGER NOT NULL, context_track TEXT NOT NULL, example_vi TEXT NOT NULL, example_km TEXT NOT NULL, audio_id TEXT, image_id TEXT, PRIMARY KEY(kp_id, ord))",
        "CREATE TABLE dialogue (dialogue_id TEXT NOT NULL, lesson_id TEXT NOT NULL, ord INTEGER NOT NULL, scenario TEXT NOT NULL, context_track TEXT NOT NULL, image_id TEXT, PRIMARY KEY(dialogue_id))",
        "CREATE TABLE dialogue_line (dialogue_id TEXT NOT NULL, ord INTEGER NOT NULL, speaker TEXT NOT NULL, text_vi TEXT NOT NULL, text_km TEXT NOT NULL, audio_id TEXT, PRIMARY KEY(dialogue_id, ord))",
        "CREATE TABLE question (question_id TEXT NOT NULL, lesson_id TEXT NOT NULL, ord INTEGER NOT NULL, type TEXT NOT NULL, prompt_km TEXT, prompt_vi TEXT, audio_id TEXT, image_id TEXT, payload TEXT NOT NULL, explanation_km TEXT, explanation_vi TEXT, context_track TEXT NOT NULL, difficulty INTEGER NOT NULL, PRIMARY KEY(question_id))",
    )
}

object Ids {
    val level = Regex("^lvl_[a-c][0-9]$")
    val unit = Regex("^unit_[a-c][0-9]_\\d{2}$")
    val lesson = Regex("^les_[a-c][0-9]_\\d{3}$")
    val vocab = Regex("^voc_\\d{6}$")
    val audio = Regex("^aud_vi_\\d{6}_v\\d+$")
    val image = Regex("^img_\\d{6}$")
    val knowledgePoint = Regex("^kp_[a-c][0-9]_\\d{3}_\\d{2}$")
    val dialogue = Regex("^dlg_[a-c][0-9]_\\d{3}_\\d{2}$")
    val question = Regex("^q_[a-c][0-9]_\\d{3}_\\d{2}$")

    /** 2-char shard folder from the last digits of the numeric part (TECH_DESIGN_PHASE1 §3.1). */
    fun shard(id: String): String {
        val digits = Regex("_(\\d+)(_v\\d+)?$").find(id)?.groupValues?.get(1) ?: return "00"
        return digits.takeLast(2).padStart(2, '0')
    }
}

val CONTEXT_TRACKS = setOf("all", "student", "worker")
val KP_TYPES = setOf("vocab", "grammar", "pronunciation", "culture")
val SCENARIOS = setOf("school", "family", "market", "travel", "work", "service")
