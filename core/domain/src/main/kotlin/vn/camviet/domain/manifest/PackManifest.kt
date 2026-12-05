package vn.camviet.domain.manifest

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** manifest.json of a content pack or asset pack (TECH_DESIGN_PHASE1 §3.2). */
@Serializable
data class PackManifest(
    @SerialName("manifest_version") val manifestVersion: Int = 1,
    @SerialName("content_pack_id") val contentPackId: String,
    @SerialName("pack_version") val packVersion: String,
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("min_app_version") val minAppVersion: Int,
    @SerialName("created_at") val createdAt: String,
    val files: List<ManifestFile>,
) {
    fun totalBytes(): Long = files.sumOf { it.bytes }

    companion object {
        val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
        fun parse(text: String): PackManifest = json.decodeFromString(serializer(), text)

        /**
         * Manifest file name inside a pack. Every asset path must be unique across all packs of the
         * bundle, so packs other than pack_core name theirs after the pack.
         */
        fun fileName(pack: String): String = if (pack == "pack_core") "manifest.json" else "${pack}_manifest.json"
    }

    fun encode(): String = json.encodeToString(serializer(), this)
}

@Serializable
data class ManifestFile(
    val path: String,
    val sha256: String,
    val bytes: Long,
)
