package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import ru.alarmtrade.permissions.common.Permission
import ru.alarmtrade.permissions.common.PermissionsController
import ru.alarmtrade.specmp.core.files.ImageCropRect
import ru.alarmtrade.specmp.core.files.ImagePickResult
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.files.ImagePrepareResult
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.files.PickedImage
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider

internal fun pickedPhoto(name: String = "photo.jpg", bytes: ByteArray = byteArrayOf(1, 2, 3)) =
    ImagePickResult.Picked(PickedImage(bytes, name, FakeImageBitmap()))

/**
 * [picked] — что вернёт выбор (камера, галерея, файлы окна); галерея отдаёт не больше запрошенного, как система.
 * [prepared] — что станет JPEG: по умолчанию те же байты.
 */
internal class FakeImagePicker(override val canTakePhoto: Boolean = true) : ImagePicker {
    var picked: List<ImagePickResult> = listOf(pickedPhoto())
    var prepared: (PickedImage) -> ImagePrepareResult = { ImagePrepareResult.Prepared(it.bytes, it.name, "image/jpeg") }
    val sources = mutableListOf<ImageSource>()
    val manyLimits = mutableListOf<Int>()
    val readPaths = mutableListOf<List<String>>()
    val preparedSides = mutableListOf<Int>()

    override suspend fun pick(source: ImageSource): ImagePickResult {
        sources += source
        return picked.firstOrNull() ?: ImagePickResult.Cancelled
    }

    override suspend fun pickMany(maxItems: Int): List<ImagePickResult> {
        sources += ImageSource.Gallery
        manyLimits += maxItems
        return picked.take(maxItems)
    }

    override suspend fun read(paths: List<String>): List<ImagePickResult> {
        readPaths += paths
        return picked.take(paths.size)
    }

    override suspend fun prepare(image: PickedImage, crop: ImageCropRect?, maxSide: Int): ImagePrepareResult {
        preparedSides += maxSide
        return prepared(image)
    }
}

internal class FakePermissions : PermissionsProvider {
    var camera: PermissionResult = PermissionResult.Granted
    var settingsOpened = 0
        private set

    override fun getController(): PermissionsController = error("not used")

    override fun getBlePermission(): List<Permission> = emptyList()

    override fun isLocationEnabled(): Boolean = true

    override fun openLocationSettings() = Unit

    override fun openBluetoothSettings() = Unit

    override fun openAppSettings() {
        settingsOpened++
    }

    override suspend fun requestCameraPermission(): PermissionResult = camera
}

private class FakeImageBitmap : ImageBitmap {
    override val width: Int = 4
    override val height: Int = 3
    override val colorSpace: ColorSpace = ColorSpaces.Srgb
    override val hasAlpha: Boolean = false
    override val config: ImageBitmapConfig = ImageBitmapConfig.Argb8888

    override fun readPixels(
        buffer: IntArray,
        startX: Int,
        startY: Int,
        width: Int,
        height: Int,
        bufferOffset: Int,
        stride: Int,
    ) = Unit

    override fun prepareToDraw() = Unit
}
