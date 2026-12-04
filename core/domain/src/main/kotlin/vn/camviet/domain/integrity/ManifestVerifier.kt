package vn.camviet.domain.integrity

import vn.camviet.domain.manifest.ManifestFile
import vn.camviet.domain.manifest.PackManifest
import java.io.InputStream
import kotlin.random.Random

/**
 * Where pack files are read from. Android adapters implement this for
 * install-time packs (AssetManager) and fast-follow packs (file paths).
 */
interface PackFileSource {
    /** Size in bytes, or null if the file is missing. */
    fun size(path: String): Long?
    fun open(path: String): InputStream
}

sealed interface FileProblem {
    val path: String
    data class Missing(override val path: String) : FileProblem
    data class WrongSize(override val path: String, val expected: Long, val actual: Long) : FileProblem
    data class WrongHash(override val path: String) : FileProblem
}

/** Integrity checks of TECH_DESIGN_PHASE1 §3.5. */
class ManifestVerifier(private val source: PackFileSource) {

    /** Startup check: sizes of [sampleSize] random files. Cheap, no hashing. */
    fun quickCheck(manifest: PackManifest, sampleSize: Int = 20, random: Random = Random.Default): List<FileProblem> =
        manifest.files.shuffled(random).take(sampleSize).mapNotNull(::checkSize)

    /** Full check (background, WorkManager): size and SHA-256 of every file. */
    fun fullCheck(manifest: PackManifest): List<FileProblem> = manifest.files.mapNotNull(::checkFile)

    /** Check one file, e.g. the first time an audio clip is played. */
    fun checkFile(file: ManifestFile): FileProblem? {
        checkSize(file)?.let { return it }
        val actual = source.open(file.path).use { Sha256.of(it) }
        return if (actual.equals(file.sha256, ignoreCase = true)) null else FileProblem.WrongHash(file.path)
    }

    private fun checkSize(file: ManifestFile): FileProblem? {
        val size = source.size(file.path) ?: return FileProblem.Missing(file.path)
        return if (size == file.bytes) null else FileProblem.WrongSize(file.path, file.bytes, size)
    }
}
