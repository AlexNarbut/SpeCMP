package ru.alarmtrade.specmp.feature.device.eventhistory.ui.gallery

import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryAlarmCause
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryCarState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryMetrics
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistorySecurity
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.EventHistoryError
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryActions
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryContent
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryState
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryConnection
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryTail
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.appendEvents

/**
 * Экраны «Истории событий» во всех окнах и темах; PNG и `index.html` — в `build/state-gallery/event-history`.
 * Запуск: `./gradlew :feature:device:event-history:jvmTest --tests '*EventHistoryGallery*'`.
 */
class EventHistoryGallery {

    init {
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
    }

    private val outDir = File("build/state-gallery/event-history")
    private val matrix = ScreenMatrix(outDir)
    private val point = GeoPoint(55.751244f, 37.618423f)
    private val metrics = HistoryMetrics(12.4f, 18, 4, -3, 42)
    private val noMetrics = HistoryMetrics(null, 0, 0, 0, null)

    private val alarmDoor = event(
        "2026-12-17T03:47:31",
        HistoryEventKind.ALARM,
        "Тревога",
        "Открыта левая передняя дверь",
        cause = HistoryAlarmCause.DOOR_FRONT_LEFT,
        location = point,
        car = car(HistorySecurity.ARMED, alarm = true, doorFl = true),
    )
    private val unknown = event(
        "2026-12-17T02:10:00",
        HistoryEventKind.UNKNOWN,
        "Событие 0x5C",
        "код 3",
        metrics = HistoryMetrics(12.6f, 0, 0, 0, null),
        car = car(HistorySecurity.ARMED),
    )
    private val disarmBare = event(
        "2026-12-16T08:00:00",
        HistoryEventKind.DISARMING,
        "Снятие с охраны",
        "По команде с брелока",
        metrics = noMetrics,
    )

    private val journal: List<HistoryEvent> = listOf(
        alarmDoor,
        event(
            "2026-12-17T03:47:09",
            HistoryEventKind.ALARM,
            "Тревога",
            "Датчик удара, основная зона",
            cause = HistoryAlarmCause.SHOCK,
            location = point,
            car = car(HistorySecurity.ARMED, alarm = true),
        ),
        event(
            "2026-12-17T03:46:50",
            HistoryEventKind.ALARM,
            "Тревога",
            "Датчик удара, предупредительная зона",
            cause = HistoryAlarmCause.SHOCK_WARNING,
            location = point,
            car = car(HistorySecurity.ARMED),
        ),
        event(
            "2026-12-17T03:40:00",
            HistoryEventKind.ARMING,
            "Постановка под охрану",
            "По команде с брелока",
            location = point,
            car = car(HistorySecurity.ARMED),
        ),
        unknown,
        event("2026-12-17T01:30:00", HistoryEventKind.POINT, "Позиционирование", location = point),
        event(
            "2026-12-17T00:40:00",
            HistoryEventKind.DTC_CODES_READ_REQUEST,
            "Запрос на чтение кодов DTC",
            car = car(HistorySecurity.DISARMED, ignition = true, engine = true),
        ),
        event("2026-12-17T00:20:00", HistoryEventKind.GSM_CONNECTION_LOST, "GSM-связь", "Потеря связи"),
        event(
            "2026-12-17T00:05:00",
            HistoryEventKind.REMOTE_ENGINE_START,
            "Запуск двигателя",
            "По команде с брелока",
            location = point,
            metrics = HistoryMetrics(14.1f, 40, 10, -3, 41),
            car = car(HistorySecurity.ARMED, ignition = true, engine = true),
        ),
        event(
            "2026-12-16T21:00:00",
            HistoryEventKind.ACTIVE_SECURITY_ALARM,
            "Тревога в режиме активной охраны",
            "Изменение координат",
            location = point,
            car = car(HistorySecurity.ACTIVE_ARMED, alarm = true),
        ),
        event(
            "2026-12-16T18:00:00",
            HistoryEventKind.LOW_VOLTAGE,
            "Падение бортового напряжения",
            metrics = HistoryMetrics(10.9f, 0, 0, 0, null),
            car = car(HistorySecurity.ARMED),
        ),
        event(
            "2026-12-16T12:00:00",
            HistoryEventKind.TRUNK_OPENING,
            "Открытие багажника",
            car = car(HistorySecurity.DISARMED, trunk = true),
        ),
        disarmBare,
        event(
            "2026-12-15T20:00:00",
            HistoryEventKind.FUELING,
            "Заправка",
            location = point,
            metrics = HistoryMetrics(null, 0, 0, 0, 95),
        ),
        event(
            "2026-12-15T18:00:00",
            HistoryEventKind.SERVICE_MODE_ACTIVATION,
            "Включение режима ТО",
            car = car(HistorySecurity.DISARMED, service = true),
        ),
        event(
            "2026-12-15T15:00:00",
            HistoryEventKind.ENGINE_HEATER_ACTIVATING,
            "Включение предпускового подогревателя",
            car = car(HistorySecurity.DISARMED, heater = true),
        ),
    )

    private val base = EventHistoryState(deviceName = "Pandora DX-4GS", systemId = 107131)
    private val content = LCEState.Content<Unit, EventHistoryError>(Unit)
    private val list = appendEvents(emptyList(), journal)
    private val page = base.copy(initial = content, items = list)
    private val firstId = 0
    private val unknownId = journal.indexOf(unknown)

    private fun render(
        state: String,
        label: String,
        value: EventHistoryState,
        windows: List<GalleryWindow> = GalleryWindows,
    ) = matrix.render(state, label, windows) { EventHistoryContent(value, EventHistoryActions()) }

    @Test
    fun gallery() {
        render("01-loading", "Первая загрузка", base.copy(tail = HistoryTail.Loading(0, 10)))
        render("02-loading-more", "Лента + «Загружаем события… 4 из 10»", page.copy(tail = HistoryTail.Loading(4, 10)))
        render("03-end", "Конец журнала", page.copy(tail = HistoryTail.End))
        render("04-interrupted", "Обрыв догрузки", page.copy(tail = HistoryTail.Error))
        render("05-empty", "Журнал пуст", base.copy(initial = content))
        render("06-error", "Ошибка первой загрузки", base.copy(initial = LCEState.Error(EventHistoryError.LOAD_FAILED)))
        render(
            "07-offline-list",
            "Нет связи — список остаётся",
            page.copy(connection = HistoryConnection.DISCONNECTED, tail = HistoryTail.End),
        )
        render(
            "08-offline-initial",
            "Нет связи до первой порции",
            base.copy(connection = HistoryConnection.DISCONNECTED),
        )
        render(
            "09-refreshing",
            "Обновление поверх списка",
            page.copy(initial = LCEState.Content<Unit, EventHistoryError>(Unit, isUpdating = true)),
        )
        render(
            "10-update-error",
            "Обновить не удалось",
            page.copy(initial = LCEState.Content(Unit, updateError = EventHistoryError.LOAD_FAILED)),
        )
        render(
            "11-selected-alarm",
            "Выбрано: тревога с причиной и координатами",
            page.copy(selectedId = firstId, selectedEvent = alarmDoor),
        )
        val bareId = journal.indexOf(disarmBare)
        render(
            "12-selected-bare",
            "Выбрано: без координат и показателей",
            page.copy(selectedId = bareId, selectedEvent = disarmBare),
        )
        render(
            "13-selected-unknown",
            "Выбрано: неизвестный код",
            page.copy(selectedId = unknownId, selectedEvent = unknown),
        )
        matrix.writeIndex("История событий — экраны во всех окнах и темах")
    }

    private fun event(
        time: String,
        kind: HistoryEventKind,
        title: String,
        subtitle: String? = null,
        cause: HistoryAlarmCause? = null,
        location: GeoPoint? = null,
        metrics: HistoryMetrics = this.metrics,
        car: HistoryCarState = car(HistorySecurity.DISARMED),
    ) = HistoryEvent(LocalDateTime.parse(time), kind, title, subtitle, cause, location, metrics, car)

    @Suppress("LongParameterList")
    private fun car(
        security: HistorySecurity,
        alarm: Boolean = false,
        doorFl: Boolean = false,
        trunk: Boolean = false,
        ignition: Boolean = false,
        engine: Boolean = false,
        heater: Boolean = false,
        service: Boolean = false,
    ) = HistoryCarState(
        security = security,
        alarm = alarm,
        doorFrontLeftOpen = doorFl,
        doorFrontRightOpen = false,
        doorRearLeftOpen = false,
        doorRearRightOpen = false,
        hoodOpen = false,
        trunkOpen = trunk,
        ignitionOn = ignition,
        engineRunning = engine,
        brakePressed = false,
        neutral = false,
        lightsOn = false,
        heaterOn = heater,
        serviceMode = service,
        programmingMode = false,
    )
}
