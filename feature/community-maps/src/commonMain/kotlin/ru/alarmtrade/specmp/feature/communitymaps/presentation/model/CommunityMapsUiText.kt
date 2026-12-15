package ru.alarmtrade.specmp.feature.communitymaps.presentation.model

import androidx.compose.runtime.Composable
import kotlinx.datetime.Instant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_format_meta
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_format_years_range
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_label_photos
import ru.alarmtrade.specmp.core.ui.error.message
import ru.alarmtrade.specmp.core.ui.format.rememberCmpDateLabeler
import ru.alarmtrade.specmp.core.ui.time.currentTimeZone

/** Пояснение к заголовку ошибки: общий текст для связи и сервера, для прочих — без пояснения. */
@Composable
internal fun CommunityMapsError.reason(): String? = when (this) {
    is CommunityMapsError.Common -> error.message()
    CommunityMapsError.Unknown -> null
}

/** «13 ноября»; год — если не текущий. */
@Composable
internal fun mapDate(createdAt: Instant): String =
    rememberCmpDateLabeler()(createdAt.toLocalDateTime(currentTimeZone()).date)

@Composable
internal fun photosCount(count: Int): String =
    pluralStringResource(Strings.plurals.communitymaps_common_label_photos, count, count)

/** «13 ноября · 4 фото». */
@Composable
internal fun mapMeta(createdAt: Instant, photos: Int): String =
    stringResource(Strings.string.communitymaps_common_format_meta, mapDate(createdAt), photosCount(photos))

@Composable
internal fun yearsText(years: IntRange): String = if (years.first == years.last) {
    years.first.toString()
} else {
    stringResource(Strings.string.communitymaps_common_format_years_range, years.first, years.last)
}
