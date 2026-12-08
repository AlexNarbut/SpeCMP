package ru.alarmtrade.specmp.core.speech.piper

import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PiperReferenceTest {

    private val loaded by lazy {
        val cacheDir = Files.createTempDirectory("piper-test").toFile().apply { deleteOnExit() }
        var captured: PiperModelFiles? = null
        val assets = PiperResources.loadAssets(cacheDir) { modelFiles, voice ->
            captured = modelFiles
            SherpaPiperModel.create(modelFiles, voice)
        }
        assets to requireNotNull(captured)
    }
    private val assets get() = loaded.first
    private val files get() = loaded.second
    private val config by lazy { PiperVoiceConfig.parse(assets.config) }
    private val g2p by lazy { RussianG2p.parse(assets.lexicon) }
    private val ids by lazy { PiperPhonemeIds(config) }

    @Test
    fun `phoneme ids match piper for every reference phrase`() {
        reference().forEach { (text, expected) ->
            val actual = sentences(text).joinToString("|") { sentence -> ids.of(sentence).joinToString(",") }
            assertEquals(expected, actual, text)
        }
    }

    @Test
    fun `codepoints become the same ids through tokens txt`() {
        val reference = reference()
        val tokens = tokenIds(files.tokens)

        reference.forEach { (text, expected) ->
            val actual = sentences(text).joinToString("|") { sentence ->
                val phonemes = assertNotNull(ids.codepoints(sentence), text).flatMap {
                    listOf(tokens.getValue(it), PAD)
                }
                (listOf(BOS, PAD) + phonemes + EOS).joinToString(",")
            }
            assertEquals(expected, actual, text)
        }
    }

    @Test
    fun `domain exceptions are stressed by hand`() {
        assertEquals(Phonemized.Sentences(listOf("ʌʃˈypka ɪmmʌbʲiɭˈɑjʑira")), g2p.phonemize("Ошибка иммобилайзера"))
        assertEquals(Phonemized.Sentences(listOf("prʌvʲˈerɪ^tʲi ʃˈynu kˈɑn")), g2p.phonemize("Проверьте шину CAN"))
    }

    @Test
    fun `model synthesizes speech from our phonemes`() {
        val audio = assets.model.synthesize(phonemes("Включите зажигание"))
        val seconds = audio.size.toDouble() / config.sampleRate

        assertTrue(seconds in 0.5..3.0, "duration $seconds s")
        assertTrue(audio.maxOf { abs(it) } > 0.1f)
    }

    // Без шума синтез детерминирован: длина — как у onnxruntime 1.23.2 на тех же ID (рантайм до sherpa-onnx); допуск —
    // кадр вокодера на случай другого округления длительностей на другом процессоре.
    @Test
    fun `deterministic synthesis matches onnxruntime length`() {
        val silent = PiperVoiceConfig(
            sampleRate = config.sampleRate,
            noiseScale = 0f,
            lengthScale = 1f,
            noiseW = 0f,
            phonemeIds = config.phonemeIds,
            vowelClusters = config.vowelClusters,
        )
        val model = SherpaPiperModel.create(files, silent)

        ORT_SAMPLES.forEach { (text, expected) ->
            val actual = model.synthesize(phonemes(text)).size
            assertTrue(abs(actual - expected) <= HOP_SAMPLES, "$text: $actual samples, onnxruntime $expected")
        }
    }

    private fun reference(): List<Pair<String, String>> {
        val lines = resourceText("/piper/reference.tsv").lineSequence().filter { it.isNotBlank() }.toList()
        assertTrue(lines.size > 100)
        return lines.map { line -> line.split('\t').let { (text, expected) -> text to expected } }
    }

    private fun sentences(text: String): List<String> =
        assertIs<Phonemized.Sentences>(g2p.phonemize(text), text).sentences

    private fun phonemes(text: String): IntArray = assertNotNull(ids.codepoints(sentences(text).single()), text)

    private fun tokenIds(file: File): Map<Int, Long> = file.readLines().filter { it.isNotEmpty() }.associate { line ->
        line.substringBeforeLast(' ').single().code to line.substringAfterLast(' ').toLong()
    }

    private fun resourceText(path: String): String =
        requireNotNull(PiperReferenceTest::class.java.getResource(path)) { path }.readText()

    private companion object {
        const val BOS = 1L
        const val PAD = 0L
        const val EOS = 2L
        const val HOP_SAMPLES = 256
        val ORT_SAMPLES = mapOf(
            "Выход недоступен до завершения записи" to 56064,
            "Написать в чат поддержки" to 40448,
            "Включите зажигание" to 37376,
        )
    }
}
