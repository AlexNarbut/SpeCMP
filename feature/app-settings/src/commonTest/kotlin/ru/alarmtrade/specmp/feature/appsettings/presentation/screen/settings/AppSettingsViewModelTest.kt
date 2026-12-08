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
import ru.alarmtrade.specmp.core.common.ConfigurationLanguageStore
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.core.testing.FakeVoiceFeedback
import ru.alarmtrade.specmp.core.testing.FakeVoiceFeedbackSettings
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.push.testing.FakeAppLocaleStore
import ru.alarmtrade.specmp.feature.push.testing.TestPushRegistration

class AppSettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val push = TestPushRegistration(localeStore = FakeAppLocaleStore(AppLocale.English))
    private val store = push.localeStore

    private val configurationLanguages = object : ConfigurationLanguageStore {
        var saved: ConfigurationLanguage? = ConfigurationLanguage.RU
        var saveResponse: Response<Unit> = Response.Success(Unit)
        override suspend fun current(): ConfigurationLanguage? = saved
        override suspend fun save(language: ConfigurationLanguage): Response<Unit> {
            if (saveResponse is Response.Success) saved = language
            return saveResponse
        }
    }

    private val feedbackSettings = FakeVoiceFeedbackSettings()
    private var feedback = FakeVoiceFeedback()

    // Экран подписан на state — с этого стартует чтение языка конфигураций (onStart).
    private fun TestScope.viewModel() = AppSettingsViewModel(
        store,
        configurationLanguages,
        push.useCase,
        testDispatchers(dispatcher),
        feedbackSettings,
        feedback,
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

        assertEquals(ConfigurationLanguage.EN, configurationLanguages.saved)
        assertEquals(ConfigurationLanguage.EN, vm.state.value.configurationLanguage)
    }

    @Test
    fun `failed configuration language save rolls back with an error`() = runTest(dispatcher) {
        configurationLanguages.saveResponse = Response.Error(IllegalStateException())
        val vm = viewModel()

        vm.onConfigurationLanguageSelect(ConfigurationLanguage.EN)

        assertEquals(ConfigurationLanguage.RU, vm.state.value.configurationLanguage)
        assertTrue(vm.state.value.configurationLanguageError)

        configurationLanguages.saveResponse = Response.Success(Unit)
        vm.onConfigurationLanguageSelect(ConfigurationLanguage.EN)
        assertEquals(ConfigurationLanguage.EN, vm.state.value.configurationLanguage)
        assertFalse(vm.state.value.configurationLanguageError)
    }

    @Test
    fun `assistant sound and vibration are on by default and switch separately`() = runTest(dispatcher) {
        val vm = viewModel()
        assertTrue(vm.state.value.assistantSound)
        assertTrue(vm.state.value.assistantVibration)
        assertTrue(vm.state.value.canVibrate)

        vm.onAssistantSoundToggle(false)

        assertFalse(feedbackSettings.sound.value)
        assertTrue(feedbackSettings.vibration.value)
        assertFalse(vm.state.value.assistantSound)
        assertTrue(vm.state.value.assistantVibration)

        vm.onAssistantVibrationToggle(false)
        vm.onAssistantSoundToggle(true)

        assertTrue(vm.state.value.assistantSound)
        assertFalse(vm.state.value.assistantVibration)
    }

    @Test
    fun `saved switches are shown and vibration is hidden without a vibrator`() = runTest(dispatcher) {
        feedbackSettings.setSound(false)
        feedback = FakeVoiceFeedback(canVibrate = false)

        val vm = viewModel()

        assertFalse(vm.state.value.assistantSound)
        assertFalse(vm.state.value.canVibrate)
    }
}
