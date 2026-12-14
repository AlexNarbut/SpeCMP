package ru.alarmtrade.specmp.feature.account.ui

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.files.ImageCropRect
import ru.alarmtrade.specmp.core.files.ImagePickResult
import ru.alarmtrade.specmp.core.files.ImagePrepareResult
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.account.testing.FakeAccountRepository
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeViewModel
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarError
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

class AvatarChangeViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeAccountRepository()
    private val permissions = FakeCameraPermissions()
    private var imagePicker = FakeImagePicker()

    private fun TestScope.viewModel() =
        AvatarChangeViewModel(repository, permissions, testDispatchers(dispatcher), imagePicker).also { vm ->
            backgroundScope.launch { vm.state.collect {} }
        }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `tap with a camera opens the source choice`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onClick()

        assertTrue(vm.state.value.isSourceChoiceOpen)
        assertTrue(imagePicker.requests.isEmpty())
    }

    @Test
    fun `tap without a camera starts the picker once the UI is ready`() = runTest(dispatcher) {
        imagePicker = FakeImagePicker(canTakePhoto = false)
        val vm = viewModel()

        vm.onClick()

        assertFalse(vm.state.value.isSourceChoiceOpen)
        assertEquals(ImageSource.Gallery, vm.state.value.pendingPick)
        assertTrue(imagePicker.requests.isEmpty())

        vm.onSourceSheetClose()

        assertNull(vm.state.value.pendingPick)
        assertEquals(listOf(ImageSource.Gallery), imagePicker.requests)
        assertTrue(vm.state.value.crop != null)
    }

    @Test
    fun `picker starts only after the source sheet is closed`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onClick()

        vm.onSourceSelect(ImageSource.Gallery)

        assertFalse(vm.state.value.isSourceChoiceOpen)
        assertEquals(ImageSource.Gallery, vm.state.value.pendingPick)
        assertTrue(imagePicker.requests.isEmpty())

        vm.onSourceSheetClose()

        assertNull(vm.state.value.pendingPick)
        assertEquals(listOf(ImageSource.Gallery), imagePicker.requests)
    }

    @Test
    fun `dismissing the source sheet without a choice does not start the picker`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onClick()

        vm.onSourceDismiss()
        vm.onSourceSheetClose()

        assertTrue(imagePicker.requests.isEmpty())
        assertNull(vm.state.value.pendingPick)
        assertNull(vm.state.value.crop)
    }

    @Test
    fun `cropped image is uploaded and the account flow gets the new avatar`() = runTest(dispatcher) {
        val vm = viewModel()
        val update = backgroundScope.launchFirstUpdate()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()
        vm.onCropConfirm(CROP)

        val state = vm.state.value
        assertNull(state.crop)
        assertFalse(state.isUploading)
        assertNull(state.error)
        assertEquals(listOf<ImageCropRect?>(CROP), imagePicker.prepared)
        assertEquals(listOf(Triple(4, "avatar.jpg", "image/jpeg")), repository.uploadedAvatars)
        assertEquals("https://example.com/new.jpg", update.await())
    }

    @Test
    fun `cancelled image choice changes nothing`() = runTest(dispatcher) {
        imagePicker.result = ImagePickResult.Cancelled
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()

        assertNull(vm.state.value.crop)
        assertNull(vm.state.value.error)
        assertTrue(repository.uploadedAvatars.isEmpty())
    }

    @Test
    fun `failed upload shows an error`() = runTest(dispatcher) {
        repository.avatarResult = Response.Error(IllegalStateException("too large"))
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()
        vm.onCropConfirm(CROP)

        assertEquals(AvatarError.UploadFailed(AccountFailure.Failed), vm.state.value.error)
        assertFalse(vm.state.value.isUploading)
    }

    @Test
    fun `offline upload is a network error`() = runTest(dispatcher) {
        repository.avatarResult = noConnection
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()
        vm.onCropConfirm(CROP)

        assertEquals(AvatarError.UploadFailed(AccountFailure.Network), vm.state.value.error)
    }

    @Test
    fun `unreadable image shows an error without uploading`() = runTest(dispatcher) {
        imagePicker.result = ImagePickResult.Failed
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()

        assertEquals(AvatarError.ImageNotRead, vm.state.value.error)
        assertTrue(repository.uploadedAvatars.isEmpty())
    }

    @Test
    fun `dismissing the error hides it`() = runTest(dispatcher) {
        repository.avatarResult = Response.Error(IllegalStateException("too large"))
        val vm = viewModel()
        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()
        vm.onCropConfirm(CROP)

        vm.onErrorDismiss()

        assertNull(vm.state.value.error)
    }

    @Test
    fun `taps during an upload are ignored`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()
        vm.onCropConfirm(CROP)
        assertTrue(vm.state.value.isUploading)

        vm.onClick()
        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()
        vm.onCropConfirm(CROP)
        assertFalse(vm.state.value.isSourceChoiceOpen)
        assertNull(vm.state.value.crop)

        gate.complete(Unit)
        assertFalse(vm.state.value.isUploading)
        assertEquals(1, imagePicker.requests.size)
        assertEquals(1, repository.uploadedAvatars.size)
    }

    @Test
    fun `camera asks for the permission and a denial shows an error`() = runTest(dispatcher) {
        permissions.cameraResult = PermissionResult.Denied(canOpenSettings = true)
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Camera)
        vm.onSourceSheetClose()

        assertEquals(1, permissions.cameraRequests)
        assertEquals(AvatarError.CameraDenied, vm.state.value.error)
        assertTrue(imagePicker.requests.isEmpty())
    }

    @Test
    fun `granted camera takes a photo`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Camera)
        vm.onSourceSheetClose()

        assertEquals(listOf(ImageSource.Camera), imagePicker.requests)
        assertTrue(vm.state.value.crop != null)
    }

    @Test
    fun `picked image opens the crop screen without uploading`() = runTest(dispatcher) {
        val image = testPickedImage()
        imagePicker.result = ImagePickResult.Picked(image)
        val vm = viewModel()

        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()

        assertSame(image, vm.state.value.crop)
        assertFalse(vm.state.value.isUploading)
        assertTrue(imagePicker.prepared.isEmpty())
        assertTrue(repository.uploadedAvatars.isEmpty())
    }

    @Test
    fun `cancelled crop closes the screen without uploading or an error`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()

        vm.onCropCancel()

        assertNull(vm.state.value.crop)
        assertNull(vm.state.value.error)
        vm.onCropConfirm(CROP)
        assertTrue(imagePicker.prepared.isEmpty())
        assertTrue(repository.uploadedAvatars.isEmpty())
    }

    @Test
    fun `failed crop preparation shows an error without uploading`() = runTest(dispatcher) {
        imagePicker.prepareResult = ImagePrepareResult.Failed
        val vm = viewModel()
        vm.onSourceSelect(ImageSource.Gallery)
        vm.onSourceSheetClose()

        vm.onCropConfirm(CROP)

        assertIs<AvatarError.ImageNotRead>(vm.state.value.error)
        assertFalse(vm.state.value.isUploading)
        assertTrue(repository.uploadedAvatars.isEmpty())
    }

    private fun CoroutineScope.launchFirstUpdate(): CompletableDeferred<String?> =
        CompletableDeferred<String?>().also { result ->
            launch {
                val update = repository.profileUpdates.first()
                result.complete((update as? Response.Success)?.value?.avatarUrl)
            }
        }

    private companion object {
        val CROP = ImageCropRect(left = 50, top = 0, width = 300, height = 300, imageWidth = 400, imageHeight = 300)
    }
}
