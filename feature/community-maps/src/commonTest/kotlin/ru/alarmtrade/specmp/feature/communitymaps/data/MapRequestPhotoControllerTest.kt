package ru.alarmtrade.specmp.feature.communitymaps.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestDraftControllerImpl
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestPhotoControllerImpl
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestWrites
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUploadStatus
import ru.alarmtrade.specmp.feature.communitymaps.presentation.FakeMapRequestsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class MapRequestPhotoControllerTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeMapRequestsRepository()
    private val writes = MapRequestWrites()

    private fun TestScope.controller() =
        MapRequestPhotoControllerImpl(repository, writes, backgroundScope, testDispatchers(dispatcher))

    private fun file(caption: String = "", fileId: Int? = null) =
        MapRequestPhotoFile(fileId = fileId, order = 0, caption = caption, fileName = "a.jpg", bytes = byteArrayOf(1))

    private suspend fun MapRequestPhotoControllerImpl.current(requestId: Int = 7): List<MapRequestPhotoUpload> =
        assertIs<Response.Success<List<MapRequestPhotoUpload>>>(uploads(requestId).first()).value

    private suspend fun MapRequestPhotoControllerImpl.add(vararg photos: MapRequestPhotoFile): List<String> =
        assertIs<Response.Success<List<String>>>(upload(7, photos.toList())).value

    private fun offline() = Response.Error(AppException(ApiError.NoConnection, IllegalStateException()))

    @Test
    fun `upload creates the record, then uploads the file and waits to be consumed`() = runTest(dispatcher) {
        val photos = controller()

        val key = photos.add(file(caption = "Разъём")).single()
        assertEquals(MapRequestPhotoUploadStatus.Uploading, photos.current().single().status)
        runCurrent()

        val done = assertIs<MapRequestPhotoUploadStatus.Done>(photos.current().single().status)
        assertEquals(MapRequestPhoto(900, "https://x/file-900.jpg", "Разъём"), done.photo)
        assertEquals(900, repository.uploaded.single().first)
        assertTrue(photos.current().single().bytes.isEmpty())
        assertTrue(photos.current(requestId = 8).isEmpty())

        photos.consume(key)
        assertTrue(photos.current().isEmpty())
    }

    @Test
    fun `uploads and draft saves are written one at a time`() = runTest(dispatcher) {
        repository.uploadGate = CompletableDeferred()
        val photos = controller()
        val drafts = MapRequestDraftControllerImpl(repository, writes, backgroundScope, testDispatchers(dispatcher))
        photos.add(file(), file())
        runCurrent()

        backgroundScope.launch { drafts.save(draft()) }
        runCurrent()
        assertEquals(1, repository.uploaded.size)
        assertTrue(repository.saved.isEmpty())

        repository.uploadGate?.complete(Unit)
        runCurrent()
        assertEquals(2, repository.uploaded.size)
        assertEquals(1, repository.saved.size)
    }

    @Test
    fun `failed upload keeps its bytes and only it is retried`() = runTest(dispatcher) {
        repository.uploadResponses += offline()
        val photos = controller()
        val (failed, done) = photos.add(file(), file())
        runCurrent()
        val upload = photos.current().first { it.key == failed }
        assertIs<MapRequestPhotoUploadStatus.Failed>(upload.status)
        assertEquals(900, upload.fileId)
        assertTrue(upload.bytes.isNotEmpty())

        photos.retry(done)
        photos.retry(failed)
        runCurrent()

        assertEquals(listOf(900, 901, 900), repository.uploaded.map { it.first })
        assertTrue(photos.current().all { it.status is MapRequestPhotoUploadStatus.Done })
    }

    @Test
    fun `cancelled upload deletes the record it created`() = runTest(dispatcher) {
        repository.uploadGate = CompletableDeferred()
        val photos = controller()
        val key = photos.add(file()).single()
        runCurrent()

        photos.cancel(key)
        runCurrent()
        assertTrue(repository.deleted.isEmpty())
        repository.uploadGate?.complete(Unit)
        runCurrent()

        assertEquals(listOf(900), repository.deleted)
        assertTrue(photos.current().isEmpty())
    }

    @Test
    fun `upload cancelled before its turn sends nothing`() = runTest(dispatcher) {
        repository.uploadGate = CompletableDeferred()
        val photos = controller()
        photos.add(file())
        val queued = photos.add(file()).single()
        runCurrent()

        photos.cancel(queued)
        repository.uploadGate?.complete(Unit)
        runCurrent()

        assertEquals(1, repository.photoInfos.size)
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `replacing the file of a record does not create another one`() = runTest(dispatcher) {
        val photos = controller()

        photos.add(file(caption = "Масса", fileId = 701))
        runCurrent()

        assertTrue(repository.photoInfos.isEmpty())
        assertEquals(701, repository.uploaded.single().first)
        assertEquals("Масса", repository.uploaded.single().second.caption)
    }

    private fun draft() = MapRequestDraft(
        id = 7,
        title = "Kia",
        description = "",
        brand = "",
        model = "",
        year = null,
        code = null,
        name = "",
        phoneDigits = "",
        photos = emptyList(),
    )
}
