package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.files.ImagePickResult
import ru.alarmtrade.specmp.core.files.ImagePrepareResult
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.testing.FixedClock
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.account.testing.FakeAccountRepository
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestPhotoControllerImpl
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestWrites
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestPhotoController
import ru.alarmtrade.specmp.feature.communitymaps.mapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestSubmit
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.PhotoSheet
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.PhotosProblem

@OptIn(ExperimentalCoroutinesApi::class)
class MapRequestPhotosViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeMapRequestsRepository()
    private val drafts = FakeDraftController(repository)
    private val picker = FakeImagePicker()
    private val permissions = FakePermissions()
    private val clock = FixedClock(Instant.parse("2026-11-30T11:05:00Z"))
    private val viewModels = mutableListOf<MapRequestViewModel>()
    private val effects = mutableListOf<MapRequestEffect>()
    private lateinit var photos: MapRequestPhotoController

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        photos =
            MapRequestPhotoControllerImpl(repository, MapRequestWrites(), backgroundScope, testDispatchers(dispatcher))
        repository.validation = { emptyList() }
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.open(request: MapRequest): MapRequestViewModel {
        repository.requestResponses += Response.Success(request)
        val vm = MapRequestViewModel(
            repository = repository,
            drafts = drafts,
            photos = photos,
            blockCode = FakeBlockCodeController(),
            account = FakeAccountRepository(),
            clock = clock,
            dispatchers = testDispatchers(dispatcher),
            imagePicker = picker,
            permissions = permissions,
            id = request.id,
        )
        viewModels += vm
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    private fun TestScope.addFromGallery(vm: MapRequestViewModel) {
        vm.onAddPhoto()
        runCurrent()
        vm.onPhotoSource(ImageSource.Gallery)
        runCurrent()
    }

    private fun offline() = Response.Error(AppException(ApiError.NoConnection, IllegalStateException()))

    private fun MapRequestViewModel.clear() = ViewModelStore().apply { put("request", this@clear) }.clear()

    private val MapRequestViewModel.photos get() = state.value.photos

    @Test
    fun `gallery adds photos within the free places, uploads them and opens the caption editor`() = test {
        picker.picked = List(3) { pickedPhoto("IMG_$it.HEIC") }
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT, photos = 2))

        vm.onAddPhoto()
        runCurrent()
        assertEquals(PhotoSheet.Source(replaceKey = null), vm.state.value.photoSheet)
        vm.onPhotoSource(ImageSource.Gallery)
        runCurrent()

        assertEquals(listOf(MapRequestLimits.PHOTOS_MAX_COUNT - 2), picker.manyLimits)
        assertEquals(5, vm.photos.size)
        assertTrue(vm.photos.drop(2).all { it.ready && it.caption.isEmpty() })
        assertEquals(listOf(2, 3, 4), repository.photoInfos.map { it.second.order })
        assertEquals(listOf(900, 901, 902), repository.uploaded.map { it.first })
        assertEquals(PhotoSheet.Editor(vm.photos[2].key), vm.state.value.photoSheet)
        assertEquals(List(3) { 2048 }, picker.preparedSides)
    }

    @Test
    fun `photos are not doubled when the upload stream answers before the adding`() = test {
        photos = UploadsFirst(photos)
        picker.picked = List(2) { pickedPhoto() }
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        addFromGallery(vm)
        advanceTimeBy(10)
        runCurrent()

        assertEquals(2, vm.photos.size)
        assertEquals(2, vm.photos.map { it.key }.distinct().size)
        assertTrue(vm.photos.all { it.ready && it.upload == null })
    }

    @Test
    fun `photos are not doubled when the adding comes before the upload stream`() = test {
        picker.picked = List(2) { pickedPhoto() }
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        addFromGallery(vm)

        assertEquals(2, vm.photos.size)
        assertEquals(2, vm.photos.map { it.key }.distinct().size)
        assertTrue(vm.photos.all { it.ready && it.upload == null })
    }

    @Test
    fun `adding is refused when 8 photos are attached, dropped files over the limit are skipped`() = test {
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT, photos = 7))
        picker.picked = List(3) { pickedPhoto() }

        vm.onFilesDropped(listOf("/a.jpg", "/b.jpg", "/c.jpg"))
        runCurrent()

        assertEquals(listOf(listOf("/a.jpg")), picker.readPaths)
        assertEquals(8, vm.photos.size)
        assertEquals(MapRequestEffect.PhotosSkipped(overLimit = 2, unreadable = 0, tooLarge = 0), effects.last())

        vm.onPhotoSheetDismiss()
        vm.onAddPhoto()
        runCurrent()
        assertNull(vm.state.value.photoSheet)
        assertEquals(MapRequestEffect.PhotosSkipped(overLimit = 1, unreadable = 0, tooLarge = 0), effects.last())
    }

    @Test
    fun `unreadable and oversized photos are reported and not uploaded`() = test {
        picker.picked = listOf(pickedPhoto("a.jpg"), ImagePickResult.Failed, pickedPhoto("big.jpg"))
        picker.prepared = { image ->
            val size = if (image.name == "big.jpg") MapRequestLimits.PHOTO_MAX_BYTES + 1 else 3
            ImagePrepareResult.Prepared(ByteArray(size), image.name, "image/jpeg")
        }
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        addFromGallery(vm)

        assertEquals(1, vm.photos.size)
        assertEquals(listOf("a.jpg"), repository.uploaded.map { it.second.fileName })
        assertEquals(MapRequestEffect.PhotosSkipped(overLimit = 0, unreadable = 1, tooLarge = 1), effects.last())
    }

    @Test
    fun `photos are locked until the request exists`() = test {
        val vm = MapRequestViewModel(
            repository, drafts, photos, FakeBlockCodeController(), FakeAccountRepository(), clock,
            testDispatchers(dispatcher), picker, permissions, id = null,
        ).also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()

        vm.onAddPhoto()
        runCurrent()

        assertTrue(vm.state.value.photosLocked)
        assertNull(vm.state.value.photoSheet)
        assertTrue(picker.sources.isEmpty())
    }

    @Test
    fun `failed record creation keeps the photo in memory and retry uploads it`() = test {
        repository.photoInfoResponses += offline()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        addFromGallery(vm)
        val failed = vm.photos.single()
        assertTrue(failed.failed && failed.retryable)
        assertNull(failed.id)
        assertNotNull(failed.preview)

        vm.onPhotoRetry(failed.key)
        runCurrent()

        val photo = vm.photos.single()
        assertTrue(photo.ready)
        assertEquals(900, photo.id)
        assertEquals(2, repository.photoInfos.size)
    }

    @Test
    fun `failed file upload keeps the record and retry uploads into it`() = test {
        repository.uploadResponses += offline()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        addFromGallery(vm)
        assertEquals(900, vm.photos.single().id)
        assertTrue(vm.photos.single().failed)
        assertEquals(PhotosProblem.NOT_UPLOADED, vm.state.value.photosProblem)

        vm.onPhotoRetry(vm.photos.single().key)
        runCurrent()

        assertTrue(vm.photos.single().ready)
        assertEquals(1, repository.photoInfos.size)
        assertEquals(listOf(900, 900), repository.uploaded.map { it.first })
    }

    @Test
    fun `record left without a file asks for the photo again and replaces it`() = test {
        val artifact = MapRequestPhoto(701, url = null, caption = "Разъём")
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT).copy(photos = listOf(artifact)))
        val photo = vm.photos.single()
        assertTrue(photo.failed && !photo.retryable)

        vm.onPhotoRetry(photo.key)
        runCurrent()
        assertEquals(PhotoSheet.Source(replaceKey = photo.key), vm.state.value.photoSheet)
        vm.onPhotoSource(ImageSource.Camera)
        runCurrent()

        assertEquals(listOf(ImageSource.Camera), picker.sources)
        assertEquals(701, repository.uploaded.single().first)
        assertEquals("Разъём", repository.uploaded.single().second.caption)
        assertTrue(repository.photoInfos.isEmpty())
        assertTrue(vm.photos.single().ready)
    }

    @Test
    fun `camera without permission offers settings and the gallery`() = test {
        permissions.camera = PermissionResult.Denied(canOpenSettings = true)
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        vm.onAddPhoto()
        runCurrent()
        vm.onPhotoSource(ImageSource.Camera)
        runCurrent()

        assertEquals(PhotoSheet.CameraDenied(canOpenSettings = true, replaceKey = null), vm.state.value.photoSheet)
        assertTrue(picker.sources.isEmpty())
        vm.onOpenAppSettings()
        runCurrent()
        assertEquals(1, permissions.settingsOpened)
    }

    @Test
    fun `caption is required on submit and is autosaved with the photo`() = test {
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))
        addFromGallery(vm)
        val key = vm.photos.single().key

        vm.onSubmit()
        runCurrent()
        assertEquals(PhotosProblem.NO_CAPTION, vm.state.value.photosError)
        assertEquals(MapRequestEffect.Invalid(count = 1, first = MapRequestField.PHOTOS), effects.last())
        assertEquals(MapRequestSubmit.IDLE, vm.state.value.submit)

        vm.onCaptionChange(key, "Разъём OBD " + "x".repeat(MapRequestLimits.PHOTO_CAPTION_MAX_LENGTH))
        runCurrent()
        assertEquals(MapRequestLimits.PHOTO_CAPTION_MAX_LENGTH, vm.photos.single().caption.length)
        advanceTimeBy(1_600)
        runCurrent()

        val saved = repository.saved.last().photos.single()
        assertEquals(900, saved.id)
        assertTrue(saved.caption.orEmpty().startsWith("Разъём OBD"))
        assertNull(vm.state.value.photosError)
    }

    @Test
    fun `caption typed while the photo uploads is saved after the upload`() = test {
        repository.uploadGate = CompletableDeferred()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))
        addFromGallery(vm)
        val key = vm.photos.single().key
        assertTrue(vm.photos.single().uploading)

        vm.onCaptionChange(key, "Масса за стойкой")
        advanceTimeBy(1_600)
        runCurrent()
        repository.uploadGate?.complete(Unit)
        runCurrent()
        advanceTimeBy(1_600)
        runCurrent()

        assertEquals("Масса за стойкой", repository.saved.last().photos.single().caption)
        assertTrue(vm.photos.single().ready)
    }

    @Test
    fun `submit is blocked without photos and while photos upload`() = test {
        repository.uploadGate = CompletableDeferred()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))

        vm.onSubmit()
        runCurrent()
        assertEquals(PhotosProblem.EMPTY, vm.state.value.photosError)

        addFromGallery(vm)
        vm.onCaptionChange(vm.photos.single().key, "Разъём")
        runCurrent()
        vm.onSubmit()
        runCurrent()

        assertEquals(PhotosProblem.UPLOADING, vm.state.value.photosError)
        assertEquals(MapRequestSubmit.IDLE, vm.state.value.submit)
        assertTrue(repository.submitted.isEmpty())
    }

    @Test
    fun `move changes the order and autosaves it`() = test {
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT, photos = 3))
        val first = vm.photos.first().key

        vm.onPhotoMove(first, 1)
        runCurrent()
        vm.onPhotoMove(vm.photos.last().key, 1)
        runCurrent()
        advanceTimeBy(1_600)
        runCurrent()

        assertEquals(listOf(702, 701, 703), repository.saved.last().photos.map { it.id })
    }

    @Test
    fun `drag puts the photo at the drop place and autosaves the order`() = test {
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT, photos = 4))
        val first = vm.photos.first().key

        vm.onPhotoMoveTo(first, 2)
        runCurrent()
        assertEquals(listOf(702, 703, 701, 704), vm.photos.map { it.id })
        vm.onPhotoMoveTo(vm.photos.last().key, 0)
        runCurrent()
        advanceTimeBy(1_600)
        runCurrent()

        assertEquals(listOf(704, 702, 703, 701), repository.saved.last().photos.map { it.id })
    }

    @Test
    fun `drop on its own place or outside the grid changes nothing`() = test {
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT, photos = 3))
        val second = vm.photos[1].key

        listOf(1, -1, 3).forEach { to ->
            vm.onPhotoMoveTo(second, to)
            runCurrent()
        }
        vm.onPhotoMoveTo("missing", 0)
        advanceTimeBy(1_600)
        runCurrent()

        assertEquals(listOf(701, 702, 703), vm.photos.map { it.id })
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `drag does nothing in a request under review`() = test {
        val vm = open(mapRequest(7, MapRequestStatus.REVIEW, photos = 3))

        vm.onPhotoMoveTo(vm.photos.first().key, 2)
        runCurrent()

        assertEquals(listOf(701, 702, 703), vm.photos.map { it.id })
    }

    @Test
    fun `delete asks for confirmation, removes the file and restores it on failure`() = test {
        repository.deleteResponses += Response.Success(Unit)
        repository.deleteResponses += offline()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT, photos = 2))
        val first = vm.photos.first()

        vm.onPhotoDelete(first.key)
        runCurrent()
        assertEquals(PhotoSheet.ConfirmDelete(first.key), vm.state.value.photoSheet)
        vm.onPhotoDeleteConfirm()
        runCurrent()
        assertEquals(listOf(702), vm.photos.map { it.id })
        assertEquals(MapRequestEffect.PhotoDeleted, effects.last())

        vm.onPhotoDelete(vm.photos.single().key)
        vm.onPhotoDeleteConfirm()
        runCurrent()
        assertEquals(listOf(701, 702), repository.deleted)
        assertEquals(listOf(702), vm.photos.map { it.id })
        assertIs<MapRequestEffect.PhotoDeleteFailed>(effects.last())
        advanceTimeBy(1_600)
        runCurrent()
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `deleting a photo while it uploads cancels the upload and deletes its record`() = test {
        repository.uploadGate = CompletableDeferred()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))
        addFromGallery(vm)

        vm.onPhotoDelete(vm.photos.single().key)
        vm.onPhotoDeleteConfirm()
        runCurrent()
        assertTrue(vm.photos.isEmpty())
        repository.uploadGate?.complete(Unit)
        runCurrent()

        assertEquals(listOf(900), repository.deleted)
        assertTrue(vm.photos.isEmpty())
    }

    @Test
    fun `leaving the form does not stop the upload, the reopened form shows its result`() = test {
        repository.uploadGate = CompletableDeferred()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))
        addFromGallery(vm)

        vm.clear()
        repository.uploadGate?.complete(Unit)
        runCurrent()
        assertEquals(900, repository.uploaded.single().first)

        val uploaded = MapRequestPhoto(900, "https://x/file-900.jpg", null)
        val reopened = open(mapRequest(7, MapRequestStatus.DRAFT).copy(photos = listOf(uploaded)))

        assertEquals(listOf(900), reopened.photos.map { it.id })
        assertTrue(reopened.photos.single().ready)
    }

    @Test
    fun `failed upload survives leaving the form and is retried from memory`() = test {
        repository.uploadResponses += offline()
        val vm = open(mapRequest(7, MapRequestStatus.DRAFT))
        addFromGallery(vm)
        vm.clear()

        val artifact = MapRequestPhoto(900, url = null, caption = null)
        val reopened = open(mapRequest(7, MapRequestStatus.DRAFT).copy(photos = listOf(artifact)))
        val photo = reopened.photos.single()
        assertTrue(photo.retryable)
        assertNotNull(photo.preview)

        reopened.onPhotoRetry(photo.key)
        runCurrent()
        assertTrue(reopened.photos.single().ready)
    }

    @Test
    fun `editor walks through photos and the sign banner opens the first without a caption`() = test {
        val request = mapRequest(7, MapRequestStatus.DRAFT, photos = 3)
        val unsigned = request.photos.drop(1).map { it.copy(caption = null) }
        val vm = open(request.copy(photos = request.photos.take(1) + unsigned))

        vm.onSignPhotos()
        runCurrent()
        assertEquals(PhotoSheet.Editor(vm.photos[1].key), vm.state.value.photoSheet)
        vm.onEditorStep(1)
        runCurrent()
        assertEquals(PhotoSheet.Editor(vm.photos[2].key), vm.state.value.photoSheet)
        vm.onEditorStep(1)
        runCurrent()
        assertNull(vm.state.value.photoSheet)
    }

    @Test
    fun `full screen opens the gallery on the uploaded photo`() = test {
        val request = mapRequest(7, MapRequestStatus.DRAFT, photos = 3)
        val notUploaded = request.photos.first().copy(url = null)
        val vm = open(request.copy(photos = listOf(notUploaded) + request.photos.drop(1)))

        vm.onPhotoView(vm.photos[2].key)
        runCurrent()

        assertEquals(1, vm.state.value.viewer)
    }
}

/** Поток загрузок успевает к форме раньше, чем [upload] вернёт ключи: так бывает с настоящим контроллером. */
private class UploadsFirst(private val delegate: MapRequestPhotoController) : MapRequestPhotoController by delegate {
    override suspend fun upload(requestId: Int, photos: List<MapRequestPhotoFile>) =
        delegate.upload(requestId, photos).also { delay(1) }
}
