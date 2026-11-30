package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_btn_catalog
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_format_photos_count
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_hint_code
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_hint_code_block
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_hint_code_catalog
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_hint_photos
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_brand
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_code
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_description
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_model
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_name
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_phone
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_title
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_year
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_revision
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_placeholder_brand
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_placeholder_description
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_placeholder_model
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_placeholder_phone
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_placeholder_title
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_placeholder_year
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_subtitle_contacts
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_about
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_contacts
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_photos
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_revision
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_vehicle
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.text
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FieldSource
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.RequestPhotoActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.valueOf

/** Форма заявки (черновик, доработка): группы «О карте», «Автомобиль», «Фото», «Контакты для модератора». */
@Composable
internal fun RequestForm(
    state: MapRequestState,
    callbacks: FieldCallbacks,
    onPickVehicle: () -> Unit,
    photoActions: RequestPhotoActions,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val twoColumns = fitsTwoColumns(maxWidth - CmpSpacing.space16 * 2)
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            state.request?.takeIf { it.status == MapRequestStatus.REVISION }?.let { request ->
                CmpBanner(
                    title = stringResource(Strings.string.communitymaps_request_title_revision),
                    text = listOfNotNull(
                        request.moderatorComment,
                        stringResource(Strings.string.communitymaps_request_msg_revision),
                    ).joinToString(separator = "\n"),
                    tone = CmpBannerTone.Warning,
                    icon = CmpIcons.AssignmentReturn,
                )
            }
            FormSection(Strings.string.communitymaps_request_title_about) {
                RequestField(state.fieldModel(MapRequestField.TITLE), callbacks)
                RequestField(state.fieldModel(MapRequestField.DESCRIPTION), callbacks)
            }
            FormSection(Strings.string.communitymaps_request_title_vehicle) {
                CmpButton(
                    text = stringResource(Strings.string.communitymaps_request_btn_catalog),
                    onClick = onPickVehicle,
                    type = CmpButtonType.Secondary,
                    icon = CmpIcons.MenuBook,
                    uppercase = false,
                    fullWidth = true,
                    modifier = Modifier.testTag(CommunityMapsTags.REQUEST_CATALOG),
                )
                FieldPair(
                    state.fieldModel(MapRequestField.BRAND),
                    state.fieldModel(MapRequestField.MODEL),
                    twoColumns,
                    callbacks,
                )
                FieldPair(state.fieldModel(MapRequestField.YEAR), null, twoColumns, callbacks)
                RequestField(state.fieldModel(MapRequestField.CODE), callbacks)
            }
            PhotosSection(state, callbacks, twoColumns, photoActions)
            FormSection(
                title = Strings.string.communitymaps_request_title_contacts,
                subtitle = Strings.string.communitymaps_request_subtitle_contacts,
            ) {
                FieldPair(
                    state.fieldModel(MapRequestField.NAME),
                    state.fieldModel(MapRequestField.PHONE),
                    twoColumns,
                    callbacks,
                )
            }
        }
    }
}

@Composable
private fun PhotosSection(
    state: MapRequestState,
    callbacks: FieldCallbacks,
    twoColumns: Boolean,
    actions: RequestPhotoActions,
) {
    val locked = state.photosLocked
    val countLabel = stringResource(
        Strings.string.communitymaps_request_format_photos_count,
        state.photos.size,
        MapRequestLimits.PHOTOS_MAX_COUNT,
    )
    FormSection(
        title = Strings.string.communitymaps_request_title_photos,
        trailing = countLabel.takeUnless { locked },
        modifier = Modifier.bringIntoViewRequester(callbacks.requester(MapRequestField.PHOTOS)),
    ) {
        CmpText(
            text = stringResource(Strings.string.communitymaps_request_hint_photos),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
        if (locked) {
            PhotosLocked()
        } else {
            EditablePhotos(
                photos = state.photos,
                room = state.photosRoom,
                columns = if (twoColumns) WIDE_PHOTO_COLUMNS else PHOTO_COLUMNS,
                attempted = state.attempted,
                actions = actions,
            )
        }
        state.photosError?.let { problem ->
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpIcon(
                    icon = CmpIcons.AlertCircle,
                    contentDescription = null,
                    tint = CmpTheme.colors.errorDefault,
                    modifier = Modifier.size(CmpSize.iconS),
                )
                CmpText(text = problem.text(), style = CmpTextStyle.Paragraph3, color = CmpTheme.colors.errorDefault)
            }
        }
    }
}

@Composable
private fun FormSection(
    title: StringResource,
    modifier: Modifier = Modifier,
    subtitle: StringResource? = null,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CmpTheme.colors
    CmpCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
    ) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        ) {
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpRow(verticalAlignment = Alignment.CenterVertically) {
                    CmpText(
                        text = stringResource(title),
                        style = CmpTextStyle.Headline2,
                        modifier = Modifier.weight(1f),
                    )
                    trailing?.let {
                        CmpText(
                            text = it,
                            style = CmpTextStyle.Paragraph3,
                            color = colors.foregroundOnDarkSecondaryDefault,
                        )
                    }
                }
                subtitle?.let {
                    CmpText(
                        text = stringResource(it),
                        style = CmpTextStyle.Paragraph3,
                        color = colors.foregroundOnDarkSecondaryDefault,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun MapRequestState.fieldModel(field: MapRequestField): FieldModel {
    val value = form.valueOf(field)
    val source = form.sources[field]
    return FieldModel(
        field = field,
        label = stringResource(field.label),
        value = value,
        kind = field.kind,
        placeholder = field.placeholder?.let { stringResource(it) },
        source = source,
        error = errorOf(field)?.text(field),
        hint = when (field) {
            MapRequestField.CODE -> stringResource(
                when (source) {
                    FieldSource.BLOCK -> Strings.string.communitymaps_request_hint_code_block
                    FieldSource.CATALOG -> Strings.string.communitymaps_request_hint_code_catalog
                    FieldSource.PROFILE, null -> Strings.string.communitymaps_request_hint_code
                },
            )

            else -> null
        },
        counter = when (field) {
            MapRequestField.TITLE -> (value.length to MapRequestLimits.TITLE_MAX_LENGTH)
                .takeIf { value.length >= TITLE_COUNTER_FROM }

            MapRequestField.DESCRIPTION -> value.length to MapRequestLimits.DESCRIPTION_MAX_LENGTH

            else -> null
        },
    )
}

private val MapRequestField.label: StringResource
    get() = when (this) {
        MapRequestField.TITLE -> Strings.string.communitymaps_request_label_title
        MapRequestField.DESCRIPTION -> Strings.string.communitymaps_request_label_description
        MapRequestField.BRAND -> Strings.string.communitymaps_request_label_brand
        MapRequestField.MODEL -> Strings.string.communitymaps_request_label_model
        MapRequestField.YEAR -> Strings.string.communitymaps_request_label_year
        MapRequestField.CODE -> Strings.string.communitymaps_request_label_code
        MapRequestField.NAME -> Strings.string.communitymaps_request_label_name
        MapRequestField.PHONE -> Strings.string.communitymaps_request_label_phone
        MapRequestField.PHOTOS, MapRequestField.PHOTO -> Strings.string.communitymaps_request_title_photos
    }

private val MapRequestField.placeholder: StringResource?
    get() = when (this) {
        MapRequestField.TITLE -> Strings.string.communitymaps_request_placeholder_title
        MapRequestField.DESCRIPTION -> Strings.string.communitymaps_request_placeholder_description
        MapRequestField.BRAND -> Strings.string.communitymaps_request_placeholder_brand
        MapRequestField.MODEL -> Strings.string.communitymaps_request_placeholder_model
        MapRequestField.YEAR -> Strings.string.communitymaps_request_placeholder_year
        MapRequestField.PHONE -> Strings.string.communitymaps_request_placeholder_phone
        MapRequestField.CODE, MapRequestField.NAME, MapRequestField.PHOTOS, MapRequestField.PHOTO -> null
    }

private val MapRequestField.kind: FieldKind
    get() = when (this) {
        MapRequestField.DESCRIPTION -> FieldKind.MULTILINE

        MapRequestField.YEAR -> FieldKind.NUMBER

        MapRequestField.CODE -> FieldKind.CODE

        MapRequestField.PHONE -> FieldKind.PHONE

        MapRequestField.TITLE, MapRequestField.BRAND, MapRequestField.MODEL, MapRequestField.NAME,
        MapRequestField.PHOTOS, MapRequestField.PHOTO,
        -> FieldKind.TEXT
    }

private const val TITLE_COUNTER_FROM = 200
private const val PHOTO_COLUMNS = 2
private const val WIDE_PHOTO_COLUMNS = 3
