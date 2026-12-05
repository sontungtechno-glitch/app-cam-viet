package vn.camviet.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

/**
 * Khmer strings that stress shaping and vertical metrics (T3-02 checklist):
 * coeng subscripts, double coeng, above + below vowels, robat, Khmer digits, mixed scripts.
 * Khmer content here is test text only; it is not lesson content.
 */
object KhmerSpecimen {
    val lines: List<String> = listOf(
        "ស្ត្រី ក្សត្រ ស្រ្តី",          // double coeng (subscript ta + ro)
        "ព្រះរាជាណាចក្រកម្ពុជា",        // kingdom of Cambodia: coeng ro, vowel signs
        "ឡើង ញ៉ាំ ប៉ុន្តែ គ្រឿង",          // above vowels + muusikatoan / triisap
        "សង្ឃ្រ ក្ខ ង្គ្រ",                 // stacked subscripts
        "ធម៌ កម្ពុជ ព្យញ្ជនៈ",              // robat, coeng below + vowel below
        "លេខ ០១២៣៤៥៦៧៨៩",              // Khmer digits
        "ខ្ញុំរៀនភាសាវៀតណាម: \"Xin chào, tôi tên là Dara.\"", // mixed run
    )
    val vietnamese: List<String> = listOf(
        "Ẫ Ỡ Ằ Ặ Ữ ẫ ỡ ằ ặ ữ ợ",
        "Người Việt học tiếng Khmer rất chăm chỉ.",
    )
}

/** All tokens and components on one scrollable screen, for previews and the device check (T3-02). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignSystemCatalog(modifier: Modifier = Modifier) {
    val c = CvTheme.colors
    var selected by remember { mutableStateOf(1) }
    var playing by remember { mutableStateOf(false) }
    var slow by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(CvSpacing.lg),
    ) {
        CvText("Typography · អក្សរ", role = CvTextRole.Headline, color = c.onBackground)
        CvTextRole.entries.forEach { role ->
            CvText("${role.name}: សួស្ដី Xin chào", role = role, color = c.onBackground)
        }
        CvText("Khmer specimen", role = CvTextRole.Title, color = c.onBackground)
        KhmerSpecimen.lines.forEach { CvText(it, role = CvTextRole.Title, color = c.onBackground) }
        KhmerSpecimen.vietnamese.forEach { CvText(it, role = CvTextRole.Title, color = c.onBackground) }

        CvText("Components · សមាសភាគ", role = CvTextRole.Headline, color = c.onBackground)
        CvButton("ចាប់ផ្ដើម · Bắt đầu", onClick = {}, modifier = Modifier.fillMaxWidth(), trailingIcon = CvIcons.ArrowForward)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            CvButton("Phụ", onClick = {}, variant = CvButtonVariant.Secondary)
            CvButton("Bỏ qua", onClick = {}, variant = CvButtonVariant.Tertiary)
            CvButton("Tắt", onClick = {}, enabled = false)
        }
        LessonCard("ការស្វាគមន៍", "Chào hỏi", LessonStatus.InProgress, onClick = {}, progress = 0.4f, meta = "5 phút · 12 từ")
        LessonCard("លេខ", "Số đếm", LessonStatus.Completed, onClick = {})
        LessonCard("ការទិញឥវ៉ាន់", "Mua sắm", LessonStatus.Locked, onClick = {})
        VocabCard(
            vi = "Xin chào", km = "សួស្ដី", pronunciationHint = "sin chao",
            exampleVi = "Xin chào, bạn khỏe không?", exampleKm = "សួស្ដី តើអ្នកសុខសប្បាយទេ?",
            onPlayAudio = {},
        )
        AudioPlayerControls(playing, slow, { playing = !playing }, { slow = !slow }, {}, Modifier.fillMaxWidth())
        listOf("Cảm ơn", "Xin lỗi", "Tạm biệt").forEachIndexed { i, t ->
            AnswerOption(t, if (i == selected) AnswerState.Selected else AnswerState.Idle, onClick = { selected = i })
        }
        AnswerOption("Cảm ơn", AnswerState.Correct, onClick = {})
        AnswerOption("Xin lỗi", AnswerState.Incorrect, onClick = {})
        FeedbackBanner(true, "ត្រឹមត្រូវ! · Chính xác!", actionText = CvLabels.CONTINUE, onAction = {})
        FeedbackBanner(false, "ជិតត្រូវហើយ · Gần đúng rồi", detail = "Đáp án: Cảm ơn")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            WordChip("Tôi", WordChipState.Idle, {})
            WordChip("tên", WordChipState.Selected, {})
            WordChip("là", WordChipState.Placed, {})
            WordChip("Dara", WordChipState.Correct, {})
            WordChip("chào", WordChipState.Incorrect, {})
        }
        DialogueBubble("Lan", "Bạn tên là gì?", textKm = "តើអ្នកឈ្មោះអ្វី?", onPlayAudio = {})
        DialogueBubble("Dara", "Tôi tên là Dara.", textKm = "ខ្ញុំឈ្មោះដារ៉ា។", fromLearner = true)
        CvProgressBar(0.65f)
        AdContainer { CvText("Ad slot", Modifier.padding(CvSpacing.lg), color = c.onAdContainer) }
    }
}

@Preview(name = "Light", widthDp = 380, heightDp = 2400)
@Composable
private fun CatalogLightPreview() = CamVietTheme(dark = false, reducedMotion = true) { DesignSystemCatalog() }

@Preview(name = "Dark", widthDp = 380, heightDp = 2400)
@Composable
private fun CatalogDarkPreview() = CamVietTheme(dark = true, reducedMotion = true) { DesignSystemCatalog() }

@Preview(name = "Font 200%", widthDp = 380, heightDp = 4000, fontScale = 2f)
@Composable
private fun CatalogLargeFontPreview() = CamVietTheme(dark = false, reducedMotion = true) { DesignSystemCatalog() }
