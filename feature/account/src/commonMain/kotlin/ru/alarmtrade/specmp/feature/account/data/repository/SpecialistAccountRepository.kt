package ru.alarmtrade.specmp.feature.account.data.repository

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.datetime.Clock
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.errors.AuthFailure
import ru.alarmtrade.specialist.domain.errors.InvalidApiRequestParameters
import ru.alarmtrade.specialist.domain.user.User
import ru.alarmtrade.specialist.domain.user.UserContactInformationUpdate
import ru.alarmtrade.specmp.core.common.AuthCloseable
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.account.data.datasource.AccountDataSource
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.domain.model.WrongCurrentPasswordException
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository

internal class SpecialistAccountRepository(
    private val dataSource: AccountDataSource,
    private val clock: Clock = Clock.System,
) : AccountRepository,
    AuthCloseable {

    private val logger = Logger.withTag(this::class.simpleName.orEmpty())

    private val updates = MutableSharedFlow<Response<AccountProfile>>(replay = 1, extraBufferCapacity = UPDATES_BUFFER)

    override val profileUpdates: Flow<Response<AccountProfile>> = updates.asSharedFlow()

    override suspend fun release() {
        updates.resetReplayCache()
    }

    override suspend fun currentProfile(): Response<AccountProfile> = dataSource.currentUser().toProfile("fetch")

    override suspend fun refreshProfile(): Response<AccountProfile> = dataSource.refreshUser().toProfile("refresh")

    override suspend fun updateContacts(fullName: String, phone: String): Response<AccountProfile> {
        val user = when (val current = dataSource.currentUser()) {
            is SpecialistResponse.Success -> current.value
            is SpecialistResponse.Error -> return current.logged("read the account before update").toResponse()
        }
        val contacts = user.userContactInformation
        val update = UserContactInformationUpdate(
            fullName = fullName,
            phoneNumber = phone,
            company = contacts.company,
            address = contacts.address,
            photoUrl = contacts.photoUrl,
        )
        val changed = dataSource.changeContacts(update)
        if (changed is SpecialistResponse.Error) return changed.logged("update contacts").toResponse()
        val profile = dataSource.currentUser().toProfile("fetch updated")
        if (profile is Response.Success) updates.tryEmit(profile)
        return profile
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): Response<Unit> =
        when (val response = dataSource.changePassword(oldPassword, newPassword)) {
            is SpecialistResponse.Success -> Response.Success(Unit)

            is SpecialistResponse.Error -> {
                response.logged("change password")
                when (val failure = response.exception) {
                    is InvalidApiRequestParameters, is AuthFailure ->
                        Response.Error(WrongCurrentPasswordException(failure), response.message ?: failure.message)

                    else -> response.toResponse()
                }
            }
        }

    override suspend fun deleteAccount(): Response<Unit> = when (val response = dataSource.deleteUser()) {
        is SpecialistResponse.Success -> Response.Success(Unit)
        is SpecialistResponse.Error -> response.logged("delete account").toResponse()
    }

    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Response<String> {
        val uploaded = when (val response = dataSource.uploadAvatar(bytes, fileName, mimeType)) {
            is SpecialistResponse.Success -> response.value
            is SpecialistResponse.Error -> return response.logged("upload avatar").toResponse()
        }
        // Тот же URL у сервера — Coil покажет старую картинку из кэша: метка версии меняет ключ.
        val avatarUrl = uploaded.withAvatarRevision(clock.now().toEpochMilliseconds())
        val profile = dataSource.currentUser().toProfile("fetch after avatar upload")
        if (profile is Response.Success) updates.tryEmit(Response.Success(profile.value.copy(avatarUrl = avatarUrl)))
        return Response.Success(avatarUrl)
    }

    private fun SpecialistResponse<User>.toProfile(action: String): Response<AccountProfile> = when (this) {
        is SpecialistResponse.Success -> Response.Success(value.toProfile())
        is SpecialistResponse.Error -> logged("$action current account profile").toResponse()
    }

    private fun SpecialistResponse.Error.logged(action: String): SpecialistResponse.Error {
        logger.d(exception) { "Failed to $action" }
        return this
    }

    private fun User.toProfile(): AccountProfile = AccountProfile(
        name = userContactInformation.fullName,
        email = login,
        phone = userContactInformation.phoneNumber.takeIf { it.isNotBlank() },
        avatarUrl = userContactInformation.photoUrl.takeIf { it.isNotBlank() },
        registrationDate = registrationDate.date,
    )

    private companion object {
        const val UPDATES_BUFFER = 4
    }
}
