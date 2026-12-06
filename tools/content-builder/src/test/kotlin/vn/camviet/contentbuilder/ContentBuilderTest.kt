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
        assertEquals("audio/01/aud_vi_000001_v1_f.opus", pack.files.single().path)
        val dbManifest = PackManifest.parse(Files.readString(o.outDb.resolve("content_manifest.json")))
        assertEquals(Sha256.of(o.outDb.resolve("content.db")), dbManifest.files.single().sha256)

        DriverManager.getConnection("jdbc:sqlite:${o.outDb.resolve("content.db")}").use { c ->
            c.createStatement().use { st ->
                st.executeQuery("PRAGMA user_version").use { assertEquals(ContentSchema.VERSION, it.getInt(1)) }
                st.executeQuery("SELECT path, sha256 FROM audio_file").use {
                    assertTrue(it.next()); assertEquals(pack.files.single().sha256, it.getString(2))
                }
                st.executeQuery("SELECT item_id FROM lesson_item WHERE lesson_id='les_a0_001'").use {
                    assertTrue(it.next()); assertEquals("voc_000001", it.getString(1))
                }
            }
        }
    }

    @Test fun `spelling clips of shipped words are packed`() {
        val src = writeSource(approved = true)
        Files.writeString(src.resolve("audio_registry.csv"), Files.readString(src.resolve("audio_registry.csv")) +
            "aud_vi_200176_v1,xờ,spelling,vbee_hn_01,1,400,s1.opus,approved\n")
        Files.write(src.resolve("audio/s1.opus"), byteArrayOf(5, 6, 7))
        Files.createDirectories(src.resolve("spelling"))
        Files.writeString(src.resolve("spelling/spelling.json"), """
            {"version": 1, "review": {"vi": "approved", "km": "draft"},
             "labels": {"button_km": "ប្រកប", "button_vi": "Đánh vần", "tip_km": "t", "tip_vi": "t"},
             "words": [
               {"vocab": "voc_000001", "word_vi": "xin chào", "syllables": [{"text": "xin", "steps": [{"show": "x", "say": "xờ", "audio": "aud_vi_200176_v1"}]}],
                "whole": {"show": "xin chào", "say": "xin chào", "audio": "aud_vi_000001_v1"}},
               {"vocab": "voc_000099", "word_vi": "nope", "syllables": [{"text": "a", "steps": [{"show": "a", "say": "a", "audio": "aud_vi_200177_v1"}]}]}
             ]}
        """.trimIndent())
        val o = options(src, dev = false)
        val report = ContentBuilder(o).build()
        assertTrue(report.render(), report.ok)
        // voc_000099 does not ship, so its missing clip is not needed.
        assertEquals(2, report.audioClips)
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

    @Test fun `git lfs pointer instead of audio fails even in dev`() {
        val src = writeSource(approved = true)
        Files.writeString(src.resolve("audio/a1.opus"),
            "version https://git-lfs.github.com/spec/v1\noid sha256:abc\nsize 2866\n")
        for (dev in listOf(false, true)) {
            val r = ContentBuilder(options(src, dev)).build()
            assertTrue(r.errors.joinToString(), r.errors.any { "Git LFS pointer" in it })
        }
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

    // ---- units/extended (schema v2) ----

    private fun writeExtended(src: Path, approved: Boolean, questions: String = DEFAULT_QUESTIONS, dialogueImage: String? = null) {
        Files.createDirectories(src.resolve("units/extended"))
        val st = if (approved) "approved" else "draft"
        Files.writeString(src.resolve("units/extended/unit_a0_01.yaml"), """
unit: unit_a0_01
review: { vi: $st, km: $st, safety_checked: $approved }
lessons:
  - lesson: les_a0_001
    objectives_vi: ["Chào hỏi."]
    objectives_km: ["ជម្រាបសួរ។"]
    knowledge_points:
      - id: kp_a0_001_01
        type: culture
        explanation_vi: "Chào + anh / chị."
        explanation_km: "Chào + បង។"
        variants:
          - { context_track: all, example_vi: "Xin chào!", example_km: "សួស្តី!", audio: aud_vi_000001_v1 }
          - { context_track: worker, example_vi: "Chào anh!", example_km: "ជម្រាបសួរបង!", audio: aud_vi_100003_v1 }
    dialogues:
      - id: dlg_a0_001_01
        scenario: school
        context_track: student
${dialogueImage?.let { "        image: $it\n" }.orEmpty()}        lines:
          - { speaker: "Lan", text_vi: "Chào bạn!", text_km: "សួស្តីមិត្ត!" }
          - { speaker: "Sokha", text_vi: "Tạm biệt!", text_km: "លាហើយ!" }
    questions:
$questions
""".trimStart())
    }

    @Test fun `extended lessons are written to schema v2 tables`() {
        val src = writeSource(approved = true)
        writeExtended(src, approved = true, dialogueImage = "img_000085")
        Files.writeString(src.resolve("image_registry.csv"),
            "image_id,file,alt_km,alt_vi,review_status\nimg_000085,img_000085.webp,ឡាន និងសុខា,Lan và Sokha,generated\n")
        Files.createDirectories(src.resolve("images")); Files.write(src.resolve("images/img_000085.webp"), byteArrayOf(1, 2))
        val o = options(src, dev = true) // dev: aud_vi_100003_v1 is not produced yet
        val report = ContentBuilder(o).build()
        assertTrue(report.render(), report.ok)
        assertEquals(1, report.knowledgePoints); assertEquals(1, report.dialogues); assertEquals(4, report.questions)
        DriverManager.getConnection("jdbc:sqlite:${o.outDb.resolve("content.db")}").use { c ->
            c.createStatement().use { st ->
                st.executeQuery("SELECT text_km FROM lesson_objective WHERE lesson_id='les_a0_001'").use { assertTrue(it.next()); assertEquals("ជម្រាបសួរ។", it.getString(1)) }
                // Existing clip kept, missing clip becomes NULL (text only).
                st.executeQuery("SELECT audio_id FROM kp_example ORDER BY ord").use {
                    assertTrue(it.next()); assertEquals("aud_vi_000001_v1", it.getString(1))
                    assertTrue(it.next()); assertEquals(null, it.getString(1))
                }
                st.executeQuery("SELECT COUNT(*) FROM dialogue_line WHERE dialogue_id='dlg_a0_001_01'").use { assertEquals(2, it.getInt(1)) }
                // Dialogue scene illustration (schema v4) is referenced and packed.
                st.executeQuery("SELECT image_id FROM dialogue WHERE dialogue_id='dlg_a0_001_01'").use { assertTrue(it.next()); assertEquals("img_000085", it.getString(1)) }
                st.executeQuery("SELECT path FROM image_asset WHERE image_id='img_000085'").use { assertTrue(it.next()); assertEquals("img/85/img_000085.webp", it.getString(1)) }
                st.executeQuery("SELECT type, payload FROM question ORDER BY ord").use {
                    val rows = buildList { while (it.next()) add(it.getString(1) to vn.camviet.domain.content.QuestionPayload.parse(it.getString(2))) }
                    assertEquals(listOf("mcq", "match", "order_words", "fill_blank"), rows.map { r -> r.first })
                    assertEquals(listOf("b"), rows[0].second.answerIds)
                    assertEquals(2, rows[1].second.pairs.size)
                    assertEquals("Tôi tên là Sokha", rows[2].second.answerText)
                    assertEquals("Campuchia", rows[3].second.answerText)
                }
            }
        }
    }

    @Test fun `release refuses unapproved extended blocks and dev accepts them`() {
        val src = writeSource(approved = true)
        writeExtended(src, approved = false)
        assertTrue(ContentBuilder(options(src, dev = false)).build().errors.any { "extended/unit_a0_01:les_a0_001" in it })
        assertTrue(ContentBuilder(options(src, dev = true)).build().ok)
    }

    @Test fun `broken questions fail the build`() {
        val bad = """
      - { id: q_a0_001_01, type: mcq, prompt_km: "?", options: [ { id: a, text: "x" }, { id: b, text: "y" } ], answer: [c] }
      - { id: q_a0_001_02, type: order_words, prompt_km: "?", tokens: ["Tôi", "là"], answer: "Tôi tên là" }
      - { id: q_a0_001_03, type: fill_blank, prompt_vi: "no blank", answer: "x" }
      - { id: q_a0_001_04, type: listen_choose, prompt_km: "?", options: [ { id: a, text: "x" }, { id: b, text: "y" } ], answer: [a] }
      - { id: q_a0_001_05, type: essay, prompt_km: "?" }
      - { id: q_a0_001_06, type: match, prompt_km: "?", pairs: [ { left: "a", right: "b" } ], difficulty: 9 }
""".trimStart('\n')
        val src = writeSource(approved = true)
        writeExtended(src, approved = true, questions = bad)
        val errors = ContentBuilder(options(src, dev = true)).build().errors
        for (id in listOf("q_a0_001_01", "q_a0_001_02", "q_a0_001_03", "q_a0_001_04", "q_a0_001_05", "q_a0_001_06")) {
            assertTrue("$id in $errors", errors.any { id in it })
        }
    }

    @Test fun `extended block for an unknown lesson fails`() {
        val src = writeSource(approved = true)
        writeExtended(src, approved = true)
        val f = src.resolve("units/extended/unit_a0_01.yaml")
        Files.writeString(f, Files.readString(f).replace("lesson: les_a0_001", "lesson: les_a0_099"))
        assertTrue(ContentBuilder(options(src, dev = true)).build().errors.any { "les_a0_099" in it })
    }

    private companion object {
        const val DEFAULT_QUESTIONS = """      - id: q_a0_001_02
        type: mcq
        prompt_km: "តើអ្នកនិយាយអ្វី?"
        options: [ { id: a, text: "Chào em!" }, { id: b, text: "Chào anh!" } ]
        answer: [b]
        explanation_vi: "Anh."
        context_track: all
        difficulty: 1
      - { id: q_a0_001_03, type: match, prompt_km: "ផ្គូផ្គង", pairs: [ { left: "vâng", right: "បាទ" }, { left: "không", right: "ទេ" } ] }
      - { id: q_a0_001_04, type: order_words, prompt_km: "រៀប", tokens: ["tên", "Tôi", "Sokha", "là"], answer: "Tôi tên là Sokha" }
      - { id: q_a0_001_05, type: fill_blank, prompt_vi: "Tôi là người ____.", answer: "Campuchia" }
"""
    }

    // ---- two voices (schema v3) ----

    private fun twoVoices(src: Path, maleStatus: String = "approved", maleFile: Boolean = true) {
        Files.writeString(src.resolve("audio_registry.csv"),
            "audio_id,text_vi,source_ref,voice_id,version,duration_ms,file,review_status,voice\n" +
                "aud_vi_000001_v1,xin chào,voc_000001,vbee_hn_f1,1,900,female/01/a_female.opus,approved,female\n" +
                "aud_vi_000001_v1,xin chào,voc_000001,vbee_hn_m1,1,950,male/01/a_male.opus,$maleStatus,male\n")
        Files.createDirectories(src.resolve("audio/female/01")); Files.createDirectories(src.resolve("audio/male/01"))
        Files.write(src.resolve("audio/female/01/a_female.opus"), byteArrayOf(1, 2, 3))
        if (maleFile) Files.write(src.resolve("audio/male/01/a_male.opus"), byteArrayOf(4, 5, 6, 7))
    }

    @Test fun `both voices are packed and listed per voice`() {
        val src = writeSource(approved = true)
        twoVoices(src)
        val o = options(src, dev = false)
        val report = ContentBuilder(o).build()
        assertTrue(report.render(), report.ok)
        assertEquals(mapOf("female" to 1, "male" to 1), report.audioByVoice)
        val pack = PackManifest.parse(Files.readString(o.outPack.resolve("manifest.json")))
        assertEquals(setOf("audio/01/aud_vi_000001_v1_f.opus", "audio/01/aud_vi_000001_v1_m.opus"), pack.files.map { it.path }.toSet())
        DriverManager.getConnection("jdbc:sqlite:${o.outDb.resolve("content.db")}").use { c ->
            c.createStatement().use { st ->
                st.executeQuery("SELECT voice, voice_id, bytes, pack FROM audio_file ORDER BY voice").use {
                    assertTrue(it.next()); assertEquals("female", it.getString(1)); assertEquals(3, it.getLong(3))
                    assertTrue(it.next()); assertEquals("male", it.getString(1)); assertEquals("vbee_hn_m1", it.getString(2))
                    assertEquals("pack_core", it.getString(4))
                }
                st.executeQuery("SELECT COUNT(*) FROM audio_asset").use { assertEquals(1, it.getInt(1)) }
            }
        }
    }

    @Test fun `release ships only the approved voice and warns`() {
        val src = writeSource(approved = true)
        twoVoices(src, maleStatus = "generated")
        val report = ContentBuilder(options(src, dev = false)).build()
        assertTrue(report.render(), report.ok)
        assertEquals(mapOf("female" to 1), report.audioByVoice)
        assertTrue(report.warnings.any { "only female voice" in it })
    }

    @Test fun `second voice can go to its own pack`() {
        val src = writeSource(approved = true)
        twoVoices(src)
        val malePack = tmp.root.toPath().resolve("pack_voice_male")
        val o = options(src, dev = false).copy(voicePacks = mapOf("female" to "pack_core", "male" to "pack_voice_male"),
            extraPackDirs = mapOf("pack_voice_male" to malePack))
        val report = ContentBuilder(o).build()
        assertTrue(report.render(), report.ok)
        assertEquals(listOf("audio/01/aud_vi_000001_v1_m.opus"), PackManifest.parse(Files.readString(malePack.resolve("pack_voice_male_manifest.json"))).files.map { it.path })
        assertEquals(4L, report.packSizes["pack_voice_male"])
    }

    @Test fun `voice pack without recordings still gets an empty manifest`() {
        val src = writeSource(approved = true)
        twoVoices(src, maleFile = false)
        val malePack = tmp.root.toPath().resolve("pack_voice_male")
        val o = options(src, dev = true).copy(voicePacks = mapOf("female" to "pack_core", "male" to "pack_voice_male"),
            extraPackDirs = mapOf("pack_voice_male" to malePack))
        val report = ContentBuilder(o).build()
        assertTrue(report.render(), report.ok)
        assertTrue(PackManifest.parse(Files.readString(malePack.resolve("pack_voice_male_manifest.json"))).files.isEmpty())
    }

    @Test fun `bad voice rows fail`() {
        val src = writeSource(approved = true)
        Files.writeString(src.resolve("audio_registry.csv"),
            "audio_id,text_vi,source_ref,voice_id,version,duration_ms,file,review_status,voice\n" +
                "aud_vi_000001_v1,xin chào,voc_000001,v,1,900,a1.opus,approved,robot\n" +
                "aud_vi_000001_v1,xin chao,voc_000001,v,1,900,a1.opus,approved,female\n" +
                "aud_vi_000001_v1,xin chào,voc_000001,v,1,900,a1.opus,approved,female\n")
        val errors = ContentBuilder(options(src, dev = false)).build().errors
        assertTrue(errors.toString(), errors.any { "voice 'robot'" in it })
        assertTrue(errors.toString(), errors.any { "two rows for voice female" in it })
        assertTrue(errors.toString(), errors.any { "different text_vi" in it })
    }
}
