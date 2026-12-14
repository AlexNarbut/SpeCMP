package ru.alarmtrade.specmp.feature.account.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import java.io.File
import kotlin.test.Test
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarTone
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordChangeDraft
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeControl
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountActions
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountContent
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountDelete
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountEdit
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountField
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountState
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordActions
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordContent
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordState

/** Состояния экранов «Аккаунт» и «Смена пароля» по `design/features/account/AccountStates.dc.html`; PNG — в `build/state-gallery/account`. */
class AccountGallery {

    private val outDir = File("build/state-gallery/account")
    private val actions = AccountActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    private val passwordActions = PasswordActions({}, { _, _ -> }, {}, {})
    private val profile = AccountProfile(
        name = "Алексей Смирнов",
        email = "a.smirnov@mail.ru",
        phone = "+79123456789",
        registrationDate = LocalDate(2023, 3, 12),
    )
    private val content = AccountState(profile = LCEState.Content(profile))
    private val photo = AvatarChangeControl(onClick = {}, isUploading = false, error = null, onErrorDismiss = {})

    private fun account(
        name: String,
        state: AccountState,
        snackbar: String? = null,
        photo: AvatarChangeControl? = null,
    ) = StateGallery.render(outDir, name) { AccountWithSnackbar(state, snackbar, photo) }

    @Composable
    private fun AccountWithSnackbar(state: AccountState, snackbar: String?, photo: AvatarChangeControl?) {
        val host = rememberCmpSnackbarHostState()
        LaunchedEffect(snackbar) { if (snackbar != null) host.showSnackbar(snackbar, tone = CmpSnackbarTone.Success) }
        AccountContent(state = state, actions = actions, snackbarHostState = host, photo = photo)
    }

    private fun password(name: String, state: PasswordState) =
        StateGallery.render(outDir, name) { PasswordContent(state = state, actions = passwordActions) }

    private fun nameEdit(
        value: String,
        attempted: Boolean = false,
        saving: Boolean = false,
        failure: AccountFailure? = null,
    ) = content.copy(edit = AccountEdit(AccountField.Name, profile.name, value, attempted, saving, failure))

    private fun phoneEdit(value: String, attempted: Boolean = false, saving: Boolean = false) =
        content.copy(edit = AccountEdit(AccountField.Phone, "79123456789", value, attempted, saving))

    @Test
    fun a1Content() = account("a1-content", content, photo = photo)

    @Test
    fun a2Loading() = account("a2-loading", AccountState())

    @Test
    fun a3Error() = account("a3-error", AccountState(profile = LCEState.Error(AccountFailure.Network)))

    @Test
    fun a4Empty() = account(
        "a4-empty",
        AccountState(profile = LCEState.Content(profile.copy(name = "", phone = null))),
        photo = photo,
    )

    @Test
    fun a6Refresh() = account("a6-refresh", AccountState(profile = LCEState.Content(profile, isUpdating = true)))

    @Test
    fun a8Saved() = account("a8-saved", content, snackbar = "Сохранено")

    @Test
    fun a9Uploading() = account("a9-photo-uploading", content, photo = photo.copy(isUploading = true))

    @Test
    fun a10PhotoError() = account(
        "a10-photo-error",
        content,
        photo = photo.copy(error = "Не удалось загрузить фото. Попробуйте снова."),
    )

    @Test
    fun e1Name() = account("e1-edit-name", nameEdit(profile.name))

    @Test
    fun e2NameError() = account("e2-edit-name-error", nameEdit("", attempted = true))

    @Test
    fun e3NameSaving() = account("e3-edit-name-saving", nameEdit("Алексей", attempted = true, saving = true))

    @Test
    fun e4NameFail() =
        account("e4-edit-name-fail", nameEdit("Алексей", attempted = true, failure = AccountFailure.Failed))

    @Test
    fun e5Phone() = account("e5-edit-phone", phoneEdit("79123456789"))

    @Test
    fun e6PhoneError() = account("e6-edit-phone-error", phoneEdit("7912", attempted = true))

    @Test
    fun e7PhoneSaving() = account("e7-edit-phone-saving", phoneEdit("79120000000", attempted = true, saving = true))

    @Test
    fun p1Password() = password("p1-password", PasswordState())

    @Test
    fun p2Errors() = password(
        "p2-password-errors",
        PasswordState(draft = PasswordChangeDraft(current = "", new = "123", repeat = "12"), attempted = true),
    )

    @Test
    fun p3Same() = password(
        "p3-password-same",
        PasswordState(draft = PasswordChangeDraft("secret1", "secret1", "secret1"), attempted = true),
    )

    @Test
    fun p4Wrong() = password(
        "p4-password-wrong",
        PasswordState(
            draft = PasswordChangeDraft("secret1", "secret22", "secret22"),
            attempted = true,
            wrongCurrent = true,
        ),
    )

    @Test
    fun p5Fail() = password(
        "p5-password-fail",
        PasswordState(
            draft = PasswordChangeDraft("secret1", "secret22", "secret22"),
            attempted = true,
            failure = AccountFailure.Failed,
        ),
    )

    @Test
    fun p6Offline() = password(
        "p6-password-offline",
        PasswordState(
            draft = PasswordChangeDraft("secret1", "secret22", "secret22"),
            attempted = true,
            failure = AccountFailure.Network,
        ),
    )

    @Test
    fun p7Saving() = password(
        "p7-password-saving",
        PasswordState(draft = PasswordChangeDraft("secret1", "secret22", "secret22"), attempted = true, saving = true),
    )

    @Test
    fun p8Done() = account("p8-password-done", content, snackbar = "Пароль изменён")

    @Test
    fun d1Delete() = account("d1-delete", content.copy(delete = AccountDelete()))

    @Test
    fun d2Checked() = account("d2-delete-checked", content.copy(delete = AccountDelete(agreed = true)))

    @Test
    fun d3Deleting() = account("d3-deleting", content.copy(delete = AccountDelete(agreed = true, deleting = true)))

    @Test
    fun d4Fail() = account(
        "d4-delete-fail",
        content.copy(delete = AccountDelete(agreed = true, failure = AccountFailure.Failed)),
    )
}
