package ru.alarmtrade.specmp.feature.device.state.ui.presentation.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier

/**
 * Вкладки «Климат», «CAN команды» и «Выходы» расширенного монтажа — панели диагностики из composition root. Второй
 * аргумент панели — компактная шапка (низкое окно).
 */
@Immutable
class CheckStateDiagnostics(
    val climate: @Composable (modifier: Modifier, compactHeader: Boolean) -> Unit,
    val can: @Composable (modifier: Modifier, compactHeader: Boolean) -> Unit,
    val outputs: @Composable (modifier: Modifier, compactHeader: Boolean) -> Unit,
)
