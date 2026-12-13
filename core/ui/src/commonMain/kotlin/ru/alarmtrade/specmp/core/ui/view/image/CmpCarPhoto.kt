package ru.alarmtrade.specmp.core.ui.view.image

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton

/** Пропорция фото автомобиля в каталоге: ширина к высоте. */
const val CMP_CAR_PHOTO_RATIO = 4f / 3f

/**
 * Фото автомобиля в рамке (ступень `backgroundSurfaceHighlight` + рамка `borderHighlight`): картинка вписывается
 * целиком (`ContentScale.Fit`), пока грузится — скелетон, нет [url] или ошибка — силуэт `DirectionsCar`. Размер
 * задаёт вызывающий (обычно 4:3 — [CMP_CAR_PHOTO_RATIO]).
 */
@Composable
fun CmpCarPhoto(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    radius: Dp = CmpRadius.cardSmall,
) {
    CarPhotoFrame(modifier = modifier, radius = radius) {
        if (url == null) {
            CarSilhouette()
        } else {
            CmpAsyncImageWithPlaceholder(
                model = url,
                contentDescription = contentDescription,
                placeholder = { CmpSkeleton(Modifier.fillMaxSize(), shape = RoundedCornerShape(radius)) },
                error = { CarSilhouette() },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal enum class CmpCarPhotoPreview { Loading, NoPhoto }

/** Для галереи кита: состояние без сети. */
@Composable
internal fun CmpCarPhotoPreview(state: CmpCarPhotoPreview, modifier: Modifier = Modifier) {
    val radius = CmpRadius.cardSmall
    CarPhotoFrame(modifier = modifier, radius = radius) {
        when (state) {
            CmpCarPhotoPreview.Loading -> CmpSkeleton(Modifier.fillMaxSize(), shape = RoundedCornerShape(radius))
            CmpCarPhotoPreview.NoPhoto -> CarSilhouette()
        }
    }
}

@Composable
private fun CarPhotoFrame(modifier: Modifier, radius: Dp, content: @Composable () -> Unit) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.backgroundSurfaceHighlight)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun CarSilhouette() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val size = if (maxHeight < CmpSize.touchMin) CmpSize.iconM else CmpSize.iconL
        CmpIcon(
            icon = CmpIcons.DirectionsCar,
            contentDescription = null,
            tint = CmpTheme.colors.foregroundOnDarkTertiary,
            modifier = Modifier.size(size),
        )
    }
}
