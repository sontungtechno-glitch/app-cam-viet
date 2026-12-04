package vn.camviet.domain.integrity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.camviet.domain.manifest.ManifestFile
import vn.camviet.domain.manifest.PackManifest

class ManifestVerifierTest {
    private val files = mutableMapOf(
        "audio/01/aud_vi_000001_v1.opus" to "hello".toByteArray(),
        "audio/02/aud_vi_000002_v1.opus" to "world".toByteArray(),
    )
    private val source = object : PackFileSource {
        override fun size(path: String) = files[path]?.size?.toLong()
        override fun open(path: String) = files.getValue(path).inputStream()
    }
    private val manifest = PackManifest(
        contentPackId = "core", packVersion = "1.0.0", schemaVersion = 1, minAppVersion = 1, createdAt = "2026-12-04",
        files = files.map { (p, b) -> ManifestFile(p, Sha256.of(b), b.size.toLong()) },
    )

    @Test fun `intact pack passes`() {
        val v = ManifestVerifier(source)
        assertTrue(v.quickCheck(manifest).isEmpty())
        assertTrue(v.fullCheck(manifest).isEmpty())
    }

    @Test fun `detects corrupted, truncated and missing files`() {
        files["audio/01/aud_vi_000001_v1.opus"] = "hellx".toByteArray()
        val problems = ManifestVerifier(source).fullCheck(manifest)
        assertEquals(listOf(FileProblem.WrongHash("audio/01/aud_vi_000001_v1.opus")), problems)

        files["audio/02/aud_vi_000002_v1.opus"] = "wor".toByteArray()
        assertTrue(ManifestVerifier(source).quickCheck(manifest).any { it is FileProblem.WrongSize })

        files.remove("audio/02/aud_vi_000002_v1.opus")
        assertTrue(ManifestVerifier(source).quickCheck(manifest).any { it is FileProblem.Missing })
    }

    @Test fun `manifest json round trip`() {
        assertEquals(manifest, PackManifest.parse(manifest.encode()))
    }
}
