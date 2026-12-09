package ru.alarmtrade.specmp.core.ui.view.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun cmpReduceMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }
