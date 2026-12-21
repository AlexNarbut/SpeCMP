package ru.alarmtrade.specmp.peripherals

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareDeviceUnknownException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareNotFoundException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.VersionRelation
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.relationTo
import ru.alarmtrade.specmp.feature.device.firmware.domain.repository.FirmwareRepository
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFirmwareRelease
import ru.alarmtrade.specmp.feature.device.peripherals.domain.repository.PeripheralFirmwareCatalogRepository

/**
 * Периферия не зависит от фичи прошивок: каталог связывает корень. Подсистема модели — как для прошивки по COM
 * ([FirmwareRepository.serialModuleId]), версия — релизная.
 */
internal class AppPeripheralFirmwareCatalogRepository(private val firmware: FirmwareRepository) :
    PeripheralFirmwareCatalogRepository {

    override suspend fun latest(model: String): Response<PeripheralFirmwareRelease?> {
        val moduleId = when (val module = firmware.serialModuleId(model)) {
            is Response.Success -> module.value ?: return Response.Success(null)
            is Response.Error -> return module.orNotFound()
        }
        return when (val latest = firmware.latest(moduleId, FirmwareChannel.RELEASE)) {
            is Response.Success -> Response.Success(release(latest.value.version))
            is Response.Error -> latest.orNotFound()
        }
    }

    private fun release(version: String) = PeripheralFirmwareRelease(version) { installed ->
        version.relationTo(installed) == VersionRelation.Newer
    }

    private fun Response.Error.orNotFound(): Response<PeripheralFirmwareRelease?> =
        if (exception is FirmwareDeviceUnknownException || exception is FirmwareNotFoundException) {
            Response.Success(null)
        } else {
            this
        }
}
