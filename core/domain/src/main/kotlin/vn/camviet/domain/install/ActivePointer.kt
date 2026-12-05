package vn.camviet.domain.install

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** content/active.json (TECH_DESIGN_PHASE1 §3.1). */
@Serializable
data class ActivePointer(
    @SerialName("pack_version") val packVersion: String,
    @SerialName("schema_version") val schemaVersion: Int,
    val sha256: String,
    @SerialName("installed_at") val installedAt: Long,
    /** True once the app has shown Home at least once with this pack. */
    @SerialName("boot_ok") val bootOk: Boolean,
    val previous: Previous? = null,
) {
    @Serializable
    data class Previous(
        @SerialName("pack_version") val packVersion: String,
        @SerialName("schema_version") val schemaVersion: Int,
        val sha256: String,
    )
}

/** Reads and writes active.json atomically (write temp file, then rename). */
class ActivePointerStore(private val file: Path) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    fun read(): ActivePointer? =
        if (Files.exists(file)) runCatching { json.decodeFromString(ActivePointer.serializer(), String(Files.readAllBytes(file), Charsets.UTF_8)) }.getOrNull()
        else null

    fun write(pointer: ActivePointer) {
        Files.createDirectories(file.parent)
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        // Files.writeString/readString are Java 11 and missing on Android: use byte arrays.
        Files.write(tmp, json.encodeToString(ActivePointer.serializer(), pointer).toByteArray(Charsets.UTF_8))
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
