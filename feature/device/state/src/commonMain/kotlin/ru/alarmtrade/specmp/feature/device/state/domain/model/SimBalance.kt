package ru.alarmtrade.specmp.feature.device.state.domain.model

/** Ответ оператора на запрос баланса: [simNumber] с 1, [text] — как прислал оператор. */
data class SimBalance(val simNumber: Int, val text: String)
