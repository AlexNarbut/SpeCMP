package ru.alarmtrade.specmp.assistant.devvoice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.InMemorySettings
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

class DevVoiceServerSwitchTest {

    @Test
    fun choiceIsStoredAndStartsWithSdkAndLocalhost() = runTest {
        val settings = InMemorySettings()
        val servers = AppVoiceServerRepository(DevVoiceServerStore(settings), available = true)

        assertEquals(
            VoiceServerChoice(VoiceServerKind.SDK_STUB, "http://localhost:8085"),
            assertIs<Response.Success<VoiceServerChoice?>>(servers.choice().first()).value,
        )
        servers.selectKind(VoiceServerKind.TEST_BACKEND)
        servers.saveBaseUrl("http://192.168.1.5:8085")

        assertEquals(
            VoiceServerChoice(VoiceServerKind.TEST_BACKEND, "http://192.168.1.5:8085"),
            DevVoiceServerStore(settings).current.value,
        )
    }

    @Test
    fun withoutDebugAccessThereIsNoChoice() = runTest {
        val servers = AppVoiceServerRepository(DevVoiceServerStore(InMemorySettings()), available = false)

        assertNull(assertIs<Response.Success<VoiceServerChoice?>>(servers.choice().first()).value)
    }

    @Test
    fun phrasesAndAvailabilityGoToTheChosenServer() = runTest {
        val sdk = Named("sdk")
        val backend = Named("backend")
        val choice = MutableStateFlow(VoiceServerChoice(VoiceServerKind.SDK_STUB, "http://localhost:8085"))
        val switch = SwitchableAssistantVoiceRepository(sdk, backend, choice)

        assertEquals("sdk", switch.recognize(VoiceRequest("ru")).toList().finalText())
        choice.value = choice.value.copy(kind = VoiceServerKind.TEST_BACKEND)
        assertEquals("backend", switch.recognize(VoiceRequest("ru")).toList().finalText())
        switch.refreshAvailability()
        switch.stop()

        assertEquals(listOf("refresh", "stop"), backend.calls)
        assertEquals(VoiceUnavailableReason.NO_NETWORK, switch.availability().first().unavailableReason())
    }

    private fun List<Response<VoiceEvent>>.finalText() =
        assertIs<VoiceEvent.Final>(assertIs<Response.Success<VoiceEvent>>(single()).value).text

    private fun Response<VoiceAvailability>.unavailableReason() =
        assertIs<VoiceAvailability.Unavailable>(assertIs<Response.Success<VoiceAvailability>>(this).value).reason

    private class Named(private val name: String) : AssistantVoiceRepository {
        val calls = mutableListOf<String>()

        override fun availability(): Flow<Response<VoiceAvailability>> = flowOf(
            Response.Success(
                if (name == "sdk") {
                    VoiceAvailability.Available()
                } else {
                    VoiceAvailability.Unavailable(VoiceUnavailableReason.NO_NETWORK)
                },
            ),
        )

        override suspend fun refreshAvailability(): Response<Unit> {
            calls += "refresh"
            return Response.Success(Unit)
        }

        override fun recognize(request: VoiceRequest): Flow<Response<VoiceEvent>> =
            flowOf(Response.Success(VoiceEvent.Final(name, VoiceEndReason.SILENCE)))

        override suspend fun stop(): Response<Unit> {
            calls += "stop"
            return Response.Success(Unit)
        }
    }
}
