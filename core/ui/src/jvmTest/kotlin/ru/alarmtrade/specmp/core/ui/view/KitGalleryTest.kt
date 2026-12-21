package ru.alarmtrade.specmp.core.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.theme.cmpDomainColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.view.badge.CmpCountPill
import ru.alarmtrade.specmp.core.ui.view.badge.CmpDot
import ru.alarmtrade.specmp.core.ui.view.badge.CmpIconTile
import ru.alarmtrade.specmp.core.ui.view.badge.CmpIconTileTone
import ru.alarmtrade.specmp.core.ui.view.banner.CmpActionBar
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandLayout
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandStatus
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpStepButton
import ru.alarmtrade.specmp.core.ui.view.chip.CmpChip
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.image.CmpCarPhoto
import ru.alarmtrade.specmp.core.ui.view.image.CmpCarPhotoPreview
import ru.alarmtrade.specmp.core.ui.view.image.CmpGalleryImage
import ru.alarmtrade.specmp.core.ui.view.image.CmpImageGalleryContent
import ru.alarmtrade.specmp.core.ui.view.input.CmpCodeField
import ru.alarmtrade.specmp.core.ui.view.input.CmpRatingBar
import ru.alarmtrade.specmp.core.ui.view.input.CmpRatingBarSize
import ru.alarmtrade.specmp.core.ui.view.input.CmpSearchField
import ru.alarmtrade.specmp.core.ui.view.input.CmpSegmentedButton
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpBreadcrumb
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpBreadcrumbs
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTabItem
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTabRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItemStatus
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListSectionHeader
import ru.alarmtrade.specmp.core.ui.view.surface.CmpMetricTile
import ru.alarmtrade.specmp.core.ui.view.text.CmpHtmlText

/**
 * Галерея новых компонентов кита: PNG в `core/ui/build/kit-gallery/` (светлая и тёмная тема) — для глазной
 * проверки. Запуск: `./gradlew :core:ui:jvmTest --tests '*KitGallery*'`.
 */
class KitGalleryTest {

    @Test
    fun `render kit components`() = render("kit", HEIGHT) { Gallery() }

    @Test
    fun `render catalog components`() = render("kit-catalog", CATALOG_HEIGHT) { CatalogGallery() }

    @Test
    fun `render image gallery`() = render("kit-image-gallery", HEIGHT) {
        CmpImageGalleryContent(
            images = listOf(
                CmpGalleryImage("https://x/1.jpg", caption = "Снимаем нижнюю панель слева"),
                CmpGalleryImage("https://x/2.jpg"),
            ),
            initialIndex = 0,
            onDismiss = {},
            title = "Замок зажигания",
        )
    }

    @Test
    fun `render scrollable tabs`() = render("kit-tabs", TABS_HEIGHT) { TabsGallery() }

    @Test
    fun `render adaptive tabs`() = listOf(360, 412, 600).forEach { width ->
        render("kit-tabs-adaptive-$width", ADAPTIVE_TABS_HEIGHT, width) { AdaptiveTabsGallery() }
    }

    @Test
    fun `render list item badge and section header`() = render("kit-list-badge", LIST_HEIGHT) { ListBadgeGallery() }

    @Test
    fun `render command button`() = render("kit-command-button", COMMAND_HEIGHT) { CommandGallery() }

    @Test
    fun `render icon buttons and action bar`() = render("kit-icon-button", ICON_BUTTON_HEIGHT) { IconButtonGallery() }

    @Composable
    private fun IconButtonGallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listOf(CmpButtonType.Accent, CmpButtonType.Primary, CmpButtonType.Secondary, CmpButtonType.Tertiary)
                .forEach { type ->
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CmpButtonSize.entries.forEach { size ->
                            CmpButton(CmpIcons.Upload, "Записать в блок", onClick = {}, type = type, size = size)
                        }
                        CmpButton(CmpIcons.Upload, "Нельзя", onClick = {}, type = type, enabled = false)
                        CmpButton(CmpIcons.Upload, "Идёт", onClick = {}, type = type, loading = true)
                    }
                }
            CmpActionBar(navigationBarPadding = false) {
                CmpButton(
                    text = "Открыть настройки",
                    onClick = {},
                    type = CmpButtonType.Accent,
                    icon = CmpIcons.Tune,
                    size = CmpButtonSize.M,
                    fullWidth = true,
                    modifier = Modifier.weight(1f),
                )
                CmpButton(CmpIcons.Upload, "Записать в блок", {}, CmpButtonType.Secondary, size = CmpButtonSize.M)
                CmpButton(CmpIcons.Inventory2, "Сохранить в мои", {}, CmpButtonType.Secondary, size = CmpButtonSize.M)
            }
            CmpActionBar(navigationBarPadding = false) {
                CmpButton(
                    text = "Записать в блок",
                    onClick = {},
                    type = CmpButtonType.Secondary,
                    icon = CmpIcons.Upload,
                    size = CmpButtonSize.M,
                )
                CmpButton(
                    text = "Сохранить в мои",
                    onClick = {},
                    type = CmpButtonType.Accent,
                    icon = CmpIcons.Inventory2,
                    size = CmpButtonSize.M,
                )
            }
        }
    }

    @Test
    fun `render icon tile tones`() = render("kit-icon-tile", ICON_TILE_HEIGHT) { IconTileGallery() }

    @Composable
    private fun IconTileGallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listOf(CmpIcons.Armed, CmpIcons.Engine, CmpIcons.Tune).forEach { icon ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CmpIconTileTone.entries.forEach { tone ->
                        CmpIconTile(icon = rememberVectorPainter(icon.imageVector()), tone = tone)
                    }
                }
            }
        }
    }

    @Test
    fun `render metric tile`() = render("kit-metric-tile", ICON_TILE_HEIGHT) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CmpMetricTile(label = "Напряжение", value = "12.4", unit = "В", icon = CmpIcons.Battery)
                CmpMetricTile(label = "Снаружи", value = "\u22123", unit = "°C", icon = CmpIcons.Thermometer)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CmpMetricTile(label = "Скорость", value = "0")
                CmpMetricTile(label = "Обороты", value = "780", unit = "об/мин")
            }
        }
    }

    @Test
    fun `render event history icons`() = render("kit-event-icons", EVENT_ICONS_HEIGHT) { EventIconsGallery() }

    @Composable
    private fun EventIconsGallery() {
        val events = CmpIcons.entries.subList(CmpIcons.ArmLock.ordinal, CmpIcons.EngineTemp.ordinal + 1)
        val zones = listOf(
            CmpIcons.Motion,
            CmpIcons.Tilt,
            CmpIcons.Shock,
            CmpIcons.ExtraSensor,
            CmpIcons.Ignition,
            CmpIcons.Handbrake,
            CmpIcons.Battery,
            CmpIcons.Trunk,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            (events + zones).chunked(EVENT_ICONS_PER_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { icon ->
                        CmpIcon(
                            imageVector = icon.imageVector(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `render rating bar`() = render("kit-rating-bar", RATING_HEIGHT) { RatingGallery() }

    @Composable
    private fun RatingGallery() {
        val labels = listOf("Очень плохо", "Плохо", "Нормально", "Хорошо", "Отлично")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            CmpRatingBar(value = 0, onValueChange = {}, labels = labels, placeholder = "Оцените приложение")
            CmpRatingBar(value = 4, onValueChange = {}, labels = labels)
            CmpRatingBar(value = 0, onValueChange = {}, labels = labels, error = "Поставьте оценку")
            CmpRatingBar(value = 3, onValueChange = {}, labels = labels, enabled = false)
            CmpRatingBar(value = 4, onValueChange = {}, size = CmpRatingBarSize.Compact)
        }
    }

    @Test
    fun `render car photo`() = render("kit-car-photo", CAR_PHOTO_HEIGHT) { CarPhotoGallery() }

    @Composable
    private fun CarPhotoGallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CmpCarPhotoPreview.entries.forEach { state ->
                listOf(listOf(48, 72, 80), listOf(120, 160)).forEach { widths ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        widths.forEach { width ->
                            CmpCarPhotoPreview(state, Modifier.size(width.dp, (width * 3 / 4).dp))
                        }
                    }
                }
            }
            CmpCarPhoto(url = null, modifier = Modifier.size(80.dp, 60.dp))
        }
    }

    private fun render(name: String, height: Int, width: Int = WIDTH, content: @Composable () -> Unit) {
        val out = File("build/kit-gallery").apply { mkdirs() }
        listOf(false, true).forEach { dark ->
            val scene = ImageComposeScene(width, height, Density(1f)) { Themed(dark, content) }
            try {
                var image = scene.render(0)
                for (frame in 1..FRAMES) image = scene.render(frame * FRAME_NANOS)
                val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
                File(out, if (dark) "$name-dark.png" else "$name-light.png").writeBytes(bytes)
            } finally {
                scene.close()
            }
        }
    }

    @Composable
    private fun Themed(dark: Boolean, content: @Composable () -> Unit) {
        AppTheme(onThemeChange = {}) {
            val isDark = LocalThemeIsDark.current
            SideEffect { isDark.value = dark }
            content()
        }
    }

    @Composable
    private fun Gallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CmpSegmentedButton(options = listOf("Имп", "Пост", "Выкл"), selectedIndex = 0, onSelect = {})
            CmpSegmentedButton(
                options = listOf("НО", "НЗ"),
                selectedIndex = 1,
                onSelect = {},
                modifier = Modifier.width(160.dp),
                minHeight = 44.dp,
            )
            CmpSegmentedButton(
                options = listOf("Тон", "Мелодия"),
                selectedIndex = 0,
                onSelect = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CmpStepButton(icon = CmpIcons.Remove, contentDescription = "Меньше", onStep = {})
                CmpStepButton(icon = CmpIcons.Add, contentDescription = "Больше", onStep = {})
                CmpStepButton(icon = CmpIcons.KeyboardArrowUp, contentDescription = "Часы", onStep = {}, size = 56.dp)
                CmpStepButton(icon = CmpIcons.Add, contentDescription = "Нельзя", onStep = {}, enabled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CmpCountPill(count = 3)
                CmpCountPill(count = 12)
                CmpDot()
            }
            CmpBreadcrumbs(
                items = listOf(CmpBreadcrumb("Все"), CmpBreadcrumb("3 Охрана", marked = true)),
                onItemClick = {},
            )
            CmpBreadcrumbs(
                items = listOf(
                    CmpBreadcrumb("Все"),
                    CmpBreadcrumb("3 Охрана", marked = true),
                    CmpBreadcrumb("3.2 Датчики", marked = true),
                    CmpBreadcrumb("3.2.5 Доп. датчики"),
                ),
                onItemClick = {},
            )
        }
    }

    @Composable
    private fun CatalogGallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CmpSearchField(value = "toyota cam", onValueChange = {
            }, placeholder = "Марка", clearContentDescription = "")
            CmpSearchField(value = "", onValueChange = {
            }, placeholder = "Марка, модель или CAN-код", clearContentDescription = "")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpChip(text = "Сигнализация", onClick = {})
                CmpChip(text = "Фильтр: 2 группы", onClick = {
                }, selected = true, onClear = {})
            }
            CmpCodeField(value = "21", onValueChange = {}, label = "CAN-код", clearContentDescription = "")
            CmpCodeField(value = "2154", onValueChange = {
            }, label = "CAN-код", clearContentDescription = "", isError = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpSkeleton(Modifier.size(40.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CmpSkeleton(Modifier.width(220.dp).height(18.dp))
                    CmpSkeleton(Modifier.width(140.dp).height(14.dp))
                }
            }
            CmpHtmlText(
                html = "<p>Блокировка <b>по CAN2</b>, нужен модуль.</p>" +
                    "<ul><li>Снять пломбу</li><li>Подключить <i>CAN-H</i></li></ul>",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val domain = cmpDomainColors()
                with(domain) { listOf(busCan, busCanFd, busLin, busBean, busImmobilizer, busUnknown) }
                    .forEach { Box(Modifier.size(32.dp).background(it, CircleShape)) }
            }
            CmpStateBox(
                icon = CmpIcons.CloudOff,
                title = "Не удалось загрузить",
                text = "Сервер не ответил. Выбранные марка и модель сохранены.",
                tone = CmpStateTone.Error,
                compact = true,
            )
        }
    }

    @Composable
    private fun TabsGallery() {
        val tabs = listOf("Функции", "Точки", "Схемы", "Карты монтажа", "Инструкции").map { CmpTabItem(it) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(0, 2, tabs.lastIndex).forEach { selected ->
                CmpTabRow(selectedTabIndex = selected, tabs = tabs, onTabSelect = {}, scrollable = true)
            }
            CmpTabRow(selectedTabIndex = 1, tabs = tabs.take(2), onTabSelect = {}, scrollable = true)
        }
    }

    @Composable
    private fun AdaptiveTabsGallery() {
        val tabs = listOf("Команды", "Подробно", "CAN команды", "Выходы").map { CmpTabItem(it) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.indices.forEach { selected ->
                CmpTabRow(
                    selectedTabIndex = selected,
                    tabs = tabs,
                    onTabSelect = {},
                    modifier = Modifier.fillMaxWidth(),
                    minTabWidth = CmpSize.tabMinWidth,
                )
            }
            CmpTabRow(
                selectedTabIndex = 0,
                tabs = tabs.take(2),
                onTabSelect = {},
                modifier = Modifier.fillMaxWidth(),
                minTabWidth = CmpSize.tabMinWidth,
            )
        }
    }

    @Composable
    private fun ListBadgeGallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CmpListSectionHeader("В режиме сопряжения · 1")
            CmpListItem(
                title = "Pandora DXL-4970",
                subtitle = "E8:31:CD:7A:91:0E",
                status = CmpListItemStatus.Warn,
                badge = CmpIcons.Bluetooth,
                badgeContentDescription = "Bluetooth",
                leading = { Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.surfaceVariant)) },
                onClick = {},
            )
            CmpListSectionHeader("Остальные устройства · 2")
            CmpListItem(
                title = "Pandora DX-91 LoRa",
                subtitle = "3107265",
                icon = CmpIcons.AlarmUnit,
                badge = CmpIcons.Usb,
                badgeContentDescription = "USB",
                selected = true,
            )
            CmpListItem(
                title = "USB-Serial CH340",
                subtitle = "/dev/cu.usbserial-1420",
                status = CmpListItemStatus.Error,
                icon = CmpIcons.Cable,
                badge = CmpIcons.Cable,
                badgeContentDescription = "COM",
            )
        }
    }

    @Composable
    private fun CommandGallery() {
        val icon = rememberVectorPainter(CmpIcons.Lock.imageVector())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpCommandButton("Запереть", icon, onClick = {}, modifier = Modifier.weight(1f))
                CmpCommandButton(
                    "Открыть",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    caption = "Держите 1 с",
                    tone = CmpCommandTone.Caution,
                    holdProgress = 0.6f,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpCommandButton(
                    "Запереть",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    status = CmpCommandStatus.Sending,
                    caption = "Отправка…",
                )
                CmpCommandButton(
                    "Запереть",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    status = CmpCommandStatus.Done,
                    caption = "Отправлено",
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpCommandButton(
                    "Отпереть",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    status = CmpCommandStatus.Failed,
                    caption = "Нет поддержки",
                )
                CmpCommandButton("Недоступна", icon, onClick = {}, modifier = Modifier.weight(1f), enabled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpCommandButton(
                    "Охрана",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    layout = CmpCommandLayout.Tile,
                    holdProgress = 0.4f,
                )
                CmpCommandButton(
                    "Паника",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    layout = CmpCommandLayout.Tile,
                    tone = CmpCommandTone.Danger,
                )
                CmpCommandButton(
                    "Багажник",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    layout = CmpCommandLayout.Tile,
                    status = CmpCommandStatus.Done,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmpCommandButton(
                    "Охрана",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    layout = CmpCommandLayout.Square,
                    status = CmpCommandStatus.Sending,
                )
                CmpCommandButton(
                    "Снять",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    layout = CmpCommandLayout.Square,
                    status = CmpCommandStatus.Failed,
                )
                CmpCommandButton(
                    "Фары",
                    icon,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    layout = CmpCommandLayout.Square,
                    enabled = false,
                )
            }
            CmpAnimatedVisibility(visible = true) {
                CmpCommandButton("Показан", icon, onClick = {}, status = CmpCommandStatus.Done, caption = "Отправлено")
            }
        }
    }

    private companion object {
        const val WIDTH = 480
        const val HEIGHT = 560
        const val CATALOG_HEIGHT = 1040
        const val CAR_PHOTO_HEIGHT = 640
        const val ICON_BUTTON_HEIGHT = 560
        const val COMMAND_HEIGHT = 720
        const val TABS_HEIGHT = 360
        const val ADAPTIVE_TABS_HEIGHT = 480
        const val LIST_HEIGHT = 480
        const val RATING_HEIGHT = 720
        const val ICON_TILE_HEIGHT = 240
        const val EVENT_ICONS_HEIGHT = 400
        const val EVENT_ICONS_PER_ROW = 9
        const val FRAMES = 10
        const val FRAME_NANOS = 100_000_000L
    }
}
