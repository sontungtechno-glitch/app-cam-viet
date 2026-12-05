package vn.camviet.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.AssetImage
import vn.camviet.designsystem.BilingualText
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvShapes
import vn.camviet.designsystem.CvSizes
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.domain.learning.UnitSection

object HomeLabels {
    const val appName = "Cam Viet"
    const val settingsVi = "Cài đặt"
    const val settingsKm = "ការកំណត់"
    const val continueVi = "Học tiếp"
    const val continueKm = "បន្តរៀន"
    const val allDone = "បានរៀនគ្រប់មេរៀន · Đã học hết bài"
    fun streakVi(days: Int) = "$days ngày liên tiếp"
    fun streakKm(days: Int) = "$days ថ្ងៃជាប់គ្នា"
    fun review(n: Int) = "រំលឹក $n ពាក្យ · Ôn $n từ"
    fun progressVi(done: Int, total: Int) = "$done / $total bài"
    const val progressKm = "មេរៀន"
    const val done = "Xong"
    const val inProgress = "Đang học"
    fun words(n: Int) = "$n từ · ពាក្យ"
    const val cultureCorner = "Góc văn hóa · វប្បធម៌"
    const val broken = "មាតិកាខូច សូមធ្វើបច្ចុប្បន្នភាព ឬដំឡើងឡើងវិញពី Google Play · Nội dung bị lỗi, hãy cập nhật hoặc cài lại từ Google Play."
}

/** One culture scene per A0 unit (illustration style B, approved in Figma). Khmer text still to be written. */
internal data class CultureNote(@DrawableRes val image: Int, val titleVi: String, val textVi: String)

internal val cultureByUnit: Map<String, CultureNote> = mapOf(
    "unit_a0_01" to CultureNote(R.drawable.cv_culture_greeting, "Khoanh tay chào người lớn",
        "Ở Việt Nam, trẻ em và học sinh thường khoanh tay, hơi cúi đầu khi chào ông bà, thầy cô."),
    "unit_a0_02" to CultureNote(R.drawable.cv_culture_family_meal, "Bữa cơm gia đình",
        "Cả nhà quây quần bên mâm cơm. Con cháu mời và xới cơm cho ông bà trước, bằng hai tay."),
    "unit_a0_03" to CultureNote(R.drawable.cv_culture_floating_market, "Chợ nổi miền Tây",
        "Ở chợ nổi, mỗi ghe treo hàng mẫu lên cây sào cao (cây bẹo) để người mua nhìn từ xa biết ghe bán gì."),
    "unit_a0_04" to CultureNote(R.drawable.cv_culture_tet, "Chúc Tết và lì xì",
        "Sáng mùng Một Tết, con cháu chúc Tết ông bà; ông bà mừng tuổi bằng phong bao đỏ (lì xì)."),
    "unit_a0_05" to CultureNote(R.drawable.cv_culture_teachers_day, "Ngày Nhà giáo Việt Nam (20/11)",
        "Ngày 20 tháng 11, học sinh tặng hoa và chúc mừng thầy cô."),
)

/**
 * Home (Figma "Màn hình chính – mẫu (phong cách A)"): Mekong hero, progress card, lessons as
 * illustrated tiles, a culture corner after each unit. Banner ads may be added around this screen
 * by :app (P-008), never inside lesson tiles.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLesson: (String) -> Unit,
    onReview: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    Box(modifier.fillMaxSize()) {
        when {
            ui.error != null -> CvText("${HomeLabels.broken} (${ui.error})", Modifier.padding(CvSpacing.lg))
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            else -> HomeContent(ui, onOpenLesson, onReview, onSettings)
        }
    }
}

@Composable
private fun HomeContent(ui: HomeUi, onOpenLesson: (String) -> Unit, onReview: () -> Unit, onSettings: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xxl)) {
        item(key = "hero") { Hero(onSettings) }
        ui.stats?.let { s ->
            item(key = "progress") {
                ProgressCard(s, ui.nextLessonId, onOpenLesson, onReview,
                    Modifier.padding(horizontal = CvSpacing.lg).offset(y = (-28).dp))
            }
        }
        for (level in ui.levels) {
            item(key = level.levelId) {
                BilingualText(vi = level.titleVi, km = level.titleKm, viRole = CvTextRole.Headline, kmRole = CvTextRole.Caption,
                    modifier = Modifier.padding(horizontal = CvSpacing.lg).padding(bottom = CvSpacing.sm))
            }
            for (unit in level.units) {
                item(key = unit.unitId) { UnitHeader(unit) }
                unit.lessons.chunked(2).forEachIndexed { i, pair ->
                    item(key = "${unit.unitId}#$i") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = CvSpacing.lg, vertical = CvSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                            pair.forEach { l -> LessonTile(l, { onOpenLesson(l.lessonId) }, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                cultureByUnit[unit.unitId]?.let { note ->
                    item(key = "${unit.unitId}#culture") { CultureCard(note, Modifier.padding(horizontal = CvSpacing.lg, vertical = CvSpacing.sm)) }
                }
            }
        }
    }
}

@Composable
private fun Hero(onSettings: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(250.dp)) {
        Image(
            painterResource(R.drawable.cv_hero_mekong), contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
        )
        Row(
            Modifier.fillMaxWidth().padding(CvSpacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CvShapes.pill, color = CvTheme.colors.surface.copy(alpha = 0.92f)) {
                CvText(HomeLabels.appName, Modifier.padding(horizontal = CvSpacing.lg, vertical = CvSpacing.xs),
                    role = CvTextRole.Title, color = CvTheme.colors.onSurface)
            }
            Surface(
                onClick = onSettings, shape = CvShapes.pill, color = CvTheme.colors.surface.copy(alpha = 0.92f),
                modifier = Modifier.heightIn(min = CvSizes.minTouch),
            ) {
                Column(Modifier.padding(horizontal = CvSpacing.md, vertical = CvSpacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
                    CvText(HomeLabels.settingsVi, role = CvTextRole.Label, color = CvTheme.colors.primary)
                    CvText(HomeLabels.settingsKm, role = CvTextRole.Caption, color = CvTheme.colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(s: HomeStats, next: String?, onOpenLesson: (String) -> Unit, onReview: () -> Unit, modifier: Modifier) {
    val c = CvTheme.colors
    Surface(modifier.fillMaxWidth(), shape = CvShapes.card, color = c.surface, border = BorderStroke(CvSizes.borderThin, c.outlineVariant),
        shadowElevation = 2.dp) {
        Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    CvText(HomeLabels.streakVi(s.streakDays), role = CvTextRole.BodyStrong,
                        color = if (s.streakDays > 0) c.error else c.onSurface)
                    CvText(HomeLabels.streakKm(s.streakDays), role = CvTextRole.Caption, color = c.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    CvText(HomeLabels.progressVi(s.completedLessons, s.totalLessons), role = CvTextRole.BodyStrong)
                    CvText(HomeLabels.progressKm, role = CvTextRole.Caption, color = c.onSurfaceVariant)
                }
            }
            CvProgressBar(if (s.totalLessons == 0) 0f else s.completedLessons.toFloat() / s.totalLessons,
                Modifier.fillMaxWidth(), color = c.accent)
            if (next != null) {
                Surface(onClick = { onOpenLesson(next) }, shape = CvShapes.lg, color = c.primary, contentColor = c.onPrimary,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                    Column(Modifier.padding(vertical = CvSpacing.sm), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        CvText(HomeLabels.continueVi, role = CvTextRole.Title, color = c.onPrimary, textAlign = TextAlign.Center)
                        CvText(HomeLabels.continueKm, role = CvTextRole.Caption, color = c.onPrimary, textAlign = TextAlign.Center)
                    }
                }
            } else {
                CvText(HomeLabels.allDone)
            }
            if (s.dueReviews > 0) {
                CvButton(HomeLabels.review(s.dueReviews), onClick = onReview, variant = CvButtonVariant.Secondary, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun UnitHeader(unit: UnitSection) {
    BilingualText(vi = unit.titleVi, km = unit.titleKm, viRole = CvTextRole.Title, kmRole = CvTextRole.Caption,
        modifier = Modifier.padding(start = CvSpacing.lg, end = CvSpacing.lg, top = CvSpacing.lg, bottom = CvSpacing.xs))
}

/** No lesson is locked: learners may open any lesson; "Học tiếp" points to the next one. */
@Composable
private fun LessonTile(l: LessonSummary, onClick: () -> Unit, modifier: Modifier) {
    val c = CvTheme.colors
    val inProgress = l.status == LessonStatus.IN_PROGRESS
    Surface(
        modifier = modifier.clip(CvShapes.card).clickable(role = Role.Button, onClick = onClick),
        shape = CvShapes.card, color = c.surface,
        border = if (inProgress) BorderStroke(CvSizes.borderFocus, c.accent) else BorderStroke(CvSizes.borderThin, c.outlineVariant),
    ) {
        Column(Modifier.padding(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
            val img = l.image
            Box(Modifier.fillMaxWidth().aspectRatio(1.4f).clip(CvShapes.md).background(c.surfaceVariant), Alignment.Center) {
                if (img != null) AssetImage(img.path, null, Modifier.fillMaxSize(), ContentScale.Crop)
            }
            CvText(l.titleVi, Modifier.padding(top = CvSpacing.xs), role = CvTextRole.BodyStrong, maxLines = 2)
            CvText(l.titleKm, role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                when (l.status) {
                    LessonStatus.COMPLETED -> StatusChip(HomeLabels.done, c.successContainer, c.onSuccessContainer)
                    LessonStatus.IN_PROGRESS -> StatusChip(HomeLabels.inProgress, c.accentContainer, c.onAccentContainer)
                    LessonStatus.NOT_STARTED -> CvText(HomeLabels.words(l.itemCount), role = CvTextRole.Caption, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, bg: Color, fg: Color) {
    CvText(text, Modifier.clip(CvShapes.pill).background(bg).padding(horizontal = CvSpacing.sm, vertical = CvSpacing.xxs),
        role = CvTextRole.Caption, color = fg)
}

@Composable
private fun CultureCard(note: CultureNote, modifier: Modifier) {
    val c = CvTheme.colors
    Surface(modifier.fillMaxWidth(), shape = CvShapes.card, color = c.primary, contentColor = c.onPrimary) {
        Column {
            Image(painterResource(note.image), contentDescription = note.titleVi,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.5f), contentScale = ContentScale.Crop)
            Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                CvText(HomeLabels.cultureCorner, role = CvTextRole.Label, color = if (c.isDark) c.onPrimary else CvPalette.Gold90)
                CvText(note.titleVi, role = CvTextRole.Title, color = c.onPrimary)
                CvText(note.textVi, role = CvTextRole.Body, color = c.onPrimary)
            }
        }
    }
}
