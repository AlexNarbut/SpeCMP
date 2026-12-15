package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

/** Слово дословного текста; [removed] — очистка его выбросила. */
@Immutable
data class VoiceCleanupWord(val text: String, val removed: Boolean)

/** Дословный текст по словам с отметкой выброшенного очисткой (что выбросить, решает сервер). */
@Immutable
data class VoiceCleanup(val words: ImmutableList<VoiceCleanupWord>) {
    val removedCount: Int get() = words.count { it.removed }
}

internal enum class VoiceCleanupStage { STRUCK, CLEANED }

/**
 * Сверка дословного и очищенного текста по словам (наибольшая общая подпоследовательность): регистр, «ё» и знаки
 * препинания не различаются, так что «10.» и «10» — одно слово. `null` — тексты совпадают с точностью до этого.
 */
internal fun voiceCleanupOf(verbatim: String, cleaned: String): VoiceCleanup? {
    val raw = verbatim.split(WHITESPACE).filter(String::isNotEmpty)
    val rawKeys = raw.map(::wordKey)
    val cleanKeys = cleaned.split(WHITESPACE).map(::wordKey).filter(String::isNotEmpty)
    if (rawKeys.filter(String::isNotEmpty) == cleanKeys) return null
    val kept = commonWords(rawKeys, cleanKeys)
    val words = raw.mapIndexed { index, word ->
        VoiceCleanupWord(word, removed = rawKeys[index].isNotEmpty() && index !in kept)
    }
    return VoiceCleanup(words.toImmutableList())
}

/** С чего начинается показ очистки: без движения или без выброшенных слов — сразу итог. */
internal fun VoiceCleanup?.firstStage(still: Boolean): VoiceCleanupStage =
    if (still || this == null || removedCount == 0) VoiceCleanupStage.CLEANED else VoiceCleanupStage.STRUCK

private fun wordKey(word: String): String = word.lowercase().replace('ё', 'е').filter(Char::isLetterOrDigit)

/**
 * Индексы [raw], вошедшие в общую подпоследовательность с [clean]; пустые ключи (одни знаки) не сверяются. Разбор с
 * конца: из повторов остаётся последний («20, нет, 20 минут» → зачёркнуто первое «20»).
 */
private fun commonWords(raw: List<String>, clean: List<String>): Set<Int> {
    val lengths = Array(raw.size + 1) { IntArray(clean.size + 1) }
    for (i in 1..raw.size) {
        for (j in 1..clean.size) {
            lengths[i][j] = if (same(raw[i - 1], clean[j - 1])) {
                lengths[i - 1][j - 1] + 1
            } else {
                maxOf(lengths[i - 1][j], lengths[i][j - 1])
            }
        }
    }
    val kept = mutableSetOf<Int>()
    var i = raw.size
    var j = clean.size
    while (i > 0 && j > 0) {
        when {
            same(raw[i - 1], clean[j - 1]) -> {
                kept += i - 1
                i--
                j--
            }

            lengths[i - 1][j] >= lengths[i][j - 1] -> i--

            else -> j--
        }
    }
    return kept
}

private fun same(raw: String, clean: String): Boolean = raw.isNotEmpty() && raw == clean

private val WHITESPACE = Regex("\\s+")
