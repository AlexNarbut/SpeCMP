package ru.alarmtrade.specmp.feature.communitymaps.presentation.model

import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/** «Марка Модель» — как в заголовках раздела («Как другие ставили на Kia Sportage V»). */
internal fun CarSummary.mapsTitle(): String =
    listOf(brand, model).filter { it.isNotBlank() }.distinct().joinToString(" ")
