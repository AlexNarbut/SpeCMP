package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity

/**
 * Открыта ли системная клавиатура: по отступу IME, пересчёт — только при смене открыта/закрыта.
 * [fixed] — задано снаружи (у headless-сцены рендер-тестов IME нет).
 */
@Composable
internal fun rememberKeyboardOpen(fixed: Boolean? = null): State<Boolean> {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    return remember(fixed, ime, density) { derivedStateOf { fixed ?: (ime.getBottom(density) > 0) } }
}
