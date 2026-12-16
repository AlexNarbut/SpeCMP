package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_a11y_format_place
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_btn_done
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_btn_reset
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_msg_button_selected
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_msg_command_selected
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_msg_idle
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_msg_saved
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_title_other
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_title_pult
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_title_screen
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpActionBar
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandLayout
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandStatus
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.ButtonSetup
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandBlocker
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.PultButton
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.command
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.missingReason

internal const val SETUP_BUTTON_TAG_PREFIX = "devicestate_setup_"
internal const val SETUP_DONE_TAG = "devicestate_setup_done"
internal const val SETUP_RESET_TAG = "devicestate_setup_reset"

private val ContentMaxWidth = 720.dp
private val SlotsWidth = 96.dp
private val SlotsWidthWide = 200.dp
private val WideFrom = 600.dp
private val LowSlotsMax = 420.dp
private const val LOW_SLOTS_FRACTION = 0.44f
private const val LOW_SLOT_COLUMNS = 3
private val SelectedBorder = 3.dp
private val TargetBorder = 1.5.dp
private const val TARGET_BORDER_ALPHA = 0.5f

/** Слева кнопки пульта в их порядке, справа остальные команды; два нажатия меняют кнопки местами. */
@Composable
internal fun ButtonSetupScreen(
    setup: ButtonSetup,
    state: CheckStateState,
    onPick: (PultButton) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
) {
    val slots = state.buttons
    val missing: (PultButton) -> CommandBlocker? = { button ->
        state.vehicle?.let { missingReason(button.command(it), it, state.fastMount) }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val low = cmpWindowSize.isLowHeight
        val wide = maxWidth >= WideFrom
        val arrows = setup.selected in slots
        val lowSlotsWidth = minOf(LowSlotsMax, maxWidth * LOW_SLOTS_FRACTION)
        val hint: @Composable () -> Unit = { SetupHint(setup, slots) }
        val places: @Composable (Int, Modifier) -> Unit = { columns, modifier ->
            Places(slots, setup, missing, columns, onPick, modifier)
        }
        val others: @Composable (Modifier) -> Unit = { modifier ->
            Others(PultButton.entries - slots.toSet(), setup, arrows, wide, missing, onPick, modifier)
        }
        val buttons: @Composable (Modifier) -> Unit = { modifier ->
            SetupButtons(state.customButtons != null, onReset, onClose, modifier)
        }
        CmpScaffold(
            topBar = {
                CmpTopAppBar(
                    title = stringResource(Strings.string.devicestate_setup_title_screen),
                    navigationIcon = {
                        CmpIconButton(
                            onClick = onClose,
                            icon = CmpIcons.ArrowBack,
                            contentDescription = stringResource(Strings.string.devicestate_setup_a11y_back),
                        )
                    },
                )
            },
        ) { padding ->
            CmpBox(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (low) {
                    LowSetup(lowSlotsWidth, hint, places, others, buttons)
                } else {
                    TallSetup(if (wide) SlotsWidthWide else SlotsWidth, hint, places, others, buttons)
                }
            }
        }
    }
}

@Composable
private fun TallSetup(
    slotsWidth: Dp,
    hint: @Composable () -> Unit,
    places: @Composable (Int, Modifier) -> Unit,
    others: @Composable (Modifier) -> Unit,
    buttons: @Composable (Modifier) -> Unit,
) {
    CmpColumn(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Scrolled(
            Modifier
                .weight(1f)
                .widthIn(max = ContentMaxWidth)
                .padding(horizontal = CmpSpacing.screenPaddingH),
        ) {
            hint()
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
                places(1, Modifier.width(slotsWidth))
                others(Modifier.weight(1f))
            }
        }
        CmpActionBar(navigationBarPadding = false) {
            CmpBox(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                buttons(Modifier.widthIn(max = ContentMaxWidth - CmpSpacing.screenPaddingH * 2))
            }
        }
    }
}

/** Низкое окно: кнопки пульта — как там, по три в ряд; команды — во всю высоту. */
@Composable
private fun LowSetup(
    slotsWidth: Dp,
    hint: @Composable () -> Unit,
    places: @Composable (Int, Modifier) -> Unit,
    others: @Composable (Modifier) -> Unit,
    buttons: @Composable (Modifier) -> Unit,
) {
    CmpRow(
        modifier = Modifier.fillMaxSize().padding(
            start = CmpSpacing.screenPaddingH,
            end = CmpSpacing.screenPaddingH,
            bottom = CmpSpacing.space12,
        ),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        CmpColumn(
            modifier = Modifier.width(slotsWidth).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            Scrolled(Modifier.weight(1f)) {
                hint()
                places(LOW_SLOT_COLUMNS, Modifier.fillMaxWidth())
            }
            buttons(Modifier)
        }
        Scrolled(Modifier.weight(1f).fillMaxHeight()) { others(Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun Scrolled(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    CmpColumn(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = CmpSpacing.space8),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        content = content,
    )
}

// Место — под самую длинную подсказку: список не должен сдвигаться под пальцем.
@Composable
private fun SetupHint(setup: ButtonSetup, slots: List<PultButton>) {
    val messages = listOf(
        Strings.string.devicestate_setup_msg_idle,
        Strings.string.devicestate_setup_msg_button_selected,
        Strings.string.devicestate_setup_msg_command_selected,
        Strings.string.devicestate_setup_msg_saved,
    )
    val shown = when {
        setup.selected in slots -> Strings.string.devicestate_setup_msg_button_selected
        setup.selected != null -> Strings.string.devicestate_setup_msg_command_selected
        setup.placed != null -> Strings.string.devicestate_setup_msg_saved
        else -> Strings.string.devicestate_setup_msg_idle
    }
    CmpBox(modifier = Modifier.fillMaxWidth()) {
        messages.forEach { HintBanner(it, Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {}) }
        HintBanner(shown, Modifier.matchParentSize())
    }
}

@Composable
private fun HintBanner(message: StringResource, modifier: Modifier) {
    val saved = message == Strings.string.devicestate_setup_msg_saved
    CmpBanner(
        text = stringResource(message),
        tone = CmpBannerTone.Info,
        icon = if (saved) CmpIcons.CheckCircle else CmpIcons.TouchApp,
        modifier = modifier,
    )
}

@Composable
private fun Places(
    slots: List<PultButton>,
    setup: ButtonSetup,
    missing: (PultButton) -> CommandBlocker?,
    columns: Int,
    onPick: (PultButton) -> Unit,
    modifier: Modifier,
) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(
            text = stringResource(Strings.string.devicestate_setup_title_pult),
            style = CmpTextStyle.Headline3,
            maxLines = 1,
            autoSize = true,
        )
        slots.chunked(columns).forEachIndexed { row, buttons ->
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                buttons.forEachIndexed { column, button ->
                    val place = stringResource(
                        Strings.string.devicestate_setup_a11y_format_place,
                        row * columns + column + 1,
                        stringResource(button.label),
                    )
                    CmpCommandButton(
                        label = stringResource(button.shortLabel),
                        icon = commandPainter(button.command(null)),
                        onClick = { onPick(button) },
                        status = if (setup.placed == button) CmpCommandStatus.Done else CmpCommandStatus.Idle,
                        tone = button.tone(missing(button)),
                        layout = CmpCommandLayout.Square,
                        modifier = Modifier
                            .weight(1f)
                            .pickable(button, setup, target = setup.selected != null)
                            .semantics { contentDescription = place },
                    )
                }
                repeat(columns - buttons.size) { CmpBox(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Others(
    buttons: List<PultButton>,
    setup: ButtonSetup,
    arrows: Boolean,
    wide: Boolean,
    missing: (PultButton) -> CommandBlocker?,
    onPick: (PultButton) -> Unit,
    modifier: Modifier,
) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(
            text = stringResource(Strings.string.devicestate_setup_title_other),
            style = CmpTextStyle.Headline3,
            maxLines = 1,
        )
        buttons.forEach { button ->
            val reason = missing(button)
            CmpRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                // Место под стрелку занято всегда: иначе подписи переносятся и список сдвигается под пальцем.
                CmpIcon(
                    icon = CmpIcons.ArrowBack,
                    contentDescription = null,
                    tint = CmpTheme.colors.brandPrimaryDefault,
                    modifier = Modifier.alpha(if (arrows) 1f else 0f),
                )
                CmpCommandButton(
                    label = if (wide) {
                        stringResource(button.label)
                    } else {
                        stringResource(button.shortLabel).replace('\n', ' ')
                    },
                    icon = commandPainter(button.command(null)),
                    onClick = { onPick(button) },
                    caption = reason?.let { stringResource(it.text) },
                    tone = button.tone(reason),
                    modifier = Modifier.weight(1f).pickable(button, setup, target = false),
                )
            }
        }
    }
}

@Composable
private fun SetupButtons(custom: Boolean, onReset: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    CmpRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpButton(
            text = stringResource(Strings.string.devicestate_setup_btn_reset),
            onClick = onReset,
            type = CmpButtonType.Secondary,
            enabled = custom,
            fullWidth = true,
            modifier = Modifier.weight(1f).testTag(SETUP_RESET_TAG),
        )
        CmpButton(
            text = stringResource(Strings.string.devicestate_setup_btn_done),
            onClick = onClose,
            type = CmpButtonType.Accent,
            fullWidth = true,
            modifier = Modifier.weight(1f).testTag(SETUP_DONE_TAG),
        )
    }
}

private fun PultButton.tone(missing: CommandBlocker?): CmpCommandTone = when {
    missing != null -> CmpCommandTone.Muted
    this == PultButton.ENGINE || this == PultButton.PANIC -> CmpCommandTone.Danger
    else -> CmpCommandTone.Normal
}

@Composable
private fun Modifier.pickable(button: PultButton, setup: ButtonSetup, target: Boolean): Modifier {
    val brand = CmpTheme.colors.brandPrimaryDefault
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    val picked = setup.selected == button
    return testTag(SETUP_BUTTON_TAG_PREFIX + button.name.lowercase())
        .semantics { selected = picked }
        .then(
            when {
                picked -> Modifier.border(SelectedBorder, brand, shape)
                target -> Modifier.border(TargetBorder, brand.copy(alpha = TARGET_BORDER_ALPHA), shape)
                else -> Modifier
            },
        )
}
