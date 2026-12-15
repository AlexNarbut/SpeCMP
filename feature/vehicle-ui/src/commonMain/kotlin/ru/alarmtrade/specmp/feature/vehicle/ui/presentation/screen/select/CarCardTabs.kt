package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select

import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCard

internal fun CarCard.firstTab(): CardTab? = tabs().firstOrNull()

/** [withEmptyManuals] — «Народные карты» и без карт: в пустом состоянии предлагают свою. */
internal fun CarCard.tabs(withEmptyManuals: Boolean = false): List<CardTab> = buildList {
    if (features.isNotEmpty()) add(CardTab.FEATURES)
    if (mountPoints.isNotEmpty()) add(CardTab.MOUNT_POINTS)
    if (schemes.isNotEmpty()) add(CardTab.SCHEMES)
    if (mountingMaps.isNotEmpty()) add(CardTab.MAPS)
    if (userManuals.isNotEmpty() || withEmptyManuals) add(CardTab.USER_MANUALS)
}
