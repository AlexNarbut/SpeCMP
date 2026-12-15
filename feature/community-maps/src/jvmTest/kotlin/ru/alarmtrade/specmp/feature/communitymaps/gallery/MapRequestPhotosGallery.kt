package ru.alarmtrade.specmp.feature.communitymaps.gallery

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.Instant
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_error_limit
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestContact
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUploadStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FormPhoto
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestForm
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestMode
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestSave
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.PhotoSheet
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.FieldCallbacks

/**
 * Фото заявки (этап 4): `./gradlew :feature:community-maps:jvmTest --tests '*PhotosGallery*'` → `build/state-gallery`.
 * Форма — в высоких окнах (блок «Фото» ниже первого экрана), листы и диалоги — в опорных.
 */
@OptIn(ExperimentalFoundationApi::class)
class MapRequestPhotosGallery {

    private val out = File("build/state-gallery/community-maps")
    private val tall = listOf(412 to 2100, 800 to 1900, 1280 to 1500)

    private val actions = MapRequestActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, NoPhotoActions)
    private val requesters = MapRequestField.entries.associateWith { BringIntoViewRequester() }
    private val fields = FieldCallbacks(onChange = { _, _ -> }, onBlur = {}, requester = { requesters.getValue(it) })
    private val edit = LCEState.Content<MapRequestMode, CommunityMapsError>(MapRequestMode.EDIT)

    private val request = MapRequest(
        id = 1287,
        status = MapRequestStatus.DRAFT,
        moderatorComment = null,
        title = "Kia Sportage 2024 — CAN по OBD и штатный обход",
        description = "CAN брал на разъёме OBD, обход иммобилайзера — штатный по CAN, метку не трогал.",
        vehicle = MapRequestVehicle("Kia", "Sportage V", 2024, "2041"),
        contact = MapRequestContact("Сергей Котов", "+79123456780"),
        createdAt = Instant.parse("2026-11-26T11:05:00Z"),
        photos = emptyList(),
    )

    private val form = MapRequestForm(
        title = request.title.orEmpty(),
        description = request.description.orEmpty(),
        brand = "Kia",
        model = "Sportage V",
        year = "2024",
        code = "2041",
        name = "Сергей Котов",
        phoneDigits = "79123456780",
    )

    private val base = MapRequestState(
        mode = edit,
        requestId = request.id,
        request = request,
        form = form,
        save = MapRequestSave.Saved(Instant.parse("2026-11-30T11:05:00Z")),
    )

    private val captions = listOf(
        "Разъём OBD под панелью слева, CAN-H — оранжевый",
        "Масса: болт кузова за левой стойкой",
        "Блок под рулём, крепление на стяжки",
        "",
        "Штатный щиток, провод зажигания",
        "",
        "Концевик капота",
        "Сирена в моторном отсеке",
    )

    private fun ready(index: Int, caption: String = captions[index]) =
        FormPhoto(key = "file-$index", id = 700 + index, url = "https://x/$index.jpg", caption = caption)

    private fun uploading(index: Int, fileId: Int? = null) = FormPhoto(
        key = "upload-$index",
        id = fileId,
        url = null,
        caption = "",
        upload = MapRequestPhotoUpload(
            "upload-$index",
            request.id,
            fileId,
            jpeg(index),
            MapRequestPhotoUploadStatus.Uploading,
        ),
    )

    private fun failed(index: Int) = FormPhoto(
        key = "upload-$index",
        id = null,
        url = null,
        caption = "",
        upload = MapRequestPhotoUpload(
            "upload-$index",
            request.id,
            null,
            jpeg(index),
            MapRequestPhotoUploadStatus.Failed(IllegalStateException()),
        ),
    )

    private fun artifact(index: Int) = FormPhoto(key = "file-$index", id = 700 + index, url = null, caption = "")

    private fun state(vararg photos: FormPhoto) = base.copy(photos = photos.toList().toImmutableList())

    private fun render(
        name: String,
        state: MapRequestState,
        windows: List<Pair<Int, Int>> = tall,
        snackbar: CmpSnackbarHostState = CmpSnackbarHostState(),
    ) = StateGallery.render(out, name, windows) {
        MapRequestScreen(state = state, actions = actions, fields = fields, snackbar = snackbar)
    }

    @Test
    fun `50 photos empty`() = render("50-photos-empty", state())

    @Test
    fun `51 photos uploading`() = render(
        "51-photos-uploading",
        state(ready(0), ready(1), uploading(2, fileId = 903), uploading(3)),
    )

    @Test
    fun `52 photos failed and record without a file`() = render(
        "52-photos-failed",
        state(ready(0), ready(1), ready(2), ready(3), failed(4), artifact(5)),
    )

    @Test
    fun `53 photos caption editor`() = render(
        "53-photos-editor",
        state(ready(0), ready(1), uploading(2)).copy(photoSheet = PhotoSheet.Editor("upload-2")),
        windows = StateGallery.standardWindows,
    )

    @Test
    fun `54 photos over limit`() {
        val snackbar = CmpSnackbarHostState()
        StateGallery.render(out, "54-photos-over-limit", tall) {
            LaunchedEffect(Unit) {
                snackbar.showSnackbar(
                    getString(Strings.string.communitymaps_photo_error_limit, MapRequestLimits.PHOTOS_MAX_COUNT),
                )
            }
            MapRequestScreen(
                state = state(*Array(MapRequestLimits.PHOTOS_MAX_COUNT) { ready(it) }),
                actions = actions,
                fields = fields,
                snackbar = snackbar,
            )
        }
    }

    @Test
    fun `55 photos full, errors after submit`() = render(
        "55-photos-full-errors",
        state(*Array(MapRequestLimits.PHOTOS_MAX_COUNT) { ready(it) }).copy(attempted = true),
    )

    @Test
    fun `56 photo menu`() = render(
        "56-photos-menu",
        state(ready(0), ready(1), ready(2)).copy(photoSheet = PhotoSheet.Menu("file-1")),
        windows = StateGallery.standardWindows,
    )

    @Test
    fun `57 photo source`() = render(
        "57-photos-source",
        state(ready(0), ready(1), ready(2)).copy(photoSheet = PhotoSheet.Source(replaceKey = null)),
        windows = StateGallery.standardWindows,
    )

    @Test
    fun `58 photo delete confirm`() = render(
        "58-photos-delete",
        state(ready(0), ready(1)).copy(photoSheet = PhotoSheet.ConfirmDelete("file-1")),
        windows = StateGallery.standardWindows,
    )

    @Test
    fun `59 photos view mode gallery`() {
        val photos = (0..2).map { MapRequestPhoto(700 + it, "https://x/$it.jpg", captions[it]) }
        render(
            "59-photos-view-gallery",
            MapRequestState(
                mode = LCEState.Content(MapRequestMode.VIEW),
                requestId = request.id,
                request = request.copy(status = MapRequestStatus.REVIEW, photos = photos),
                viewer = 1,
            ),
            windows = StateGallery.standardWindows,
        )
    }

    @Test
    fun `60 photos dropped files over the window`() = render(
        "60-photos-drop",
        state(ready(0), ready(1)).copy(dropHover = true),
        windows = StateGallery.standardWindows,
    )

    @Test
    fun `61 photos camera denied`() = render(
        "61-photos-camera-denied",
        state(ready(0)).copy(photoSheet = PhotoSheet.CameraDenied(canOpenSettings = true, replaceKey = null)),
        windows = StateGallery.standardWindows,
    )

    /** Цветной JPEG вместо фото: превью загружаемого фото. */
    private fun jpeg(seed: Int): ByteArray {
        val surface = Surface.makeRasterN32Premul(JPEG_WIDTH, JPEG_HEIGHT)
        val hues = listOf(Color.makeRGB(70, 110, 160), Color.makeRGB(150, 120, 80), Color.makeRGB(90, 140, 100))
        surface.canvas.clear(hues[seed % hues.size])
        surface.canvas.drawRect(
            Rect.makeXYWH(40f, 60f, 180f, 120f),
            Paint().apply {
                color = Color.makeRGB(230, 200, 60)
            },
        )
        return surface.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG)!!.bytes
    }

    private companion object {
        const val JPEG_WIDTH = 400
        const val JPEG_HEIGHT = 300
    }
}
