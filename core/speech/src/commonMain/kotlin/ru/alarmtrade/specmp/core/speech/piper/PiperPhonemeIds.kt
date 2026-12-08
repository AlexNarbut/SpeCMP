package ru.alarmtrade.specmp.core.speech.piper

/**
 * Предложение в фонемах (уже в NFD — так их хранит словарь) → ID модели, как `phonemes_to_ids` piper:
 * BOS `^`, pad `_` после каждой фонемы, EOS `$`; гласные кластеры (`aɪ`, `oʊ`…) — один токен.
 */
internal class PiperPhonemeIds(private val config: PiperVoiceConfig) {

    private val longestCluster = config.vowelClusters.maxOfOrNull { it.length } ?: 1

    fun of(phonemes: String): LongArray {
        val ids = ArrayList<Long>(phonemes.length * 2 + 3)
        ids += id(BOS)
        ids += id(PAD)
        for (symbol in symbols(phonemes)) {
            ids += config.phonemeIds.getValue(symbol).asList()
            ids += id(PAD)
        }
        ids += id(EOS)
        return ids.toLongArray()
    }

    // Для sherpa-onnx: символ на фонему, BOS/pad/EOS вставляет она сама. Кластеров в tokens.txt нет (на многосимвольных
    // токенах sherpa падает) — фраза с кластером уходит системному голосу.
    fun codepoints(phonemes: String): IntArray? {
        val symbols = symbols(phonemes)
        if (symbols.any { it.length != 1 }) return null
        return IntArray(symbols.size) { symbols[it].single().code }
    }

    private fun symbols(phonemes: String): List<String> {
        val symbols = ArrayList<String>(phonemes.length)
        var index = 0
        while (index < phonemes.length) {
            val size = (longestCluster downTo 2).firstOrNull { size ->
                index + size <= phonemes.length && phonemes.substring(index, index + size) in config.vowelClusters
            } ?: 1
            val symbol = phonemes.substring(index, index + size)
            if (symbol in config.phonemeIds) symbols += symbol
            index += size
        }
        return symbols
    }

    private fun id(symbol: String): List<Long> = config.phonemeIds.getValue(symbol).asList()

    private companion object {
        const val BOS = "^"
        const val EOS = "$"
        const val PAD = "_"
    }
}
