package vn.camviet.domain.install

import vn.camviet.domain.integrity.Sha256
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.stream.Collectors

/** The content DB bundled with the app (or, later, a downloaded pack). */
interface ContentDbSource {
    val packVersion: String
    val schemaVersion: Int
    val minAppVersion: Int
    val sha256: String
    fun open(): InputStream
}

/** Opens the installed DB file and checks it (PRAGMA integrity_check, schema_version). */
fun interface DbValidator {
    /** Returns null if valid, otherwise a reason. */
    fun validate(dbFile: Path, expectedSchemaVersion: Int): String?
}

sealed interface InstallResult {
    val dbFile: Path
    data class AlreadyActive(override val dbFile: Path) : InstallResult
    data class Installed(override val dbFile: Path) : InstallResult
    /** Install failed or last boot crashed; fell back to the previous pack. */
    data class RolledBack(override val dbFile: Path, val reason: String) : InstallResult
}

class ContentInstallException(message: String) : Exception(message)

/**
 * Atomic content DB install with rollback (TECH_DESIGN_PHASE1 §3.4).
 *
 * Layout under [root]: `<pack_version>/content.db`, `<pack_version>.tmp/`, `active.json`.
 */
class ContentInstaller(
    private val root: Path,
    private val appVersion: Int,
    private val supportedSchemas: Set<Int>,
    private val validator: DbValidator,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val pointers = ActivePointerStore(root.resolve("active.json"))

    fun dbFileFor(packVersion: String): Path = root.resolve(packVersion).resolve(DB_NAME)

    fun ensureActive(source: ContentDbSource): InstallResult {
        val current = pointers.read()

        // Last start with this pack crashed before Home was shown: roll back once.
        if (current != null && !current.bootOk && current.previous != null && current.packVersion == source.packVersion) {
            val prev = current.previous
            if (prev.schemaVersion in supportedSchemas && Files.exists(dbFileFor(prev.packVersion))) {
                pointers.write(
                    ActivePointer(prev.packVersion, prev.schemaVersion, prev.sha256, clock(), bootOk = true, previous = null),
                )
                return InstallResult.RolledBack(dbFileFor(prev.packVersion), "previous start crashed with ${current.packVersion}")
            }
        }

        if (current != null && current.packVersion == source.packVersion && current.sha256 == source.sha256 &&
            Files.exists(dbFileFor(current.packVersion))
        ) {
            return InstallResult.AlreadyActive(dbFileFor(current.packVersion))
        }

        return try {
            install(source, current)
            InstallResult.Installed(dbFileFor(source.packVersion))
        } catch (e: ContentInstallException) {
            val usable = current?.takeIf { it.schemaVersion in supportedSchemas && Files.exists(dbFileFor(it.packVersion)) }
                ?: throw e // nothing to fall back to: caller shows the repair screen
            InstallResult.RolledBack(dbFileFor(usable.packVersion), e.message ?: "install failed")
        }
    }

    private fun install(source: ContentDbSource, current: ActivePointer?) {
        if (source.minAppVersion > appVersion) throw ContentInstallException("pack needs app ${source.minAppVersion}")
        if (source.schemaVersion !in supportedSchemas) throw ContentInstallException("schema ${source.schemaVersion} not supported")

        val tmpDir = root.resolve(source.packVersion + ".tmp")
        deleteRecursively(tmpDir)
        Files.createDirectories(tmpDir)
        val tmpDb = tmpDir.resolve(DB_NAME)
        source.open().use { Files.copy(it, tmpDb, StandardCopyOption.REPLACE_EXISTING) }

        val hash = Sha256.of(tmpDb)
        if (!hash.equals(source.sha256, ignoreCase = true)) {
            deleteRecursively(tmpDir)
            throw ContentInstallException("checksum mismatch")
        }
        validator.validate(tmpDb, source.schemaVersion)?.let {
            deleteRecursively(tmpDir)
            throw ContentInstallException("invalid db: $it")
        }

        val finalDir = root.resolve(source.packVersion)
        deleteRecursively(finalDir)
        Files.move(tmpDir, finalDir, StandardCopyOption.ATOMIC_MOVE)

        val previous = current
            ?.takeIf { it.packVersion != source.packVersion && it.bootOk }
            ?.let { ActivePointer.Previous(it.packVersion, it.schemaVersion, it.sha256) }
        pointers.write(
            ActivePointer(source.packVersion, source.schemaVersion, source.sha256, clock(), bootOk = false, previous = previous),
        )
    }

    /** Call after Home was shown successfully. */
    fun markBootOk() {
        val current = pointers.read() ?: return
        if (!current.bootOk) pointers.write(current.copy(bootOk = true))
    }

    /** Delete pack folders other than the active and previous ones (run from WorkManager). */
    fun cleanup() {
        val current = pointers.read() ?: return
        if (!current.bootOk) return
        val keep = setOfNotNull(current.packVersion, current.previous?.packVersion)
        Files.list(root).use { stream ->
            stream.filter { Files.isDirectory(it) && it.fileName.toString() !in keep }.collect(Collectors.toList())
        }.forEach(::deleteRecursively)
    }

    private fun deleteRecursively(path: Path) {
        if (!Files.exists(path)) return
        Files.walk(path).use { s -> s.sorted(Comparator.reverseOrder()).collect(Collectors.toList()) }.forEach(Files::delete)
    }

    companion object {
        const val DB_NAME = "content.db"
    }
}
