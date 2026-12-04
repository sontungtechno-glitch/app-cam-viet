package vn.camviet.contentbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import vn.camviet.domain.integrity.Sha256
import vn.camviet.domain.manifest.PackManifest
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager

class ContentBuilderTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun writeSource(approved: Boolean, withAudio: Boolean = true, extraYaml: String = ""): Path {
        val src = tmp.newFolder("src").toPath()
        Files.createDirectories(src.resolve("units")); Files.createDirectories(src.resolve("audio"))
        Files.writeString(src.resolve("levels.yaml"), "levels:\n  - {id: lvl_a0, title_km: \"ដំបូង\", title_vi: \"Nhập môn\", order: 0}\n")
        val status = if (approved) "approved" else "draft"
        Files.writeString(src.resolve("units/unit_a0_01.yaml"), """
            unit: {id: unit_a0_01, level: lvl_a0, title_km: "ស្វាគមន៍", title_vi: "Chào hỏi", order: 1}
            lessons:
              - {id: les_a0_001, order: 1, title_km: "សួស្តី", title_vi: "Xin chào", review_status: $status, safety_checked: $approved, vocab: [voc_000001]}
            vocab:
              - {id: voc_000001, word_vi: "xin chào", meaning_km: "សួស្តី", pos: phrase, audio: aud_vi_000001_v1, review_status: $status}
            $extraYaml
        """.trimIndent())
        Files.writeString(src.resolve("audio_registry.csv"),
            "audio_id,text_vi,source_ref,voice_id,version,duration_ms,file,review_status\n" +
                "aud_vi_000001_v1,xin chào,voc_000001,vbee_hn_01,1,900,a1.opus,$status\n")
        if (withAudio) Files.write(src.resolve("audio/a1.opus"), byteArrayOf(1, 2, 3, 4))
        return src
    }

    private fun options(src: Path, dev: Boolean) = BuildOptions(
        src = src, outDb = tmp.root.toPath().resolve("db"), outPack = tmp.root.toPath().resolve("pack"),
        packVersion = "1.0.0", dev = dev, createdAt = "2026-12-04",
    )

    @Test fun `release build of approved content writes db and manifests`() {
        val o = options(writeSource(approved = true), dev = false)
        val report = ContentBuilder(o).build()
        assertTrue(report.render(), report.ok)
        assertEquals(1, report.lessons); assertEquals(1, report.audioClips)

        val pack = PackManifest.parse(Files.readString(o.outPack.resolve("manifest.json")))
        assertEquals("audio/01/aud_vi_000001_v1.opus", pack.files.single().path)
        val dbManifest = PackManifest.parse(Files.readString(o.outDb.resolve("content_manifest.json")))
        assertEquals(Sha256.of(o.outDb.resolve("content.db")), dbManifest.files.single().sha256)

        DriverManager.getConnection("jdbc:sqlite:${o.outDb.resolve("content.db")}").use { c ->
            c.createStatement().use { st ->
                st.executeQuery("PRAGMA user_version").use { assertEquals(1, it.getInt(1)) }
                st.executeQuery("SELECT path, sha256 FROM audio_asset").use {
                    assertTrue(it.next()); assertEquals(pack.files.single().sha256, it.getString(2))
                }
                st.executeQuery("SELECT item_id FROM lesson_item WHERE lesson_id='les_a0_001'").use {
                    assertTrue(it.next()); assertEquals("voc_000001", it.getString(1))
                }
            }
        }
    }

    @Test fun `release build rejects draft content`() {
        val report = ContentBuilder(options(writeSource(approved = false), dev = false)).build()
        assertFalse(report.ok)
        assertTrue(report.errors.any { "les_a0_001" in it })
    }

    @Test fun `dev build accepts drafts and missing audio with warnings`() {
        val report = ContentBuilder(options(writeSource(approved = false, withAudio = false), dev = true)).build()
        assertTrue(report.render(), report.ok)
        assertTrue(report.warnings.isNotEmpty())
        assertEquals(0, report.audioClips)
    }

    @Test fun `removed id without history entry fails`() {
        val src = writeSource(approved = true)
        Files.createDirectories(src.resolve("release"))
        Files.writeString(src.resolve("release/previous_ids.txt"), "voc_000001\nvoc_000002\n")
        val report = ContentBuilder(options(src, dev = false)).build()
        assertTrue(report.errors.any { "voc_000002" in it })
    }

    @Test fun `tombstoned id cannot be reused`() {
        val src = writeSource(approved = true)
        Files.writeString(src.resolve("id_history.yaml"), "tombstones:\n  - {id: voc_000001, removed_in: \"0.9.0\"}\n")
        assertFalse(ContentBuilder(options(src, dev = false)).build().ok)
    }

    @Test fun `bad id format fails`() {
        val src = writeSource(approved = true)
        val f = src.resolve("units/unit_a0_01.yaml")
        Files.writeString(f, Files.readString(f).replace("les_a0_001", "lesson1"))
        assertFalse(ContentBuilder(options(src, dev = false)).build().ok)
    }

    @Test fun shard() {
        assertEquals("23", Ids.shard("aud_vi_000123_v2"))
        assertEquals("45", Ids.shard("img_000045"))
    }

    @Test fun csv() {
        val rows = Csv.parse("a,b\n\"x, y\",\"say \"\"hi\"\"\"\n")
        assertEquals(mapOf("a" to "x, y", "b" to "say \"hi\""), rows.single())
    }
}
