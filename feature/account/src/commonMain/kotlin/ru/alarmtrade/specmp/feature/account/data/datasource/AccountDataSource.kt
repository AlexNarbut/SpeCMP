package ru.alarmtrade.specmp.feature.account.data.datasource

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.user.User
import ru.alarmtrade.specialist.domain.user.UserContactInformationUpdate
import ru.alarmtrade.specialist.interactors.auth.AuthInteractor
import ru.alarmtrade.specialist.interactors.user.UserInteractor
import ru.alarmtrade.specialist.interactors.user.requests.ChangeUserContactsRequest
import ru.alarmtrade.specialist.interactors.user.requests.ChangeUserPasswordRequest
import ru.alarmtrade.specialist.interactors.user.requests.UploadAvatarRequest

internal interface AccountDataSource {
    suspend fun currentUser(): SpecialistResponse<User>
    suspend fun refreshUser(): SpecialistResponse<User>
    suspend fun changeContacts(update: UserContactInformationUpdate): SpecialistResponse<Unit>
    suspend fun changePassword(oldPassword: String, newPassword: String): SpecialistResponse<Unit>
    suspend fun deleteUser(): SpecialistResponse<Unit>
    suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): SpecialistResponse<String>
}

internal class SpecialistAccountDataSource(
    private val userInteractor: UserInteractor,
    private val authInteractor: AuthInteractor,
) : AccountDataSource {
    override suspend fun currentUser(): SpecialistResponse<User> = userInteractor.getUserUseCase.execute()

    override suspend fun refreshUser(): SpecialistResponse<User> = userInteractor.refreshUserUseCase.execute()

    override suspend fun changeContacts(update: UserContactInformationUpdate): SpecialistResponse<Unit> =
        userInteractor.changeUserContactsUseCase.execute(ChangeUserContactsRequest(update))

    override suspend fun changePassword(oldPassword: String, newPassword: String): SpecialistResponse<Unit> =
        userInteractor.changeUserPasswordUseCase.execute(ChangeUserPasswordRequest(oldPassword, newPassword))

    override suspend fun deleteUser(): SpecialistResponse<Unit> = authInteractor.deleteUserUseCase.execute()

    override suspend fun uploadAvatar(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): SpecialistResponse<String> =
        userInteractor.uploadAvatarUseCase.execute(UploadAvatarRequest(bytes, fileName, mimeType))
}
