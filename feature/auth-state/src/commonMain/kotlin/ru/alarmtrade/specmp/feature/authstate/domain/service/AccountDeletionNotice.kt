package ru.alarmtrade.specmp.feature.authstate.domain.service

/**
 * Разовое «Аккаунт удалён» на экране входа: переживает смену зоны (VM экрана «Аккаунт» уходит вместе с ней).
 * [expect] — до запроса удаления (SDK завершает сессию раньше, чем вернёт ответ), [cancel] — при ошибке.
 */
interface AccountDeletionNotice {
    fun expect()

    fun cancel()

    /** `true` один раз после [expect]. */
    fun consume(): Boolean
}
