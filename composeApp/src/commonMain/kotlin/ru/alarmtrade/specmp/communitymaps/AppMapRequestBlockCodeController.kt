package ru.alarmtrade.specmp.communitymaps

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestBlockCodeController
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceSessionState
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.settings.domain.model.Setting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource
import ru.alarmtrade.specmp.feature.device.settings.domain.model.findNode
import ru.alarmtrade.specmp.feature.device.settings.domain.repository.DeviceSettingsRepository
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsSessionController

/**
 * Код модели для формы заявки — настройка «Код автомобиля» (`SettingsId.VEHICLE_CODE` в SDK, там она `internal`)
 * подключённого в рабочем режиме блока. Сессию настроек открываем без перечитывания, как ассистент; закрывает её
 * форма при уходе ([release]).
 */
internal class AppMapRequestBlockCodeController(
    private val session: DeviceSession,
    private val settings: DeviceSettingsRepository,
    private val sessions: DeviceSettingsSessionController,
) : MapRequestBlockCodeController {

    override suspend fun read(): Response<String?> {
        val device = (session.state.value as? DeviceSessionState.Ready)?.device
        if (device?.mode != DeviceOperationMode.MAIN) return Response.Success(null)
        return settings.open(SettingsSource.Device, reload = false).map { root ->
            ((root.findNode(VEHICLE_CODE_SETTING_ID) as? Setting)?.value as? SettingValue.Can)
                ?.value?.code?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    override fun release() {
        sessions.discardSession(SettingsSource.Device)
    }

    private companion object {
        const val VEHICLE_CODE_SETTING_ID = 14_000
    }
}
