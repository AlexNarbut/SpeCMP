package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
import ru.alarmtrade.specmp.core.testing.FixedClock
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.account.testing.FakeAccountRepository
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestPhotoControllerImpl
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestWrites
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestInvalidException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotEditableException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotSavedException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.mapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.MapRequestRoute
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FieldSource
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestMode
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestSave
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestSubmit
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.PhotosProblem
import ru.alarmtrade.specmp.feature.communitymaps.sportage
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

@OptIn(ExperimentalCoroutinesApi::class)
class MapRequestViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeMapRequestsRepository()
    private val drafts = FakeDraftController(repository)
    private val blockCode = FakeBlockCodeController()
    private val profile = FakeAccountRepository()
    private val clock = FixedClock(Instant.parse("2026-11-30T11:05:00Z"))
    private val viewModels = mutableListOf<MapRequestViewModel>()
    private val effects = mutableListOf<MapRequestEffect>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.viewModel(id: Int? = null, car: CarSummary? = null): MapRequestViewModel {
        val photos =
            MapRequestPhotoControllerImpl(repository, MapRequestWrites(), backgroundScope, testDispatchers(dispatcher))
        val vm = MapRequestViewModel(
            repository = repository,
            drafts = drafts,
            photos = photos,
            blockCode = blockCode,
            account = profile,
            clock = clock,
            dispatchers = testDispatchers(dispatcher),
            imagePicker = FakeImagePicker(),
            permissions = FakePermissions(),
            id = id,
            car = car,
        )
        viewModels += vm
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    private fun TestScope.type(vm: MapRequestViewModel, field: MapRequestField, value: String) {
        vm.onFieldChange(field, value)
        runCurrent()
    }

    private fun offline() = Response.Error(AppException(ApiError.NoConnection, IllegalStateException()))

    private fun MapRequestViewModel.clear() = ViewModelStore().apply { put("request", this@clear) }.clear()

    @Test
    fun `new request is not saved until it has a title`() = test {
        val vm = viewModel()
        type(vm, MapRequestField.DESCRIPTION, "Подключал CAN")
        advanceTimeBy(5_000)
        runCurrent()

        assertTrue(repository.saved.isEmpty())
        assertEquals(MapRequestSave.NeedsTitle, vm.state.value.save)
        assertNull(vm.state.value.requestId)
    }

    @Test
    fun `autosave waits for a pause in typing and creates the request once`() = test {
        val vm = viewModel()
        type(vm, MapRequestField.TITLE, "K")
        advanceTimeBy(1_000)
        type(vm, MapRequestField.TITLE, "Kia")
        assertEquals(MapRequestSave.Pending, vm.state.value.save)
        advanceTimeBy(1_000)
        runCurrent()
        assertTrue(repository.saved.isEmpty())

        advanceTimeBy(600)
        runCurrent()

        assertEquals(listOf("Kia"), repository.saved.map { it.title })
        assertNull(repository.saved.single().id)
        assertEquals(repository.nextId, vm.state.value.requestId)
        assertEquals(MapRequestSave.Saved(clock.instant), vm.state.value.save)

        type(vm, MapRequestField.BRAND, "Kia")
        advanceTimeBy(1_600)
        runCurrent()
        assertEquals(listOf(null, repository.nextId), repository.saved.map { it.id })
    }

    @Test
    fun `edit during the first save is saved into the created request, not a second one`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        val vm = viewModel()
        type(vm, MapRequestField.TITLE, "Kia")
        advanceTimeBy(1_600)
        runCurrent()
        type(vm, MapRequestField.MODEL, "Sportage")
        advanceTimeBy(1_600)
        runCurrent()
        assertEquals(1, repository.saved.size)

        repository.saveGate = null
        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf(null, repository.nextId), repository.saved.map { it.id })
        assertEquals("Sportage", repository.saved.last().model)
        assertIs<MapRequestSave.Saved>(vm.state.value.save)
    }

    @Test
    fun `field errors are hidden until the field is left or submit is tried`() = test {
        repository.validation = { draft ->
            buildList {
                if (draft.year == null || draft.year !in 1901..2099) {
                    add(MapRequestFieldError(MapRequestField.YEAR, MapRequestErrorCode.OUT_OF_RANGE))
                }
                if (draft.name.isBlank()) add(MapRequestFieldError(MapRequestField.NAME, MapRequestErrorCode.EMPTY))
            }
        }
        profile.profile = Response.Error(IllegalStateException())
        val vm = viewModel()
        type(vm, MapRequestField.YEAR, "12")
        assertNull(vm.state.value.errorOf(MapRequestField.YEAR))

        vm.onFieldBlur(MapRequestField.YEAR)
        runCurrent()
        assertEquals(MapRequestErrorCode.OUT_OF_RANGE, vm.state.value.errorOf(MapRequestField.YEAR))
        assertNull(vm.state.value.errorOf(MapRequestField.NAME))

        vm.onSubmit()
        runCurrent()
        assertEquals(MapRequestErrorCode.EMPTY, vm.state.value.errorOf(MapRequestField.NAME))
        assertEquals(MapRequestEffect.Invalid(count = 3, first = MapRequestField.YEAR), effects.last())
        assertEquals(MapRequestSubmit.IDLE, vm.state.value.submit)
    }

    @Test
    fun `submit saves pending edits, sends the request and turns the form into a view`() = test {
        val draft = mapRequest(7, MapRequestStatus.DRAFT, photos = 1)
        repository.requestResponses += Response.Success(draft)
        repository.validation = { emptyList() }
        repository.submitResponses += Response.Success(draft.copy(status = MapRequestStatus.REVIEW))
        val vm = viewModel(7)
        type(vm, MapRequestField.DESCRIPTION, "Новое описание")

        vm.onSubmit()
        runCurrent()
        assertEquals(MapRequestSubmit.CONFIRM, vm.state.value.submit)
        vm.onSubmitConfirm()
        runCurrent()

        assertEquals("Новое описание", repository.saved.single().description)
        assertEquals(listOf(7), repository.submitted)
        assertEquals(LCEState.Content(MapRequestMode.VIEW), vm.state.value.mode)
        assertEquals(MapRequestEffect.Submitted(7), effects.last())
    }

    @Test
    fun `server validation on submit shows field errors, other failures keep the form`() = test {
        repository.requestResponses += Response.Success(mapRequest(7, MapRequestStatus.REVISION, photos = 1))
        repository.validation = { emptyList() }
        repository.submitResponses += Response.Error(
            MapRequestInvalidException(
                listOf(MapRequestFieldError(MapRequestField.PHOTO, MapRequestErrorCode.NOT_UPLOADED, photoId = 701)),
            ),
        )
        repository.submitResponses += offline()
        val vm = viewModel(7)

        vm.onSubmit()
        runCurrent()
        vm.onSubmitConfirm()
        runCurrent()
        assertEquals(MapRequestEffect.Invalid(count = 1, first = MapRequestField.PHOTOS), effects.last())
        assertEquals(PhotosProblem.NOT_UPLOADED, vm.state.value.photosError)

        repository.validation = { emptyList() }
        vm.onFieldChange(MapRequestField.TITLE, "Заявка 7")
        runCurrent()
        vm.onSubmit()
        runCurrent()
        vm.onSubmitConfirm()
        runCurrent()
        val failed = assertIs<MapRequestEffect.SubmitFailed>(effects.last())
        assertTrue(failed.error.isOffline)
        assertEquals(MapRequestSubmit.IDLE, vm.state.value.submit)
        assertEquals(LCEState.Content(MapRequestMode.EDIT), vm.state.value.mode)
    }

    @Test
    fun `request in review opens read only`() = test {
        repository.requestResponses += Response.Success(mapRequest(7, MapRequestStatus.REVIEW))
        val vm = viewModel(7)

        assertEquals(LCEState.Content(MapRequestMode.VIEW), vm.state.value.mode)
        vm.onFieldChange(MapRequestField.TITLE, "Другое")
        runCurrent()
        assertEquals("Заявка 7", vm.state.value.form.title)
        assertEquals(0, blockCode.reads)
    }

    @Test
    fun `request that stopped being editable while saving switches to the view`() = test {
        repository.requestResponses += Response.Success(mapRequest(7, MapRequestStatus.DRAFT))
        repository.requestResponses += Response.Success(mapRequest(7, MapRequestStatus.REVIEW))
        repository.saveResponses += Response.Error(MapRequestNotEditableException(MapRequestStatus.REVIEW))
        val vm = viewModel(7)
        type(vm, MapRequestField.TITLE, "Заявка 7, правка")
        advanceTimeBy(1_600)
        runCurrent()

        assertEquals(LCEState.Content(MapRequestMode.VIEW), vm.state.value.mode)
        assertEquals(MapRequestEffect.NotEditable, effects.last())
    }

    @Test
    fun `offline save keeps the form and retry saves it`() = test {
        val vm = viewModel()
        repository.saveResponses += offline()
        type(vm, MapRequestField.TITLE, "Kia")
        advanceTimeBy(1_600)
        runCurrent()
        val failed = assertIs<MapRequestSave.Failed>(vm.state.value.save)
        assertTrue(failed.error.isOffline)
        assertEquals("Kia", vm.state.value.form.title)

        vm.onRetrySave()
        runCurrent()
        assertEquals(MapRequestSave.Saved(clock.instant), vm.state.value.save)
        assertEquals(repository.nextId, vm.state.value.requestId)
    }

    @Test
    fun `created request that failed to save its fields keeps its id`() = test {
        val vm = viewModel()
        repository.saveResponses += Response.Error(MapRequestNotSavedException(42, IllegalStateException()))
        type(vm, MapRequestField.TITLE, "Kia")
        advanceTimeBy(1_600)
        runCurrent()

        assertEquals(42, vm.state.value.requestId)
        assertIs<MapRequestSave.Failed>(vm.state.value.save)
        vm.onRetrySave()
        runCurrent()
        assertEquals(42, repository.saved.last().id)
    }

    @Test
    fun `offline open shows the request loaded in the list`() = test {
        repository.requestResponses += offline()
        repository.emit(listOf(mapRequest(7, MapRequestStatus.DRAFT)))
        val vm = viewModel(7)

        assertEquals(LCEState.Content(MapRequestMode.EDIT), vm.state.value.mode)
        assertEquals("Заявка 7", vm.state.value.form.title)
    }

    @Test
    fun `open failure without the request in memory shows the error`() = test {
        repository.requestResponses += offline()
        val vm = viewModel(7)

        val error = assertIs<LCEState.Error<CommunityMapsError>>(vm.state.value.mode)
        assertTrue(error.error.isOffline)
    }

    @Test
    fun `contact from profile and code from the block are labelled until edited`() = test {
        blockCode.code = Response.Success("1a2f")
        val vm = viewModel()

        val form = vm.state.value.form
        assertEquals("Иван Петров", form.name)
        assertEquals("79001234567", form.phoneDigits)
        assertEquals("1A2F", form.code)
        assertEquals(FieldSource.PROFILE, form.sources[MapRequestField.NAME])
        assertEquals(FieldSource.BLOCK, form.sources[MapRequestField.CODE])

        type(vm, MapRequestField.CODE, "2041")
        assertNull(vm.state.value.form.sources[MapRequestField.CODE])
    }

    @Test
    fun `catalog car fills make and model, year only when the car has one`() = test {
        val vm = viewModel()
        vm.onPickVehicle()
        runCurrent()
        assertTrue(vm.state.value.picking)

        vm.onVehiclePicked(sportage)
        runCurrent()

        val form = vm.state.value.form
        assertEquals("Kia" to "Sportage V", form.brand to form.model)
        assertEquals("", form.year)
        assertEquals(FieldSource.CATALOG, form.sources[MapRequestField.MODEL])
        assertTrue(!vm.state.value.picking)

        vm.onVehiclePicked(sportage.copy(years = 2024..2024))
        runCurrent()
        assertEquals("2024", vm.state.value.form.year)
    }

    @Test
    fun `catalog pick fills the model code with the catalog label`() = test {
        val vm = viewModel()

        vm.onVehiclePicked(sportage.copy(canCode = " 2a1f "))
        runCurrent()

        assertEquals("2A1F", vm.state.value.form.code)
        assertEquals(FieldSource.CATALOG, vm.state.value.form.sources[MapRequestField.CODE])
    }

    @Test
    fun `catalog pick keeps the code read from the block`() = test {
        blockCode.code = Response.Success("1A2F")
        val vm = viewModel()

        vm.onVehiclePicked(sportage.copy(canCode = "2613"))
        runCurrent()

        assertEquals("1A2F", vm.state.value.form.code)
        assertEquals(FieldSource.BLOCK, vm.state.value.form.sources[MapRequestField.CODE])
    }

    @Test
    fun `catalog pick overwrites a typed code`() = test {
        val vm = viewModel()
        type(vm, MapRequestField.CODE, "0001")

        vm.onVehiclePicked(sportage.copy(canCode = "2613"))
        runCurrent()

        assertEquals("2613", vm.state.value.form.code)
        assertEquals(FieldSource.CATALOG, vm.state.value.form.sources[MapRequestField.CODE])
    }

    @Test
    fun `catalog code in a wrong format is ignored`() = test {
        val vm = viewModel()
        type(vm, MapRequestField.CODE, "0001")

        listOf("26X3", "261", "26130", "").forEach { canCode ->
            vm.onVehiclePicked(sportage.copy(canCode = canCode))
            runCurrent()
            assertEquals("0001", vm.state.value.form.code, canCode)
            assertNull(vm.state.value.form.sources[MapRequestField.CODE], canCode)
        }
    }

    @Test
    fun `leaving with unsaved edits saves them in background and releases the block`() = test {
        val vm = viewModel()
        type(vm, MapRequestField.TITLE, "Kia")
        advanceTimeBy(500)

        vm.clear()

        assertEquals(listOf("Kia"), drafts.background.map { it.title })
        assertEquals(1, blockCode.releases)
    }

    @Test
    fun `leaving during the first save does not create a second request`() = test {
        repository.saveGate = CompletableDeferred()
        val vm = viewModel()
        type(vm, MapRequestField.TITLE, "Kia")
        advanceTimeBy(1_600)
        runCurrent()
        type(vm, MapRequestField.BRAND, "Kia")

        vm.clear()

        assertTrue(drafts.background.isEmpty())
    }

    @Test
    fun `new request for a car starts with the car like a catalog pick`() = test {
        val vm = viewModel(car = sportage.copy(years = 2024..2024, canCode = "2a1f"))

        val form = vm.state.value.form
        assertEquals(listOf("Kia", "Sportage V", "2024", "2A1F"), listOf(form.brand, form.model, form.year, form.code))
        assertEquals(FieldSource.CATALOG, form.sources[MapRequestField.BRAND])
        assertEquals(FieldSource.CATALOG, form.sources[MapRequestField.CODE])
        assertEquals("Иван Петров", form.name)
        assertEquals(MapRequestSave.NeedsTitle, vm.state.value.save)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `new request for a car takes the block code over the catalog one`() = test {
        blockCode.code = Response.Success("1A2F")
        val vm = viewModel(car = sportage.copy(canCode = "2613"))

        assertEquals("1A2F", vm.state.value.form.code)
        assertEquals(FieldSource.BLOCK, vm.state.value.form.sources[MapRequestField.CODE])
        assertEquals("Kia", vm.state.value.form.brand)
    }

    @Test
    fun `new request for a car keeps a code typed before the block answered`() = test {
        val gate = CompletableDeferred<Response<String?>>()
        blockCode.gate = gate
        val vm = viewModel(car = sportage.copy(canCode = "2613"))
        type(vm, MapRequestField.CODE, "0001")

        gate.complete(Response.Success("1A2F"))
        runCurrent()

        assertEquals("0001", vm.state.value.form.code)
        assertNull(vm.state.value.form.sources[MapRequestField.CODE])
    }

    @Test
    fun `propose route carries the car fields the form needs`() {
        val car = sportage.copy(years = 2021..2024, canCode = "2613")

        val route = MapRequestRoute.proposeFor(car)

        assertNull(route.id)
        assertEquals(car.copy(imageUrl = null), route.car?.toSummary())
    }

    @Test
    fun `save now writes pending edits without waiting for the debounce`() = test {
        repository.requestResponses += Response.Success(mapRequest(7, MapRequestStatus.DRAFT))
        val vm = viewModel(7)
        type(vm, MapRequestField.DESCRIPTION, "CAN на OBD")

        vm.onSaveNow()
        runCurrent()
        assertEquals(listOf("CAN на OBD"), repository.saved.map { it.description })

        vm.onSaveNow()
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(1, repository.saved.size)
    }
}
