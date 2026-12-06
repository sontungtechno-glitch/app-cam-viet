package vn.camviet.contentbuilder

import com.charleskorn.kaml.YamlList
import com.charleskorn.kaml.YamlNode
import com.charleskorn.kaml.YamlScalar
import vn.camviet.domain.content.QuestionPayload
import vn.camviet.domain.content.QuestionTypes

/** An extended lesson block with the unit file it came from. */
data class ExtLesson(val unitId: String, val review: ExtReview, val src: ExtLessonSrc)

/** Every audio_id referenced by an extended lesson. */
fun ExtLessonSrc.audioRefs(): List<String> =
    knowledgePoints.flatMap { kp -> kp.variants.mapNotNull { it.audio } } +
        dialogues.flatMap { d -> d.lines.mapNotNull { it.audio } } +
        questions.mapNotNull { it.audio }

fun ExtLessonSrc.imageRefs(): List<String> =
    knowledgePoints.flatMap { kp -> kp.variants.mapNotNull { it.image } } +
        dialogues.mapNotNull { it.image } +
        questions.mapNotNull { it.image } + questions.flatMap { q -> q.options.mapNotNull { it.image } }

/** answer: [a, b] (option ids) or "text". */
fun YamlNode?.answerIds(): List<String> = (this as? YamlList)?.items?.mapNotNull { (it as? YamlScalar)?.content }.orEmpty()
fun YamlNode?.answerText(): String? = (this as? YamlScalar)?.content

fun QuestionSrc.payload(): QuestionPayload = when (type) {
    QuestionTypes.MCQ, QuestionTypes.LISTEN_CHOOSE ->
        QuestionPayload(options = options.map { QuestionPayload.Option(it.id, it.text, it.image) }, answerIds = answer.answerIds())
    QuestionTypes.MATCH -> QuestionPayload(pairs = pairs.map { QuestionPayload.MatchPair(it.left, it.right) })
    QuestionTypes.ORDER_WORDS -> QuestionPayload(tokens = tokens, answerText = answer.answerText())
    else -> QuestionPayload(answerText = answer.answerText())
}

/** Whitespace-separated words, for order_words: tokens must be exactly the words of the answer. */
private fun words(s: String) = s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

/**
 * Checks of CONTENT_SCHEMA §8–9 for one extended lesson. Returns messages; [devTolerated]
 * messages are references to audio/images that the Audio Factory or illustrators have not delivered yet.
 */
fun validateExtended(
    ext: ExtLesson,
    lessonUnit: String?,
    audio: Map<String, AudioRow>,
    imageIds: Set<String>,
    problem: (String, Boolean) -> Unit,
    checkText: (String, String) -> Unit,
    id: (String, Regex, String) -> Unit,
) {
    val l = ext.src
    val owner = "extended/${ext.unitId}:${l.lesson}"
    when {
        lessonUnit == null -> problem("$owner: lesson ${l.lesson} not found in units/ (or not selected)", false)
        lessonUnit != ext.unitId -> problem("$owner: lesson belongs to $lessonUnit, not ${ext.unitId}", false)
    }
    if (l.objectivesVi.size != l.objectivesKm.size) problem("$owner: objectives_vi and objectives_km differ in length", false)
    (l.objectivesVi + l.objectivesKm).forEach { checkText(owner, it) }

    fun track(o: String, t: String) { if (t !in CONTEXT_TRACKS) problem("$o: context_track $t", false) }
    fun audioRef(o: String, a: String?) {
        a ?: return
        val row = audio[a]
        if (row == null) problem("$o: audio $a not in audio_registry.csv", true)
        else if (row.reviewStatus != "approved") problem("$a: audio review_status=${row.reviewStatus}", true)
    }
    fun imageRef(o: String, i: String?) { if (i != null && i !in imageIds) problem("$o: image $i not in image_registry.csv", true) }

    for (kp in l.knowledgePoints) {
        id(kp.id, Ids.knowledgePoint, "knowledge point")
        if (kp.type !in KP_TYPES) problem("${kp.id}: type ${kp.type} (one of $KP_TYPES)", false)
        if (kp.variants.isEmpty()) problem("${kp.id}: no examples (variants)", false)
        checkText(kp.id, kp.explanationVi); checkText(kp.id, kp.explanationKm)
        kp.variants.forEach { v ->
            track(kp.id, v.contextTrack); audioRef(kp.id, v.audio); imageRef(kp.id, v.image)
            checkText(kp.id, v.exampleVi); checkText(kp.id, v.exampleKm)
        }
    }
    for (d in l.dialogues) {
        id(d.id, Ids.dialogue, "dialogue")
        if (d.scenario !in SCENARIOS) problem("${d.id}: scenario ${d.scenario} (one of $SCENARIOS)", false)
        track(d.id, d.contextTrack); imageRef(d.id, d.image)
        if (d.lines.size < 2) problem("${d.id}: a dialogue needs at least 2 lines", false)
        d.lines.forEach { ln -> audioRef(d.id, ln.audio); checkText(d.id, ln.textVi); checkText(d.id, ln.textKm); checkText(d.id, ln.speaker) }
    }
    for (q in l.questions) {
        id(q.id, Ids.question, "question")
        track(q.id, q.contextTrack)
        if (q.difficulty !in 1..5) problem("${q.id}: difficulty ${q.difficulty} not in 1..5", false)
        if (q.promptKm == null && q.promptVi == null) problem("${q.id}: prompt_km or prompt_vi required", false)
        listOfNotNull(q.promptKm, q.promptVi, q.explanationKm, q.explanationVi).forEach { checkText(q.id, it) }
        audioRef(q.id, q.audio); imageRef(q.id, q.image)
        when (q.type) {
            QuestionTypes.MCQ, QuestionTypes.LISTEN_CHOOSE -> {
                if (q.options.size < 2) problem("${q.id}: needs at least 2 options", false)
                if (q.options.map { it.id }.toSet().size != q.options.size) problem("${q.id}: duplicate option id", false)
                if (q.options.map { it.text.trim().lowercase() }.toSet().size != q.options.size) problem("${q.id}: two options have the same text", false)
                val ans = q.answer.answerIds()
                if (ans.size != 1) problem("${q.id}: answer must be a list with exactly one option id", false)
                ans.filter { a -> q.options.none { it.id == a } }.forEach { problem("${q.id}: answer $it is not an option", false) }
                if (q.type == QuestionTypes.LISTEN_CHOOSE && q.audio == null) problem("${q.id}: listen_choose needs audio", false)
                q.options.forEach { o -> checkText(q.id, o.text); imageRef(q.id, o.image) }
            }
            QuestionTypes.MATCH -> {
                if (q.pairs.size < 2) problem("${q.id}: match needs at least 2 pairs", false)
                if (q.pairs.map { it.left }.toSet().size != q.pairs.size || q.pairs.map { it.right }.toSet().size != q.pairs.size) {
                    problem("${q.id}: match pairs must have distinct left and right sides", false)
                }
                q.pairs.forEach { checkText(q.id, it.left); checkText(q.id, it.right) }
            }
            QuestionTypes.ORDER_WORDS -> {
                val ans = q.answer.answerText()
                if (ans.isNullOrBlank()) problem("${q.id}: order_words needs the answer sentence", false)
                else if (q.tokens.flatMap(::words).sorted() != words(ans).sorted()) problem("${q.id}: tokens ${q.tokens} do not make the answer '$ans'", false)
                if (q.tokens.size < 2) problem("${q.id}: order_words needs at least 2 tokens", false)
            }
            QuestionTypes.FILL_BLANK -> {
                if (q.promptVi?.contains("____") != true) problem("${q.id}: fill_blank prompt_vi must contain ____", false)
                if (q.answer.answerText().isNullOrBlank()) problem("${q.id}: fill_blank needs an answer string", false)
            }
            else -> problem("${q.id}: unknown question type ${q.type} (one of ${QuestionTypes.ALL})", false)
        }
    }
}
