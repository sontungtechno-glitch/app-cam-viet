package vn.camviet.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
    val ads by lazy { AdsGateway(this, ADMOB_APP_ID, appScope) }

    @Volatile private var content: ContentRepository? = null

    /** TECH_DESIGN_PHASE1 §2.3 – runs on IO; never touches the network. */
    suspend fun contentRepository(): ContentRepository {
        content?.let { return it }
        val result = contentInstaller.ensureActive(BundledContentDbSource(this))
        val repo = ContentRepository(ContentDatabase.open(this, result.dbFile.toFile()))
        if (result is InstallResult.Installed) ProgressReconciler(progressDb).reconcile(repo.idRemapper())
        assetIntegrity.quickCheck(PackLocator.CORE_PACK)
        content = repo
        return repo
    }

    companion object {
        // Sample ID; replaced by the real one via manifest placeholder + BuildConfig at T5-01.
        const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    }
}
