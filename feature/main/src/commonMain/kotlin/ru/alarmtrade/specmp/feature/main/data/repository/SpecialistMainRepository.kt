package ru.alarmtrade.specmp.feature.main.data.repository

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.appUpdates.SettingsUpdatingStatus
import ru.alarmtrade.specialist.domain.user.UserAppFeature
import ru.alarmtrade.specialist.domain.user.UserCommercial
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.onSuccess
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.common.safeResponseRun
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.network.monitor.NetworkMonitor
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.main.data.cache.MainUserCache
import ru.alarmtrade.specmp.feature.main.data.datasource.MainDataSource
import ru.alarmtrade.specmp.feature.main.domain.model.MainDatabaseSyncStatus
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserAppFeatures
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserCommercial
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserProfile
import ru.alarmtrade.specmp.feature.main.domain.repository.MainRepository

internal class SpecialistMainRepository(
    private val dataSource: MainDataSource,
    private val accountRepository: AccountRepository,
    private val userCache: MainUserCache,
    private val networkMonitor: NetworkMonitor?,
    private val clock: Clock = Clock.System,
) : MainRepository {

    private val logger = Logger.withTag(this::class.simpleName.orEmpty())

    override suspend fun currentUserProfile(): Response<MainUserProfile> = safeResponseRun {
        val profile = accountRepository.currentProfile()
            .map { MainUserProfile(name = it.name, email = it.email, avatarUrl = it.avatarUrl) }
        if (profile !is Response.Success) return@safeResponseRun profile
        val cachedAvatar = userCache.profile()?.avatarUrl
        val avatarUrl = cachedAvatar?.takeIf { it.withoutAvatarRevision() == profile.value.avatarUrl }
            ?: profile.value.avatarUrl
        Response.Success(profile.value.copy(avatarUrl = avatarUrl)).onSuccess { userCache.saveProfile(it) }
    }

    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Response<String> {
        val uploaded = accountRepository.uploadAvatar(bytes, fileName, mimeType)
        if (uploaded !is Response.Success) return uploaded
        val cached = userCache.profile()
        // Тот же URL у сервера — Coil покажет старую картинку из кэша: новая метка версии меняет ключ.
        val avatarUrl = if (cached?.avatarUrl?.withoutAvatarRevision() == uploaded.value) {
            uploaded.value.withAvatarRevision(clock.now().toEpochMilliseconds())
        } else {
            uploaded.value
        }
        cached?.let { userCache.saveProfile(it.copy(avatarUrl = avatarUrl)) }
        return Response.Success(avatarUrl)
    }

    override suspend fun cachedUserProfile(): Response<MainUserProfile?> = safeRun { userCache.profile() }

    override suspend fun cachedUserAppFeatures(): Response<MainUserAppFeatures?> = safeRun { userCache.appFeatures() }

    override suspend fun cachedUserCommercial(): Response<MainUserCommercial?> = safeRun { userCache.commercial() }

    override suspend fun currentSettingsVersion(): Response<Long?> =
        when (val response = dataSource.currentSettingsVersion()) {
            is SpecialistResponse.Success -> Response.Success(response.value.long)

            is SpecialistResponse.Error ->
                // SDK не даёт типа ошибки: свежая установка — Exception(NO_SETTINGS_VERSION), «версии ещё нет».
                // Сменит SDK текст — это станет ошибкой синхронизации: проверять при обновлении SDK.
                if (response.exception.message == NO_SETTINGS_VERSION) {
                    logger.d { "Settings version not stored yet (fresh install)" }
                    Response.Success(null)
                } else {
                    response.toResponse()
                }
        }

    override fun synchronizeSettingsVersion(): Flow<Response<MainDatabaseSyncStatus>> = flow {
        // SDK при ошибке сети отдаёт FinishedNoUpdates («база обновлена»), поэтому офлайн отсекаем до запуска.
        // На desktop монитора сети нет — там решает SDK.
        if (networkMonitor?.isAvailable?.value == false) {
            emit(SpecialistResponse.Error.Network(NetworkIsNotAvailableException()).toDatabaseSyncStatusResponse())
            return@flow
        }
        // SDK-Flow может бросить мимо Response-контракта — safeFlowRun переводит это в Response.Error.
        emitAll(
            safeFlowRun {
                dataSource.synchronizeSettingsVersion()
                    .map { response -> response.toDatabaseSyncStatusResponse() }
            },
        )
    }

    override suspend fun refreshUserAccount(): Response<Unit> =
        safeResponseRun { dataSource.refreshUser().toResponse().map { } }

    override suspend fun currentUserAppFeatures(): Response<MainUserAppFeatures> = safeResponseRun {
        dataSource.userAppFeatures().toResponse()
            .map { it.toMainUserAppFeatures() }
            .onSuccess { userCache.saveAppFeatures(it) }
    }

    override suspend fun currentUserCommercial(): Response<MainUserCommercial> = safeResponseRun {
        dataSource.userCommercial().toResponse()
            .map { it.toMainUserCommercial() }
            .onSuccess { userCache.saveCommercial(it) }
    }

    private fun SpecialistResponse<SettingsUpdatingStatus>.toDatabaseSyncStatusResponse():
        Response<MainDatabaseSyncStatus> =
        toResponse().map { it.toMainDatabaseSyncStatus() }

    private fun SettingsUpdatingStatus.toMainDatabaseSyncStatus(): MainDatabaseSyncStatus = when (this) {
        is SettingsUpdatingStatus.CheckLocalVersion,
        is SettingsUpdatingStatus.CheckNetworkVersion,
        is SettingsUpdatingStatus.CheckVersionCompatibility,
        -> MainDatabaseSyncStatus.InProgress.CheckingVersion

        is SettingsUpdatingStatus.DownloadingNewVersion -> MainDatabaseSyncStatus.InProgress.Downloading

        is SettingsUpdatingStatus.UpdateFromDownloadedFileStarted,
        is SettingsUpdatingStatus.UpdateFromLocalFileStarted,
        -> MainDatabaseSyncStatus.InProgress.Applying

        is SettingsUpdatingStatus.FinishedSuccess ->
            MainDatabaseSyncStatus.Finished.Success(newVersion.toLong())

        is SettingsUpdatingStatus.FinishedNoUpdates -> MainDatabaseSyncStatus.Finished.NoUpdates

        is SettingsUpdatingStatus.FinishedVersionNotCompatible ->
            MainDatabaseSyncStatus.Finished.NotCompatible(minRequiredAppVersion = minRequiredAppVersion)
    }

    private fun Collection<UserAppFeature>.toMainUserAppFeatures(): MainUserAppFeatures = MainUserAppFeatures(
        hasOrdersRequest = UserAppFeature.ORDERS_REQUEST in this,
        hasProductSearch = UserAppFeature.PRODUCT_SEARCH in this,
    )

    private fun UserCommercial?.toMainUserCommercial(): MainUserCommercial =
        MainUserCommercial(warehouse1CUrl = this?.warehouse1CUrl)

    private companion object {
        const val NO_SETTINGS_VERSION = "settingsVersion not found"
    }
}
