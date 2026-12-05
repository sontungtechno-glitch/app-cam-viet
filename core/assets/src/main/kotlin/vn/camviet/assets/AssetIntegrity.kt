package vn.camviet.assets

import android.content.Context
import vn.camviet.domain.integrity.FileProblem
import vn.camviet.domain.integrity.ManifestVerifier
import vn.camviet.domain.manifest.ManifestFile
import vn.camviet.domain.manifest.PackManifest
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * TECH_DESIGN_PHASE1 §3.5: quick check at startup, per-file check on first play,
 * full check in the background. Bad files are recorded in integrity/bad_assets.txt.
 */
class AssetIntegrity(private val context: Context, private val locator: PackLocator) {
    private val verifiedThisRun = ConcurrentHashMap.newKeySet<String>()
    private val badFile get() = File(context.filesDir, "integrity/bad_assets.txt")

    fun manifest(pack: String): PackManifest? = when (val l = locator.locate(pack)) {
        is PackLocation.InstallTime -> runCatching { l.source.open(PackManifest.fileName(pack)).use { PackManifest.parse(it.reader().readText()) } }.getOrNull()
        is PackLocation.Files -> runCatching { PackManifest.parse(File(l.root, PackManifest.fileName(pack)).readText()) }.getOrNull()
        PackLocation.NotAvailable -> null
    }

    fun quickCheck(pack: String): List<FileProblem> {
        val m = manifest(pack) ?: return emptyList()
        return verifier(pack)?.quickCheck(m).orEmpty().also(::record)
    }

    fun fullCheck(pack: String): List<FileProblem> {
        val m = manifest(pack) ?: return emptyList()
        return verifier(pack)?.fullCheck(m).orEmpty().also(::record)
    }

    /** Call before the first playback of a file in this process. False = don't play, show text only. */
    fun isPlayable(pack: String, file: ManifestFile): Boolean {
        val key = "$pack/${file.path}"
        if (key in verifiedThisRun) return true
        // Pack not on the device: not playable. Otherwise null from checkFile means the file is fine.
        val verifier = verifier(pack) ?: return false
        val problem = verifier.checkFile(file)
        return if (problem == null) { verifiedThisRun += key; true } else { record(listOf(problem)); false }
    }

    private fun verifier(pack: String): ManifestVerifier? = when (val l = locator.locate(pack)) {
        is PackLocation.InstallTime -> ManifestVerifier(l.source)
        is PackLocation.Files -> ManifestVerifier(l.source)
        PackLocation.NotAvailable -> null
    }

    private fun record(problems: List<FileProblem>) {
        if (problems.isEmpty()) return
        badFile.parentFile?.mkdirs()
        badFile.appendText(problems.joinToString("\n", postfix = "\n") { "${it::class.simpleName} ${it.path}" })
    }
}
