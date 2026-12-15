package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/** Как открыть форму: [id] `null` — новая заявка, [car] — сразу с этим авто, как выбранным из каталога. */
internal class MapRequestStart(val id: Int?, val car: CarSummary? = null)
