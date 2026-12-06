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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.AssetImage
import vn.camviet.designsystem.BilingualText
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvLabels
import vn.camviet.designsystem.CvStyleA
import vn.camviet.designsystem.CvTagChip
import vn.camviet.designsystem.cvSoftShadow
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvShapes
import vn.camviet.designsystem.CvSizes
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.domain.learning.UnitSection


@Composable
private fun TabHeader(vi: String, km: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = if (onBack != null) CvSpacing.sm else CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.lg, bottom = CvSpacing.sm),
        verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            Box(Modifier.size(CvSizes.minTouch).clip(CircleShape).clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Quay lại · ត្រឡប់ក្រោយ" }, Alignment.Center) {
                Icon(CvIcons.ArrowBack, null, tint = CvTheme.colors.onSurface, modifier = Modifier.size(CvSizes.icon))
            }
        }
        BilingualText(vi = vi, km = km, viRole = CvTextRole.Headline, kmRole = CvTextRole.Caption)
    }
}

// ---------------------------------------------------------------- Học: course map

/** No lesson is locked: learners may open any lesson; "Học tiếp" points to the next one. */
@Composable
internal fun LearnTab(ui: HomeUi, onOpenLesson: (String) -> Unit, culture: List<CultureNote> = emptyList()) {
    val cultureByUnit = culture.associateBy { it.unit }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") { TabHeader("Lộ trình học", "ផែនការរៀន") }
        ui.stats?.let { s ->
            item(key = "progress") {
                Column(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm)) {
                    CvText(HomeLabels.progressVi(s.completedLessons, s.totalLessons), role = CvTextRole.Label, color = CvTheme.colors.onSurfaceVariant)
                    CvProgressBar(if (s.totalLessons == 0) 0f else s.completedLessons.toFloat() / s.totalLessons,
                        Modifier.fillMaxWidth().padding(top = CvSpacing.xs), color = CvTheme.colors.accent)
                }
            }
        }
        for (level in ui.levels) {
            item(key = level.levelId) {
                BilingualText(vi = level.titleVi, km = level.titleKm, viRole = CvTextRole.Title, kmRole = CvTextRole.Caption,
                    modifier = Modifier.padding(horizontal = CvSpacing.screen).padding(top = CvSpacing.md))
            }
            level.units.forEachIndexed { ui0, unit ->
                item(key = unit.unitId) { UnitHeader(ui0 + 1, unit) }
                unit.lessons.chunked(2).forEachIndexed { i, pair ->
                    item(key = "${unit.unitId}#$i") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                            pair.forEach { l -> LessonTile(l, { onOpenLesson(l.lessonId) }, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                cultureByUnit[unit.unitId]?.let { note ->
                    item(key = "${unit.unitId}#culture") { CultureCard(note, Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm)) }
                }
            }
        }
    }
}

@Composable
private fun UnitHeader(number: Int, unit: UnitSection) {
    val c = CvTheme.colors
    val done = unit.lessons.count { it.status == LessonStatus.COMPLETED }
    Row(Modifier.fillMaxWidth().padding(start = CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.xl, bottom = CvSpacing.sm),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(if (done == unit.lessons.size && done > 0) c.success else c.primary), Alignment.Center) {
            if (done == unit.lessons.size && done > 0) Icon(CvIcons.Check, null, tint = c.onSuccess, modifier = Modifier.size(22.dp))
            else CvText("$number", role = CvTextRole.Title, color = c.onPrimary)
        }
        BilingualText(vi = unit.titleVi, km = unit.titleKm, modifier = Modifier.weight(1f), viRole = CvTextRole.Title, kmRole = CvTextRole.Caption)
        CvText("$done/${unit.lessons.size}", role = CvTextRole.Label, color = c.onSurfaceVariant)
    }
}

@Composable
internal fun LessonTile(l: LessonSummary, onClick: () -> Unit, modifier: Modifier) {
    val c = CvTheme.colors
    val inProgress = l.status == LessonStatus.IN_PROGRESS
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.cvSoftShadow(shape).clip(shape).clickable(role = Role.Button, onClick = onClick),
        shape = shape, color = c.surface,
        border = if (inProgress) BorderStroke(CvSizes.borderFocus, c.accent) else null,
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
            val img = l.image
            Box(Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(16.dp)).background(CvStyleA.illustrationBg), Alignment.Center) {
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

/**
 * Culture scene for Khmer-speaking learners: the explanation is read in Khmer. The Vietnamese name of
 * the scene stays under the Khmer title (it is the phrase to learn); the Vietnamese paragraph is
 * behind a toggle for reading practice. A scene without Khmer yet falls back to Vietnamese.
 */
@Composable
private fun CultureCard(note: CultureNote, modifier: Modifier) {
    val title = note.titleKm.ifBlank { note.titleVi }
    val text = note.textKm.ifBlank { note.textVi }
    val hasKm = note.textKm.isNotBlank()
    var showVi by rememberSaveable(note.unit) { mutableStateOf(false) }
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = CvPalette.Teal30, contentColor = Color.White) {
        Column {
            if (note.image != null) {
                Image(painterResource(note.image), contentDescription = title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.5f), contentScale = ContentScale.Crop)
            } else {
                // Scene not drawn yet: a plain cover in the same colours.
                Box(Modifier.fillMaxWidth().aspectRatio(2.6f).background(Brush.linearGradient(listOf(CvPalette.Teal40, CvPalette.Teal30))), Alignment.Center) {
                    Icon(CvIcons.Lotus, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(64.dp))
                }
            }
            Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                CvTagChip(HomeLabels.cultureCorner, CvIcons.Lotus, Color.White.copy(alpha = 0.18f), Color.White)
                CvText(title, role = CvTextRole.Title, color = Color.White)
                if (note.titleKm.isNotBlank()) CvText(note.titleVi, role = CvTextRole.Label, color = CvPalette.Gold90)
                CvText(text, role = CvTextRole.Body, color = Color.White)
                if (hasKm) {
                    CvText(if (showVi) HomeLabels.cultureHideVi else HomeLabels.cultureShowVi,
                        Modifier.heightIn(min = CvSizes.minTouch).clickable(role = Role.Button) { showVi = !showVi }.padding(vertical = CvSpacing.sm),
                        role = CvTextRole.Label, color = CvPalette.Gold80)
                    if (showVi) CvText(note.textVi, role = CvTextRole.Caption, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Ôn tập

@Composable
internal fun ReviewTab(ui: HomeUi, onReview: () -> Unit, onOpenLesson: (String) -> Unit, onPhrases: () -> Unit, onListening: () -> Unit = {}) {
    val c = CvTheme.colors
    val due = ui.stats?.dueReviews ?: 0
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") { TabHeader("Ôn tập", "រំលឹក") }
        item(key = "due") {
            Column(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                ReviewCard(due, onReview)
                CvText("Ôn đúng lúc giúp nhớ lâu: từ nào sắp quên sẽ được nhắc lại. · ការរំលឹកទាន់ពេល ជួយឱ្យចាំបានយូរ។",
                    role = CvTextRole.Caption, color = c.onSurfaceVariant)
            }
        }
        item(key = "listening") {
            HubCard(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xs), onClick = onListening) {
                Row(Modifier.padding(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBox(CvIcons.Headphones, c.primaryContainer, c.onPrimaryContainer, size = 48.dp, radius = 16.dp)
                    Column(Modifier.weight(1f)) {
                        CvText("Luyện nghe", role = CvTextRole.BodyStrong)
                        CvText("ហាត់ស្ដាប់ · nghe từ, nghe câu, hội thoại", role = CvTextRole.Caption, color = c.onSurfaceVariant)
                    }
                    Icon(CvIcons.ArrowForward, null, tint = c.primary, modifier = Modifier.size(CvSizes.icon))
                }
            }
        }
        item(key = "phrases") {
            HubCard(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xs), onClick = onPhrases) {
                Row(Modifier.padding(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBox(CvIcons.Chat, c.successContainer, c.onSuccessContainer, size = 48.dp, radius = 16.dp)
                    Column(Modifier.weight(1f)) {
                        CvText("Câu giao tiếp", role = CvTextRole.BodyStrong)
                        CvText("ឃ្លាសន្ទនា · đi chợ, đi làm, hỏi đường…", role = CvTextRole.Caption, color = c.onSurfaceVariant)
                    }
                    Icon(CvIcons.ArrowForward, null, tint = c.primary, modifier = Modifier.size(CvSizes.icon))
                }
            }
        }
        val done = ui.completedLessons
        if (done.isNotEmpty()) {
            item(key = "redo.title") { SectionTitle("Làm lại bài đã học", "រៀនឡើងវិញ") }
            done.chunked(2).forEachIndexed { i, pair ->
                item(key = "redo#$i") {
                    Row(Modifier.fillMaxWidth().padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xs), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                        pair.forEach { l -> LessonTile(l, { onOpenLesson(l.lessonId) }, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Từ điển

@Composable
internal fun DictionaryTab(library: LibraryViewModel, onPlayAudio: (AudioRef) -> Unit) {
    LaunchedEffect(Unit) { library.load() }
    val ui by library.ui.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val c = CvTheme.colors
    val shown = remember(ui.words, query) { ui.words.filter { LibraryViewModel.matches(it, query) } }
    Column(Modifier.fillMaxSize()) {
        TabHeader("Từ điển", "វចនានុក្រម")
        Row(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm).fillMaxWidth().heightIn(min = CvSizes.minTouch)
            .clip(RoundedCornerShape(16.dp)).background(c.surface).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            Icon(CvIcons.Search, null, tint = c.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) CvText("Tìm từ Việt hoặc Khmer · ស្វែងរកពាក្យ", role = CvTextRole.Body, color = c.onSurfaceVariant, maxLines = 1)
                BasicTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = CvTheme.typography.forScript(vn.camviet.designsystem.CvScript.Latin).body.copy(color = c.onSurface),
                    cursorBrush = SolidColor(c.primary))
            }
        }
        when {
            ui.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = CvSpacing.screen, end = CvSpacing.screen, bottom = CvSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                item(key = "count") { CvText("${shown.size} từ · ពាក្យ", Modifier.padding(vertical = CvSpacing.xs), role = CvTextRole.Caption, color = c.onSurfaceVariant) }
                items(shown, key = { it.card.id }) { e ->
                    HubCard(radius = 18.dp) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                            Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFAF4E4))) {
                                e.card.image?.let { AssetImage(it.path, null, Modifier.fillMaxSize(), ContentScale.Crop) }
                            }
                            Column(Modifier.weight(1f)) {
                                CvText(e.card.wordVi, role = CvTextRole.BodyStrong, maxLines = 2)
                                CvText(e.card.meaningKm, role = CvTextRole.Body, color = c.secondary, maxLines = 2)
                                CvText(e.lessonTitleVi, role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
                            }
                            e.card.audio?.let { a -> SpeakerButton { onPlayAudio(a) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakerButton(onClick: () -> Unit) {
    val c = CvTheme.colors
    Box(Modifier.size(CvSizes.minTouch).clip(CircleShape).background(c.primaryContainer).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = CvLabels.PLAY_AUDIO }, Alignment.Center) {
        Icon(CvIcons.Speaker, null, tint = c.onPrimaryContainer, modifier = Modifier.size(22.dp))
    }
}

// ---------------------------------------------------------------- Câu giao tiếp, Góc văn hóa

@Composable
internal fun PhrasesPage(library: LibraryViewModel, onPlayAudio: (AudioRef) -> Unit, onBack: () -> Unit) {
    LaunchedEffect(Unit) { library.load() }
    val ui by library.ui.collectAsStateWithLifecycle()
    val c = CvTheme.colors
    Column(Modifier.fillMaxSize()) {
        TabHeader("Câu giao tiếp", "ឃ្លាសន្ទនា", onBack)
        if (ui.loading) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = CvSpacing.screen, end = CvSpacing.screen, bottom = CvSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            ui.phrases.forEachIndexed { gi, g ->
                item(key = "g$gi") {
                    BilingualText(vi = g.lessonTitleVi, km = g.lessonTitleKm, viRole = CvTextRole.Title, kmRole = CvTextRole.Caption,
                        modifier = Modifier.padding(top = CvSpacing.md))
                }
                g.lines.forEachIndexed { li, line ->
                    item(key = "g$gi#$li") {
                        HubCard(radius = 18.dp) {
                            Row(Modifier.padding(CvSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                                Column(Modifier.weight(1f)) {
                                    CvText(line.speaker, role = CvTextRole.Caption, color = c.secondary)
                                    CvText(line.vi, role = CvTextRole.BodyStrong)
                                    CvText(line.km, role = CvTextRole.Caption, color = c.onSurfaceVariant)
                                }
                                line.audio?.let { a -> SpeakerButton { onPlayAudio(a) } }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CulturePage(onBack: () -> Unit, culture: List<CultureNote>) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") { TabHeader(HomeLabels.cultureKm, HomeLabels.cultureVi, onBack) }
        culture.groupBy { it.level }.forEach { (level, notes) ->
            item(key = "lv_$level") {
                val (vi, km) = levelTitle(level)
                BilingualText(vi = vi, km = km, viRole = CvTextRole.Title, kmRole = CvTextRole.Caption,
                    modifier = Modifier.padding(horizontal = CvSpacing.screen).padding(top = CvSpacing.md))
            }
            items(notes, key = { it.unit }) { CultureCard(it, Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm)) }
        }
    }
}

// ---------------------------------------------------------------- Tôi

@Composable
internal fun MeTab(ui: HomeUi, onSettings: () -> Unit, onCulture: () -> Unit, badges: (@Composable (Modifier) -> Unit)? = null) {
    val c = CvTheme.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") { TabHeader("Tôi", "ខ្ញុំ") }
        ui.stats?.let { s ->
            item(key = "stats") { Achievements(ui, s, Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm)) }
            if (badges != null) item(key = "badges") { badges(Modifier) }
            item(key = "levels.title") { SectionTitle("Tiến độ theo cấp", "វឌ្ឍនភាពតាមកម្រិត") }
            items(ui.levels, key = { "lv_" + it.levelId }) { level ->
                val lessons = level.units.flatMap { it.lessons }
                val done = lessons.count { it.status == LessonStatus.COMPLETED }
                HubCard(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xs)) {
                    Column(Modifier.padding(CvSpacing.lg)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BilingualText(level.titleVi, level.titleKm, Modifier.weight(1f), viRole = CvTextRole.BodyStrong, kmRole = CvTextRole.Caption)
                            CvText(HomeLabels.progressVi(done, lessons.size), role = CvTextRole.Label, color = c.onSurfaceVariant)
                        }
                        CvProgressBar(if (lessons.isEmpty()) 0f else done.toFloat() / lessons.size, Modifier.fillMaxWidth().padding(top = CvSpacing.sm))
                    }
                }
            }
        }
        item(key = "more.title") { SectionTitle("Khác", "ផ្សេងៗ") }
        item(key = "settings") {
            Column(Modifier.padding(horizontal = CvSpacing.screen), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                CvButton("Cài đặt · ការកំណត់", onClick = onSettings, variant = CvButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), leadingIcon = CvIcons.Settings)
                CvButton(HomeLabels.cultureCorner, onClick = onCulture, variant = CvButtonVariant.Tertiary, modifier = Modifier.fillMaxWidth(), leadingIcon = CvIcons.Lotus)
            }
        }
    }
}
