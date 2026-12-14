package ru.alarmtrade.specmp.feature.account.testing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository

val testAccountProfile = AccountProfile(name = "Иван Петров", email = "ivan@mail.ru", phone = "+79001234567")

class FakeAccountRepository(var profile: Response<AccountProfile> = Response.Success(testAccountProfile)) :
    AccountRepository {

    override val profileUpdates = MutableSharedFlow<Response<AccountProfile>>(extraBufferCapacity = 8)

    var profileCrash: Throwable? = null
    var contactsResult: Response<Unit> = Response.Success(Unit)
    var passwordResult: Response<Unit> = Response.Success(Unit)
    var deleteResult: Response<Unit> = Response.Success(Unit)
    var avatarResult: Response<String> = Response.Success("https://example.com/new.jpg")

    /** Пока не завершён — правки, удаление и загрузка аватара ждут: тест видит состояние «идёт сохранение». */
    var gate: CompletableDeferred<Unit>? = null

    /** Пока не завершён — чтение профиля ждёт. */
    var profileGate: CompletableDeferred<Unit>? = null

    val contactUpdates = mutableListOf<Pair<String, String>>()
    val passwordChanges = mutableListOf<Pair<String, String>>()
    val uploadedAvatars = mutableListOf<Triple<Int, String, String>>()
    var deletions = 0
    var profileCalls = 0

    override suspend fun currentProfile(): Response<AccountProfile> {
        profileCalls++
        profileGate?.await()
        profileCrash?.let { throw it }
        return profile
    }

    override suspend fun refreshProfile(): Response<AccountProfile> = currentProfile()

    override suspend fun updateContacts(fullName: String, phone: String): Response<AccountProfile> {
        contactUpdates += fullName to phone
        gate?.await()
        val result = contactsResult
        if (result is Response.Error) return result
        val updated = profile.map { it.copy(name = fullName, phone = phone) }
        profile = updated
        if (updated is Response.Success) profileUpdates.emit(updated)
        return updated
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): Response<Unit> {
        passwordChanges += oldPassword to newPassword
        gate?.await()
        return passwordResult
    }

    override suspend fun deleteAccount(): Response<Unit> {
        deletions++
        gate?.await()
        return deleteResult
    }

    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Response<String> {
        uploadedAvatars += Triple(bytes.size, fileName, mimeType)
        gate?.await()
        val result = avatarResult
        val current = profile
        if (result is Response.Success && current is Response.Success) {
            profileUpdates.emit(Response.Success(current.value.copy(avatarUrl = result.value)))
        }
        return result
    }
}
