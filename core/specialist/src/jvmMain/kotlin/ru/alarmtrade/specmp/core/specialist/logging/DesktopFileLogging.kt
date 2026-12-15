package ru.alarmtrade.specmp.core.specialist.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import java.io.File
import ru.alarmtrade.common.logger.KmLogging
import ru.alarmtrade.common.logger.LogLevel
import ru.alarmtrade.common.logger.LogLevelController
import ru.alarmtrade.common.logger.Logger as SdkLogger
import ru.alarmtrade.common.logger.VariableLogLevel
import ru.alarmtrade.specmp.core.common.logging.FileLog
import ru.alarmtrade.specmp.core.common.logging.desktopLogDirectory

/** Журнал приложения (Kermit) и SDK (уровень debug) — в один файл каталога [desktopLogDirectory]. */
fun installDesktopFileLogging(appName: String): File {
    val log = FileLog(desktopLogDirectory(appName)).start()
    Runtime.getRuntime().addShutdownHook(Thread(log::close, "file-log-close"))
    Logger.setLogWriters(platformLogWriter(), KermitFileWriter(log))
    KmLogging.setLoggers(SdkFileLogger(log))
    Logger.withTag("DesktopFileLogging").i { "Log file: ${log.file.absolutePath}" }
    return log.file
}

private class KermitFileWriter(private val log: FileLog) : LogWriter() {
    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) =
        log.write(severity.name.take(1), tag, message, throwable)
}

private class SdkFileLogger(private val log: FileLog) :
    SdkLogger,
    LogLevelController by VariableLogLevel(LogLevel.Debug) {

    override fun verbose(tag: String, msg: String) = log.write("V", "$SDK_PREFIX$tag", msg, null)

    override fun debug(tag: String, msg: String) = log.write("D", "$SDK_PREFIX$tag", msg, null)

    override fun info(tag: String, msg: String) = log.write("I", "$SDK_PREFIX$tag", msg, null)

    override fun warn(tag: String, msg: String, t: Throwable?) = log.write("W", "$SDK_PREFIX$tag", msg, t)

    override fun error(tag: String, msg: String, t: Throwable?) = log.write("E", "$SDK_PREFIX$tag", msg, t)

    private companion object {
        const val SDK_PREFIX = "SDK:"
    }
}
