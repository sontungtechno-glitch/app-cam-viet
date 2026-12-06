package vn.camviet.feature.lesson

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
import vn.camviet.domain.learning.SpelledStep
import vn.camviet.domain.learning.SpelledWord
import vn.camviet.domain.learning.SpellingSource
import vn.camviet.domain.learning.StudySession
import vn.camviet.domain.learning.VocabCard

@OptIn(ExperimentalCoroutinesApi::class)
class SpellingViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
    @After fun reset() = Dispatchers.resetMain()

    private fun ref(id: String) = AudioRef.single(id, "pack_core", "audio/$id.opus", "x", 1, 500)
    private val word = SpelledWord("voc_000080", listOf(
        listOf(SpelledStep("a", "a", ref("s1")), SpelledStep("nh", "nhờ", ref("s2")), SpelledStep("anh", "anh", ref("s3"))),
        listOf(SpelledStep("tr", "trờ", ref("s4")), SpelledStep("ai", "ai", null), SpelledStep("trai", "trai", ref("s6"))),
    ), whole = SpelledStep("anh trai", "anh trai", ref("w")))
    private val cards = listOf(
        VocabCard("voc_000080", "anh trai", "បងប្រុស", null, "noun", ref("w")),
        VocabCard("voc_000081", "chị gái", "បងស្រី", null, "noun", null),
    )

    private class Repo(val cards: List<VocabCard>) : LearningRepository {
        override suspend fun catalog() = emptyList<LevelSection>()
        override suspend fun lesson(lessonId: String) = LessonContent(lessonId, "km", "vi", 1, cards)
        override suspend fun distractorPool(lessonId: String) = cards
        override suspend fun reviewPool(cards: List<VocabCard>) = this.cards
        override suspend fun nextLessonId(): String? = null
        override suspend fun homeStats(now: Long) = HomeStats(0, false, 0, 0, 0)
        override suspend fun dueCards(now: Long, limit: Int) = emptyList<VocabCard>()
        override suspend fun recordResult(result: SessionResult) = Unit
    }

    /** Each clip "ends" when the test advances time; the view model then waits its step timeout. */
    private class Player : AudioPlayer {
        override val state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
        val played = mutableListOf<Pair<String, PlayMode>>()
        override fun play(ref: AudioRef, mode: PlayMode): Boolean {
            played += ref.audioId to mode; state.value = PlaybackState.Playing(ref.audioId, mode); return true
        }
        override fun stop() { state.value = PlaybackState.Idle }
        override fun release() = Unit
    }

    private fun vm(player: Player) = StudyViewModel(Repo(cards), player, StudyMode.Lesson("les_a0_009"),
        spelling = SpellingSource { ids -> if ("voc_000080" in ids) mapOf("voc_000080" to word) else emptyMap() })

    private fun StudyViewModel.toCard(id: String) {
        while ((ui.value.phase as StudySession.Phase.Learn).let { (it.step as? vn.camviet.domain.learning.LearnStep.Card)?.card?.id != id }) nextStep()
    }

    @Test fun `only words with spelling get the button`() {
        val vm = vm(Player())
        assertEquals(setOf("voc_000080"), vm.ui.value.spelling.keys)
    }

    @Test fun `opening the panel plays nothing, Play reads every step in order`() {
        val player = Player()
        val vm = vm(player)
        vm.toCard("voc_000080")
        vm.toggleSpelling("voc_000080")
        assertEquals("voc_000080", vm.ui.value.spellingOpen)
        assertTrue(player.played.isEmpty())
        vm.playSpelling("voc_000080")
        scheduler.advanceUntilIdle()
        // The step without a clip ("ai") is shown but skipped.
        assertEquals(listOf("s1", "s2", "s3", "s4", "s6", "w"), player.played.map { it.first })
        assertNull(vm.ui.value.spellingStep)
    }

    @Test fun `tapping a step replays only that step, slow mode applies`() {
        val player = Player()
        val vm = vm(player)
        vm.toggleSlow()
        vm.playSpelling("voc_000080", from = 3, only = true)
        assertEquals(3, vm.ui.value.spellingStep)
        scheduler.advanceUntilIdle()
        assertEquals(listOf("s4" to PlayMode.SLOW), player.played)
    }

    @Test fun `Play while reading stops, and moving on closes the panel`() {
        val player = Player()
        val vm = vm(player)
        vm.toCard("voc_000080")
        vm.toggleSpelling("voc_000080")
        vm.playSpelling("voc_000080")
        assertEquals(0, vm.ui.value.spellingStep)
        vm.playSpelling("voc_000080")
        assertNull(vm.ui.value.spellingStep)
        assertEquals(PlaybackState.Idle, player.state.value)
        scheduler.advanceUntilIdle()
        assertEquals(listOf("s1"), player.played.map { it.first })
        vm.nextStep()
        assertNull(vm.ui.value.spellingOpen)
    }
}
