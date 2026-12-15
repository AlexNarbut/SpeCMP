package ru.alarmtrade.specmp.feature.mountassistant.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantProduct
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantSettingValue
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AutostartStatus
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.DeviceFacts
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.FirmwareCheck
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.FoundSetting
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.StateSummary
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.TodayPassport

/** Факты о подключённом блоке и сети; `null` — блок не в рабочем режиме. */
interface AssistantDeviceRepository {
    fun facts(): Flow<Response<DeviceFacts?>>

    /** Товар по ID блока; нет на сервере — `AssistantProductNotFoundException`. */
    suspend fun product(systemId: Long): Response<AssistantProduct>

    /** Последний паспорт монтажа блока за сегодня (заготовка не считается); нет — `null`. */
    suspend fun passportToday(systemId: Long): Response<TodayPassport?>
}

/** Паспорт монтажа (`feature/mount-passport`): адаптер — в `composeApp`. */
interface AssistantPassportRepository {
    suspend fun today(systemId: Long): Response<TodayPassport?>
}

/** «Информация о товаре» (`feature/product-info`): адаптер — в `composeApp`. */
interface AssistantProductRepository {
    /** Включена ли функция пользователю; без ответа сервера — `false`. */
    fun enabled(): Flow<Response<Boolean>>

    suspend fun summary(id: Long): Response<AssistantProduct>
}

interface AssistantFirmwareRepository {
    suspend fun check(): Response<FirmwareCheck>
}

interface AssistantAutostartRepository {
    suspend fun status(): Response<AutostartStatus>
}

interface AssistantStateRepository {
    suspend fun summary(): Response<StateSummary>
}

/**
 * Работает в общей сессии настроек блока. Ошибка записи — `AssistantWriteException`; значение, которое блок не
 * принял, остаётся в сессии несохранённым до [save] или [revert].
 */
interface AssistantSettingsRepository {
    suspend fun find(query: String): Response<List<FoundSetting>>

    suspend fun setting(id: Int): Response<FoundSetting>

    /** Сколько несохранённых правок в сессии, кроме [settingId]. */
    suspend fun otherUnsaved(settingId: Int): Response<Int>

    suspend fun write(settingId: Int, value: AssistantSettingValue): Response<Unit>

    /** Блок не готов к режиму программирования — `Response.Error(ProgramModeBlockedException)`, записи не было. */
    suspend fun save(): Response<Unit>

    /** Снять блок с охраны, чтобы он принял запись (BLE). */
    suspend fun disarm(): Response<Unit>

    suspend fun revert(settingId: Int, value: AssistantSettingValue): Response<Unit>
}
