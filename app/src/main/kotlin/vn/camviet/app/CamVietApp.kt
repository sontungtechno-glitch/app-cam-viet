package vn.camviet.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import vn.camviet.domain.learning.Voice
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import vn.camviet.app.data.OfflineLearningRepository
import vn.camviet.app.data.OfflinePracticeRepository
import vn.camviet.domain.practice.Phrasebook
import vn.camviet.domain.learning.SpellingBook
import vn.camviet.domain.learning.SpellingSource
import vn.camviet.domain.learning.resolve
import vn.camviet.domain.practice.PracticeRepository
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.progress.ProgressRepository
import vn.camviet.progress.SettingsStore
import vn.camviet.ads.AdsGateway
import vn.camviet.assets.AssetIntegrity
import vn.camviet.assets.PackLocator
import vn.camviet.content.BundledContentDbSource
import vn.camviet.content.CONTENT_SCHEMA_VERSION
import vn.camviet.content.ContentDatabase
import vn.camviet.content.ContentRepository
import vn.camviet.content.SqliteDbValidator
import vn.camviet.domain.install.ContentInstaller
import vn.camviet.domain.install.InstallResult
import vn.camviet.progress.ProgressDbFactory
import vn.camviet.progress.ProgressReconciler

/** Manual DI container (Hilt can replace it later without changing modules). */
class CamVietApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val contentInstaller by lazy {
        ContentInstaller(
            root = filesDir.toPath().resolve("content"),
            appVersion = BuildConfig.VERSION_CODE,
            supportedSchemas = setOf(CONTENT_SCHEMA_VERSION),
            validator = SqliteDbValidator,
        )
    }
    val progressDb by lazy { ProgressDbFactory.open(this) }
    val packLocator by lazy { PackLocator(this) }
    val assetIntegrity by lazy { AssetIntegrity(this, packLocator) }
    val settings by lazy { SettingsStore.of(this) }

    /** Reading voice for the player (main thread reads it on every play). */
    val voice: StateFlow<Voice> by lazy {
        settings.voice
            .onEach { if (it == Voice.MALE) withContext(Dispatchers.IO) { packLocator.requestIfMissing(MALE_VOICE_PACK) } }
            .stateIn(appScope, SharingStarted.Eagerly, Voice.DEFAULT)
    }
    val ads by lazy { AdsGateway(this, ADMOB_APP_ID, appScope) }

    /** Offline learning data for every screen (content.db + progress.db). */
    val learning: LearningRepository by lazy {
        OfflineLearningRepository(
            content = { contentRepository() },
            progress = { progressRepository() },
            contextPreference = { settings.contextPreference() },
        )
    }

    /** Listening practice, phrasebook and badges (local data only). */
    val practice: PracticeRepository by lazy {
        OfflinePracticeRepository(learning, content = { contentRepository() }, progress = { progressRepository() }, settings = settings)
    }

    /** Situational phrasebooks bundled from content/phrasebook (see :feature:practice), one per level, A0 first. */
    suspend fun phrasebooks(): List<Phrasebook> = withContext(Dispatchers.IO) {
        assets.list("").orEmpty().filter { it.startsWith(PHRASEBOOK_PREFIX) && it.endsWith(".json") }.sorted()
            .map { name -> assets.open(name).use { Phrasebook.parse(it.reader().readText()) } }
    }

    /** Đánh vần of the vocabulary, bundled from content/spelling (see :feature:lesson); read once. */
    private val spellingBook by lazy { assets.open(SPELLING_FILE).use { SpellingBook.parse(it.reader().readText()) } }

    /** Spelling of the vocabulary cards, with clips from the same packs as the lessons. */
    val spelling: SpellingSource by lazy {
        SpellingSource { ids ->
            withContext(Dispatchers.IO) {
                val book = runCatching { spellingBook }.getOrNull() ?: return@withContext emptyMap()
                val words = ids.filter { it in book.byVocab }.toSet()
                if (words.isEmpty()) return@withContext emptyMap()
                val clips = words.flatMap { id -> book.byVocab.getValue(id).let { w -> w.syllables.flatMap { s -> s.steps.map { it.audio } } + listOfNotNull(w.whole?.audio) } }.toSet()
                book.resolve(words, practice.audio(clips))
            }
        }
    }

    private val progressRepo by lazy { ProgressRepository(progressDb) }

    /** Opening progress.db may copy a backup before a migration: never on the main thread. */
    suspend fun progressRepository(): ProgressRepository = withContext(Dispatchers.IO) { progressRepo }

    @Volatile private var content: ContentRepository? = null
    private val contentLock = Mutex()

    /** TECH_DESIGN_PHASE1 §2.3 – runs on IO; never touches the network. */
    suspend fun contentRepository(): ContentRepository = content ?: contentLock.withLock {
        content ?: withContext(Dispatchers.IO) { installContent() }
    }

    private suspend fun installContent(): ContentRepository {
        val result = contentInstaller.ensureActive(BundledContentDbSource(this))
        val repo = ContentRepository(ContentDatabase.open(this, result.dbFile.toFile()))
        if (result is InstallResult.Installed) ProgressReconciler(progressDb).reconcile(repo.idRemapper())
        assetIntegrity.quickCheck(PackLocator.CORE_PACK)
        content = repo
        return repo
    }

    companion object {
        /** Fast-follow pack with the male voice (female ships in pack_core). */
        const val MALE_VOICE_PACK = "pack_voice_male"
        const val PHRASEBOOK_PREFIX = "phrasebook_"
        const val SPELLING_FILE = "spelling.json"

        // Sample ID; replaced by the real one via manifest placeholder + BuildConfig at T5-01.
        const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    }
}
