package ru.alarmtrade.specmp.core.ui.view.effect

import androidx.compose.runtime.Composable

/** Системное «Уменьшить движение» (Android — анимации отключены, iOS — Reduce Motion): анимации кита не играют. */
@Composable
expect fun cmpReduceMotion(): Boolean
