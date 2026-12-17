package ru.alarmtrade.specmp.feature.device.eventhistory.fixtures

private const val LAT = 55.751244f
private const val LON = 37.618423f

/**
 * «Реальный журнал»: 31 событие за 3 дня, новые первыми, как отдаёт блок. Порции по 10 режут его на
 * 0–9 | 10–19 | 20–29 | 30: 17 декабря (0–13) продолжается через стык 10, 15 декабря начинается ровно на стыке 20.
 */
internal val realJournal: List<JournalRecord> = listOf(
    // 17 декабря
    JournalRecord(
        "2026-12-17T03:47:31", 0x03, 12, "Тревога", "Открыта левая передняя дверь", LAT, LON, 12.4f, 18, 4, -3, 42,
        car = "armed alarm door_fl",
    ),
    JournalRecord(
        "2026-12-17T03:47:09", 0x03, 5, "Тревога", "Датчик удара, основная зона", LAT, LON, 12.4f, 18, 4, -3, 42,
        car = "armed alarm",
    ),
    JournalRecord(
        "2026-12-17T03:46:50", 0x03, 4, "Тревога", "Датчик удара, предупредительная зона", LAT, LON, 12.5f, 18, 4, -3,
        42, car = "armed",
    ),
    JournalRecord(
        "2026-12-17T03:40:00", 0x01, 1, "Постановка под охрану", "По команде с брелока", LAT, LON, 12.6f, 30, 6, -2,
        42, car = "armed",
    ),
    JournalRecord("2026-12-17T02:10:00", 0x5C, 3, "Событие 0x5C", "код 3", voltage = 12.6f, car = "armed"),
    JournalRecord("2026-12-17T01:30:00", 0xFA, title = "Позиционирование", lat = LAT, lon = LON, car = "armed"),
    JournalRecord("2026-12-17T01:00:00", 0xB0, title = "Сообщение от системы", voltage = 12.6f, car = "armed"),
    JournalRecord("2026-12-17T00:40:00", 0xA6, title = "Запрос на чтение кодов DTC", voltage = 13.9f, car = "engine"),
    JournalRecord(
        "2026-12-17T00:30:00",
        0xE6,
        title = "Включение запрета снятия с охраны без метки",
        voltage = 12.6f,
    ),
    JournalRecord("2026-12-17T00:20:00", 0x0B, 1, "GSM-связь", "Потеря связи", voltage = 12.6f),
    JournalRecord("2026-12-17T00:15:00", 0x0B, 3, "GSM-связь", "Входящий звонок", voltage = 12.6f),
    JournalRecord(
        "2026-12-17T00:10:00", 0x05, 1, "Остановка двигателя", "По команде с брелока", LAT, LON, 12.5f, 85, 21, -3, 40,
    ),
    JournalRecord(
        "2026-12-17T00:05:00", 0x04, 1, "Запуск двигателя", "По команде с брелока", LAT, LON, 14.1f, 40, 10, -3, 41,
        car = "ignition engine",
    ),
    // без координат и без топлива
    JournalRecord("2026-12-17T00:01:00", 0x02, 1, "Снятие с охраны", "По команде с брелока", voltage = 12.6f),
    // 16 декабря
    JournalRecord("2026-12-16T22:00:00", 0x01, 1, "Постановка под охрану", "По команде с брелока", car = "armed"),
    JournalRecord(
        "2026-12-16T21:00:00",
        0x22,
        2,
        "Тревога в режиме активной охраны",
        "Изменение координат",
        LAT,
        LON,
        car = "active alarm",
    ),
    JournalRecord("2026-12-16T18:00:00", 0x13, title = "Падение бортового напряжения", voltage = 10.9f, car = "armed"),
    JournalRecord("2026-12-16T15:00:00", 0x03, 17, "Тревога", "Штатная сигнализация", car = "armed alarm"),
    JournalRecord("2026-12-16T12:00:00", 0x11, title = "Открытие багажника", voltage = 12.6f, car = "trunk"),
    JournalRecord("2026-12-16T08:00:00", 0x02, 1, "Снятие с охраны", "По команде с брелока"),
    // 15 декабря
    JournalRecord("2026-12-15T23:00:00", 0x01, 1, "Постановка под охрану", "По команде с брелока", car = "armed"),
    JournalRecord("2026-12-15T20:00:00", 0x09, title = "Заправка", lat = LAT, lon = LON, fuel = 95),
    JournalRecord("2026-12-15T18:00:00", 0x07, title = "Включение режима ТО", car = "service"),
    JournalRecord("2026-12-15T17:00:00", 0x29, title = "Выключение режима ТО"),
    JournalRecord("2026-12-15T15:00:00", 0x23, title = "Включение предпускового подогревателя", car = "heater"),
    JournalRecord("2026-12-15T14:00:00", 0x24, title = "Выключение предпускового подогревателя"),
    JournalRecord("2026-12-15T12:00:00", 0xA7, title = "Ошибка чтения кодов DTC", car = "ignition"),
    JournalRecord("2026-12-15T11:00:00", 0x03, 16, "Тревога", "Открыт капот", car = "armed alarm hood"),
    JournalRecord("2026-12-15T10:00:00", 0x03, 9, "Тревога", "Датчик движения", car = "armed alarm"),
    JournalRecord("2026-12-15T09:00:00", 0xDC, title = "Bluetooth статус"),
    JournalRecord("2026-12-15T08:00:00", 0x1D, title = "Режим программирования", car = "prog"),
)
