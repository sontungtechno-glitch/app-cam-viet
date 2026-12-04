package vn.camviet.audio

import vn.camviet.assets.AssetIntegrity
import vn.camviet.assets.PackLocator
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.manifest.ManifestFile

/** Local file of an asset pack, checked with SHA-256 the first time it is played in this process. */
class PackAudioResolver(private val locator: PackLocator, private val integrity: AssetIntegrity) : AudioSourceResolver {
    override fun localUri(ref: AudioRef): String? {
        val uri = locator.playableUri(ref.pack, ref.path) ?: return null
        if (!integrity.isPlayable(ref.pack, ManifestFile(ref.path, ref.sha256, ref.bytes))) return null
        return uri.requireLocal()
    }
}

/** Guard: only on-device URIs ever reach the player. */
internal fun String.requireLocal(): String? =
    takeIf { it.startsWith("asset:///") || it.startsWith("file:/") }
