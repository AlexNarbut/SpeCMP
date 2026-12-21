package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.SecurityState
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.CheckStateDiagnostics
import ru.alarmtrade.specmp.feature.device.state.ui.stubDiagnostics
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

/** Верх экрана не прыгает: ряд вкладок стоит на одной высоте во всех состояниях карточки статуса. */
@OptIn(ExperimentalTestApi::class)
class StatusHeroHeightTest {

    private val normal = vehicle().copy(event = DeviceEventKind.DISARMING)

    private val states: Map<String, CheckStateState> = mapOf(
        "loading" to state(null),
        "normal" to state(normal),
        "no event" to state(normal.copy(event = null)),
        "alarm" to state(
            normal.copy(
                security = SecurityState.ARMED,
                alarm = true,
                zones = mapOf(Zone.TRUNK to ZoneValue.ALARM, Zone.DOOR_FRONT_LEFT to ZoneValue.ALARM),
            ),
        ),
        "program" to state(normal.copy(programMode = true)),
        "program offline" to state(normal.copy(programMode = true)).copy(linked = false),
        "program exit" to state(normal.copy(programMode = true), fastMount = true).copy(programExiting = true),
        "stale" to state(normal).copy(staleSeconds = 14),
        "service" to state(normal.copy(serviceMode = true)),
    )

    private fun state(vehicle: VehicleState?, fastMount: Boolean = false) = CheckStateState(
        deviceName = "Pandora DX-4GS",
        deviceId = 107131,
        fastMount = fastMount,
        linked = true,
        vehicle = vehicle,
        commands = commandsFor(vehicle, fastMount),
    )

    private fun tabsTops(fontScale: Float, diagnostics: CheckStateDiagnostics?): Map<String, Dp> {
        val tops = mutableMapOf<String, Dp>()
        runComposeUiTest {
            var current by mutableStateOf(states.values.first())
            setContent {
                AppTheme(onThemeChange = {}) {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                        Box(Modifier.size(412.dp, 915.dp)) {
                            CheckStateContent(
                                state = current,
                                actions = CheckStateActions(),
                                initialTab = CheckStateTab.PULT,
                                diagnostics = diagnostics,
                            )
                        }
                    }
                }
            }
            states.forEach { (name, state) ->
                current = state
                waitForIdle()
                tops[name] = onNodeWithTag(CHECK_STATE_TABS_TAG, useUnmergedTree = true).getBoundsInRoot().top
            }
        }
        return tops
    }

    private fun check(fontScale: Float, diagnostics: CheckStateDiagnostics? = null) {
        val tops = tabsTops(fontScale, diagnostics)
        val expected = tops.getValue("normal")
        tops.forEach { (name, top) -> assertEquals(expected, top, "$name, шрифт $fontScale") }
    }

    @Test
    fun `tabs stay put with the normal font`() = check(1f)

    @Test
    fun `tabs stay put with a large font`() = check(LARGE_FONT)

    @Test
    fun `four tabs stay put with the normal font`() = check(1f, stubDiagnostics())

    @Test
    fun `four tabs stay put with a large font`() = check(LARGE_FONT, stubDiagnostics())

    private companion object {
        const val LARGE_FONT = 1.6f
    }
}
