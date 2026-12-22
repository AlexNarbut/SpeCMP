package ru.alarmtrade.specmp.firmware

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareCan
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModule
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareSystem
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareVersion
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareVersionPage
import ru.alarmtrade.specmp.feature.device.firmware.domain.repository.FirmwareRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport

/** Каталог прошивок для адаптеров корня: модули, последняя версия по модулю, модуль для COM по модели. */
internal class FakeFirmwareRepository : FirmwareRepository {
    var modules: List<FirmwareModule> = emptyList()
    val latest = mutableMapOf<Long, FirmwareVersion>()
    var latestError: Throwable = IllegalStateException("none")
    var serialModule: Response<Long?> = Response.Success(null)

    override suspend fun modules(deviceName: String, transport: ConnectionTransport) = Response.Success(modules)

    override suspend fun latest(moduleId: Long, channel: FirmwareChannel, can: FirmwareCan?) =
        latest[moduleId]?.let { Response.Success(it) } ?: Response.Error(latestError)

    override suspend fun mainModuleId(deviceName: String) = Response.Success(null)

    override suspend fun serialModuleId(deviceName: String) = serialModule

    override suspend fun systems(): Response<List<FirmwareSystem>> = Response.Success(emptyList())

    override suspend fun download(url: String): Response<ByteArray> = Response.Error(IllegalStateException())

    override suspend fun archivePage(
        moduleId: Long,
        channel: FirmwareChannel,
        page: Int,
        pageSize: Int,
        can: FirmwareCan?,
    ): Response<FirmwareVersionPage> = Response.Error(IllegalStateException())
}
