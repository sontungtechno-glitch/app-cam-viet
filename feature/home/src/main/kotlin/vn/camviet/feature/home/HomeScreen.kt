package vn.camviet.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import vn.camviet.designsystem.AssetImage
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.GuideLan
import vn.camviet.designsystem.CvLabels
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvShapes
import vn.camviet.designsystem.CvSizes
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.UnitSection

/** Khmer wording here is a draft for the native-speaker review (T2-02). */
object HomeLabels {
    const val appName = "Cam Viet"
    const val continueVi = "Học tiếp"
    const val continueKm = "បន្តរៀន"
    const val allDone = "បានរៀនគ្រប់មេរៀន · Đã học hết bài"
    const val lettersKm = "អក្សរ និងសំឡេង"
    const val lettersVi = "Chữ và âm"
    fun streakVi(days: Int) = "$days ngày liên tiếp"
    fun streakKm(days: Int) = "$days ថ្ងៃជាប់គ្នា"
    fun progressVi(done: Int, total: Int) = "$done / $total bài"
    const val done = "Xong"
    const val inProgress = "Đang học"
    fun words(n: Int) = "$n từ · ពាក្យ"
    // Góc văn hóa: learner-facing text is Khmer first (the Vietnamese name is the phrase to learn).
    const val cultureKm = "វប្បធម៌វៀតណាម"
    const val cultureVi = "Góc văn hóa"
    const val cultureCorner = "$cultureKm · $cultureVi"
    const val cultureReadMore = "អានបន្ថែម"
    const val cultureShowVi = "អានជាភាសាវៀតណាម · Đọc tiếng Việt"
    const val cultureHideVi = "លាក់ភាសាវៀតណាម · Ẩn tiếng Việt"
    const val broken = "មាតិកាខូច សូមធ្វើបច្ចុប្បន្នភាព ឬដំឡើងឡើងវិញពី Google Play · Nội dung bị lỗi, hãy cập nhật hoặc cài lại từ Google Play."
}

/** The five places of the bottom navigation bar. */
enum class HomeTab(val vi: String, val km: String) {
    Home("Trang chủ", "ទំព័រដើម"),
    Learn("Học", "រៀន"),
    Review("Ôn tập", "រំលឹក"),
    Dictionary("Từ điển", "វចនានុក្រម"),
    Me("Tôi", "ខ្ញុំ");

    val icon: ImageVector get() = when (this) {
        Home -> CvIcons.Home; Learn -> CvIcons.Book; Review -> CvIcons.Review; Dictionary -> CvIcons.Dictionary; Me -> CvIcons.Person
    }
}

/** Pages opened from the hub that sit on top of a tab (no bottom bar change). */
internal enum class HubPage { None, Phrases, Culture }

/**
 * App shell after content is installed: the home hub (design "A · Bạn đồng hành", approved 2026-12-05)
 * and a 5-tab bottom bar. Lessons, reviews and settings open full screen through the callbacks.
 * Banner ads may be added around this screen by :app (P-008), never inside lesson tiles.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLesson: (String) -> Unit,
    onReview: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAudio: (AudioRef) -> Unit = {},
    initialTab: HomeTab = HomeTab.Home,
    /** Opens "Luyện nghe" (full screen, :feature:practice). */
    onListening: () -> Unit = {},
    /** Opens the situational phrasebook; null keeps the simple dialogue list of this module. */
    onPhrases: (() -> Unit)? = null,
    /** Badges grid shown in "Tôi" (from :feature:practice, given by :app). */
    badges: (@Composable (Modifier) -> Unit)? = null,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val library: LibraryViewModel = composeViewModel(key = "home.library") { LibraryViewModel(viewModel.repo) }
    var tabName by rememberSaveable(initialTab) { mutableStateOf(initialTab.name) }
    var pageName by rememberSaveable { mutableStateOf(HubPage.None.name) }
    val tab = HomeTab.valueOf(tabName)
    val page = HubPage.valueOf(pageName)
    BackHandler(enabled = page != HubPage.None || tab != HomeTab.Home) {
        if (page != HubPage.None) pageName = HubPage.None.name else tabName = HomeTab.Home.name
    }
    val go = { t: HomeTab -> pageName = HubPage.None.name; tabName = t.name }
    val culture = rememberCultureNotes()
    val open: (HubPage) -> Unit = { p ->
        if (p == HubPage.Phrases && onPhrases != null) { onPhrases() } else { pageName = p.name }
        Unit
    }

    Column(modifier.fillMaxSize().background(CvTheme.colors.background)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                ui.error != null -> CvText("${HomeLabels.broken} (${ui.error})", Modifier.padding(CvSpacing.lg))
                ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                page == HubPage.Phrases -> PhrasesPage(library, onPlayAudio, onBack = { pageName = HubPage.None.name })
                page == HubPage.Culture -> CulturePage(onBack = { pageName = HubPage.None.name }, culture = culture)
                tab == HomeTab.Home -> HubContent(ui, onOpenLesson, onReview, onPlayAudio, go, open, onListening, culture)
                tab == HomeTab.Learn -> LearnTab(ui, onOpenLesson, culture)
                tab == HomeTab.Review -> ReviewTab(ui, onReview, onOpenLesson, onPhrases = { open(HubPage.Phrases) }, onListening = onListening)
                tab == HomeTab.Dictionary -> DictionaryTab(library, onPlayAudio)
                tab == HomeTab.Me -> MeTab(ui, onSettings, onCulture = { open(HubPage.Culture) }, badges = badges)
            }
        }
        BottomBar(tab, ui.stats?.dueReviews ?: 0, onSelect = go)
    }
}

// ---------------------------------------------------------------- bottom bar

@Composable
private fun BottomBar(current: HomeTab, dueReviews: Int, onSelect: (HomeTab) -> Unit) {
    val c = CvTheme.colors
    Surface(
        Modifier.fillMaxWidth().shadow(16.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            ambientColor = CvPalette.Ink.copy(alpha = 0.08f), spotColor = CvPalette.Ink.copy(alpha = 0.12f)),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), color = c.surface,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = CvSpacing.xs, vertical = CvSpacing.sm), horizontalArrangement = Arrangement.SpaceAround) {
            HomeTab.entries.forEach { t ->
                val on = t == current
                val tint = if (on) c.primary else c.onSurfaceVariant
                Column(
                    Modifier.weight(1f).clip(CvShapes.md).heightIn(min = CvSizes.minTouch)
                        .semantics { selected = on }
                        .clickable(role = Role.Tab) { onSelect(t) }
                        .padding(vertical = CvSpacing.xxs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(56.dp, 32.dp).clip(CvShapes.pill).background(if (on) c.primaryContainer else Color.Transparent), Alignment.Center) {
                        Icon(t.icon, contentDescription = null, tint = tint, modifier = Modifier.size(CvSizes.icon))
                        if (t == HomeTab.Review && dueReviews > 0) {
                            Box(Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = (-2).dp).clip(CvShapes.pill)
                                .background(c.surface).padding(2.dp)) {
                                CvText(if (dueReviews > 99) "99+" else "$dueReviews",
                                    Modifier.clip(CvShapes.pill).background(c.error).padding(horizontal = 5.dp),
                                    role = CvTextRole.Caption, color = c.onError)
                            }
                        }
                    }
                    CvText(t.vi, role = CvTextRole.Caption, color = tint, maxLines = 1, textAlign = TextAlign.Center)
                    CvText(t.km, role = CvTextRole.Caption, color = tint, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- hub

private val softShadow: Modifier.(Shape) -> Modifier = { shape ->
    this.shadow(10.dp, shape, ambientColor = CvPalette.Ink.copy(alpha = 0.05f), spotColor = CvPalette.Ink.copy(alpha = 0.10f))
}

@Composable
internal fun HubCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, color: Color = CvTheme.colors.surface,
                     radius: Dp = 24.dp, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(radius)
    val m = modifier.fillMaxWidth().softShadow(shape).clip(shape)
    Surface(if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m, shape = shape, color = color) { content() }
}

@Composable
internal fun IconBox(icon: ImageVector, bg: Color, fg: Color, size: Dp = 52.dp, iconSize: Dp = 26.dp, radius: Dp = 17.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(iconSize))
    }
}

@Composable
internal fun SectionTitle(vi: String, km: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = CvSpacing.screen, end = CvSpacing.screen, top = 26.dp, bottom = CvSpacing.md),
        verticalAlignment = Alignment.CenterVertically) {
        CvText(vi, role = CvTextRole.Title)
        CvText(km, Modifier.padding(start = CvSpacing.sm).weight(1f), role = CvTextRole.Caption, color = CvTheme.colors.onSurfaceVariant, maxLines = 1)
        if (action != null && onAction != null) {
            CvText(action, Modifier.clip(CvShapes.sm).clickable(role = Role.Button, onClick = onAction).padding(CvSpacing.xs),
                role = CvTextRole.Label, color = CvTheme.colors.primary)
        }
    }
}

private fun greeting(hour: Int): Pair<String, String> = when (hour) {
    in 4..10 -> "Chào buổi sáng" to "អរុណសួស្តី"
    in 11..17 -> "Chào buổi chiều" to "ទិវាសួស្តី"
    else -> "Chào buổi tối" to "សាយណ្ហសួស្តី"
}

@Composable
private fun HubContent(
    ui: HomeUi,
    onOpenLesson: (String) -> Unit,
    onReview: () -> Unit,
    onPlayAudio: (AudioRef) -> Unit,
    go: (HomeTab) -> Unit,
    open: (HubPage) -> Unit,
    onListening: () -> Unit,
    culture: List<CultureNote>,
) {
    val stats = ui.stats
    // The hub teaser shows scenes that already have their picture.
    val teasers = culture.filter { it.image != null }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "greeting") { Greeting() }
        item(key = "lan") { LanCard(stats, allDone = ui.nextLessonId == null) }
        item(key = "continue") { ContinueCard(ui, onOpenLesson, onReview) }
        item(key = "review") { ReviewCard(stats?.dueReviews ?: 0, onReview, Modifier.padding(start = CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.md)) }
        item(key = "explore.title") { SectionTitle("Khám phá", "ស្វែងយល់") }
        item(key = "explore") { ShortcutGrid(go, open, onListening) }
        ui.letterUnit?.let { u -> item(key = "letters") { LettersEntry(u, onOpenLesson) } }
        ui.wordOfDay?.let { w ->
            item(key = "word.title") { SectionTitle("Từ của ngày", "ពាក្យប្រចាំថ្ងៃ") }
            item(key = "word") { WordOfDayCard(w, onPlayAudio) }
        }
        if (teasers.isNotEmpty()) item(key = "culture") {
            val note = teasers[(ui.day % teasers.size).toInt()]
            CultureTeaser(note, onClick = { open(HubPage.Culture) })
        }
        stats?.let { s ->
            item(key = "achievements.title") { SectionTitle("Thành tích", "សមិទ្ធផល", "Xem tất cả") { go(HomeTab.Me) } }
            item(key = "achievements") { Achievements(ui, s, Modifier.padding(horizontal = CvSpacing.screen)) }
        }
    }
}

@Composable
private fun Greeting() {
    val c = CvTheme.colors
    val (vi, km) = greeting(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
    Row(Modifier.fillMaxWidth().padding(start = CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.lg, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(c.surface).padding(3.dp).clip(CircleShape).background(c.accent), Alignment.Center) {
            Icon(CvIcons.Person, null, tint = c.onAccent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            CvText("$vi · $km", role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
            CvText("Cùng học tiếng Việt nhé!", role = CvTextRole.Title, maxLines = 2)
        }
    }
}

/** Lan, the guide character, with today's nudge, the streak and today's status. */
@Composable
private fun LanCard(stats: HomeStats?, allDone: Boolean) {
    val shape = RoundedCornerShape(28.dp)
    val (msgVi, msgKm) = when {
        allDone -> "Bạn đã học hết bài rồi. Ôn lại để nhớ lâu nhé!" to "អ្នករៀនចប់គ្រប់មេរៀនហើយ។ រំលឹកឡើងវិញដើម្បីចាំយូរ!"
        stats?.studiedToday == true -> "Giỏi lắm! Hôm nay bạn đã học rồi." to "ពូកែណាស់! ថ្ងៃនេះអ្នកបានរៀនហើយ។"
        else -> "Hôm nay mình học một bài nhé!" to "ថ្ងៃនេះ យើងរៀនមួយមេរៀនណា!"
    }
    Box(Modifier.padding(horizontal = CvSpacing.screen).fillMaxWidth().height(212.dp).clip(shape)
        .background(Brush.horizontalGradient(0f to Color(0xFFD2EEEA), 0.22f to Color(0xFFE6F3EE), 0.46f to Color(0xFFFAF4E4), 1f to Color(0xFFFAF4E4)))) {
        GuideLan(Modifier.align(Alignment.BottomEnd).offset(x = 22.dp, y = 30.dp).size(222.dp))
        Column(Modifier.padding(start = 18.dp, top = 18.dp).widthIn(max = 200.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp), ambientColor = CvPalette.Teal40.copy(alpha = .1f), spotColor = CvPalette.Teal40.copy(alpha = .16f))
            .background(Color.White, RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
            CvText("LAN", role = CvTextRole.Caption, color = CvPalette.Teal40)
            CvText(msgVi, role = CvTextRole.BodyStrong, color = CvPalette.Ink)
            CvText(msgKm, role = CvTextRole.Caption, color = CvPalette.Slate60)
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            val days = stats?.streakDays ?: 0
            Chip(CvIcons.Flame, Color(0xFFE07B12), "$days ngày")
            if (stats?.studiedToday == true) Chip(CvIcons.Check, CvPalette.Green40, "Đã học hôm nay") else Chip(CvIcons.Target, CvPalette.Teal40, "1 bài/ngày")
        }
    }
}

@Composable
private fun Chip(icon: ImageVector, tint: Color, text: String) {
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.92f)).padding(start = 8.dp, end = 11.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        CvText(text, role = CvTextRole.Label, color = CvPalette.Ink, maxLines = 1)
    }
}

@Composable
private fun ContinueCard(ui: HomeUi, onOpenLesson: (String) -> Unit, onReview: () -> Unit) {
    val c = CvTheme.colors
    val next = ui.nextLesson
    val stats = ui.stats
    val m = Modifier.padding(start = CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.lg)
    if (next == null) {
        HubCard(m, onClick = onReview) {
            Row(Modifier.padding(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconBox(CvIcons.Trophy, c.successContainer, c.onSuccessContainer)
                CvText(HomeLabels.allDone, Modifier.weight(1f), role = CvTextRole.BodyStrong)
            }
        }
        return
    }
    HubCard(m, onClick = { onOpenLesson(next.lessonId) }) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(96.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFFAF4E4))) {
                next.image?.let { AssetImage(it.path, null, Modifier.fillMaxSize(), ContentScale.Crop) }
            }
            Column(Modifier.weight(1f)) {
                CvText("BÀI ${ui.nextLessonNumber}/${ui.lessons.size} · ${if (next.status == LessonStatus.IN_PROGRESS) HomeLabels.inProgress.uppercase() else "BÀI MỚI"}",
                    role = CvTextRole.Caption, color = c.primary, maxLines = 1)
                CvText(next.titleVi, role = CvTextRole.Title, maxLines = 2)
                CvText(next.titleKm, role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
                if (stats != null) {
                    CvProgressBar(if (stats.totalLessons == 0) 0f else stats.completedLessons.toFloat() / stats.totalLessons,
                        Modifier.fillMaxWidth().padding(top = 6.dp))
                    CvText("${stats.completedLessons}/${stats.totalLessons} bài xong · ${HomeLabels.words(next.itemCount)}",
                        Modifier.padding(top = 2.dp), role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
                }
            }
            Box(Modifier.size(52.dp).shadow(8.dp, CircleShape, spotColor = c.primary).clip(CircleShape).background(c.primary)
                .semantics { contentDescription = "${HomeLabels.continueVi} · ${HomeLabels.continueKm}" }, Alignment.Center) {
                Icon(CvIcons.Play, null, tint = c.onPrimary, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
internal fun ReviewCard(due: Int, onReview: () -> Unit, modifier: Modifier = Modifier) {
    val c = CvTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(c.accentContainer)
        .then(if (due > 0) Modifier.clickable(role = Role.Button, onClick = onReview) else Modifier).padding(CvSpacing.lg),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconBox(CvIcons.Review, c.accent, c.onAccent, size = 48.dp, radius = 16.dp)
        Column(Modifier.weight(1f)) {
            CvText("Ôn tập hôm nay", role = CvTextRole.BodyStrong, color = c.onSurface)
            CvText(if (due > 0) "$due từ đến hạn ôn · ពាក្យ $due ត្រូវរំលឹក" else "Chưa có từ cần ôn · មិនទាន់មានពាក្យត្រូវរំលឹក",
                role = CvTextRole.Caption, color = c.onAccentContainer)
        }
        if (due > 0) {
            CvText("Ôn ngay", Modifier.clip(RoundedCornerShape(14.dp)).background(CvPalette.Ink).padding(horizontal = 14.dp, vertical = 10.dp),
                role = CvTextRole.Label, color = Color.White, maxLines = 1)
        }
    }
}

/**
 * Small entry to Unit 0 (letters and single sounds). Single sounds are not tied to one word, so they keep
 * their own way in; the sounds inside words are on each word card ("Đánh vần").
 */
@Composable
private fun LettersEntry(unit: UnitSection, onOpenLesson: (String) -> Unit) {
    val c = CvTheme.colors
    val target = unit.lessons.firstOrNull { it.status != LessonStatus.COMPLETED } ?: unit.lessons.first()
    val done = unit.lessons.count { it.status == LessonStatus.COMPLETED }
    HubCard(Modifier.padding(start = CvSpacing.screen, end = CvSpacing.screen, top = 10.dp), onClick = { onOpenLesson(target.lessonId) }, radius = 20.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBox(CvIcons.Speaker, c.primaryContainer, c.onPrimaryContainer, size = 40.dp, iconSize = 20.dp, radius = 13.dp)
            Column(Modifier.weight(1f)) {
                CvText(HomeLabels.lettersKm, role = CvTextRole.BodyStrong, maxLines = 1)
                CvText("${HomeLabels.lettersVi} · $done/${unit.lessons.size}", role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
            }
            CvText("›", role = CvTextRole.Title, color = c.onSurfaceVariant)
        }
    }
}

private data class Shortcut(val icon: ImageVector, val vi: String, val km: String, val bg: Color, val fg: Color, val action: () -> Unit)

@Composable
private fun ShortcutGrid(go: (HomeTab) -> Unit, open: (HubPage) -> Unit, onListening: () -> Unit) {
    val dark = CvTheme.colors.isDark
    fun tint(light: Color, darkBg: Color) = if (dark) darkBg else light
    val items = listOf(
        Shortcut(CvIcons.Book, "Bài học", "មេរៀន", tint(CvPalette.Teal90, CvPalette.Teal30), if (dark) CvPalette.Teal95 else CvPalette.Teal40) { go(HomeTab.Learn) },
        Shortcut(CvIcons.Review, "Ôn tập", "រំលឹក", tint(CvPalette.Gold90, CvPalette.Gold30), if (dark) CvPalette.Gold90 else Color(0xFF9A5A00)) { go(HomeTab.Review) },
        Shortcut(CvIcons.Headphones, "Luyện nghe", "ហាត់ស្ដាប់", tint(Color(0xFFFCE1DA), CvPalette.Red30), if (dark) CvPalette.Red95 else Color(0xFFB5462A)) { onListening() },
        Shortcut(CvIcons.Chat, "Câu giao tiếp", "ឃ្លាសន្ទនា", tint(CvPalette.Green90, CvPalette.Green30), if (dark) CvPalette.Green95 else CvPalette.Green40) { open(HubPage.Phrases) },
        Shortcut(CvIcons.Notebook, "Sổ từ", "សៀវភៅពាក្យ", tint(CvPalette.Indigo90, CvPalette.Indigo30), if (dark) CvPalette.Indigo90 else CvPalette.Indigo40) { go(HomeTab.Dictionary) },
        Shortcut(CvIcons.Trophy, "Thành tích", "សមិទ្ធផល", tint(Color(0xFFF1E4F7), Color(0xFF4A2A5C)), if (dark) Color(0xFFF1E4F7) else Color(0xFF7A3F94)) { go(HomeTab.Me) },
    )
    Column(Modifier.padding(horizontal = CvSpacing.screen), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { s ->
                    HubCard(Modifier.weight(1f), onClick = s.action, radius = 20.dp) {
                        Column(Modifier.padding(top = 14.dp, bottom = 10.dp, start = 6.dp, end = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            IconBox(s.icon, s.bg, s.fg)
                            CvText(s.vi, Modifier.padding(top = CvSpacing.sm), role = CvTextRole.Label, textAlign = TextAlign.Center, maxLines = 1)
                            CvText(s.km, role = CvTextRole.Caption, color = CvTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordOfDayCard(w: WordOfDay, onPlayAudio: (AudioRef) -> Unit) {
    val c = CvTheme.colors
    HubCard(Modifier.padding(horizontal = CvSpacing.screen)) {
        Row(Modifier.padding(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(92.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFFAF4E4))) {
                w.card.image?.let { AssetImage(it.path, w.card.wordVi, Modifier.fillMaxSize(), ContentScale.Crop) }
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(CvIcons.Spark, null, tint = if (c.isDark) c.accent else Color(0xFF9A5A00), modifier = Modifier.size(14.dp))
                    CvText(w.lessonTitleVi.uppercase(), role = CvTextRole.Caption, color = if (c.isDark) c.accent else Color(0xFF9A5A00), maxLines = 1)
                }
                CvText(w.card.wordVi, role = CvTextRole.Headline, maxLines = 2)
                CvText(w.card.meaningKm, role = CvTextRole.Body, color = c.secondary, maxLines = 2)
                w.card.note?.takeIf { it.isNotBlank() }?.let { CvText(it, role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 2) }
            }
            w.card.audio?.let { audio ->
                Box(Modifier.size(CvSizes.minTouch).clip(CircleShape).background(c.primaryContainer)
                    .clickable(role = Role.Button) { onPlayAudio(audio) }.semantics { contentDescription = CvLabels.PLAY_AUDIO }, Alignment.Center) {
                    Icon(CvIcons.Speaker, null, tint = c.onPrimaryContainer, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun CultureTeaser(note: CultureNote, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.padding(start = CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.md).fillMaxWidth().height(200.dp)
        .clip(shape).background(Color(0xFFFAF4E4)).clickable(role = Role.Button, onClick = onClick)) {
        note.image?.let { Image(painterResource(it), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.68f)) }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to CvPalette.Teal30, 0.42f to CvPalette.Teal30.copy(alpha = 0.92f), 0.72f to CvPalette.Teal30.copy(alpha = 0f))))
        Column(Modifier.fillMaxHeight().width(210.dp).padding(18.dp)) {
            Row(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(CvIcons.Lotus, null, tint = Color.White, modifier = Modifier.size(14.dp))
                CvText(HomeLabels.cultureKm, role = CvTextRole.Caption, color = Color.White)
            }
            CvText(note.titleKm.ifBlank { note.titleVi }, Modifier.padding(top = CvSpacing.sm), role = CvTextRole.Title, color = Color.White, maxLines = 2)
            if (note.titleKm.isNotBlank()) CvText(note.titleVi, role = CvTextRole.Caption, color = CvPalette.Gold90, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CvText(HomeLabels.cultureReadMore, role = CvTextRole.Label, color = CvPalette.Gold80)
                Icon(CvIcons.ArrowForward, null, tint = CvPalette.Gold80, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun Achievements(ui: HomeUi, s: HomeStats, modifier: Modifier = Modifier) {
    val c = CvTheme.colors
    HubCard(modifier) {
        Row(Modifier.padding(6.dp)) {
            Stat(CvIcons.Notebook, c.primaryContainer, c.onPrimaryContainer, "${ui.learnedWords}", "từ đã học", Modifier.weight(1f))
            Stat(CvIcons.Check, c.successContainer, c.onSuccessContainer, "${s.completedLessons}/${s.totalLessons}", "bài hoàn thành", Modifier.weight(1f))
            Stat(CvIcons.Flame, c.accentContainer, c.onAccentContainer, "${s.streakDays}", "ngày liên tiếp", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(icon: ImageVector, bg: Color, fg: Color, value: String, label: String, modifier: Modifier) {
    Column(modifier.padding(vertical = CvSpacing.md), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        IconBox(icon, bg, fg, size = 36.dp, iconSize = 20.dp, radius = 12.dp)
        CvText(value, role = CvTextRole.Title)
        CvText(label, role = CvTextRole.Caption, color = CvTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1)
    }
}
