package ru.alarmtrade.specmp.feature.communitymaps.presentation

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestBlockCodeController
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestDraftController

/** Сохраняет сразу через [repository]; сохранения при уходе — в [background]. */
internal class FakeDraftController(private val repository: MapRequestsRepository) : MapRequestDraftController {
    val background = mutableListOf<MapRequestDraft>()

    override suspend fun save(draft: MapRequestDraft): Response<MapRequest> = repository.saveDraft(draft)

    override fun saveInBackground(draft: MapRequestDraft) {
        background += draft
    }
}

internal class FakeBlockCodeController : MapRequestBlockCodeController {
    var code: Response<String?> = Response.Success(null)
    var gate: CompletableDeferred<Response<String?>>? = null
    var reads = 0
        private set
    var releases = 0
        private set

    override suspend fun read(): Response<String?> {
        reads++
        return gate?.await() ?: code
    }

    override fun release() {
        releases++
    }
}

internal class FakeProfileRepository : AccountRepository {
    var profile: Response<AccountProfile> = Response.Success(
        AccountProfile("Иван Петров", "ivan@mail.ru", "+79001234567"),
    )

    override suspend fun currentProfile(): Response<AccountProfile> = profile

    override suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mimeType: String): Response<String> =
        error("not used")
}
