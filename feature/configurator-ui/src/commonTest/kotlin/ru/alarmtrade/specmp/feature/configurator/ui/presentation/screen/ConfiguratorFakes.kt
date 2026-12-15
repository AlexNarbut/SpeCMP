package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen

import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfiguration
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationSummary
import ru.alarmtrade.specmp.feature.configurator.domain.model.ConfigurationCar
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.domain.repository.CloudConfigurationsRepository
import ru.alarmtrade.specmp.feature.configurator.domain.repository.DeviceModelsRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.Setting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingNameMatch
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSection
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource
import ru.alarmtrade.specmp.feature.device.settings.domain.repository.DeviceSettingsRepository
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsSessionController

internal val testTime = LocalDateTime(2026, 10, 21, 14, 20)

internal val testDevice = AlarmDevice(1, "DX-9X", "3.57", DeviceOperationMode.MAIN, emptySet(), can = null)

internal fun cloudSummary(id: Int, deviceName: String = "DX-9X", rating: Int? = null, day: Int = 1) =
    CloudConfigurationSummary(
        id = id,
        name = "Конфигурация $id",
        shortDescription = "Описание $id",
        deviceName = deviceName,
        deviceTitle = deviceName,
        car = ConfigurationCar(7, "Lada", "Niva", ""),
        author = "Автор",
        rating = rating,
        updated = LocalDateTime(2026, 10, day, 12, 0),
        onlyForAuthor = false,
    )

internal fun localConfiguration(id: Long, name: String = "Моя $id", deviceName: String = "DX-9X") =
    LocalConfiguration(id, name, "", deviceName, testTime, testTime)

internal class FakeModelsRepository : DeviceModelsRepository {
    var models: Response<List<DeviceModel>> =
        Response.Success(listOf(DeviceModel("DX-4GS", "DX-4GS"), DeviceModel("DX-9X", "Pro (DX-9X)")))
    var modelsCalls = 0
    var modelsGate: CompletableDeferred<Unit>? = null
    val recentList = mutableListOf(DeviceModel("DX-4GS", "DX-4GS"))

    override suspend fun models(): Response<List<DeviceModel>> {
        modelsCalls++
        modelsGate?.await()
        return models
    }

    override suspend fun recent(): Response<List<DeviceModel>> = Response.Success(recentList.toList())

    override suspend fun pushRecent(model: DeviceModel): Response<List<DeviceModel>> {
        recentList.removeAll { it.name == model.name }
        recentList.add(0, model)
        return Response.Success(recentList.toList())
    }

    override suspend fun removeRecent(model: DeviceModel): Response<List<DeviceModel>> {
        recentList.removeAll { it.name == model.name }
        return Response.Success(recentList.toList())
    }
}

internal class FakeCloudRepository : CloudConfigurationsRepository {
    var list: Response<List<CloudConfigurationSummary>> = Response.Success(emptyList())
    var card: Response<CloudConfiguration> = Response.Error(IllegalStateException("no card"))
    val byCarCalls = mutableListOf<Pair<Int, String>>()

    override suspend fun byCar(carId: Int, deviceName: String): Response<List<CloudConfigurationSummary>> {
        byCarCalls += carId to deviceName
        return list
    }

    override suspend fun card(id: Int): Response<CloudConfiguration> = card
}

internal class FakeSettingsRepository :
    DeviceSettingsRepository,
    DeviceSettingsSessionController {
    var open: Response<SettingsSection> = Response.Success(SettingsSection(0, "", "", null, emptyList()))
    var snapshot: Response<SettingsSource.File> = Response.Success(SettingsSource.File("/tmp/snapshot.dxs", "DX-9X"))
    val opened = mutableListOf<SettingsSource>()
    val closed = mutableListOf<SettingsSource>()
    val discarded = mutableListOf<SettingsSource.File>()
    var unitSnapshot: Response<SettingsSource.File> =
        Response.Success(SettingsSource.File("/tmp/unit.dxs", "DX-9X", fromDevice = true))
    val deviceReads = mutableListOf<String>()

    /** Пока не завершён — чтение блока «идёт» (отмена, повторные нажатия). */
    var readGate: CompletableDeferred<Unit>? = null

    override suspend fun open(source: SettingsSource, reload: Boolean): Response<SettingsSection> {
        opened += source
        return open
    }

    override suspend fun close(source: SettingsSource): Response<Unit> {
        closed += source
        return Response.Success(Unit)
    }

    override suspend fun setValue(source: SettingsSource, settingId: Int, value: SettingValue): Response<Setting> =
        Response.Error(UnsupportedOperationException())

    override suspend fun unsavedIds(source: SettingsSource): Response<Set<Int>> = Response.Success(emptySet())

    override suspend fun save(source: SettingsSource): Response<Unit> = Response.Success(Unit)

    override suspend fun copy(
        from: SettingsSource,
        to: SettingsSource,
        saveChanges: Boolean,
    ): Response<SettingsSection> = Response.Error(UnsupportedOperationException())

    override suspend fun snapshot(
        from: SettingsSource,
        deviceName: String,
        sizeReference: SettingsSource?,
    ): Response<SettingsSource.File> = snapshot

    override suspend fun readDevice(deviceName: String): Response<SettingsSource.File> {
        deviceReads += deviceName
        readGate?.await()
        return unitSnapshot
    }

    override fun discardSession(source: SettingsSource) = Unit

    override fun discardSnapshot(snapshot: SettingsSource.File) {
        discarded += snapshot
    }

    override suspend fun search(source: SettingsSource, query: String): Response<List<SettingNameMatch>> =
        Response.Success(emptyList())

    override suspend fun resetDeviceToFactory(): Response<Unit> = Response.Success(Unit)
}
