package ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.core.testing.FakeSpecialistSettingsStore
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.push.testing.FakeAppLocaleStore
import ru.alarmtrade.specmp.feature.push.testing.TestPushRegistration

class AppSettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val push = TestPushRegistration(localeStore = FakeAppLocaleStore(AppLocale.English))
    private val store = push.localeStore

    private val specialistSettings = FakeSpecialistSettingsStore()

    // Экран подписан на state — с этого стартует чтение языка конфигураций (onStart).
    private fun TestScope.viewModel(bleTransferAvailable: Boolean = true) = AppSettingsViewModel(
        store,
        specialistSettings,
        push.useCase,
        testDispatchers(dispatcher),
        bleTransferAvailable,
    ).also { vm -> backgroundScope.launch { vm.state.collect {} } }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `apply without a change does nothing`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onApply()

        assertFalse(vm.state.value.canApply)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `confirmed change saves the language and asks the user to restart`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onLocaleSelect(AppLocale.Russian)
        vm.onApply()
        assertEquals(AppSettingsDialog.CONFIRM, vm.state.value.dialog)
        vm.onConfirm()

        assertEquals(AppLocale.Russian, store.locale)
        assertEquals(AppSettingsDialog.RESTART_MANUALLY, vm.state.value.dialog)
        assertFalse(vm.state.value.canApply)
    }

    @Test
    fun `confirmed change sends the push token with the new language`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onLocaleSelect(AppLocale.Russian)
        vm.onApply()
        vm.onConfirm()

        assertEquals(listOf("token" to AppLocale.Russian), push.pushTokens.sends)
    }

    @Test
    fun `push failure keeps the language saved and the restart prompt`() = runTest(dispatcher) {
        push.pushTokens.result = Response.Error(IllegalStateException("offline"))
        val vm = viewModel()

        vm.onLocaleSelect(AppLocale.Russian)
        vm.onApply()
        vm.onConfirm()

        assertEquals(AppLocale.Russian, store.locale)
        assertEquals(AppSettingsDialog.RESTART_MANUALLY, vm.state.value.dialog)
    }

    @Test
    fun `cancel keeps the saved language`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onLocaleSelect(AppLocale.Russian)
        vm.onApply()
        vm.onDialogDismiss()

        assertEquals(AppLocale.English, store.locale)
    }

    @Test
    fun `configuration language is read on start and saved right away without a restart`() = runTest(dispatcher) {
        val vm = viewModel()
        assertEquals(ConfigurationLanguage.RU, vm.state.value.configurationLanguage)

        vm.onConfigurationLanguageSelect(ConfigurationLanguage.EN)

        assertEquals(ConfigurationLanguage.EN, specialistSettings.configurationLanguage)
        assertEquals(ConfigurationLanguage.EN, vm.state.value.configurationLanguage)
    }

    @Test
    fun `failed configuration language save rolls back with an error`() = runTest(dispatcher) {
        specialistSettings.configurationLanguageSaveResponse = Response.Error(IllegalStateException())
        val vm = viewModel()

        vm.onConfigurationLanguageSelect(ConfigurationLanguage.EN)

        assertEquals(ConfigurationLanguage.RU, vm.state.value.configurationLanguage)
        assertTrue(vm.state.value.configurationLanguageError)

        specialistSettings.configurationLanguageSaveResponse = Response.Success(Unit)
        vm.onConfigurationLanguageSelect(ConfigurationLanguage.EN)
        assertEquals(ConfigurationLanguage.EN, vm.state.value.configurationLanguage)
        assertFalse(vm.state.value.configurationLanguageError)
    }

    @Test
    fun `safe transfer is off by default and the platform flag reaches the state`() = runTest(dispatcher) {
        assertFalse(viewModel().state.value.bleSafeTransfer)
        assertTrue(viewModel().state.value.bleTransferAvailable)
        assertFalse(viewModel(bleTransferAvailable = false).state.value.bleTransferAvailable)
    }

    @Test
    fun `saved safe transfer is restored`() = runTest(dispatcher) {
        specialistSettings.bleSafeTransfer = true

        assertTrue(viewModel().state.value.bleSafeTransfer)
    }

    @Test
    fun `turning safe transfer on asks first and saves only after confirmation`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onBleSafeTransferChange(true)

        assertEquals(AppSettingsDialog.BLE_SAFE_TRANSFER_CONFIRM, vm.state.value.dialog)
        assertFalse(vm.state.value.bleSafeTransfer)
        assertFalse(specialistSettings.bleSafeTransfer)

        vm.onBleSafeTransferConfirm()

        assertNull(vm.state.value.dialog)
        assertTrue(vm.state.value.bleSafeTransfer)
        assertTrue(specialistSettings.bleSafeTransfer)
    }

    @Test
    fun `cancelled confirmation keeps safe transfer off`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onBleSafeTransferChange(true)
        vm.onDialogDismiss()

        assertNull(vm.state.value.dialog)
        assertFalse(vm.state.value.bleSafeTransfer)
        assertFalse(specialistSettings.bleSafeTransfer)
    }

    @Test
    fun `turning safe transfer off is immediate`() = runTest(dispatcher) {
        specialistSettings.bleSafeTransfer = true
        val vm = viewModel()

        vm.onBleSafeTransferChange(false)

        assertNull(vm.state.value.dialog)
        assertFalse(vm.state.value.bleSafeTransfer)
        assertFalse(specialistSettings.bleSafeTransfer)
    }

    @Test
    fun `failed save keeps the previous value`() = runTest(dispatcher) {
        specialistSettings.bleSafeTransferSaveResponse = Response.Error(IllegalStateException())
        val vm = viewModel()

        vm.onBleSafeTransferChange(true)
        vm.onBleSafeTransferConfirm()

        assertFalse(vm.state.value.bleSafeTransfer)
        assertFalse(specialistSettings.bleSafeTransfer)
    }
}
