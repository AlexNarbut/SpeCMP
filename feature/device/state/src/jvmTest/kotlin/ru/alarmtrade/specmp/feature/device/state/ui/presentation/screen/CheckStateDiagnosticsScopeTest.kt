package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_tabs_item_can
import ru.alarmtrade.specmp.core.localization.resources.devicestate_tabs_item_climate
import ru.alarmtrade.specmp.core.localization.resources.devicestate_tabs_item_pult
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.device.state.ui.STUB_CAN_TAG
import ru.alarmtrade.specmp.feature.device.state.ui.STUB_CLIMATE_TAG
import ru.alarmtrade.specmp.feature.device.state.ui.stubDiagnostics
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

/** VM панелей диагностики живут в записи навигации экрана: переключение вкладок и смена окна их не пересоздают. */
@OptIn(ExperimentalTestApi::class)
class CheckStateDiagnosticsScopeTest {

    private data object PanelState

    private class PanelViewModel : BaseViewModel<PanelState, Nothing>(PanelState)

    private class Counter {
        var created = 0
        var cleared = 0
    }

    private val counter = Counter()
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private val climateCounter = Counter()
    private val diagnostics = stubDiagnostics(
        climate = {
            viewModel(key = "climate") {
                climateCounter.created++
                PanelViewModel().apply { addCloseable { climateCounter.cleared++ } }
            }
        },
        can = {
            viewModel(key = "can") {
                counter.created++
                PanelViewModel().apply { addCloseable { counter.cleared++ } }
            }
        },
    )
    private var window by mutableStateOf(Compact)

    private fun text(resource: StringResource) = runBlocking { getString(resource) }

    private fun ComposeUiTest.show() {
        val state = CheckStateState(linked = true, vehicle = vehicle(), commands = commandsFor(vehicle(), false))
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppTheme(onThemeChange = {}) {
                    Box(Modifier.size(window)) {
                        CheckStateContent(state = state, actions = CheckStateActions(), diagnostics = diagnostics)
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.select(resource: StringResource) {
        onNodeWithText(text(resource), ignoreCase = true).performClick()
        waitForIdle()
    }

    @Test
    fun `switching tabs keeps one panel view model until the entry is cleared`() = runComposeUiTest {
        show()
        select(Strings.string.devicestate_tabs_item_pult)
        select(Strings.string.devicestate_tabs_item_can)
        select(Strings.string.devicestate_tabs_item_pult)
        select(Strings.string.devicestate_tabs_item_can)

        assertEquals(1, counter.created)
        assertEquals(0, counter.cleared)

        owner.viewModelStore.clear()
        assertEquals(1, counter.cleared)
    }

    @Test
    fun `the CAN tab survives compact - low - compact and keeps the view model`() = runComposeUiTest {
        show()
        select(Strings.string.devicestate_tabs_item_can)
        onNodeWithTag(STUB_CAN_TAG).assertExists()

        window = Low
        waitForIdle()
        onNodeWithTag(STUB_CAN_TAG).assertExists()

        window = Compact
        waitForIdle()
        onNodeWithTag(STUB_CAN_TAG).assertExists()

        assertEquals(1, counter.created)
        assertEquals(0, counter.cleared)
        owner.viewModelStore.clear()
        assertEquals(1, counter.cleared)
    }

    @Test
    fun `the climate tab keeps its own view model next to CAN in compact and low windows`() = runComposeUiTest {
        show()
        select(Strings.string.devicestate_tabs_item_climate)
        onNodeWithTag(STUB_CLIMATE_TAG).assertExists()
        select(Strings.string.devicestate_tabs_item_can)
        select(Strings.string.devicestate_tabs_item_climate)

        window = Low
        waitForIdle()
        onNodeWithTag(STUB_CLIMATE_TAG).assertExists()

        assertEquals(1, climateCounter.created)
        assertEquals(1, counter.created)
        owner.viewModelStore.clear()
        assertEquals(1, climateCounter.cleared)
        assertEquals(1, counter.cleared)
    }

    private companion object {
        val Compact = DpSize(412.dp, 915.dp)
        val Low = DpSize(915.dp, 412.dp)
    }
}
