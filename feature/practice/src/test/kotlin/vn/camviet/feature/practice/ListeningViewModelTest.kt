package vn.camviet.feature.practice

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
import vn.camviet.domain.practice.AchievementFacts
import vn.camviet.domain.practice.Badge
import vn.camviet.domain.practice.ListenItem
import vn.camviet.domain.practice.ListenMode
import vn.camviet.domain.practice.ListenQuestion
import vn.camviet.domain.practice.ListeningPool
import vn.camviet.domain.practice.PracticeRepository
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class ListeningViewModelTest {
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun reset() = Dispatchers.resetMain()

    private fun clip(id: String) = AudioRef.single(id, "pack_core", "audio/$id.opus", "x", 1, 700)
    private val words = listOf("ba", "bà", "bá", "cá", "mẹ", "mũ", "nhà", "phở", "cơm", "sữa", "đi", "ngủ")
        .mapIndexed { i, w -> ListenItem("w$i", ListenItem.Kind.WORD, w, "km$i", clip("a$i")) }

    private class FakeRepo(val pool: ListeningPool) : PracticeRepository {
        val recorded = mutableListOf<Pair<Int, Int>>()
        val badges = mutableMapOf<String, Long>()
        override suspend fun listeningPool() = pool
        override suspend fun audio(ids: Set<String>) = emptyMap<String, AudioRef>()
        override suspend fun contextTrack() = "all"
        override suspend fun recordListening(total: Int, correct: Int, at: Long) { recorded += total to correct }
        override suspend fun markSituationOpened(situationId: String) = Unit
        override suspend fun achievementFacts(now: Long) =
            AchievementFacts(listeningSessions = recorded.size, perfectListening = recorded.count { it.first == it.second })
        override suspend fun earnedBadges() = badges.toMap()
        override suspend fun saveBadges(earned: Map<String, Long>) { badges += earned }
    }

    private class FakePlayer : AudioPlayer {
        override val state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
        val played = mutableListOf<String>()
        override fun play(ref: AudioRef, mode: PlayMode): Boolean { played += ref.audioId; state.value = PlaybackState.Playing(ref.audioId, mode); return true }
        override fun stop() { state.value = PlaybackState.Idle }
        override fun release() = Unit
    }

    @Test fun perfectDrillIsSavedAndEarnsABadge() {
        val repo = FakeRepo(ListeningPool(words, emptyList(), fromStudiedLessons = false))
        val player = FakePlayer()
        val vm = ListeningViewModel(repo, player, clock = { 1_000L }, random = Random(4))
        assertTrue(vm.canStart(ListenMode.WORDS))
        vm.start(ListenMode.WORDS)
        var n = 0
        while (true) {
            val d = vm.ui.value.screen as? ListenScreen.Drill ?: break
            val q = d.question
            vm.play(q.item.audio)
            vm.answer(if (q.type == ListenQuestion.Type.ORDER_WORDS) q.item.vi else q.correctId!!)
            assertEquals(true, (vm.ui.value.screen as ListenScreen.Drill).correct)
            vm.next(); n++
        }
        assertEquals(10, n)
        val r = vm.ui.value.screen as ListenScreen.Result
        assertEquals(10, r.correct)
        assertTrue(r.saved)
        assertEquals(listOf(10 to 10), repo.recorded)
        assertTrue(Badge.SHARP_EARS in r.newBadges)
        // Each answer replays the clip.
        assertTrue(player.played.size >= 10)
    }

    @Test fun nothingPlaysByItselfAndAnswersWaitForPlay() {
        val player = FakePlayer()
        val vm = ListeningViewModel(FakeRepo(ListeningPool(words, emptyList(), fromStudiedLessons = false)), player, random = Random(4))
        vm.start(ListenMode.WORDS)
        val d = vm.ui.value.screen as ListenScreen.Drill
        assertTrue("no clip starts when the question opens", player.played.isEmpty())
        val answer = if (d.question.type == ListenQuestion.Type.ORDER_WORDS) d.question.item.vi else d.question.correctId!!
        vm.answer(answer)
        assertEquals(null, (vm.ui.value.screen as ListenScreen.Drill).response)
        vm.play(d.question.item.audio)
        assertTrue((vm.ui.value.screen as ListenScreen.Drill).listened)
        vm.answer(answer)
        assertEquals(true, (vm.ui.value.screen as ListenScreen.Drill).correct)
        vm.next()
        val second = vm.ui.value.screen as ListenScreen.Drill
        assertTrue("the next question must be played again", !second.listened)
        assertEquals(listOf(d.question.item.audio.audioId, d.question.item.audio.audioId), player.played)
    }

    @Test fun unplayableClipDoesNotBlockTheAnswer() {
        val player = object : AudioPlayer {
            override val state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
            override fun play(ref: AudioRef, mode: PlayMode): Boolean { state.value = PlaybackState.Unavailable(ref.audioId); return false }
            override fun stop() = Unit
            override fun release() = Unit
        }
        val vm = ListeningViewModel(FakeRepo(ListeningPool(words, emptyList(), fromStudiedLessons = false)), player, random = Random(4))
        vm.start(ListenMode.WORDS)
        val d = vm.ui.value.screen as ListenScreen.Drill
        vm.play(d.question.item.audio)
        vm.answer(if (d.question.type == ListenQuestion.Type.ORDER_WORDS) d.question.item.vi else d.question.correctId!!)
        assertEquals(true, (vm.ui.value.screen as ListenScreen.Drill).correct)
    }

    @Test fun sentencesNeedEnoughClips() {
        val vm = ListeningViewModel(FakeRepo(ListeningPool(words, emptyList(), true)), FakePlayer())
        assertTrue(!vm.canStart(ListenMode.SENTENCES))
        vm.start(ListenMode.SENTENCES)
        assertEquals(ListenScreen.Hub, vm.ui.value.screen)
    }
}
