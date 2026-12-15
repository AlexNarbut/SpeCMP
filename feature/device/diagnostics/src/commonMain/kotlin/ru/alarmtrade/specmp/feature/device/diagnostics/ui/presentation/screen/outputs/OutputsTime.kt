package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import androidx.compose.runtime.Composable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_format_decimal_separator
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_format_seconds
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputPulse

internal val PulsePresets: ImmutableList<Int> = persistentListOf(5, 8, 10, 20, 50)

private const val TENTHS_IN_SECOND = 10

/** «0,8», «1», «12,5»: целые секунды — без дробной части. */
internal fun formatTenths(tenths: Int, separator: String): String {
    val whole = tenths / TENTHS_IN_SECOND
    val fraction = tenths % TENTHS_IN_SECOND
    return if (fraction == 0) "$whole" else "$whole$separator$fraction"
}

/** Секунды с шагом 0,1 (запятая или точка) → десятые в [OutputPulse.MIN]..[OutputPulse.MAX]; иначе null. */
internal fun parseTenths(text: String): Int? {
    val match = SecondsPattern.matchEntire(text.trim()) ?: return null
    val whole = match.groupValues[1].toIntOrNull() ?: return null
    val fraction = match.groupValues[2].ifEmpty { "0" }.toInt()
    val tenths = whole * TENTHS_IN_SECOND + fraction
    return tenths.takeIf { it in OutputPulse.MIN..OutputPulse.MAX }
}

private val SecondsPattern = Regex("""(\d{1,3})(?:[.,](\d?))?""")

private val TechnicalName = Regex("""[A-Z0-9]+""")

internal fun isTechnicalName(name: String): Boolean = TechnicalName.matches(name)

/** «0,8 с» по языку интерфейса. */
@Composable
internal fun secondsText(tenths: Int): String =
    stringResource(Strings.string.diagnostics_outputs_format_seconds, decimalSeconds(tenths))

/** «0,8» по языку интерфейса — текст поля точного ввода. */
@Composable
internal fun decimalSeconds(tenths: Int): String =
    formatTenths(tenths, stringResource(Strings.string.diagnostics_outputs_format_decimal_separator))
