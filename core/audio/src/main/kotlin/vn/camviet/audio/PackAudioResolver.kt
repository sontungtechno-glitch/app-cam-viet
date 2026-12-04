package vn.camviet.audio

import vn.camviet.assets.AssetIntegrity
import vn.camviet.assets.PackLocator
import vn.camviet.domain.learning.AudioFile
import vn.camviet.domain.manifest.ManifestFile

/** Local file of an asset pack, checked with SHA-256 the first time it is played in this process. */
class PackAudioResolver(private val locator: PackLocator, private val integrity: AssetIntegrity) : AudioSourceResolver {
    override fun localUri(file: AudioFile): String? {
        // A fast-follow voice pack not downloaded yet gives null: the player then uses the other voice.
        val uri = locator.playableUri(file.pack, file.path) ?: return null
        if (!integrity.isPlayable(file.pack, ManifestFile(file.path, file.sha256, file.bytes))) return null
        return uri.requireLocal()
    }
}

/** Guard: only on-device URIs ever reach the player. */
internal fun String.requireLocal(): String? =
    takeIf { it.startsWith("asset:///") || it.startsWith("file:/") }
