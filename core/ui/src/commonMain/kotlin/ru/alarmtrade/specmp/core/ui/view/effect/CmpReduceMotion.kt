package ru.alarmtrade.specmp.core.ui.view.effect

import androidx.compose.runtime.Composable

/** Системная настройка «уменьшить движение»: бесконечные анимации (вращение, пульс) рисуются статично. */
@Composable
expect fun cmpReduceMotion(): Boolean
