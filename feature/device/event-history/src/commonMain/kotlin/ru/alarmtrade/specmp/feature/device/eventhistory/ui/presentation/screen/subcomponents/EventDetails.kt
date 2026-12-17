package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_a11y_close
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_btn_copy
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_btn_open_map
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_format_datetime
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_hint_select
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_cabin
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_engine
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_fuel
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_no_location
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_no_metrics
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_outside
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_voltage
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_title
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_title_hint
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_title_location
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_title_metrics
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_title_vehicle
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_celsius
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_percent
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_volt
import ru.alarmtrade.specmp.core.ui.format.rememberCmpDateFormatter
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.badge.CmpIconTile
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpTopBarBlur
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpMetricTile
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryMetrics
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.CarFact
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.carFacts
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.coordinatesText
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.icon
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.label
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.tagTone
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.temperatureText
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.tileTone
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.timeText
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.vehicleScheme
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.voltageText
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryActions
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryState
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VEHICLE_ASPECT_RATIO
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleScheme
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleSilhouette

internal const val EVENT_DETAILS_CLOSE_TAG = "eventhistory_details_close"
internal const val EVENT_DETAILS_MAP_TAG = "eventhistory_details_map"
internal const val EVENT_DETAILS_COPY_TAG = "eventhistory_details_copy"

private val PanelMaxWidth = 760.dp
private val PanelColumnMin = 300.dp
private val InlineColumnMin = 280.dp
private val CarWidthPhone = 104.dp
private val CarWidthWide = 132.dp
private val CarWidthHint = 120.dp
private val FactDot = 8.dp
private val HintMaxWidth = 360.dp
private const val METRIC_COLUMNS = 2

/** Телефон: отдельный экран события поверх списка («Назад» — к списку на том же месте). */
@Composable
internal fun EventDetailsScreen(event: HistoryEvent, state: EventHistoryState, actions: EventHistoryActions) {
    CmpScaffold(
        topBar = {
            CmpColumn(modifier = Modifier.fillMaxWidth()) {
                CmpTopAppBar(
                    title = stringResource(Strings.string.eventhistory_details_title),
                    subtitle = deviceSubtitle(state),
                    navigationIcon = { BackButton(onClick = actions.onSelectionClear) },
                )
                CmpDivider(color = CmpTheme.colors.borderHighlight)
            }
        },
        topBarBlur = CmpTopBarBlur.Off,
    ) { padding ->
        CmpColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space20),
        ) {
            EventHeadline(event = event)
            DetailsSections(event = event, actions = actions, columnMin = PanelColumnMin, locationBelow = false)
        }
    }
}

/** Широкое окно: панель справа от списка; без выбора — нейтральная машина и «Выберите событие». */
@Composable
internal fun EventDetailsPanel(event: HistoryEvent?, actions: EventHistoryActions, modifier: Modifier = Modifier) {
    CmpBox(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        if (event == null) {
            SelectHint(modifier = Modifier.fillMaxSize())
        } else {
            CmpColumn(
                modifier = Modifier
                    .widthIn(max = PanelMaxWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(CmpSpacing.space24),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space20),
            ) {
                CmpRow(verticalAlignment = Alignment.Top) {
                    EventHeadline(event = event, modifier = Modifier.weight(1f))
                    CmpIconButton(
                        onClick = actions.onSelectionClear,
                        icon = CmpIcons.Close,
                        contentDescription = stringResource(Strings.string.eventhistory_details_a11y_close),
                        modifier = Modifier.testTag(EVENT_DETAILS_CLOSE_TAG),
                    )
                }
                DetailsSections(event = event, actions = actions, columnMin = PanelColumnMin, locationBelow = false)
            }
        }
    }
}

/** Высокое окно: подробности внутри раскрытой строки. */
@Composable
internal fun EventDetailsInline(event: HistoryEvent, actions: EventHistoryActions) {
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = CmpSpacing.space16, end = CmpSpacing.space16, bottom = CmpSpacing.space16),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        EventMeta(event = event)
        DetailsSections(event = event, actions = actions, columnMin = InlineColumnMin, locationBelow = true)
    }
}

@Composable
private fun EventHeadline(event: HistoryEvent, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        CmpIconTile(icon = rememberVectorPainter(event.icon.imageVector()), tone = event.category.tileTone)
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(text = event.title, style = CmpTextStyle.Headline2, color = colors.foregroundOnDarkPrimaryDefault)
            event.subtitle?.let {
                CmpText(text = it, style = CmpTextStyle.Paragraph2, color = colors.foregroundOnDarkSecondaryDefault)
            }
            EventMeta(event = event)
        }
    }
}

@Composable
private fun EventMeta(event: HistoryEvent) {
    val formatDate = rememberCmpDateFormatter()
    CmpFlowRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        CmpTag(text = stringResource(event.category.label), tone = event.category.tagTone)
        CmpText(
            text = stringResource(
                Strings.string.eventhistory_details_format_datetime,
                formatDate(event.time.date),
                timeText(event.time),
            ),
            style = CmpTextStyle.Paragraph3,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

/** Две колонки, если обе не уже [columnMin]: машина слева, показатели (и место) справа; иначе — одна под другой. */
@Composable
private fun DetailsSections(event: HistoryEvent, actions: EventHistoryActions, columnMin: Dp, locationBelow: Boolean) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = CmpSpacing.space20
        if (maxWidth >= columnMin * 2 + gap) {
            CmpColumn(verticalArrangement = Arrangement.spacedBy(gap)) {
                CmpRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    VehicleSection(event = event, factsBelow = !locationBelow, modifier = Modifier.weight(1f))
                    CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                        MetricsSection(metrics = event.metrics)
                        if (!locationBelow) LocationSection(location = event.location, actions = actions)
                    }
                }
                if (locationBelow) LocationSection(location = event.location, actions = actions)
            }
        } else {
            CmpColumn(verticalArrangement = Arrangement.spacedBy(gap)) {
                VehicleSection(event = event, factsBelow = false)
                MetricsSection(metrics = event.metrics)
                LocationSection(location = event.location, actions = actions)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: StringResource) {
    CmpText(
        text = stringResource(text),
        style = CmpTextStyle.Headline3,
        color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
    )
}

@Composable
private fun SectionNote(text: StringResource) {
    CmpText(
        text = stringResource(text),
        style = CmpTextStyle.Paragraph2,
        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
    )
}

@Composable
private fun VehicleSection(event: HistoryEvent, factsBelow: Boolean, modifier: Modifier = Modifier) {
    val scheme = remember(event) { event.vehicleScheme() }
    val facts = remember(event) { event.carFacts() }
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        SectionTitle(Strings.string.eventhistory_details_title_vehicle)
        CmpCard(modifier = Modifier.fillMaxWidth()) {
            if (factsBelow) {
                CmpColumn(
                    modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
                ) {
                    EventCar(scheme = scheme, width = CarWidthWide)
                    CarFacts(facts = facts, modifier = Modifier.fillMaxWidth())
                }
            } else {
                CmpRow(
                    modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EventCar(scheme = scheme, width = CarWidthPhone)
                    CarFacts(facts = facts, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EventCar(scheme: VehicleScheme, width: Dp) {
    VehicleSilhouette(
        scheme = scheme,
        spinPropeller = false,
        modifier = Modifier.width(width).aspectRatio(VEHICLE_ASPECT_RATIO),
    )
}

@Composable
private fun CarFacts(facts: List<CarFact>, modifier: Modifier = Modifier) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        facts.forEach { fact ->
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpBox(modifier = Modifier.size(FactDot).background(fact.dotColor(), CircleShape))
                CmpText(
                    text = fact.text(),
                    style = CmpTextStyle.Paragraph3,
                    color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
                )
            }
        }
    }
}

@Composable
private fun MetricsSection(metrics: HistoryMetrics) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        SectionTitle(Strings.string.eventhistory_details_title_metrics)
        if (!metrics.isRecorded) {
            SectionNote(Strings.string.eventhistory_details_label_no_metrics)
            return@CmpColumn
        }
        val tiles = metricTiles(metrics)
        tiles.chunked(METRIC_COLUMNS).forEach { row ->
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                row.forEach { tile ->
                    CmpMetricTile(
                        label = stringResource(tile.label),
                        value = tile.value,
                        unit = stringResource(tile.unit),
                        icon = tile.icon,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(METRIC_COLUMNS - row.size) { CmpBox(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

private class MetricUi(val label: StringResource, val value: String, val unit: StringResource, val icon: CmpIcons)

private fun metricTiles(metrics: HistoryMetrics): List<MetricUi> = listOfNotNull(
    metrics.voltage?.let {
        MetricUi(
            Strings.string.eventhistory_details_label_voltage,
            voltageText(it),
            Strings.string.eventhistory_details_value_volt,
            CmpIcons.Battery,
        )
    },
    metrics.engineTemp?.let {
        MetricUi(
            Strings.string.eventhistory_details_label_engine,
            temperatureText(it),
            Strings.string.eventhistory_details_value_celsius,
            CmpIcons.EngineTemp,
        )
    },
    metrics.cabinTemp?.let {
        MetricUi(
            Strings.string.eventhistory_details_label_cabin,
            temperatureText(it),
            Strings.string.eventhistory_details_value_celsius,
            CmpIcons.CabinTemp,
        )
    },
    metrics.outsideTemp?.let {
        MetricUi(
            Strings.string.eventhistory_details_label_outside,
            temperatureText(it),
            Strings.string.eventhistory_details_value_celsius,
            CmpIcons.Thermometer,
        )
    },
    metrics.fuelPercent?.let {
        MetricUi(
            Strings.string.eventhistory_details_label_fuel,
            it.toString(),
            Strings.string.eventhistory_details_value_percent,
            CmpIcons.FuelLevel,
        )
    },
)

@Composable
private fun LocationSection(location: GeoPoint?, actions: EventHistoryActions) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        SectionTitle(Strings.string.eventhistory_details_title_location)
        if (location == null) {
            SectionNote(Strings.string.eventhistory_details_label_no_location)
            return@CmpColumn
        }
        CmpText(
            text = coordinatesText(location),
            style = CmpTextStyle.Mono1,
            color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
        )
        CmpFlowRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            CmpButton(
                text = stringResource(Strings.string.eventhistory_details_btn_open_map),
                onClick = { actions.onOpenMap(location) },
                type = CmpButtonType.Secondary,
                size = CmpButtonSize.S,
                icon = CmpIcons.OpenInNew,
                uppercase = false,
                modifier = Modifier.testTag(EVENT_DETAILS_MAP_TAG),
            )
            CmpButton(
                text = stringResource(Strings.string.eventhistory_details_btn_copy),
                onClick = { actions.onCopyLocation(location) },
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                icon = CmpIcons.ContentCopy,
                uppercase = false,
                modifier = Modifier.testTag(EVENT_DETAILS_COPY_TAG),
            )
        }
    }
}

@Composable
private fun SelectHint(modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = modifier.padding(CmpSpacing.space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16, Alignment.CenterVertically),
    ) {
        EventCar(scheme = NeutralCar, width = CarWidthHint)
        CmpText(
            text = stringResource(Strings.string.eventhistory_details_title_hint),
            style = CmpTextStyle.Headline2,
            color = colors.foregroundOnDarkPrimaryDefault,
            textAlign = TextAlign.Center,
        )
        CmpText(
            text = stringResource(Strings.string.eventhistory_details_hint_select),
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkSecondaryDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = HintMaxWidth),
        )
    }
}

private val NeutralCar = VehicleScheme()
