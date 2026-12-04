package vn.camviet.contentbuilder

import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    fun arg(name: String): String? = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
    val src = arg("--src") ?: usage()
    val options = BuildOptions(
        src = Path.of(src),
        outDb = Path.of(arg("--out-db") ?: usage()),
        outPack = Path.of(arg("--out-pack") ?: usage()),
        packVersion = arg("--pack-version") ?: usage(),
        minAppVersion = arg("--min-app-version")?.toInt() ?: 1,
        dev = "--dev" in args,
        voicePacks = VOICES.associateWith { BuildOptions.CORE_PACK } + pairs(args, "--voice-pack"),
        extraPackDirs = pairs(args, "--pack-dir").mapValues { Path.of(it.value) },
    )
    val report = ContentBuilder(options).build()
    println(report.render())
    if (!report.ok) exitProcess(1)
}

/** Repeated `--name key=value` options. */
private fun pairs(args: Array<String>, name: String): Map<String, String> =
    args.toList().zipWithNext().filter { it.first == name }.associate { it.second.substringBefore('=') to it.second.substringAfter('=') }

private fun usage(): Nothing {
    System.err.println("usage: content-builder --src content --out-db DIR --out-pack DIR --pack-version X.Y.Z [--min-app-version N] [--dev] [--voice-pack male=pack_voice_male --pack-dir pack_voice_male=DIR]")
    exitProcess(2)
}
