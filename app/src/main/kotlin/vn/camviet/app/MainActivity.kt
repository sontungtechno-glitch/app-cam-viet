package vn.camviet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import vn.camviet.designsystem.CvTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import vn.camviet.audio.Media3AudioPlayer
import vn.camviet.audio.PackAudioResolver
import vn.camviet.designsystem.CamVietTheme
import vn.camviet.feature.home.HomeScreen
import vn.camviet.feature.home.HomeViewModel
import vn.camviet.feature.lesson.StudyMode
import vn.camviet.feature.lesson.StudyScreen
import vn.camviet.feature.lesson.StudyViewModel
import vn.camviet.feature.practice.BadgesSection
import vn.camviet.feature.practice.BadgesViewModel
import vn.camviet.feature.practice.ListeningScreen
import vn.camviet.feature.practice.ListeningViewModel
import vn.camviet.feature.practice.PhrasebookScreen
import vn.camviet.feature.practice.PhrasebookViewModel
import vn.camviet.feature.settings.SettingsScreen
import vn.camviet.feature.settings.SettingsViewModel

class MainActivity : ComponentActivity() {
    private val player by lazy {
        val app = application as CamVietApp
        Media3AudioPlayer(this, PackAudioResolver(app.packLocator, app.assetIntegrity), voice = { app.voice.value })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as CamVietApp
        app.voice // start reading the saved voice before the first clip plays
        setContent {
            CamVietTheme {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = CvTheme.colors.background) {
                    AppNavigation(app)
                }
            }
        }
        // Consent form only from Home, after content is shown; never blocks learning.
        app.ads.gatherConsent(this)
    }

    override fun onStop() {
        super.onStop()
        player.stop()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }

    /**
     * Minimal back stack (no navigation library needed): "home", "lesson/<id>/<n>", "review/<n>",
     * "listening/<n>", "phrases/<n>".
     * <n> makes every visit a fresh session ViewModel.
     */
    @Composable
    private fun AppNavigation(app: CamVietApp) {
        val stack = rememberSaveable(saver = Routes.saver) { listOf(Routes.HOME).toMutableStateList() }
        val route = stack.last()
        BackHandler(enabled = stack.size > 1) { stack.removeAt(stack.lastIndex) }
        fun push(r: String) { stack.add(r) }
        fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

        when {
            route == Routes.HOME -> {
                val vm: HomeViewModel = viewModel(key = Routes.HOME, factory = viewModelFactory {
                    initializer {
                        HomeViewModel(app.learning, onContentShown = {
                            app.contentInstaller.markBootOk()
                            MaintenanceWorker.schedule(app)
                        })
                    }
                })
                LaunchedEffect(stack.size) { if (stack.size == 1) vm.refresh() }
                val badges: BadgesViewModel = viewModel(key = "badges", factory = viewModelFactory {
                    initializer { BadgesViewModel(app.practice) }
                })
                LaunchedEffect(stack.size) { if (stack.size == 1) badges.refresh() }
                HomeScreen(vm, onOpenLesson = { push(Routes.lesson(it)) }, onReview = { push(Routes.review()) }, onSettings = { push(Routes.SETTINGS) },
                    onPlayAudio = { player.play(it) },
                    onListening = { push(Routes.listening()) },
                    onPhrases = { push(Routes.phrases()) },
                    badges = { m -> BadgesSection(badges, m) })
            }
            route.startsWith(Routes.LISTENING) -> {
                val vm: ListeningViewModel = viewModel(key = route, factory = viewModelFactory {
                    initializer { ListeningViewModel(app.practice, player) }
                })
                ListeningScreen(vm, onBack = { player.stop(); back() })
            }
            route.startsWith(Routes.PHRASES) -> {
                val vm: PhrasebookViewModel = viewModel(key = route, factory = viewModelFactory {
                    initializer { PhrasebookViewModel(app.practice, player, load = { app.phrasebooks() }) }
                })
                PhrasebookScreen(vm, onBack = { player.stop(); back() })
            }
            route == Routes.SETTINGS -> {
                val vm: SettingsViewModel = viewModel(key = Routes.SETTINGS, factory = viewModelFactory {
                    initializer {
                        SettingsViewModel(app.settings.contextPreference, app.settings::setContextPreference, app.settings.voice, app.settings::setVoice)
                    }
                })
                SettingsScreen(vm, onBack = { back() })
            }
            else -> {
                val mode = Routes.studyMode(route) ?: return back()
                val vm: StudyViewModel = viewModel(key = route, factory = viewModelFactory {
                    initializer { StudyViewModel(app.learning, player, mode, spelling = app.spelling) }
                })
                StudyScreen(vm, onExit = { player.stop(); back() })
            }
        }
    }
}

internal object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val LISTENING = "listening/"
    const val PHRASES = "phrases/"
    private var counter = 0
    fun listening() = "$LISTENING${++counter}"
    fun phrases() = "$PHRASES${++counter}"
    fun lesson(id: String) = "lesson/$id/${++counter}"
    fun review() = "review/${++counter}"
    fun studyMode(route: String): StudyMode? = when {
        route.startsWith("lesson/") -> StudyMode.Lesson(route.split('/')[1])
        route.startsWith("review/") -> StudyMode.Review
        else -> null
    }

    val saver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<String>, String>(
        save = { it.toList() },
        restore = { it.toMutableStateList() },
    )
}
