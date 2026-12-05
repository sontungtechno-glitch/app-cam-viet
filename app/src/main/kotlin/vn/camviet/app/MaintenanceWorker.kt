package vn.camviet.app

import android.content.Context
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.camviet.assets.PackLocator

/**
 * Once per app version, while idle and charging (TECH_DESIGN_PHASE1 §3.4 step 6, §3.5):
 * full SHA-256 check of pack_core (bad files are recorded and then shown as text only)
 * and removal of content DB versions other than the active and previous ones. Local only.
 */
class MaintenanceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as CamVietApp
        app.assetIntegrity.fullCheck(PackLocator.CORE_PACK)
        app.contentInstaller.cleanup()
        Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresCharging(true)
                .apply { if (Build.VERSION.SDK_INT >= 23) setRequiresDeviceIdle(true) }
                .build()
            val request = OneTimeWorkRequestBuilder<MaintenanceWorker>().setConstraints(constraints).build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("maintenance-v${BuildConfig.VERSION_CODE}", ExistingWorkPolicy.KEEP, request)
        }
    }
}
