package vn.camviet.feature.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.AnswerOption
import vn.camviet.designsystem.AnswerState
import vn.camviet.designsystem.AssetImage
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvConfetti
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvLabels
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvShapes
import vn.camviet.designsystem.CvSizes
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.designsystem.FeedbackBanner
import vn.camviet.designsystem.WordChip
import vn.camviet.designsystem.WordChipState
import vn.camviet.domain.practice.Badge
import vn.camviet.domain.practice.ListenDialogue
import vn.camviet.domain.practice.ListenMode
import vn.camviet.domain.practice.ListenQuestion

/** Khmer wording is a draft for the native-speaker review (T2-02). */
internal object ListenLabels {
    const val titleVi = "Luyện nghe"
    const val titleKm = "ហាត់ស្ដាប់"
    fun prompt(t: ListenQuestion.Type): Pair<String, String> = when (t) {
        ListenQuestion.Type.PICK_WORD -> "Bạn nghe thấy từ nào?" to "តើអ្នកឮពាក្យណា?"
        ListenQuestion.Type.PICK_PICTURE -> "Chọn hình đúng với từ bạn nghe" to "ជ្រើសរូបភាពដែលត្រូវនឹងពាក្យដែលអ្នកឮ"
        ListenQuestion.Type.PICK_MEANING -> "Câu bạn nghe có nghĩa là gì?" to "តើអ្វីដែលអ្នកឮមានន័យថាអ្វី?"
        ListenQuestion.Type.ORDER_WORDS -> "Nghe rồi xếp lại câu" to "ស្ដាប់ ហើយរៀបប្រយោគឡើងវិញ"
    }
    fun scenario(s: String): String = when (s) {
        "school" -> "Ở trường · នៅសាលា"
        "work" -> "Nơi làm việc · កន្លែងធ្វើការ"
        "market" -> "Ở chợ · នៅផ្សារ"
        "family" -> "Gia đình · គ្រួសារ"
        "service" -> "Khi cần giúp · ពេលត្រូវការជំនួយ"
        else -> "Hội thoại · ការសន្ទនា"
    }
    fun scenarioIcon(s: String) = when (s) {
        "school" -> PracticeIcons.School
        "work" -> PracticeIcons.Briefcase
        "market" -> PracticeIcons.Basket
        "family" -> PracticeIcons.Heart
        else -> CvIcons.Chat
    }
}

/** Listening practice: drills (words, sentences, mixed) and whole dialogues. No ads, no network. */
@Composable
fun ListeningScreen(vm: ListeningViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.screen !is ListenScreen.Hub) { vm.backToHub() }
    Box(Modifier.fillMaxSize().background(CvTheme.colors.background)) {
        when {
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            ui.error != null -> CvText("Chưa mở được bài nghe · មិនអាចបើកបាន (${ui.error})", Modifier.padding(CvSpacing.lg))
            else -> when (val s = ui.screen) {
                ListenScreen.Hub -> ListenHub(ui, vm, onBack)
                is ListenScreen.Drill -> DrillView(s, ui, vm)
                is ListenScreen.Result -> ResultView(s, vm)
                is ListenScreen.Dialogue -> DialogueView(s, ui, vm)
            }
        }
    }
}

// ---------------------------------------------------------------- hub

@Composable
private fun ListenHub(ui: ListeningUi, vm: ListeningViewModel, onBack: () -> Unit) {
    val pool = ui.pool
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") { PageHeader(ListenLabels.titleVi, ListenLabels.titleKm, onBack) }
        item(key = "banner") { ListenBanner(fromStudied = pool?.fromStudiedLessons == true, words = ui.wordCount, sentences = ui.sentenceCount) }
        item(key = "modes.title") { SectionLabel("Chọn bài nghe", "ជ្រើសលំហាត់ស្ដាប់") }
        item(key = "modes") {
            Column(Modifier.padding(horizontal = CvSpacing.screen), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeCard(PracticeIcons.Ear, "teal", "Nghe từ", "ស្ដាប់ពាក្យ", "Phân biệt thanh điệu: ba, bà, bá…",
                    vm.canStart(ListenMode.WORDS)) { vm.start(ListenMode.WORDS) }
                ModeCard(CvIcons.Chat, "indigo", "Nghe câu", "ស្ដាប់ប្រយោគ", "Hiểu nghĩa câu, xếp lại câu · យល់ន័យ និងរៀបប្រយោគ",
                    vm.canStart(ListenMode.SENTENCES)) { vm.start(ListenMode.SENTENCES) }
                ModeCard(CvIcons.Spark, "gold", "Nghe tổng hợp", "ស្ដាប់ចម្រុះ", "Cả từ và câu, 10 câu hỏi · ពាក្យ និងប្រយោគ",
                    vm.canStart(ListenMode.MIXED)) { vm.start(ListenMode.MIXED) }
            }
        }
        val dialogues = pool?.dialogues.orEmpty()
        if (dialogues.isNotEmpty()) {
            item(key = "dlg.title") { SectionLabel("Nghe hội thoại", "ស្ដាប់ការសន្ទនា") }
            items(dialogues, key = { "dlg_" + it.id }) { d -> DialogueCard(d) { vm.openDialogue(d) } }
        }
    }
}

@Composable
private fun SectionLabel(vi: String, km: String) {
    Row(Modifier.fillMaxWidth().padding(start = CvSpacing.screen, end = CvSpacing.screen, top = 26.dp, bottom = CvSpacing.md),
        verticalAlignment = Alignment.CenterVertically) {
        CvText(vi, role = CvTextRole.Title)
        CvText(km, Modifier.padding(start = CvSpacing.sm).weight(1f), role = CvTextRole.Caption, color = CvTheme.colors.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun ListenBanner(fromStudied: Boolean, words: Int, sentences: Int) {
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.padding(horizontal = CvSpacing.screen).fillMaxWidth().clip(shape)
        .background(Brush.horizontalGradient(0f to Color(0xFFD2EEEA), 0.5f to Color(0xFFE6F3EE), 1f to Color(0xFFFAF4E4)))) {
        Icon(PracticeIcons.Headphones, null, tint = CvPalette.Teal40.copy(alpha = 0.16f),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(132.dp))
        Column(Modifier.padding(18.dp).fillMaxWidth(0.78f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CvText("Nghe kỹ, chọn đáp án đúng", role = CvTextRole.Title, color = CvPalette.Ink)
            CvText("ស្ដាប់ឲ្យបានច្បាស់ ហើយជ្រើសចម្លើយត្រឹមត្រូវ", role = CvTextRole.Caption, color = CvPalette.Slate60)
            Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), modifier = Modifier.padding(top = 6.dp)) {
                BannerChip(if (fromStudied) "Từ bài đã học" else "Cả khóa học")
                BannerChip("$words từ · $sentences câu")
            }
        }
    }
}

@Composable
private fun BannerChip(text: String) {
    CvText(text, Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.92f)).padding(horizontal = 10.dp, vertical = 5.dp),
        role = CvTextRole.Label, color = CvPalette.Ink, maxLines = 1)
}

@Composable
private fun ModeCard(icon: androidx.compose.ui.graphics.vector.ImageVector, toneKey: String, vi: String, km: String, detail: String, enabled: Boolean, onClick: () -> Unit) {
    val c = CvTheme.colors
    val t = tone(toneKey)
    PracticeCard(onClick = if (enabled) onClick else null) {
        Row(Modifier.padding(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(icon, t.bg, t.fg)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CvText(vi, role = CvTextRole.BodyStrong)
                    CvText(km, Modifier.padding(start = CvSpacing.sm), role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
                }
                CvText(if (enabled) detail else "Cần học thêm bài để mở · ត្រូវរៀនបន្ថែម", role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 2)
            }
            if (enabled) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(c.primary), Alignment.Center) {
                    Icon(CvIcons.Play, null, tint = c.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun DialogueCard(d: ListenDialogue, onClick: () -> Unit) {
    val c = CvTheme.colors
    PracticeCard(Modifier.padding(horizontal = CvSpacing.screen, vertical = 5.dp), onClick = onClick, radius = 20.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            IconTile(ListenLabels.scenarioIcon(d.scenario), c.primaryContainer, c.onPrimaryContainer, size = 44.dp, iconSize = 22.dp, radius = 14.dp)
            Column(Modifier.weight(1f)) {
                CvText(d.lessonTitleVi, role = CvTextRole.BodyStrong, maxLines = 1)
                CvText("${ListenLabels.scenario(d.scenario)} · ${d.lines.size} câu", role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
            }
            Icon(PracticeIcons.Headphones, null, tint = c.primary, modifier = Modifier.size(CvSizes.icon))
        }
    }
}

// ---------------------------------------------------------------- drill

@Composable
private fun DrillView(d: ListenScreen.Drill, ui: ListeningUi, vm: ListeningViewModel) {
    val c = CvTheme.colors
    val q = d.question
    val audio = q.item.audio
    val available = audio.audioId !in ui.unavailableAudio
    // Nothing plays until the learner presses Play; the answers open after that.
    val locked = !d.listened && available && d.response == null
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = CvSpacing.xl)) {
        Row(Modifier.fillMaxWidth().padding(start = CvSpacing.sm, end = CvSpacing.screen, top = CvSpacing.md),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            RoundButton(CvIcons.Cross, "Thoát · ចាកចេញ", vm::backToHub, filled = false)
            CvProgressBar((d.index + if (d.response != null) 1 else 0).toFloat() / d.total, Modifier.weight(1f))
            CvText("${d.index + 1}/${d.total}", role = CvTextRole.Label, color = c.onSurfaceVariant)
        }
        val (pVi, pKm) = ListenLabels.prompt(q.type)
        Column(Modifier.padding(horizontal = CvSpacing.screen).padding(top = CvSpacing.lg)) {
            CvText(pVi, role = CvTextRole.Title)
            CvText(pKm, role = CvTextRole.Caption, color = c.onSurfaceVariant)
        }
        // Big play button and the slow replay.
        Row(Modifier.fillMaxWidth().padding(vertical = CvSpacing.xl), horizontalArrangement = Arrangement.spacedBy(CvSpacing.xl, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            val playing = ui.playingAudioId == audio.audioId
            Box(Modifier.size(104.dp).clip(CircleShape).background(c.primaryContainer).padding(10.dp).clip(CircleShape).background(c.primary)
                .clickable(role = Role.Button) { vm.play(audio) }
                .semantics { contentDescription = CvLabels.REPLAY; stateDescription = if (playing) CvLabels.PLAY else "" }, Alignment.Center) {
                Icon(if (playing) PracticeIcons.Headphones else CvIcons.Speaker, null, tint = c.onPrimary, modifier = Modifier.size(40.dp))
            }
            RoundButton(PracticeIcons.Turtle, CvLabels.SLOW, { vm.play(audio, slow = true) }, size = 56.dp,
                bg = c.accentContainer, fg = c.onAccentContainer)
        }
        if (locked) {
            CvText("Bấm loa để nghe trước, rồi chọn đáp án · ចុចដើម្បីស្តាប់មុនសិន រួចជ្រើសចម្លើយ",
                Modifier.fillMaxWidth().padding(horizontal = CvSpacing.screen).padding(bottom = CvSpacing.sm),
                role = CvTextRole.Caption, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (!available) {
            CvText("Chưa phát được âm thanh. Đây là câu: ${q.item.vi} · មិនអាចចាក់សំឡេងបានទេ", Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.sm),
                role = CvTextRole.Caption, color = c.error)
        }
        Column(Modifier.padding(horizontal = CvSpacing.screen), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (q.type) {
                ListenQuestion.Type.PICK_PICTURE -> PictureOptions(d, locked, vm::answer)
                ListenQuestion.Type.ORDER_WORDS -> OrderWords(d, locked, vm::answer)
                else -> q.options.forEach { o ->
                    AnswerOption(o.text, if (locked) AnswerState.Disabled else optionState(d, o.id), onClick = { if (!locked) vm.answer(o.id) })
                }
            }
        }
        if (d.correct != null) {
            val last = d.index == d.total - 1
            FeedbackBanner(
                correct = d.correct,
                title = if (d.correct) "Đúng rồi! · ត្រឹមត្រូវ!" else "Gần đúng rồi · ជិតត្រូវហើយ",
                detail = "${q.item.vi}\n${q.item.km}",
                actionText = if (last) "Xem kết quả · មើលលទ្ធផល" else "Tiếp · បន្ទាប់",
                onAction = vm::next,
                modifier = Modifier.padding(horizontal = CvSpacing.screen).padding(top = CvSpacing.lg),
            )
        }
    }
}

private fun optionState(d: ListenScreen.Drill, id: String): AnswerState = when {
    d.response == null -> AnswerState.Idle
    id == d.question.correctId -> AnswerState.Correct
    id == d.response -> AnswerState.Incorrect
    else -> AnswerState.Disabled
}

@Composable
private fun PictureOptions(d: ListenScreen.Drill, locked: Boolean, onAnswer: (String) -> Unit) {
    val c = CvTheme.colors
    d.question.options.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { o ->
                val state = optionState(d, o.id)
                val stroke = when (state) {
                    AnswerState.Correct -> c.success
                    AnswerState.Incorrect -> c.error
                    else -> c.outlineVariant
                }
                val shape = RoundedCornerShape(20.dp)
                Column(Modifier.weight(1f).clip(shape).background(c.surface)
                    .border(if (state == AnswerState.Correct || state == AnswerState.Incorrect) 3.dp else 1.dp, stroke, shape)
                    .clickable(enabled = d.response == null && !locked, role = Role.Button) { onAnswer(o.id) }
                    .semantics { contentDescription = if (d.response == null) "Hình ${d.question.options.indexOf(o) + 1}" else o.text }
                    .padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFAF4E4))) {
                        o.image?.let { AssetImage(it.path, null, Modifier.fillMaxSize(), ContentScale.Crop) }
                        if (state == AnswerState.Correct || state == AnswerState.Incorrect) {
                            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(28.dp).clip(CircleShape)
                                .background(if (state == AnswerState.Correct) c.success else c.error), Alignment.Center) {
                                Icon(if (state == AnswerState.Correct) CvIcons.Check else CvIcons.Cross, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    // The word appears only after answering (it would give the answer away).
                    CvText(if (d.response != null) o.text else " ", Modifier.padding(top = 6.dp).heightIn(min = 22.dp),
                        role = CvTextRole.BodyStrong, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderWords(d: ListenScreen.Drill, locked: Boolean, onAnswer: (String) -> Unit) {
    val c = CvTheme.colors
    val tokens = d.question.tokens
    val picked = remember(d.index, d.question.item.id) { mutableStateListOf<Int>() }
    val answered = d.response != null
    // Answer line.
    Box(Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(18.dp)).background(c.surface)
        .border(1.dp, when (d.correct) { true -> c.success; false -> c.error; null -> c.outlineVariant }, RoundedCornerShape(18.dp))
        .padding(10.dp)) {
        if (picked.isEmpty()) CvText("Chạm vào từ theo thứ tự bạn nghe · ចុចពាក្យតាមលំដាប់ដែលអ្នកឮ", Modifier.align(Alignment.CenterStart),
            role = CvTextRole.Caption, color = c.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            picked.forEachIndexed { pos, i ->
                WordChip(tokens[i], when (d.correct) { true -> WordChipState.Correct; false -> WordChipState.Incorrect; null -> WordChipState.Selected },
                    onClick = { if (!answered) picked.removeAt(pos) })
            }
        }
    }
    FlowRow(Modifier.padding(top = CvSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        tokens.forEachIndexed { i, t ->
            WordChip(t, if (i in picked) WordChipState.Placed else WordChipState.Idle, onClick = { if (!answered && i !in picked) picked.add(i) })
        }
    }
    if (!answered) {
        CvButton("Kiểm tra · ពិនិត្យ", onClick = { onAnswer(picked.joinToString(" ") { tokens[it] }) },
            modifier = Modifier.fillMaxWidth().padding(top = CvSpacing.sm), enabled = picked.size == tokens.size && !locked)
    }
}

// ---------------------------------------------------------------- result

@Composable
private fun ResultView(r: ListenScreen.Result, vm: ListeningViewModel) {
    val c = CvTheme.colors
    val pct = if (r.total == 0) 0 else r.correct * 100 / r.total
    val (vi, km) = when {
        pct == 100 -> "Tuyệt vời! Đúng hết!" to "អស្ចារ្យ! ត្រូវទាំងអស់!"
        pct >= 70 -> "Giỏi lắm! Tai bạn tốt lắm." to "ពូកែណាស់! ត្រចៀកអ្នកល្អណាស់។"
        else -> "Cố lên! Nghe thêm vài lượt nhé." to "ព្យាយាមទៀត! ស្ដាប់ច្រើនដងទៀតណា។"
    }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(CvSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
        Spacer(Modifier.height(CvSpacing.xl))
        Box(Modifier.size(168.dp).clip(CircleShape).background(c.primaryContainer), Alignment.Center) {
            Box(Modifier.size(132.dp).clip(CircleShape).background(c.surface), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CvText("${r.correct}/${r.total}", role = CvTextRole.Display, color = c.primary)
                    CvText("câu đúng · ត្រូវ", role = CvTextRole.Caption, color = c.onSurfaceVariant)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CvText(vi, role = CvTextRole.Headline, textAlign = TextAlign.Center)
            CvText(km, role = CvTextRole.Body, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        r.newBadges.forEach { NewBadgeCard(it) }
        CvButton("Luyện tiếp · ហាត់បន្ត", onClick = { vm.start(r.mode) }, modifier = Modifier.fillMaxWidth(), leadingIcon = CvIcons.Replay)
        CvButton("Xong · រួចរាល់", onClick = vm::backToHub, modifier = Modifier.fillMaxWidth(), variant = CvButtonVariant.Secondary)
    }
    // Celebrate a good score or a new badge (nothing is drawn when animations are off).
    if (pct >= 70 || r.newBadges.isNotEmpty()) CvConfetti(Modifier.fillMaxSize(), seed = r.correct + r.total)
    }
}

/** "New badge" card, shown after the session that earned it. */
@Composable
internal fun NewBadgeCard(b: Badge) {
    val c = CvTheme.colors
    PracticeCard(color = c.accentContainer) {
        Row(Modifier.padding(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BadgeMedal(b, earned = true, size = 56.dp)
            Column(Modifier.weight(1f)) {
                CvText("Huy hiệu mới! · មេដាយថ្មី!", role = CvTextRole.Caption, color = c.onAccentContainer)
                CvText(b.vi, role = CvTextRole.Title, color = c.onAccentContainer)
                CvText(b.ruleVi + " · " + b.ruleKm, role = CvTextRole.Caption, color = c.onAccentContainer)
            }
        }
    }
}

// ---------------------------------------------------------------- dialogue

@Composable
private fun DialogueView(s: ListenScreen.Dialogue, ui: ListeningUi, vm: ListeningViewModel) {
    val c = CvTheme.colors
    val d = s.dialogue
    val speakers = d.lines.map { it.speaker }.distinct()
    Column(Modifier.fillMaxSize()) {
        PageHeader(d.lessonTitleVi, ListenLabels.scenario(d.scenario), onBack = vm::backToHub) {
            RoundButton(if (s.showText) PracticeIcons.EyeOff else PracticeIcons.Eye,
                if (s.showText) "Ẩn chữ · លាក់អក្សរ" else "Hiện chữ · បង្ហាញអក្សរ", vm::toggleText, filled = false)
        }
        CvText(if (s.showText) "Mẹo: ẩn chữ để luyện tai. · គន្លឹះ៖ លាក់អក្សរដើម្បីហាត់ត្រចៀក។" else "Đang ẩn chữ: chỉ nghe thôi nhé! · កំពុងលាក់អក្សរ",
            Modifier.padding(horizontal = CvSpacing.screen), role = CvTextRole.Caption, color = c.onSurfaceVariant)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(CvSpacing.screen), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            d.image?.let { img ->
                item(key = "scene") {
                    AssetImage(img.path, img.altKm.ifEmpty { img.altVi },
                        Modifier.fillMaxWidth().aspectRatio(640f / 478f).clip(RoundedCornerShape(24.dp)), ContentScale.Crop)
                }
            }
            items(d.lines.size) { i ->
                val line = d.lines[i]
                val right = speakers.indexOf(line.speaker) % 2 == 1
                val playing = line.audio != null && ui.playingAudioId == line.audio!!.audioId
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (right) Arrangement.End else Arrangement.Start) {
                    val shape = RoundedCornerShape(20.dp, 20.dp, if (right) 6.dp else 20.dp, if (right) 20.dp else 6.dp)
                    Row(Modifier.fillMaxWidth(0.86f).clip(shape).background(if (right) c.primaryContainer else c.surface)
                        .border(if (playing) 2.dp else 0.dp, if (playing) c.accent else Color.Transparent, shape)
                        .clickable(enabled = line.audio != null, role = Role.Button) { line.audio?.let { vm.play(it) } }
                        .padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CvText(line.speaker, role = CvTextRole.Caption, color = if (right) c.onPrimaryContainer else c.secondary)
                            if (s.showText) {
                                CvText(line.vi, role = CvTextRole.BodyStrong, color = if (right) c.onPrimaryContainer else c.onSurface)
                                CvText(line.km, role = CvTextRole.Caption, color = if (right) c.onPrimaryContainer else c.onSurfaceVariant)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                                    repeat(5) { Box(Modifier.size(width = (18 + (it * 7 + i * 5) % 22).dp, height = 10.dp).clip(CvShapes.pill).background(c.outlineVariant)) }
                                }
                            }
                        }
                        if (line.audio != null) Icon(if (playing) PracticeIcons.Headphones else CvIcons.Speaker, CvLabels.PLAY_AUDIO,
                            tint = if (right) c.onPrimaryContainer else c.primary, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        CvButton(if (s.autoPlaying) "Dừng · ឈប់" else "Nghe cả bài · ស្ដាប់ទាំងមូល", onClick = vm::playWholeDialogue,
            modifier = Modifier.fillMaxWidth().padding(CvSpacing.screen), leadingIcon = if (s.autoPlaying) CvIcons.Pause else CvIcons.Play)
    }
}
