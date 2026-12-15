package ru.alarmtrade.specmp

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import co.touchlab.kermit.CommonWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.platformLogWriter
import kotlin.experimental.ExperimentalNativeApi
import ru.alarmtrade.common.logger.FixedLogLevel
import ru.alarmtrade.common.logger.KmLogging
import ru.alarmtrade.common.logger.LogLevelController
import ru.alarmtrade.common.logger.Logger as SdkLogger
import ru.alarmtrade.common.logger.PlatformLogger
import ru.alarmtrade.specmp.core.ai.IosAiRequest
import ru.alarmtrade.specmp.core.voicelocal.IosTtsBridge
import ru.alarmtrade.specmp.di.iosAiModules
import ru.alarmtrade.specmp.di.iosVoiceModules
import ru.alarmtrade.specmp.voicelab.IosVoiceEngine
import ru.alarmtrade.specmp.voicelab.MobileVoiceLab

// Имя — точка входа для Swift (MainViewControllerKt.MainViewController), PascalCase сохраняется
@Suppress("ktlint:standard:function-naming", "FunctionNaming")
fun MainViewController(
    appVersionName: String,
    appVersionCode: Int,
    makeVoiceEngine: (() -> IosVoiceEngine)? = null,
    makeTts: (() -> IosTtsBridge)? = null,
    makeAiRequest: (() -> IosAiRequest)? = null,
) = ComposeUIViewController(
    configure = { enableDebugConsoleLogs() },
) {
    App(
        appVersionName = appVersionName,
        appVersionCode = appVersionCode,
        additionalModules = remember(makeVoiceEngine, makeTts, makeAiRequest) {
            iosVoiceModules(makeVoiceEngine, makeTts) + iosAiModules(makeAiRequest)
        },
        assistantTools = { if (makeVoiceEngine != null) MobileVoiceLab() },
    )
}

/** Системный журнал iOS не хранит debug-сообщения, а stdout видно в консоли Xcode и `devicectl … --console`. */
@OptIn(ExperimentalNativeApi::class)
private fun enableDebugConsoleLogs() {
    if (!Platform.isDebugBinary) return
    Logger.setLogWriters(platformLogWriter(), CommonWriter())
    KmLogging.setLoggers(PlatformLogger(FixedLogLevel(true)), ConsoleSdkLogger)
}

// stdout здесь и есть цель (см. enableDebugConsoleLogs): PlatformLogger SDK уже пишет в системный журнал.
@Suppress("ForbiddenPrintln")
private object ConsoleSdkLogger : SdkLogger, LogLevelController by FixedLogLevel(true) {
    override fun verbose(tag: String, msg: String) = println("SDK V/$tag: $msg")

    override fun debug(tag: String, msg: String) = println("SDK D/$tag: $msg")

    override fun info(tag: String, msg: String) = println("SDK I/$tag: $msg")

    override fun warn(tag: String, msg: String, t: Throwable?) =
        println("SDK W/$tag: $msg ${t?.stackTraceToString().orEmpty()}")

    override fun error(tag: String, msg: String, t: Throwable?) =
        println("SDK E/$tag: $msg ${t?.stackTraceToString().orEmpty()}")
}
