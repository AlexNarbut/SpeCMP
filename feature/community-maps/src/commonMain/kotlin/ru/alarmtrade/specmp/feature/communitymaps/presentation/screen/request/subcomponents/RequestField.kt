package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_format_counter
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_source_block
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_source_catalog
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_source_profile
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpPhoneField
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FieldSource

/** Вид поля формы: однострочное, многострочное, год/код (короткие), телефон с маской. */
internal enum class FieldKind { TEXT, MULTILINE, NUMBER, CODE, PHONE }

/** Что показать в поле: значение, откуда подставлено, ошибка, подсказка и счётчик под полем. */
@Immutable
internal class FieldModel(
    val field: MapRequestField,
    val label: String,
    val value: String,
    val kind: FieldKind = FieldKind.TEXT,
    val placeholder: String? = null,
    val source: FieldSource? = null,
    val error: String? = null,
    val hint: String? = null,
    val counter: Pair<Int, Int>? = null,
)

/** Колбэки полей формы и якоря прокрутки к полю с ошибкой. */
@Immutable
internal class FieldCallbacks(
    val onChange: (MapRequestField, String) -> Unit,
    val onBlur: (MapRequestField) -> Unit,
    val requester: (MapRequestField) -> BringIntoViewRequester,
)

/**
 * Поле формы со строкой подписи фиксированной высоты (п. 0.17): метка-источник появляется и снимается без сдвига
 * поля; соседние поля в ряду выровнены по полю ввода.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RequestField(model: FieldModel, callbacks: FieldCallbacks, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    var focused by remember { mutableStateOf(false) }
    val fieldModifier = Modifier
        .fillMaxWidth()
        .testTag(CommunityMapsTags.field(model.field.name))
        .onFocusChanged { state ->
            if (focused && !state.isFocused) callbacks.onBlur(model.field)
            focused = state.isFocused
        }
    val container = if (model.source != null && model.error == null) colors.infoHighlight else Color.Unspecified
    val supporting: (@Composable () -> Unit)? = footer(model)
    CmpColumn(
        modifier = modifier.bringIntoViewRequester(callbacks.requester(model.field)),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
    ) {
        LabelRow(model.label, model.source)
        if (model.kind == FieldKind.PHONE) {
            CmpPhoneField(
                digits = model.value,
                onDigitsChange = { callbacks.onChange(model.field, it) },
                placeholder = model.placeholder,
                isError = model.error != null,
                supportingText = supporting,
                containerColor = container,
                modifier = fieldModifier,
            )
        } else {
            CmpTextField(
                value = model.value,
                onValueChange = { callbacks.onChange(model.field, it) },
                placeholder = model.placeholder,
                isError = model.error != null,
                singleLine = model.kind != FieldKind.MULTILINE,
                minLines = if (model.kind == FieldKind.MULTILINE) MULTILINE_MIN_LINES else 1,
                maxLines = if (model.kind == FieldKind.MULTILINE) MULTILINE_MAX_LINES else 1,
                supportingText = supporting,
                keyboardOptions = model.kind.keyboard,
                containerColor = container,
                modifier = fieldModifier,
            )
        }
    }
}

/** Два поля в ряд ([twoColumns]) или друг под другом; [second] `null` — пустая ячейка ряда. */
@Composable
internal fun FieldPair(
    first: FieldModel,
    second: FieldModel?,
    twoColumns: Boolean,
    callbacks: FieldCallbacks,
    modifier: Modifier = Modifier,
) {
    if (twoColumns) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            verticalAlignment = Alignment.Top,
        ) {
            RequestField(first, callbacks, Modifier.weight(1f))
            if (second == null) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                RequestField(second, callbacks, Modifier.weight(1f))
            }
        }
    } else {
        CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            RequestField(first, callbacks)
            second?.let { RequestField(it, callbacks) }
        }
    }
}

/** Пары полей помещаются, если на каждое не меньше 240 dp (макет). */
internal fun fitsTwoColumns(width: Dp): Boolean = width >= PairMinWidth * 2 + CmpSpacing.space16

@Composable
private fun LabelRow(label: String, source: FieldSource?) {
    CmpRow(
        modifier = Modifier.fillMaxWidth().height(LabelRowHeight),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpText(
            text = label,
            style = CmpTextStyle.Headline3,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        source?.let { SourceBadge(it) }
    }
}

@Composable
private fun SourceBadge(source: FieldSource) {
    val colors = CmpTheme.colors
    CmpRow(
        modifier = Modifier
            .height(BadgeHeight)
            .background(colors.infoHighlight, RoundedCornerShape(CmpRadius.tags))
            .padding(horizontal = CmpSpacing.space8),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = source.icon,
            contentDescription = null,
            tint = colors.infoDefault,
            modifier = Modifier.size(BadgeIconSize),
        )
        CmpText(
            text = stringResource(source.label),
            style = CmpTextStyle.Additional0,
            color = colors.infoDefault,
            maxLines = 1,
        )
    }
}

@Composable
private fun footer(model: FieldModel): (@Composable () -> Unit)? {
    val text = model.error ?: model.hint
    val counter = model.counter
    if (text == null && counter == null) return null
    val colors = CmpTheme.colors
    return {
        CmpRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
            CmpText(
                text = text.orEmpty(),
                style = CmpTextStyle.Paragraph3,
                modifier = Modifier.weight(1f),
            )
            if (counter != null) {
                val (length, max) = counter
                CmpText(
                    text = stringResource(Strings.string.communitymaps_request_format_counter, length, max),
                    style = CmpTextStyle.Additional0,
                    color = if (length >= max) colors.errorDefault else colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

private val FieldSource.icon: CmpIcons
    get() = when (this) {
        FieldSource.CATALOG -> CmpIcons.MenuBook
        FieldSource.BLOCK -> CmpIcons.AlarmUnit
        FieldSource.PROFILE -> CmpIcons.Person
    }

private val FieldSource.label
    get() = when (this) {
        FieldSource.CATALOG -> Strings.string.communitymaps_request_label_source_catalog
        FieldSource.BLOCK -> Strings.string.communitymaps_request_label_source_block
        FieldSource.PROFILE -> Strings.string.communitymaps_request_label_source_profile
    }

private val FieldKind.keyboard: KeyboardOptions
    get() = when (this) {
        FieldKind.TEXT, FieldKind.MULTILINE -> KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

        FieldKind.NUMBER -> KeyboardOptions(keyboardType = KeyboardType.Number)

        FieldKind.CODE -> KeyboardOptions(
            keyboardType = KeyboardType.Ascii,
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
        )

        FieldKind.PHONE -> KeyboardOptions(keyboardType = KeyboardType.Phone)
    }

private val LabelRowHeight = 24.dp
private val BadgeHeight = 22.dp
private val BadgeIconSize = 14.dp
private val PairMinWidth = 240.dp
private const val MULTILINE_MIN_LINES = 5
private const val MULTILINE_MAX_LINES = 12
