package vn.camviet.contentbuilder

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import vn.camviet.domain.integrity.Sha256
import vn.camviet.domain.manifest.ManifestFile
import vn.camviet.domain.manifest.PackManifest
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.sql.DriverManager
import java.text.Normalizer
import java.time.LocalDate
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readText

private val LFS_MAGIC = "version https://git-lfs.github.com/spec/".toByteArray()

data class BuildOptions(
    val src: Path,
    val outDb: Path,
    val outPack: Path,
    val packVersion: String,
    val minAppVersion: Int = 1,
    /** Dev mode: draft content and missing audio files are allowed (warnings only). Never for release. */
    val dev: Boolean = false,
    val packBudgetBytes: Long = 100L * 1024 * 1024,
    val createdAt: String = LocalDate.now().toString(),
    /** Asset pack of each voice. Default: both voices install-time in pack_core. */
    val voicePacks: Map<String, String> = VOICES.associateWith { CORE_PACK },
    /** Output assets folder of every pack other than pack_core (e.g. a fast-follow voice pack). */
    val extraPackDirs: Map<String, Path> = emptyMap(),
    /** Budget of packs other than pack_core (fast-follow limit we set ourselves, TECH_DESIGN_PHASE1 §5). */
    val extraPackBudgetBytes: Long = 512L * 1024 * 1024,
) {
    fun packDir(pack: String): Path? = if (pack == CORE_PACK) outPack else extraPackDirs[pack]

    companion object {
        const val CORE_PACK = "pack_core"
    }
}

data class BuildReport(
    val errors: List<String>,
    val warnings: List<String>,
    val lessons: Int,
    val vocab: Int,
    val audioClips: Int,
    val audioMillis: Long,
    val packBytes: Long,
    val dbBytes: Long,
    /** Audio files per voice (female/male). */
    val audioByVoice: Map<String, Int> = emptyMap(),
    /** Bytes per asset pack. */
    val packSizes: Map<String, Long> = emptyMap(),
    val knowledgePoints: Int = 0,
    val dialogues: Int = 0,
    val questions: Int = 0,
) {
    val ok get() = errors.isEmpty()
    fun render(): String = buildString {
        appendLine("Content build: ${if (ok) "OK" else "FAILED"}")
        appendLine("  lessons=$lessons vocab=$vocab knowledge_points=$knowledgePoints dialogues=$dialogues questions=$questions")
        appendLine("  audio files=$audioClips ${audioByVoice.entries.joinToString(" ") { "${it.key}=${it.value}" }} (${audioMillis / 1000}s)")
        appendLine("  content.db=${dbBytes / 1024} KB, " + packSizes.entries.joinToString(", ") { "${it.key}=${it.value / 1024} KB" })
        warnings.forEach { appendLine("  WARN  $it") }
        errors.forEach { appendLine("  ERROR $it") }
    }
}

class ContentBuilder(private val o: BuildOptions) {
    private val errors = mutableListOf<String>()
    private val warnings = mutableListOf<String>()
    private val yaml = Yaml(configuration = YamlConfiguration(strictMode = true))

    private fun isLfsPointer(f: Path): Boolean = Files.size(f) < 1024 &&
        Files.newInputStream(f).use { it.readNBytes(LFS_MAGIC.size) }.contentEquals(LFS_MAGIC)

    private fun problem(msg: String, devTolerated: Boolean = false) {
        if (devTolerated && o.dev) warnings += msg else errors += msg
    }

    /**
     * Clips of the situational phrasebook (the JSON files in content/phrasebook, read by :feature:practice).
     * They ship in the same packs as the lesson clips.
     */
    private fun phrasebookAudio(audio: List<AudioRow>): Set<String> {
        val dir = o.src.resolve("phrasebook")
        if (!Files.isDirectory(dir)) return emptySet()
        val known = audio.map { it.audioId }.toSet()
        return Files.list(dir).use { s -> s.filter { it.isRegularFile() && it.extension == "json" }.sorted().toList() }
            .flatMap { f -> vn.camviet.domain.practice.Phrasebook.parse(f.readText()).phrases.mapNotNull { p -> p.audio?.let { p.id to it } } }
            .onEach { (id, a) -> if (a !in known) problem("phrasebook $id: audio $a not in audio_registry.csv", devTolerated = true) }
            .map { it.second }.toSet()
    }

    /**
     * Clips of the đánh vần steps (content/spelling/spelling.json, bundled as an app asset by :feature:lesson).
     * Only words that ship get their clips packed.
     */
    private fun spellingAudio(audio: List<AudioRow>, vocabIds: Set<String>): Set<String> {
        val f = o.src.resolve("spelling/spelling.json")
        if (!Files.exists(f)) return emptySet()
        val book = vn.camviet.domain.learning.SpellingBook.parse(f.readText())
        val known = audio.map { it.audioId }.toSet()
        val ids = book.words.filter { it.vocab in vocabIds }
            .flatMap { w -> w.syllables.flatMap { s -> s.steps.map { it.audio } } + listOfNotNull(w.whole?.audio) }.toSet()
        ids.filter { it !in known }.forEach { problem("spelling: audio $it not in audio_registry.csv", devTolerated = true) }
        return ids
    }

    fun build(): BuildReport {
        val levels = yaml.decodeFromString(LevelsFile.serializer(), o.src.resolve("levels.yaml").readText()).levels
        val units = Files.list(o.src.resolve("units")).use { s ->
            s.filter { it.isRegularFile() && it.extension == "yaml" }.sorted().toList()
        }.map { yaml.decodeFromString(UnitFile.serializer(), it.readText()) }
        val extDir = o.src.resolve("units/extended")
        val extendedFiles = if (Files.isDirectory(extDir)) Files.list(extDir).use { s ->
            s.filter { it.isRegularFile() && it.extension == "yaml" }.sorted().toList()
        }.map { yaml.decodeFromString(ExtendedUnitFile.serializer(), it.readText()) } else emptyList()
        val audio = readCsv("audio_registry.csv").map {
            AudioRow(it.req("audio_id"), it.req("text_vi"), it.req("source_ref"), it.req("voice_id"),
                it.req("version").toInt(), it.req("duration_ms").toInt(), it.req("file"), it.req("review_status"),
                // Registries from before the two-voice change have no column: female.
                voice = it["voice"]?.takeIf { v -> v.isNotEmpty() } ?: "female")
        }
        val images = readCsv("image_registry.csv").map {
            ImageRow(it.req("image_id"), it.req("file"), it.req("alt_km"), it.req("alt_vi"), it.req("review_status"))
        }
        val history = o.src.resolve("id_history.yaml").takeIf { Files.exists(it) }
            ?.let { yaml.decodeFromString(IdHistoryFile.serializer(), it.readText()) } ?: IdHistoryFile()
        val previousIds = o.src.resolve("release/previous_ids.txt").takeIf { Files.exists(it) }
            ?.readText()?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() && !it.startsWith("#") }?.toSet() ?: emptySet()

        // ---- select content: only approved (+ safety checked) unless dev ----
        val lessons = units.flatMap { u -> u.lessons.map { u.unit to it } }.filter { (_, l) ->
            val approved = l.reviewStatus == "approved" && l.safetyChecked
            if (!approved) problem("${l.id}: review_status=${l.reviewStatus}, safety_checked=${l.safetyChecked} (only approved + safety checked ships)", devTolerated = true)
            approved || o.dev
        }
        val vocab = units.flatMap { it.vocab }.filter { v ->
            val approved = v.reviewStatus == "approved"
            if (!approved) problem("${v.id}: review_status=${v.reviewStatus}", devTolerated = true)
            approved || o.dev
        }

        val selectedLessons = lessons.associate { (u, l) -> l.id to u.id }
        val extended = extendedFiles.flatMap { f -> f.lessons.map { ExtLesson(f.unit, f.review, it) } }.filter { e ->
            if (!e.review.approved) problem("extended/${e.unitId}:${e.src.lesson}: review vi=${e.review.vi}, km=${e.review.km}, safety_checked=${e.review.safetyChecked} (only approved + safety checked ships)", devTolerated = true)
            (e.review.approved || o.dev) && (e.src.lesson in selectedLessons || units.none { u -> u.lessons.any { it.id == e.src.lesson } })
        }
        extended.groupBy { it.src.lesson }.filter { it.value.size > 1 }.keys.forEach { problem("lesson $it has more than one extended block") }

        validate(levels, units, lessons.map { it.second }, vocab, audio, images, history, previousIds, extended, selectedLessons)

        // ---- copy assets into the pack and compute the manifest ----
        // Every pack gets a manifest, even an empty one (a voice not recorded yet), so the app can tell "empty" from "missing".
        val packFiles = (o.voicePacks.values + BuildOptions.CORE_PACK).toSet()
            .associateWith { mutableListOf<ManifestFile>() }.toMutableMap()
        val audioFiles = mutableListOf<PackedAudio>()
        val usedAudio = vocab.mapNotNull { it.audio }.toSet() + extended.flatMap { it.src.audioRefs() } + phrasebookAudio(audio) +
            spellingAudio(audio, vocab.map { it.id }.toSet())
        for (pack in o.voicePacks.values.toSet()) if (o.packDir(pack) == null) problem("voice pack $pack has no output folder")
        if (errors.isEmpty()) {
            (o.voicePacks.values + BuildOptions.CORE_PACK).toSet().forEach { resetDir(o.packDir(it)!!) }
            // Release ships approved recordings only; dev ships every recording that has a file.
            for (a in audio.filter { it.audioId in usedAudio && (o.dev || it.reviewStatus == "approved") }) {
                val srcFile = o.src.resolve("audio").resolve(a.file)
                if (!Files.exists(srcFile)) { problem("${a.audioId}: missing file audio/${a.file} (${a.voice})", devTolerated = true); continue }
                if (isLfsPointer(srcFile)) {
                    // A checkout without `git lfs pull` has 130-byte text stubs instead of audio: never pack them.
                    problem("${a.audioId}: audio/${a.file} is a Git LFS pointer, not audio. Run `git lfs install && git lfs pull`.")
                    continue
                }
                val pack = o.voicePacks.getValue(a.voice)
                val rel = "audio/${Ids.shard(a.audioId)}/${a.audioId}_${VOICE_CODES.getValue(a.voice)}.${srcFile.extension}"
                val mf = copyInto(srcFile, rel, pack)
                packFiles.getOrPut(pack) { mutableListOf() } += mf
                audioFiles += PackedAudio(a, pack, mf)
            }
            audio.filter { it.audioId in usedAudio }.map { it.audioId }.toSet().forEach { id ->
                val packed = audioFiles.filter { it.row.audioId == id }.map { it.row.voice }.toSet()
                if (packed.isNotEmpty() && packed.size < VOICES.size) {
                    warnings += "$id: only ${packed.joinToString()} voice packed; the app falls back to it"
                }
            }
            val usedImages = vocab.mapNotNull { it.image }.toSet() + extended.flatMap { it.src.imageRefs() }
            for (im in images.filter { it.imageId in usedImages }) {
                val srcFile = o.src.resolve("images").resolve(im.file)
                if (!Files.exists(srcFile)) { problem("${im.imageId}: missing file images/${im.file}", devTolerated = true); continue }
                packFiles.getValue(BuildOptions.CORE_PACK) += copyInto(srcFile, "img/${Ids.shard(im.imageId)}/${im.imageId}.${srcFile.extension}", BuildOptions.CORE_PACK)
            }
        }
        val packSizes = packFiles.mapValues { (_, f) -> f.sumOf { it.bytes } }
        for ((pack, bytes) in packSizes) {
            val budget = if (pack == BuildOptions.CORE_PACK) o.packBudgetBytes else o.extraPackBudgetBytes
            if (bytes > budget) problem("$pack is ${bytes / 1048576} MB, budget ${budget / 1048576} MB (P-011, D-015)")
            else if (bytes > budget * 9 / 10) warnings += "$pack above 90% of its budget"
        }
        val packBytes = packSizes[BuildOptions.CORE_PACK] ?: 0L
        val audioPaths = audioFiles.map { it.row.audioId }.toSet()

        var dbBytes = 0L
        if (errors.isEmpty()) {
            for ((pack, files) in packFiles) {
                PackManifest(contentPackId = pack.removePrefix("pack_"), packVersion = o.packVersion, schemaVersion = ContentSchema.VERSION,
                    minAppVersion = o.minAppVersion, createdAt = o.createdAt, files = files)
                    .also { Files.writeString(o.packDir(pack)!!.resolve(PackManifest.fileName(pack)), it.encode()) }
            }
            dbBytes = writeDb(levels, units, lessons, vocab, audio.filter { it.audioId in audioPaths }, audioFiles,
                images, packFiles, history, extended)
        }
        collapseMissingAssetWarnings()

        return BuildReport(errors, warnings, lessons.size, vocab.size, audioFiles.size,
            audioFiles.sumOf { it.row.durationMs.toLong() }, packBytes, dbBytes,
            audioByVoice = audioFiles.groupingBy { it.row.voice }.eachCount(),
            packSizes = packSizes,
            knowledgePoints = extended.sumOf { it.src.knowledgePoints.size },
            dialogues = extended.sumOf { it.src.dialogues.size },
            questions = extended.sumOf { it.src.questions.size })
    }

    private fun validate(
        levels: List<LevelSrc>, units: List<UnitFile>, lessons: List<LessonSrc>, vocab: List<VocabSrc>,
        audio: List<AudioRow>, images: List<ImageRow>, history: IdHistoryFile, previousIds: Set<String>,
        extended: List<ExtLesson>, selectedLessons: Map<String, String>,
    ) {
        val tombstoned = history.tombstones.map { it.id }.toSet()
        val redirected = history.redirects.map { it.old }.toSet()
        val all = mutableListOf<String>()
        fun id(id: String, re: Regex, kind: String) {
            if (!re.matches(id)) problem("$kind id '$id' does not match ${re.pattern}")
            if (id in tombstoned) problem("$id was deleted before (id_tombstone); IDs are never reused")
            all += id
        }
        levels.forEach { id(it.id, Ids.level, "level") }
        units.forEach { u ->
            id(u.unit.id, Ids.unit, "unit")
            if (levels.none { it.id == u.unit.level }) problem("${u.unit.id}: unknown level ${u.unit.level}")
        }
        lessons.forEach { l ->
            id(l.id, Ids.lesson, "lesson")
            if (l.contextTrack !in CONTEXT_TRACKS) problem("${l.id}: context_track ${l.contextTrack}")
            l.vocab.forEach { v -> if (vocab.none { it.id == v }) problem("${l.id}: vocab $v not found or not approved") }
        }
        val audioIds = audio.map { it.audioId }.toSet()
        val imageIds = images.map { it.imageId }.toSet()
        vocab.forEach { v ->
            id(v.id, Ids.vocab, "vocab")
            if (v.contextTrack !in CONTEXT_TRACKS) problem("${v.id}: context_track ${v.contextTrack}")
            if (v.audio == null) problem("${v.id}: no audio_id", devTolerated = true)
            v.audio?.let { a ->
                if (a !in audioIds) problem("${v.id}: audio $a not in audio_registry.csv", devTolerated = true)
                audio.filter { it.audioId == a }.takeIf { it.isNotEmpty() }?.let { rows ->
                    if (rows.none { it.reviewStatus == "approved" }) problem("$a: no approved voice (${rows.joinToString { "${it.voice}=${it.reviewStatus}" }})", devTolerated = true)
                    val row = rows.first()
                    if (!row.voiceId.isNotBlank()) problem("$a: voice_id missing")
                }
            }
            v.image?.let { if (it !in imageIds) problem("${v.id}: image $it not in image_registry.csv", devTolerated = true) }
            checkText(v.id, v.wordVi); checkText(v.id, v.meaningKm)
        }
        // One representative row per clip for the checks of extended content: an approved voice if any.
        val audioById = audio.groupBy { it.audioId }.mapValues { (_, rows) -> rows.firstOrNull { it.reviewStatus == "approved" } ?: rows.first() }
        audio.forEach { if (it.voice !in VOICES) problem("${it.audioId}: voice '${it.voice}' (one of $VOICES)") }
        audio.groupBy { it.audioId to it.voice }.filter { it.value.size > 1 }.keys.forEach { (id, v) -> problem("$id: two rows for voice $v") }
        audio.groupBy { it.audioId }.filter { (_, rows) -> rows.map { it.textVi }.toSet().size > 1 }.keys.forEach { problem("$it: voices have different text_vi") }
        val questionCount = extended.associate { it.src.lesson to it.src.questions.size }
        lessons.forEach { l ->
            if (l.vocab.size < 2 && (questionCount[l.id] ?: 0) == 0) {
                warnings += "${l.id}: fewer than 2 words and no authored questions: the lesson quiz will be empty"
            }
        }
        extended.forEach { e ->
            validateExtended(e, selectedLessons[e.src.lesson], audioById, imageIds,
                problem = { m, tolerated -> problem(m, devTolerated = tolerated) }, checkText = ::checkText, id = ::id)
        }
        audio.distinctBy { it.audioId }.forEach { id(it.audioId, Ids.audio, "audio") }
        images.forEach { id(it.imageId, Ids.image, "image") }
        all.groupingBy { it }.eachCount().filter { it.value > 1 }.forEach { problem("duplicate id ${it.key}") }

        // Removed since last release must be redirected or tombstoned (progress keeps stable IDs).
        val current = all.toSet()
        (previousIds - current - tombstoned - redirected).forEach {
            problem("$it shipped in the previous release but is gone: add it to id_history.yaml")
        }
    }

    private fun checkText(owner: String, s: String) {
        if (Normalizer.normalize(s, Normalizer.Form.NFC) != s) problem("$owner: text is not Unicode NFC: '$s'")
        if (s.any { it == '​' || it == '﻿' }) problem("$owner: zero-width space/BOM in '$s'")
    }

    private fun writeDb(
        levels: List<LevelSrc>, units: List<UnitFile>, lessons: List<Pair<UnitSrc, LessonSrc>>, vocab: List<VocabSrc>,
        audio: List<AudioRow>, audioFiles: List<PackedAudio>, images: List<ImageRow>,
        packFiles: Map<String, List<ManifestFile>>, history: IdHistoryFile, extended: List<ExtLesson>,
    ): Long {
        val audioIds = audioFiles.map { it.row.audioId }.toSet()
        Files.createDirectories(o.outDb)
        val db = o.outDb.resolve("content.db")
        Files.deleteIfExists(db)
        DriverManager.getConnection("jdbc:sqlite:${db.toAbsolutePath()}").use { c ->
            c.autoCommit = false
            c.createStatement().use { st -> ContentSchema.ddl.forEach(st::execute) }
            fun insert(sql: String, vararg rows: List<Any?>) = c.prepareStatement(sql).use { ps ->
                rows.forEach { r -> r.forEachIndexed { i, v -> ps.setObject(i + 1, v) }; ps.addBatch() }
                ps.executeBatch()
            }
            fun <T> insertAll(sql: String, items: List<T>, map: (T) -> List<Any?>) = insert(sql, *items.map(map).toTypedArray())

            insertAll("INSERT INTO meta VALUES (?,?)", listOf(
                "pack_version" to o.packVersion, "schema_version" to ContentSchema.VERSION.toString(),
                "min_app_version" to o.minAppVersion.toString(), "created_at" to o.createdAt, "dev_build" to o.dev.toString(),
            )) { listOf(it.first, it.second) }
            insertAll("INSERT INTO level VALUES (?,?,?,?)", levels) { listOf(it.id, it.titleKm, it.titleVi, it.order) }
            insertAll("INSERT INTO unit VALUES (?,?,?,?,?,?)", units.map { it.unit }) {
                listOf(it.id, it.level, it.titleKm, it.titleVi, it.order, it.topics.joinToString(","))
            }
            insertAll("INSERT INTO lesson VALUES (?,?,?,?,?,?,?)", lessons) { (u, l) ->
                listOf(l.id, u.id, l.order, l.titleKm, l.titleVi, l.contextTrack, l.contentVersion)
            }
            insertAll("INSERT INTO lesson_item VALUES (?,?,?,?)", lessons.flatMap { (_, l) ->
                l.vocab.mapIndexed { i, v -> listOf(l.id, i, "vocab", v) }
            }) { it }
            insertAll("INSERT INTO vocab VALUES (?,?,?,?,?,?,?,?)", vocab) {
                listOf(it.id, it.wordVi, it.meaningKm, it.note, it.pos, it.audio?.takeIf { a -> a in audioIds }, it.image, it.contextTrack)
            }
            insertAll("INSERT INTO audio_asset VALUES (?,?,?,?)", audio.distinctBy { it.audioId }) {
                listOf(it.audioId, it.textVi, it.sourceRef, it.version)
            }
            insertAll("INSERT INTO audio_file VALUES (?,?,?,?,?,?,?,?)", audioFiles) {
                listOf(it.row.audioId, it.row.voice, it.row.voiceId, it.file.path, it.file.sha256, it.file.bytes, it.row.durationMs, it.pack)
            }
            val imageFiles = packFiles.getValue(BuildOptions.CORE_PACK).filter { it.path.startsWith("img/") }.associateBy { it.path.substringAfterLast('/').substringBeforeLast('.') }
            insertAll("INSERT INTO image_asset VALUES (?,?,?,?,?,?)", images.filter { it.imageId in imageFiles }) {
                val f = imageFiles.getValue(it.imageId)
                listOf(it.imageId, f.path, f.sha256, it.altKm, it.altVi, "pack_core")
            }
            insertAll("INSERT INTO asset_file VALUES (?,?,?,?)", packFiles.flatMap { (pack, fs) -> fs.map { pack to it } }) { (pack, f) ->
                listOf(f.path, pack, f.sha256, f.bytes)
            }
            insertAll("INSERT INTO id_redirect VALUES (?,?)", history.redirects) { listOf(it.old, it.new) }
            insertAll("INSERT INTO id_tombstone VALUES (?,?)", history.tombstones) { listOf(it.id, it.removedIn) }
            writeExtended({ sql, rows -> insert(sql, *rows.toTypedArray()) }, extended, audioIds, imageFiles.keys)
            c.createStatement().use { it.execute("PRAGMA user_version = ${ContentSchema.VERSION}") }
            c.commit()
        }
        DriverManager.getConnection("jdbc:sqlite:${db.toAbsolutePath()}").use { c ->
            c.createStatement().use { it.execute("VACUUM") }
        }
        val sha = Sha256.of(db)
        val bytes = Files.size(db)
        PackManifest(contentPackId = "content_db", packVersion = o.packVersion, schemaVersion = ContentSchema.VERSION,
            minAppVersion = o.minAppVersion, createdAt = o.createdAt, files = listOf(ManifestFile("content.db", sha, bytes)))
            .also { Files.writeString(o.outDb.resolve("content_manifest.json"), it.encode()) }
        return bytes
    }

    private fun writeExtended(
        insertRows: (String, List<List<Any?>>) -> Unit,
        extended: List<ExtLesson>, audioIds: Set<String>, imageIds: Set<String>,
    ) {
        fun a(id: String?) = id?.takeIf { it in audioIds } // missing clip (dev) → text only
        fun i(id: String?) = id?.takeIf { it in imageIds }
        val ls = extended.map { it.src }
        insertRows("INSERT INTO lesson_objective VALUES (?,?,?,?)", ls.flatMap { l ->
            l.objectivesVi.zip(l.objectivesKm).mapIndexed { n, (vi, km) -> listOf(l.lesson, n, vi, km) }
        })
        insertRows("INSERT INTO knowledge_point VALUES (?,?,?,?,?,?)", ls.flatMap { l ->
            l.knowledgePoints.mapIndexed { n, kp -> listOf(kp.id, l.lesson, n, kp.type, kp.explanationVi, kp.explanationKm) }
        })
        insertRows("INSERT INTO kp_example VALUES (?,?,?,?,?,?,?)", ls.flatMap { l -> l.knowledgePoints }.flatMap { kp ->
            kp.variants.mapIndexed { n, v -> listOf(kp.id, n, v.contextTrack, v.exampleVi, v.exampleKm, a(v.audio), i(v.image)) }
        })
        insertRows("INSERT INTO dialogue VALUES (?,?,?,?,?,?)", ls.flatMap { l ->
            l.dialogues.mapIndexed { n, d -> listOf(d.id, l.lesson, n, d.scenario, d.contextTrack, i(d.image)) }
        })
        insertRows("INSERT INTO dialogue_line VALUES (?,?,?,?,?,?)", ls.flatMap { l -> l.dialogues }.flatMap { d ->
            d.lines.mapIndexed { n, ln -> listOf(d.id, n, ln.speaker, ln.textVi, ln.textKm, a(ln.audio)) }
        })
        insertRows("INSERT INTO question VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)", ls.flatMap { l ->
            l.questions.mapIndexed { n, q ->
                listOf(q.id, l.lesson, n, q.type, q.promptKm, q.promptVi, a(q.audio), i(q.image), q.payload().encode(),
                    q.explanationKm, q.explanationVi, q.contextTrack, q.difficulty)
            }
        })
    }

    /** Dev builds of draft content reference hundreds of clips not produced yet: one line per kind. */
    private fun collapseMissingAssetWarnings() {
        if (!o.dev) return
        val missing = warnings.filter { "not in audio_registry.csv" in it || "not in image_registry.csv" in it || ": missing file " in it }
        if (missing.size > 5) {
            warnings.removeAll(missing.toSet())
            val audio = missing.count { "audio_registry" in it || "missing file audio/" in it }
            warnings += "$audio audio and ${missing.size - audio} image references have no registry entry or file yet (dev build: shown as text only)"
        }
        val drafts = warnings.filter { "review_status=" in it || "review vi=" in it }
        if (drafts.size > 5) {
            warnings.removeAll(drafts.toSet())
            warnings += "${drafts.size} lessons, words, extended blocks or clips are not approved yet (dev build includes them; release refuses)"
        }
    }

    private fun copyInto(src: Path, rel: String, pack: String): ManifestFile {
        val dst = o.packDir(pack)!!.resolve(rel)
        Files.createDirectories(dst.parent)
        Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING)
        return ManifestFile(rel, Sha256.of(dst), Files.size(dst))
    }

    private fun resetDir(dir: Path) {
        if (Files.exists(dir)) Files.walk(dir).use { s -> s.sorted(Comparator.reverseOrder()).toList() }
            .filter { it != dir }.forEach(Files::delete)
        Files.createDirectories(dir)
    }

    private fun readCsv(name: String): List<Map<String, String>> =
        o.src.resolve(name).takeIf { Files.exists(it) }?.let { Csv.parse(it.readText()) } ?: emptyList()

    private fun Map<String, String>.req(k: String) = this[k]?.takeIf { it.isNotEmpty() }
        ?: error("${this} missing column $k")
}
