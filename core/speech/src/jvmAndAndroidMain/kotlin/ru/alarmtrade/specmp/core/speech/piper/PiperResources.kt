package ru.alarmtrade.specmp.core.speech.piper

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.JarURLConnection
import java.net.URL

internal class PiperModelFiles(val model: File, val tokens: File)

/** Ресурсы голоса `piper/`: модель и `tokens.txt` — файлами в [cacheDir] (sherpa-onnx читает только файлы). */
internal object PiperResources {
    const val SILENCE_SCALE = 1f
    const val NUM_THREADS = 2

    private const val RESOURCE_DIR = "/piper/"
    private const val VOICE = "ru_RU-dmitri-medium"
    private const val TOKENS = "tokens.txt"
    private const val LEXICON = "ru_lexicon.tsv"
    private const val METADATA_TAIL_BYTES = 4096
    private val requiredMetadata = listOf("model_type", "comment", "sample_rate", "n_speakers")

    fun loadAssets(cacheDir: File, createModel: (PiperModelFiles, PiperVoiceConfig) -> PiperModel): PiperAssets {
        val config = text("$VOICE.onnx.json")
        val files = PiperModelFiles(model = file("$VOICE.onnx", cacheDir), tokens = file(TOKENS, cacheDir))
        validate(files)
        return PiperAssets(
            config = config,
            lexicon = text(LEXICON),
            model = createModel(files, PiperVoiceConfig.parse(config)),
        )
    }

    // Ошибку конфигурации sherpa-onnx не бросает, а завершает процесс (exit) — проверяем файлы до создания движка.
    private fun validate(files: PiperModelFiles) {
        val tokens = files.tokens.readLines().filter { it.isNotEmpty() }
        if (tokens.isEmpty() || tokens.any { it.substringAfterLast(' ').toIntOrNull() == null }) {
            throw IOException("Piper tokens ${files.tokens} are malformed")
        }
        val tail = RandomAccessFile(files.model, "r").use { model ->
            val size = minOf(model.length(), METADATA_TAIL_BYTES.toLong()).toInt()
            ByteArray(size).also { bytes ->
                model.seek(model.length() - size)
                model.readFully(bytes)
            }
        }.toString(Charsets.ISO_8859_1)
        requiredMetadata.firstOrNull { it !in tail }?.let { key ->
            throw IOException("Piper model ${files.model} has no sherpa-onnx metadata '$key'")
        }
    }

    private fun text(name: String): String = url(name).openStream().use { it.readBytes().decodeToString() }

    // Ресурс в jar/APK копируется один раз: размер и CRC записи jar — метка свежей копии (после обновления — новая).
    private fun file(name: String, cacheDir: File): File {
        val url = url(name)
        if (url.protocol == "file") return File(url.toURI())
        val entry = (url.openConnection() as? JarURLConnection)?.jarEntry
        val stamp = entry?.let { "${it.size}:${it.crc}" }
        val target = File(cacheDir, name)
        val stampFile = File(cacheDir, "$name.stamp")
        if (target.isFile && stamp != null && stamp == stampFile.takeIf { it.isFile }?.readText()) return target
        cacheDir.mkdirs()
        val partial = File(cacheDir, "$name.part")
        url.openStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
        if (!partial.renameTo(target)) {
            target.delete()
            if (!partial.renameTo(target)) throw IOException("Cannot move $partial to $target")
        }
        stamp?.let(stampFile::writeText)
        return target
    }

    private fun url(name: String): URL = PiperResources::class.java.getResource(RESOURCE_DIR + name)
        ?: throw IOException("Piper resource $name is missing")
}
