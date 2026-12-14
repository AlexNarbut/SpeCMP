package ru.alarmtrade.specmp.feature.configurator.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class LocalConfiguration(
    val id: Long,
    val name: String,
    val description: String,
    val deviceName: String,
    val created: LocalDateTime,
    val updated: LocalDateTime,
) {
    companion object {
        const val NAME_MAX_LENGTH = 50
        const val DESCRIPTION_MAX_LENGTH = 500
    }
}

/** Название по умолчанию конфигурации из настроек блока: «модель · дд.мм.гггг». */
fun unitConfigurationName(deviceName: String, date: LocalDate): String {
    val day = date.dayOfMonth.toString().padStart(DATE_PART_DIGITS, '0')
    val month = date.monthNumber.toString().padStart(DATE_PART_DIGITS, '0')
    return "$deviceName · $day.$month.${date.year}".take(LocalConfiguration.NAME_MAX_LENGTH)
}

private const val DATE_PART_DIGITS = 2

data class ConfigurationCar(val id: Int, val brand: String, val model: String, val trim: String) {
    val title: String get() = listOf(brand, model, trim).filter { it.isNotBlank() }.joinToString(" ")
}

/** [rating] `null` — оценок нет; [onlyForAuthor] — не опубликована, видна только автору. */
data class CloudConfigurationSummary(
    val id: Int,
    val name: String,
    val shortDescription: String,
    val deviceName: String,
    val deviceTitle: String,
    val car: ConfigurationCar,
    val author: String,
    val rating: Int?,
    val updated: LocalDateTime,
    val onlyForAuthor: Boolean,
)

data class CloudConfiguration(
    val summary: CloudConfigurationSummary,
    val fullDescriptionHtml: String,
    val mountingManual: ConfigurationAttachment?,
    val attachments: List<ConfigurationAttachment>,
)

data class ConfigurationAttachment(
    val title: String,
    val previewUrl: String?,
    val url: String,
    val kind: AttachmentKind,
)

/** Картинка открывается в приложении, PDF и прочие файлы — во внешнем просмотрщике. */
enum class AttachmentKind { IMAGE, PDF, OTHER }

/** Порядок облачного списка: «Лучшие» — по оценке, затем по дате; «Новые» — по дате. */
enum class CloudConfigurationOrder { BEST, NEWEST }

fun List<CloudConfigurationSummary>.sortedBy(order: CloudConfigurationOrder): List<CloudConfigurationSummary> =
    when (order) {
        CloudConfigurationOrder.BEST -> sortedWith(
            compareByDescending<CloudConfigurationSummary> { it.rating ?: 0 }.thenByDescending { it.updated },
        )

        CloudConfigurationOrder.NEWEST -> sortedByDescending { it.updated }
    }
