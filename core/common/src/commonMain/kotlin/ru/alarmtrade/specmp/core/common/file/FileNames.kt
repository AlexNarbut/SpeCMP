package ru.alarmtrade.specmp.core.common.file

/** Только basename; запрещённые символы и управляющие коды → `_`; пустое/точечное имя → [fallback]. */
fun safeFileName(name: String, fallback: String = DEFAULT_FALLBACK_NAME): String {
    val baseName = name.substringAfterLast('/').substringAfterLast('\\')
    val cleaned = buildString {
        baseName.forEach { char ->
            append(if (char in FORBIDDEN_CHARS || char.code < 0x20) '_' else char)
        }
    }.trim().trim('.')
    if (cleaned.isEmpty()) return fallback
    if (cleaned.length <= MAX_NAME_LENGTH) return cleaned

    val extension = cleaned.substringAfterLast('.', "").take(MAX_EXTENSION_LENGTH)
    val stem = cleaned.removeSuffix(".$extension").take(MAX_NAME_LENGTH - extension.length - 1)
    return if (extension.isEmpty()) cleaned.take(MAX_NAME_LENGTH) else "$stem.$extension"
}

/** `report.pdf` → `report (1).pdf` → …: существующий файл не перезаписывается. */
fun uniqueFileName(name: String, exists: (String) -> Boolean): String {
    if (!exists(name)) return name
    val extension = name.substringAfterLast('.', "")
    val stem = if (extension.isEmpty()) name else name.removeSuffix(".$extension")
    var index = 1
    while (true) {
        val candidate = if (extension.isEmpty()) "$stem ($index)" else "$stem ($index).$extension"
        if (!exists(candidate)) return candidate
        index++
    }
}

private const val DEFAULT_FALLBACK_NAME = "attachment"
private const val MAX_NAME_LENGTH = 120
private const val MAX_EXTENSION_LENGTH = 16
private val FORBIDDEN_CHARS = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

/** Подпись файла с сервера: [title], иначе [name], иначе имя из [url] (`%D0%A1.jpg` → `С.jpg`). */
fun fileLabel(title: String, name: String, url: String): String =
    title.trim().ifBlank { name.trim() }.ifBlank { fileNameFromUrl(url) }

/** Последний сегмент пути [url] без запроса и якоря, с раскодированными `%XX` (UTF-8); битая кодировка — как есть. */
private fun fileNameFromUrl(url: String): String {
    val segment = url.substringBefore('#').substringBefore('?').trimEnd('/').substringAfterLast('/')
    return percentDecode(segment) ?: segment
}

private const val HEX_RADIX = 16
private const val ESCAPE_LENGTH = 3

private fun percentDecode(text: String): String? {
    if ('%' !in text) return text
    val bytes = ArrayList<Byte>(text.length)
    var index = 0
    while (index < text.length) {
        val char = text[index]
        if (char == '%') {
            val code = text.substring(index + 1, minOf(index + ESCAPE_LENGTH, text.length)).toIntOrNull(HEX_RADIX)
            if (code == null || index + ESCAPE_LENGTH > text.length) return null
            bytes += code.toByte()
            index += ESCAPE_LENGTH
        } else {
            char.toString().encodeToByteArray().forEach { bytes += it }
            index++
        }
    }
    return bytes.toByteArray().decodeToString()
}
