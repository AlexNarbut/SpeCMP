package ru.alarmtrade.specmp.feature.configurator.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.alarmDevice.information.SubsystemWithDefaultSettings
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.testing.InMemorySettings
import ru.alarmtrade.specmp.feature.configurator.data.datasource.DeviceModelsDataSource

class SpecialistDeviceModelsRepositoryTest {
    private var subsystems: SpecialistResponse<List<SubsystemWithDefaultSettings>>? =
        SpecialistResponse.Success(emptyList())
    private val dataSource = object : DeviceModelsDataSource {
        override suspend fun subsystems(): SpecialistResponse<List<SubsystemWithDefaultSettings>>? = subsystems
    }
    private val settings = InMemorySettings()
    private val repository = SpecialistDeviceModelsRepository(dataSource, settings)

    private fun subsystem(id: Long, title: String, systemName: String) =
        SubsystemWithDefaultSettings(subsystemId = id, title = title, systemName = systemName)

    private fun model(name: String) = DeviceModel(name, name)

    @Test
    fun `models show the full name, keep the system name and sort ignoring case`() = runTest {
        subsystems = SpecialistResponse.Success(
            listOf(
                subsystem(134, "Smart Pro", "DXL1940L"),
                subsystem(101, "Mini", "X-1000BT"),
                subsystem(135, "dx-91", "dx-91"),
                subsystem(106, "Mini", "X-1000BT b64"),
            ),
        )

        assertEquals(
            Response.Success(
                listOf(
                    DeviceModel("dx-91", "dx-91", subsystemId = 135, title = "dx-91"),
                    DeviceModel("X-1000BT b64", "Mini (X-1000BT b64)", subsystemId = 106, title = "Mini"),
                    DeviceModel("X-1000BT", "Mini (X-1000BT)", subsystemId = 101, title = "Mini"),
                    DeviceModel("DXL1940L", "Smart Pro (DXL1940L)", subsystemId = 134, title = "Smart Pro"),
                ),
            ),
            repository.models(),
        )
    }

    @Test
    fun `same full name collapses to one entry`() = runTest {
        subsystems = SpecialistResponse.Success(
            listOf(
                subsystem(89, "X-1900", "X-1910BT b64"),
                subsystem(91, "X-1900", "X-1910BT b64"),
            ),
        )

        assertEquals(
            Response.Success(
                listOf(DeviceModel("X-1910BT b64", "X-1900 (X-1910BT b64)", subsystemId = 89, title = "X-1900")),
            ),
            repository.models(),
        )
    }

    @Test
    fun `same title with different system names stays two entries`() = runTest {
        subsystems = SpecialistResponse.Success(
            listOf(subsystem(104, "Smart Pro", "DXL-1920L"), subsystem(134, "Smart Pro", "DXL1940L")),
        )

        assertEquals(
            listOf("DXL-1920L", "DXL1940L"),
            assertIs<Response.Success<List<DeviceModel>>>(repository.models()).value.map { it.systemName },
        )
    }

    @Test
    fun `same system name with different titles stays two entries`() = runTest {
        subsystems = SpecialistResponse.Success(
            listOf(subsystem(88, "X-1000 BT", "X-1000BT"), subsystem(101, "Mini", "X-1000BT")),
        )

        assertEquals(
            listOf("Mini (X-1000BT)", "X-1000 BT (X-1000BT)"),
            assertIs<Response.Success<List<DeviceModel>>>(repository.models()).value.map { it.name },
        )
    }

    @Test
    fun `subsystems without a system name are dropped`() = runTest {
        subsystems = SpecialistResponse.Success(
            listOf(subsystem(1, "Ghost", ""), subsystem(2, "", " "), subsystem(3, "", "DX-91")),
        )

        assertEquals(Response.Success(listOf(DeviceModel("DX-91", "DX-91", subsystemId = 3))), repository.models())
    }

    @Test
    fun `network failure becomes a common no-connection error`() = runTest {
        subsystems = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        assertEquals(ApiError.NoConnection, assertIs<Response.Error>(repository.models()).exception.appError)
    }

    @Test
    fun `unavailable interactor is an error`() = runTest {
        subsystems = null

        assertIs<IllegalStateException>(assertIs<Response.Error>(repository.models()).exception)
    }

    @Test
    fun `recent keeps the latest first without duplicates and survives a new repository`() = runTest {
        val mini = DeviceModel("X-1000BT", "Mini (X-1000BT)")
        val old = DeviceModel("X-1000BT", "X-1000 BT (X-1000BT)")
        repository.pushRecent(mini)
        repository.pushRecent(old)
        repository.pushRecent(mini)
        repository.removeRecent(model("missing"))

        val reopened = SpecialistDeviceModelsRepository(dataSource, settings)
        assertEquals(Response.Success(listOf(mini, old)), reopened.recent())
    }

    @Test
    fun `recent holds at most the limit and removes by full name`() = runTest {
        (1..7).forEach { repository.pushRecent(DeviceModel("M-$it", "Title (M-$it)")) }

        assertEquals(
            listOf("M-7", "M-6", "M-5", "M-4", "M-3"),
            assertIs<Response.Success<List<DeviceModel>>>(repository.recent()).value.map { it.systemName },
        )
        assertEquals(
            listOf("M-7", "M-5", "M-4", "M-3"),
            assertIs<Response.Success<List<DeviceModel>>>(repository.removeRecent(DeviceModel("M-6", "Title (M-6)")))
                .value.map { it.systemName },
        )
    }

    @Test
    fun `recent saved by the previous version as plain names reads as models with that name`() = runTest {
        settings.putString("recent_models", """["Mini","DX-9X"]""")

        assertEquals(Response.Success(listOf(model("Mini"), model("DX-9X"))), repository.recent())
    }

    @Test
    fun `corrupted recent list reads as empty`() = runTest {
        settings.putString("recent_models", "{not json")

        assertEquals(Response.Success(emptyList()), repository.recent())
    }
}
