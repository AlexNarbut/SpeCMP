package ru.alarmtrade.specmp.feature.account.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile

/** Без кэша: жизненным циклом сессии владеет вызывающий; ошибка профиля — ошибка вызывающей операции. */
interface AccountRepository {

    /** Профиль после успешной правки (контакты, аватар); последний повторяется новому подписчику до конца сессии. */
    val profileUpdates: Flow<Response<AccountProfile>>

    suspend fun currentProfile(): Response<AccountProfile>

    suspend fun refreshProfile(): Response<AccountProfile>

    /** Успех — свежий профиль; на сервер уходят только изменившиеся поля. */
    suspend fun updateContacts(fullName: String, phone: String): Response<AccountProfile>

    /** Неверный текущий пароль — [ru.alarmtrade.specmp.feature.account.domain.model.WrongCurrentPasswordException]. */
    suspend fun changePassword(oldPassword: String, newPassword: String): Response<Unit>

    /** После успеха SDK завершает сессию сам; при ошибке сессия остаётся. */
    suspend fun deleteAccount(): Response<Unit>

    /** Подготовленное изображение (сервер его не уменьшает); успех — URL нового аватара с меткой версии. */
    suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Response<String>
}
