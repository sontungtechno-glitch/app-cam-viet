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
)

data class BuildReport(
    val errors: List<String>,
    val warnings: List<String>,
    val lessons: Int,
    val vocab: Int,
    val audioClips: Int,
    val audioMillis: Long,
    val packBytes: Long,
    val dbBytes: Long,
) {
    val ok get() = errors.isEmpty()
    fun render(): String = buildString {
        appendLine("Content build: ${if (ok) "OK" else "FAILED"}")
        appendLine("  lessons=$lessons vocab=$vocab audio=$audioClips (${audioMillis / 1000}s)")
        appendLine("  content.db=${dbBytes / 1024} KB, pack_core=${packBytes / 1024} KB")
        warnings.forEach { appendLine("  WARN  $it") }
        errors.forEach { appendLine("  ERROR $it") }
    }
}

class ContentBuilder(private val o: BuildOptions) {
    private val errors = mutableListOf<String>()
    private val warnings = mutableListOf<String>()
    private val yaml = Yaml(configuration = YamlConfiguration(strictMode = true))

    private fun problem(msg: String, devTolerated: Boolean = false) {
        if (devTolerated && o.dev) warnings += msg else errors += msg
    }

    fun build(): BuildReport {
        val levels = yaml.decodeFromString(LevelsFile.serializer(), o.src.resolve("levels.yaml").readText()).levels
        val units = Files.list(o.src.resolve("units")).use { s ->
            s.filter { it.isRegularFile() && it.extension == "yaml" }.sorted().toList()
        }.map { yaml.decodeFromString(UnitFile.serializer(), it.readText()) }
        val audio = readCsv("audio_registry.csv").map {
            AudioRow(it.req("audio_id"), it.req("text_vi"), it.req("source_ref"), it.req("voice_id"),
                it.req("version").toInt(), it.req("duration_ms").toInt(), it.req("file"), it.req("review_status"))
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

        validate(levels, units, lessons.map { it.second }, vocab, audio, images, history, previousIds)

        // ---- copy assets into the pack and compute the manifest ----
        val packFiles = mutableListOf<ManifestFile>()
        val audioPaths = mutableMapOf<String, Pair<String, String>>() // id -> (path, sha)
        val usedAudio = vocab.mapNotNull { it.audio }.toSet()
        if (errors.isEmpty()) {
            resetDir(o.outPack)
            for (a in audio.filter { it.audioId in usedAudio }) {
                val srcFile = o.src.resolve("audio").resolve(a.file)
                if (!Files.exists(srcFile)) { problem("${a.audioId}: missing file audio/${a.file}", devTolerated = true); continue }
                val rel = "audio/${Ids.shard(a.audioId)}/${a.audioId}.${srcFile.extension}"
                packFiles += copyInto(srcFile, rel).also { audioPaths[a.audioId] = rel to it.sha256 }
            }
            val usedImages = vocab.mapNotNull { it.image }.toSet()
            for (im in images.filter { it.imageId in usedImages }) {
                val srcFile = o.src.resolve("images").resolve(im.file)
                if (!Files.exists(srcFile)) { problem("${im.imageId}: missing file images/${im.file}", devTolerated = true); continue }
                packFiles += copyInto(srcFile, "img/${Ids.shard(im.imageId)}/${im.imageId}.${srcFile.extension}")
            }
        }
        val packBytes = packFiles.sumOf { it.bytes }
        if (packBytes > o.packBudgetBytes) problem("pack_core is ${packBytes / 1048576} MB, budget ${o.packBudgetBytes / 1048576} MB (P-011)")
        else if (packBytes > o.packBudgetBytes * 9 / 10) warnings += "pack_core above 90% of budget"

        var dbBytes = 0L
        if (errors.isEmpty()) {
            PackManifest(contentPackId = "core", packVersion = o.packVersion, schemaVersion = ContentSchemaV1.VERSION,
                minAppVersion = o.minAppVersion, createdAt = o.createdAt, files = packFiles)
                .also { Files.writeString(o.outPack.resolve("manifest.json"), it.encode()) }
            dbBytes = writeDb(levels, units, lessons, vocab, audio.filter { it.audioId in audioPaths }, audioPaths,
                images, packFiles, history)
        }

        return BuildReport(errors, warnings, lessons.size, vocab.size, audioPaths.size,
            audio.filter { it.audioId in audioPaths }.sumOf { it.durationMs.toLong() }, packBytes, dbBytes)
    }

    private fun validate(
        levels: List<LevelSrc>, units: List<UnitFile>, lessons: List<LessonSrc>, vocab: List<VocabSrc>,
        audio: List<AudioRow>, images: List<ImageRow>, history: IdHistoryFile, previousIds: Set<String>,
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
                audio.find { it.audioId == a }?.let { row ->
                    if (row.reviewStatus != "approved") problem("$a: audio review_status=${row.reviewStatus}", devTolerated = true)
                    if (!row.voiceId.isNotBlank()) problem("$a: voice_id missing")
                }
            }
            v.image?.let { if (it !in imageIds) problem("${v.id}: image $it not in image_registry.csv", devTolerated = true) }
            checkText(v.id, v.wordVi); checkText(v.id, v.meaningKm)
        }
        audio.forEach { id(it.audioId, Ids.audio, "audio") }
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
        audio: List<AudioRow>, audioPaths: Map<String, Pair<String, String>>, images: List<ImageRow>,
        packFiles: List<ManifestFile>, history: IdHistoryFile,
    ): Long {
        Files.createDirectories(o.outDb)
        val db = o.outDb.resolve("content.db")
        Files.deleteIfExists(db)
        DriverManager.getConnection("jdbc:sqlite:${db.toAbsolutePath()}").use { c ->
            c.autoCommit = false
            c.createStatement().use { st -> ContentSchemaV1.ddl.forEach(st::execute) }
            fun insert(sql: String, vararg rows: List<Any?>) = c.prepareStatement(sql).use { ps ->
                rows.forEach { r -> r.forEachIndexed { i, v -> ps.setObject(i + 1, v) }; ps.addBatch() }
                ps.executeBatch()
            }
            fun <T> insertAll(sql: String, items: List<T>, map: (T) -> List<Any?>) = insert(sql, *items.map(map).toTypedArray())

            insertAll("INSERT INTO meta VALUES (?,?)", listOf(
                "pack_version" to o.packVersion, "schema_version" to ContentSchemaV1.VERSION.toString(),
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
                listOf(it.id, it.wordVi, it.meaningKm, it.note, it.pos, it.audio?.takeIf { a -> a in audioPaths }, it.image, it.contextTrack)
            }
            insertAll("INSERT INTO audio_asset VALUES (?,?,?,?,?,?,?,?,?)", audio) {
                val (path, sha) = audioPaths.getValue(it.audioId)
                listOf(it.audioId, it.textVi, it.sourceRef, it.voiceId, it.version, it.durationMs, path, sha, "pack_core")
            }
            val imageFiles = packFiles.filter { it.path.startsWith("img/") }.associateBy { it.path.substringAfterLast('/').substringBeforeLast('.') }
            insertAll("INSERT INTO image_asset VALUES (?,?,?,?,?,?)", images.filter { it.imageId in imageFiles }) {
                val f = imageFiles.getValue(it.imageId)
                listOf(it.imageId, f.path, f.sha256, it.altKm, it.altVi, "pack_core")
            }
            insertAll("INSERT INTO asset_file VALUES (?,?,?,?)", packFiles) { listOf(it.path, "pack_core", it.sha256, it.bytes) }
            insertAll("INSERT INTO id_redirect VALUES (?,?)", history.redirects) { listOf(it.old, it.new) }
            insertAll("INSERT INTO id_tombstone VALUES (?,?)", history.tombstones) { listOf(it.id, it.removedIn) }
            c.createStatement().use { it.execute("PRAGMA user_version = ${ContentSchemaV1.VERSION}") }
            c.commit()
        }
        DriverManager.getConnection("jdbc:sqlite:${db.toAbsolutePath()}").use { c ->
            c.createStatement().use { it.execute("VACUUM") }
        }
        val sha = Sha256.of(db)
        val bytes = Files.size(db)
        PackManifest(contentPackId = "content_db", packVersion = o.packVersion, schemaVersion = ContentSchemaV1.VERSION,
            minAppVersion = o.minAppVersion, createdAt = o.createdAt, files = listOf(ManifestFile("content.db", sha, bytes)))
            .also { Files.writeString(o.outDb.resolve("content_manifest.json"), it.encode()) }
        return bytes
    }

    private fun copyInto(src: Path, rel: String): ManifestFile {
        val dst = o.outPack.resolve(rel)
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
