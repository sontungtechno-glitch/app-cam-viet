package vn.camviet.feature.lesson

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import vn.camviet.audio.AudioPlayer
import vn.camviet.audio.PlayMode
import vn.camviet.audio.PlaybackState
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.LessonContent
import vn.camviet.domain.learning.LevelSection
import vn.camviet.domain.learning.SessionResult
import vn.camviet.domain.learning.StudySession
import vn.camviet.domain.learning.VocabCard
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelTest {
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun reset() = Dispatchers.resetMain()

    private val audio = AudioRef.single("aud_vi_000001_v1", "pack_core", "audio/01/a.opus", "x", 1, 900)
    private val cards = listOf(
        VocabCard("voc_000001", "xin chào", "សួស្តី", null, "phrase", audio),
        VocabCard("voc_000002", "cảm ơn", "អរគុណ", null, "phrase", null),
        VocabCard("voc_000003", "tạm biệt", "លាហើយ", null, "phrase", null),
    )

    private class FakeRepo(val cards: List<VocabCard>, val due: List<VocabCard> = emptyList()) : LearningRepository {
        val saved = mutableListOf<SessionResult>()
        override suspend fun catalog() = emptyList<LevelSection>()
        override suspend fun lesson(lessonId: String) = if (lessonId == "les_a0_001") LessonContent(lessonId, "km", "vi", 1, cards) else null
        override suspend fun distractorPool(lessonId: String) = cards
        override suspend fun reviewPool(cards: List<VocabCard>) = this.cards
        override suspend fun nextLessonId(): String? = null
        override suspend fun homeStats(now: Long) = HomeStats(0, false, 0, 0, 0)
        override suspend fun dueCards(now: Long, limit: Int) = due
        override suspend fun recordResult(result: SessionResult) { saved += result }
    }

    private class FakePlayer : AudioPlayer {
        override val state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
        val played = mutableListOf<PlayMode>()
        var broken = false
        override fun play(ref: AudioRef, mode: PlayMode): Boolean {
            if (broken) { state.value = PlaybackState.Unavailable(ref.audioId); return false }
            played += mode; state.value = PlaybackState.Playing(ref.audioId, mode); return true
        }
        override fun stop() { state.value = PlaybackState.Idle }
        override fun release() = Unit
    }

    @Test fun `full lesson is saved exactly once`() {
        val repo = FakeRepo(cards); val player = FakePlayer()
        val vm = StudyViewModel(repo, player, StudyMode.Lesson("les_a0_001"), clock = { 42L }, random = Random(3))
        assertTrue(vm.ui.value.phase is StudySession.Phase.Learn)
        vm.play(audio); vm.play(audio, slow = true); vm.play(audio, repeat = true)
        assertEquals(listOf(PlayMode.NORMAL, PlayMode.SLOW, PlayMode.REPEAT), player.played)
        vm.startQuiz()
        while (true) {
            val p = vm.ui.value.phase
            if (p !is StudySession.Phase.Quiz) break
            p.question.audio?.let { vm.play(it) }
            vm.answer(p.question.correctOptionId!!); vm.next()
        }
        val ui = vm.ui.value
        assertTrue(ui.phase is StudySession.Phase.Done)
        assertTrue(ui.saved)
        assertEquals(1, repo.saved.size)
        assertEquals(100, repo.saved.single().scorePercent)
        vm.next() // no second save
        assertEquals(1, repo.saved.size)
    }

    @Test fun `broken clip is remembered and review with nothing due is empty`() {
        val player = FakePlayer().apply { broken = true }
        val vm = StudyViewModel(FakeRepo(cards), player, StudyMode.Lesson("les_a0_001"))
        vm.play(audio)
        assertEquals(setOf(audio.audioId), vm.ui.value.unavailableAudio)

        val review = StudyViewModel(FakeRepo(cards), FakePlayer(), StudyMode.Review)
        assertTrue(review.ui.value.empty)
        assertTrue(review.ui.value.review)
        val missing = StudyViewModel(FakeRepo(cards), FakePlayer(), StudyMode.Lesson("les_x"))
        assertTrue(missing.ui.value.empty)
    }

    @Test fun `review session has no learn phase`() {
        val vm = StudyViewModel(FakeRepo(cards, due = cards.take(2)), FakePlayer(), StudyMode.Review, random = Random(1))
        assertTrue(vm.ui.value.phase is StudySession.Phase.Quiz)
    }

    @Test fun `audio controls - play pause, session slow mode`() {
        val player = FakePlayer()
        val vm = StudyViewModel(FakeRepo(cards), player, StudyMode.Lesson("les_a0_001"))
        vm.togglePlay(audio)
        assertEquals(audio.audioId, vm.ui.value.playingAudioId)
        vm.togglePlay(audio) // pause
        assertEquals(null, vm.ui.value.playingAudioId)
        vm.toggleSlow()
        vm.play(audio)
        assertEquals(listOf(PlayMode.NORMAL, PlayMode.SLOW), player.played)
    }

    @Test fun `listening question - no auto-play, answer only after Play`() {
        var checked = 0
        // Every word has a clip, so the generator makes listening questions.
        val voiced = cards.mapIndexed { i, c -> c.copy(audio = AudioRef.single("aud_vi_00000${i + 1}_v1", "pack_core", "audio/01/$i.opus", "x", 1, 900)) }
        for (seed in 1..30) {
            val player = FakePlayer()
            val vm = StudyViewModel(FakeRepo(voiced), player, StudyMode.Lesson("les_a0_001"), random = Random(seed))
            vm.startQuiz()
            while (true) {
                val p = vm.ui.value.phase as? StudySession.Phase.Quiz ?: break
                val q = p.question
                if (q.kind.isListening && q.audio != null) {
                    assertTrue("nothing plays when the question opens", player.played.isEmpty())
                    assertTrue(vm.ui.value.mustListenFirst)
                    vm.answer(q.correctOptionId!!)
                    assertEquals(null, (vm.ui.value.phase as StudySession.Phase.Quiz).response)
                    vm.togglePlay(q.audio!!)
                    assertTrue(!vm.ui.value.mustListenFirst)
                    checked++
                } else q.audio?.let { vm.play(it) }
                player.played.clear()
                vm.answer(q.correctOptionId!!)
                assertTrue((vm.ui.value.phase as? StudySession.Phase.Quiz)?.answered != false)
                vm.next()
            }
        }
        assertTrue("a listening question was generated", checked > 0)
    }
}
