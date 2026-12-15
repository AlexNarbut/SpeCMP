package ru.alarmtrade.specmp.feature.account.ui.presentation.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.ui.navigation.cmpBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpForwardTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpPredictiveBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.navigateSafe
import ru.alarmtrade.specmp.core.ui.navigation.popSafe

@Serializable
@SerialName("account-ui.AccountRoute")
data object AccountRoute : NavKey

@Serializable
@SerialName("account-ui.AccountPasswordRoute")
internal data object AccountPasswordRoute : NavKey

private val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(AccountRoute::class, AccountRoute.serializer())
            subclass(AccountPasswordRoute::class, AccountPasswordRoute.serializer())
        }
    }
}

/** «Аккаунт» → «Смена пароля»; выход — [onBack]. [imagePicker] — смена фото (`rememberImagePicker`). */
@Composable
fun AccountNavGraph(onBack: () -> Unit, imagePicker: ImagePicker) {
    val backStack = rememberNavBackStack(navConfig, AccountRoute)
    var passwordChanged by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (!backStack.popSafe()) onBack() }
    NavDisplay(
        transitionSpec = cmpForwardTransition(),
        popTransitionSpec = cmpBackTransition(),
        predictivePopTransitionSpec = cmpPredictiveBackTransition(),
        backStack = backStack,
        modifier = Modifier.fillMaxSize(),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        onBack = { back() },
        entryProvider = entryProvider<NavKey> {
            entry<AccountRoute> {
                AccountEntry(
                    onBack = back,
                    onChangePassword = { backStack.navigateSafe(AccountPasswordRoute) },
                    passwordChanged = passwordChanged,
                    onPasswordNoticeShow = { passwordChanged = false },
                    imagePicker = imagePicker,
                )
            }
            entry<AccountPasswordRoute> {
                PasswordEntry(
                    onClose = back,
                    onChange = {
                        passwordChanged = true
                        back()
                    },
                )
            }
        },
    )
}
