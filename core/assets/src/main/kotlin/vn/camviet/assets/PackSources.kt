package vn.camviet.assets

import android.content.Context
import android.content.res.AssetManager
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import vn.camviet.domain.integrity.PackFileSource
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream

/** Install-time pack (pack_core): files are merged into the app's AssetManager namespace. */
class InstallTimePackSource(private val assets: AssetManager) : PackFileSource {
    override fun size(path: String): Long? = try {
        // opus/webp are stored uncompressed (noCompress), so openFd works; fall back to counting bytes.
        runCatching { assets.openFd(path).use { it.length } }.getOrElse { assets.open(path).use(::count) }
    } catch (e: IOException) {
        null
    }

    override fun open(path: String): InputStream = assets.open(path)

    private fun count(input: InputStream): Long {
        val buf = ByteArray(16 * 1024); var n = 0L
        while (true) { val r = input.read(buf); if (r < 0) return n; n += r }
    }
}

/** Fast-follow / on-demand pack: Play extracts it into app storage. */
class FilePackSource(private val root: File) : PackFileSource {
    override fun size(path: String): Long? = File(root, path).takeIf { it.isFile }?.length()
    override fun open(path: String): InputStream =
        File(root, path).takeIf { it.isFile }?.inputStream() ?: throw FileNotFoundException(path)
}

sealed interface PackLocation {
    data class InstallTime(val source: InstallTimePackSource) : PackLocation
    data class Files(val source: FilePackSource, val root: File) : PackLocation
    /** Fast-follow pack not downloaded yet (needs network once). */
    data object NotAvailable : PackLocation
}

class PackLocator(private val context: Context) {
    fun locate(pack: String): PackLocation {
        if (pack == CORE_PACK) return PackLocation.InstallTime(InstallTimePackSource(context.assets))
        val loc = AssetPackManagerFactory.getInstance(context).getPackLocation(pack) ?: return PackLocation.NotAvailable
        val root = File(loc.assetsPath() ?: return PackLocation.NotAvailable)
        return PackLocation.Files(FilePackSource(root), root)
    }

    /**
     * Asks Google Play to download a fast-follow pack that is not on the device yet
     * (Play normally does it right after install; this covers a failed or skipped download).
     * Best effort: without network or Play it does nothing, and playback keeps the other voice.
     */
    fun requestIfMissing(pack: String) {
        if (pack == CORE_PACK || locate(pack) !is PackLocation.NotAvailable) return
        runCatching { AssetPackManagerFactory.getInstance(context).fetch(listOf(pack)) }
    }

    /** URI for Media3 ExoPlayer. */
    fun playableUri(pack: String, path: String): String? = when (val l = locate(pack)) {
        is PackLocation.InstallTime -> "asset:///$path"
        is PackLocation.Files -> File(l.root, path).toURI().toString()
        PackLocation.NotAvailable -> null
    }

    companion object {
        const val CORE_PACK = "pack_core"
    }
}
