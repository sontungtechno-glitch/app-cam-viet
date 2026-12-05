package vn.camviet.feature.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import vn.camviet.domain.learning.ContextPreference

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun reset() = Dispatchers.resetMain()

    @Test fun `select saves and the state follows the store`() {
        val stored = MutableStateFlow(ContextPreference.ALL)
        val vm = SettingsViewModel(stored, save = { stored.value = it })
        assertEquals(ContextPreference.ALL, vm.context.value)
        vm.select(ContextPreference.STUDENT)
        assertEquals(ContextPreference.STUDENT, vm.context.value)
    }

    @Test fun `voice is saved`() {
        val voice = MutableStateFlow(vn.camviet.domain.learning.Voice.FEMALE)
        val vm = SettingsViewModel(MutableStateFlow(ContextPreference.ALL), {}, voice) { voice.value = it }
        vm.selectVoice(vn.camviet.domain.learning.Voice.MALE)
        assertEquals(vn.camviet.domain.learning.Voice.MALE, vm.voice.value)
    }
}
