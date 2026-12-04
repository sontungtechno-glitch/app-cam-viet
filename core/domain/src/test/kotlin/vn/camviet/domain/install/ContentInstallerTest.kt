package vn.camviet.domain.install

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import vn.camviet.domain.integrity.Sha256
import java.nio.file.Files
import java.nio.file.Path

class ContentInstallerTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun source(version: String, bytes: ByteArray, sha: String = Sha256.of(bytes), schema: Int = 1, minApp: Int = 1) =
        object : ContentDbSource {
            override val packVersion = version
            override val schemaVersion = schema
            override val minAppVersion = minApp
            override val sha256 = sha
            override fun open() = bytes.inputStream()
        }

    private fun installer(root: Path, validator: DbValidator = DbValidator { _, _ -> null }) =
        ContentInstaller(root, appVersion = 1, supportedSchemas = setOf(1), validator = validator)

    @Test fun `first install then already active`() {
        val root = tmp.root.toPath()
        val inst = installer(root)
        val r1 = inst.ensureActive(source("1.0.0", "db-v1".toByteArray()))
        assertTrue(r1 is InstallResult.Installed)
        assertEquals("db-v1", Files.readString(r1.dbFile))
        inst.markBootOk()
        assertTrue(inst.ensureActive(source("1.0.0", "db-v1".toByteArray())) is InstallResult.AlreadyActive)
        assertFalse(Files.exists(root.resolve("1.0.0.tmp")))
    }

    @Test fun `bad checksum keeps previous pack`() {
        val root = tmp.root.toPath()
        val inst = installer(root)
        inst.ensureActive(source("1.0.0", "db-v1".toByteArray()))
        inst.markBootOk()
        val r = inst.ensureActive(source("1.1.0", "db-v2".toByteArray(), sha = "deadbeef"))
        assertTrue(r is InstallResult.RolledBack)
        assertEquals(inst.dbFileFor("1.0.0"), r.dbFile)
        assertFalse(Files.exists(root.resolve("1.1.0.tmp")))
    }

    @Test fun `invalid db keeps previous pack`() {
        val root = tmp.root.toPath()
        installer(root).apply { ensureActive(source("1.0.0", "db-v1".toByteArray())); markBootOk() }
        val r = installer(root, validator = { _, _ -> "integrity_check failed" })
            .ensureActive(source("1.1.0", "db-v2".toByteArray()))
        assertTrue(r is InstallResult.RolledBack)
    }

    @Test fun `crash before boot ok rolls back on next start`() {
        val root = tmp.root.toPath()
        val inst = installer(root)
        inst.ensureActive(source("1.0.0", "db-v1".toByteArray()))
        inst.markBootOk()
        inst.ensureActive(source("1.1.0", "db-v2".toByteArray())) // installed, boot not confirmed
        val r = inst.ensureActive(source("1.1.0", "db-v2".toByteArray())) // app restarted after crash
        assertTrue(r is InstallResult.RolledBack)
        assertEquals(inst.dbFileFor("1.0.0"), r.dbFile)
    }

    @Test fun `cleanup keeps active and previous only`() {
        val root = tmp.root.toPath()
        val inst = installer(root)
        listOf("1.0.0", "1.1.0", "1.2.0").forEach { v ->
            inst.ensureActive(source(v, "db-$v".toByteArray()))
            inst.markBootOk()
        }
        inst.cleanup()
        assertFalse(Files.exists(root.resolve("1.0.0")))
        assertTrue(Files.exists(root.resolve("1.1.0")))
        assertTrue(Files.exists(root.resolve("1.2.0")))
    }

    @Test(expected = ContentInstallException::class)
    fun `unsupported schema with nothing to fall back to throws`() {
        installer(tmp.root.toPath()).ensureActive(source("2.0.0", "x".toByteArray(), schema = 2))
    }
}
