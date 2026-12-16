package ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.core.testing.FakeSpecialistSettingsStore
import ru.alarmtrade.specmp.core.testing.FakeVoiceFeedback
import ru.alarmtrade.specmp.core.testing.FakeVoiceFeedbackSettings
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind
import ru.alarmtrade.specmp.feature.appsettings.domain.repository.VoiceServerRepository
import ru.alarmtrade.specmp.feature.push.testing.FakeAppLocaleStore
import ru.alarmtrade.specmp.feature.push.testing.TestPushRegistration

class AppSettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val push = TestPushRegistration(localeStore = FakeAppLocaleStore(AppLocale.English))
    private val store = push.localeStore

    private val specialistSettings = FakeSpecialistSettingsStore()

    private val feedbackSettings = FakeVoiceFeedbackSettings()
    private var feedback = FakeVoiceFeedback()

    private val voiceServers = object : VoiceServerRepository {
        val choice = MutableStateFlow<VoiceServerChoice?>(null)
        val savedUrls = mutableListOf<String>()

        override fun choice(): Flow<Response<VoiceServerChoice?>> = choice.map { Response.Success(it) }

        override suspend fun selectKind(kind: VoiceServerKind): Response<Unit> {
            choice.update { it?.copy(kind = kind) }
            return Response.Success(Unit)
        }

        override suspend fun saveBaseUrl(url: String): Response<Unit> {
            savedUrls += url
            choice.update { it?.copy(baseUrl = url) }
            return Response.Success(Unit)
        }
    }

    // Экран подписан на state — с этого стартует чтение языка конфигураций (onStart).
    private fun TestScope.viewModel(bleTransferAvailable: Boolean = true) = AppSettingsViewModel(
        store,
        specialistSettings,
        push.useCase,
        testDispatchers(dispatcher),
        feedbackSettings,
        voiceServers,
        feedback,
        bleTransferAvailable,
    ).also { vm -> backgroundScope.launch { vm.state.collect {} } }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `hold time is saved and shown`() = runTest(dispatcher) {
        val vm = viewModel()
        assertEquals(HoldDuration.NORMAL, vm.state.value.holdDuration)

        vm.onHoldDurationSelect(HoldDuration.SHORT)

        assertEquals(HoldDuration.SHORT, specialistSettings.holdDuration)
        assertEquals(HoldDuration.SHORT, vm.state.value.holdDuration)
    }

    @Test
    fun `failed hold time save keeps the previous value`() = runTest(dispatcher) {
        specialistSettings.holdDurationSaveResponse = Response.Error(IllegalStateException())
        val vm = viewModel()

        vm.onHoldDurationSelect(HoldDuration.LONG)

        assertEquals(HoldDuration.NORMAL, vm.state.value.holdDuration)
    }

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

    @Test
    fun `voice server choice is hidden without the debug option`() = runTest(dispatcher) {
        val vm = viewModel()

        assertNull(vm.state.value.voiceServer)
    }

    @Test
    fun `voice server switches to the test backend and keeps the typed address`() = runTest(dispatcher) {
        voiceServers.choice.value = VoiceServerChoice(VoiceServerKind.SDK_STUB, "http://localhost:8085")
        val vm = viewModel()
        assertEquals("http://localhost:8085", vm.state.value.voiceServerUrl)

        vm.onVoiceServerSelect(VoiceServerKind.TEST_BACKEND)
        assertEquals(VoiceServerKind.TEST_BACKEND, vm.state.value.voiceServer?.kind)

        vm.onVoiceServerUrlChange("http://10.0.0.2:8085 ")
        assertEquals("http://10.0.0.2:8085 ", vm.state.value.voiceServerUrl)
        assertEquals(listOf("http://10.0.0.2:8085"), voiceServers.savedUrls)
        assertEquals("http://10.0.0.2:8085", vm.state.value.voiceServer?.baseUrl)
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
