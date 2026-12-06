package vn.camviet.feature.home

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.camviet.domain.practice.CultureCorner

/** One "Góc văn hóa" scene, read from content/culture (one JSON per level). [image] is null until it is drawn. */
internal data class CultureNote(
    @DrawableRes val image: Int?,
    val unit: String,
    val level: String,
    val titleVi: String,
    val titleKm: String,
    val textVi: String,
    val textKm: String,
)

/** Illustrations drawn so far (style B, approved in Figma), by the image_key of the culture files. */
private val cultureImages: Map<String, Int> = mapOf(
    "greeting" to R.drawable.cv_culture_greeting,
    "family_meal" to R.drawable.cv_culture_family_meal,
    "floating_market" to R.drawable.cv_culture_floating_market,
    "tet" to R.drawable.cv_culture_tet,
    "teachers_day" to R.drawable.cv_culture_teachers_day,
)

internal object CultureStore {
    private const val PREFIX = "culture_"
    @Volatile private var cache: List<CultureNote>? = null

    /** Every scene in level order (A0, A1…). A broken file is skipped, never a crash. */
    fun load(context: Context): List<CultureNote> = cache ?: run {
        val assets = context.assets
        val notes = assets.list("").orEmpty().filter { it.startsWith(PREFIX) && it.endsWith(".json") }.sorted().flatMap { name ->
            runCatching { assets.open(name).use { CultureCorner.parse(it.reader().readText()) } }.getOrNull()?.let { c ->
                c.notes.map { n -> CultureNote(cultureImages[n.imageKey], n.unit, c.level, n.titleVi, n.titleKm, n.textVi, n.textKm) }
            }.orEmpty()
        }
        notes.also { cache = it }
    }
}

@Composable
internal fun rememberCultureNotes(): List<CultureNote> {
    val context = LocalContext.current
    val notes by produceState(initialValue = emptyList<CultureNote>(), context) {
        value = withContext(Dispatchers.IO) { CultureStore.load(context.applicationContext) }
    }
    return notes
}

internal fun levelTitle(levelId: String): Pair<String, String> = when (levelId) {
    "lvl_a0" -> "Nhập môn · A0" to "កម្រិតដំបូង"
    "lvl_a1" -> "Sơ cấp · A1" to "កម្រិត A1"
    "lvl_a2" -> "Sơ cấp · A2" to "កម្រិត A2"
    else -> levelId.removePrefix("lvl_").uppercase() to ""
}
