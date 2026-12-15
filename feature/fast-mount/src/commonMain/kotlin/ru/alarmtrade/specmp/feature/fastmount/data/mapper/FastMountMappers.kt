package ru.alarmtrade.specmp.feature.fastmount.data.mapper

import ru.alarmtrade.devices.domain.alarmDevice.settings.AlarmDeviceSettings
import ru.alarmtrade.devices.domain.alarmDevice.settings.isKeyBypassEnabled
import ru.alarmtrade.devices.domain.alarmDevice.settings.isSlaveEnabled
import ru.alarmtrade.devices.domain.errors.CannotExecuteByCurrentConnectionType
import ru.alarmtrade.specialist.domain.alarmDevice.information.SubsystemType
import ru.alarmtrade.specialist.domain.configuration.CarConfiguration
import ru.alarmtrade.specialist.domain.configuration.ConfigurationFileType
import ru.alarmtrade.specialist.domain.configuration.ConfigurationImage
import ru.alarmtrade.specialist.domain.configuration.ConfigurationQuestion
import ru.alarmtrade.specialist.domain.configuration.ConfigurationQuestionAnswer
import ru.alarmtrade.specialist.domain.errors.BypassLearningWasNotFinishedException
import ru.alarmtrade.specialist.domain.errors.CloneWasNotFinishedException
import ru.alarmtrade.specialist.domain.errors.FastMountSessionNotStartedException
import ru.alarmtrade.specialist.domain.errors.MountWasNotRatedException
import ru.alarmtrade.specialist.domain.errors.NoFeedbackException
import ru.alarmtrade.specialist.domain.errors.QuestionsWasNotAnsweredException
import ru.alarmtrade.specialist.domain.fastMount.StateTitle
import ru.alarmtrade.specialist.domain.fastMount.questions.FastMountQuestionTestState
import ru.alarmtrade.specialist.domain.fastMount.questions.FastMountQuestionTestStatus
import ru.alarmtrade.specmp.core.common.file.fileLabel
import ru.alarmtrade.specmp.feature.fastmount.domain.model.FastMountConfiguration
import ru.alarmtrade.specmp.feature.fastmount.domain.model.FastMountFailure
import ru.alarmtrade.specmp.feature.fastmount.domain.model.FastMountStep
import ru.alarmtrade.specmp.feature.fastmount.domain.model.MountDeviceClass
import ru.alarmtrade.specmp.feature.fastmount.domain.model.MountFile
import ru.alarmtrade.specmp.feature.fastmount.domain.model.MountFileKind
import ru.alarmtrade.specmp.feature.fastmount.domain.model.MountImage
import ru.alarmtrade.specmp.feature.fastmount.domain.model.MountQuestion
import ru.alarmtrade.specmp.feature.fastmount.domain.model.QuestionAnswer
import ru.alarmtrade.specmp.feature.fastmount.domain.model.QuestionsState

/** `null` — служебное состояние для серверного лога (`*_FINISHED`): SDK сразу переходит дальше. */
internal fun StateTitle.toStep(): FastMountStep? = when (this) {
    StateTitle.INITIAL_STATE -> FastMountStep.WRITING_SETTINGS

    StateTitle.MOUNT_START -> FastMountStep.MOUNT

    StateTitle.WAITING, StateTitle.WAITING_REBOOT -> FastMountStep.REBOOTING

    StateTitle.KEY_BYPASS_LEARNING_STARTED -> FastMountStep.KEY_BYPASS

    StateTitle.CLONE_STARTED -> FastMountStep.CLONE

    StateTitle.SLAVE_LEARNING_STARTED -> FastMountStep.SLAVE

    StateTitle.SYSTEM_CHECK_STARTED -> FastMountStep.SYSTEM_CHECK

    StateTitle.FEEDBACK -> FastMountStep.FEEDBACK

    StateTitle.FINISH_STATE -> FastMountStep.FINISH

    StateTitle.MOUNT_FINISHED,
    StateTitle.KEY_BYPASS_LEARNING_FINISHED,
    StateTitle.CLONE_FINISHED,
    StateTitle.SLAVE_LEARNING_FINISHED,
    StateTitle.SYSTEM_CHECK_FINISHED,
    -> null
}

internal fun Throwable.toFastMountFailure(): FastMountFailure? = when (this) {
    is FastMountSessionNotStartedException -> FastMountFailure.SessionLost

    is BypassLearningWasNotFinishedException -> FastMountFailure.BypassNotFinished

    is CloneWasNotFinishedException -> FastMountFailure.CloneNotFinished

    is QuestionsWasNotAnsweredException -> FastMountFailure.ChecksNotDone

    is NoFeedbackException, is MountWasNotRatedException -> FastMountFailure.FeedbackRequired

    // USB-маршрут SDK бросает NotImplementedError на Slave / проверке системы.
    is CannotExecuteByCurrentConnectionType, is NotImplementedError -> FastMountFailure.TransportNotSupported

    else -> null
}

internal fun List<SubsystemType>.toDeviceClass(): MountDeviceClass = when {
    SubsystemType.ALARM_MAIN in this -> MountDeviceClass.ALARM
    SubsystemType.MICROBOT_MAIN in this -> MountDeviceClass.MICROBOT
    else -> MountDeviceClass.OTHER
}

internal fun CarConfiguration.toDomain(): FastMountConfiguration {
    val settings = AlarmDeviceSettings(info.settings)
    val map = info.mountingManualFile
    return FastMountConfiguration(
        id = info.id,
        name = info.name,
        shortDescription = info.shortDescription,
        fullDescription = info.fullDescription,
        deviceName = info.alarmDeviceName,
        author = info.author.fullName.ifBlank { info.author.login },
        rating = info.rating,
        mountingMap = map.url.takeIf { it.isNotBlank() }?.let { MountFile(name = map.name, url = it) },
        images = images.filter { it.url.isNotBlank() }.map { it.toMountImage() },
        keyBypass = settings.hasByte { isKeyBypassEnabled() },
        slave = settings.hasByte { isSlaveEnabled() },
        questions = questions.flatMap { group -> group.questions.map { it.toDomain() } },
    )
}

internal fun ConfigurationImage.toMountImage() = MountImage(
    title = fileLabel(shortDescription, name, url),
    description = fullDescription,
    previewUrl = previewUrl.takeIf { it.isNotBlank() },
    url = url,
    kind = when (type) {
        ConfigurationFileType.IMAGE -> MountFileKind.IMAGE
        ConfigurationFileType.PDF -> MountFileKind.PDF
        ConfigurationFileType.OTHER -> MountFileKind.OTHER
    },
)

/** Флаг из байтов настроек; короткий массив (битая конфигурация) — `false`, как будто опции нет. */
private inline fun AlarmDeviceSettings.hasByte(flag: AlarmDeviceSettings.() -> Boolean): Boolean = try {
    flag()
} catch (ignored: IndexOutOfBoundsException) {
    false
}

internal fun ConfigurationQuestion.toDomain(): MountQuestion = MountQuestion(
    id = id,
    group = listOf(groupName, subGroupName).filter { it.isNotBlank() }.joinToString(" · "),
    task = algorithmDescription,
    expected = resultDescription,
    automatic = isAutomatic,
    answers = answers.map { it.toDomain() },
)

internal fun ConfigurationQuestionAnswer.toDomain(): QuestionAnswer = QuestionAnswer(text = answer, value = value)

internal fun QuestionAnswer.toSdk(): ConfigurationQuestionAnswer =
    ConfigurationQuestionAnswer(answer = text, value = value)

/** Пустой тест SDK отдаёт `COMPLETED` с `ConfigurationQuestion.Empty` — у нас это `current = null`. */
internal fun FastMountQuestionTestState.toDomain(): QuestionsState {
    val question = currentQuestion.takeIf { it != ConfigurationQuestion.Empty }?.toDomain()
    return QuestionsState(current = question, completed = status == FastMountQuestionTestStatus.COMPLETED)
}
