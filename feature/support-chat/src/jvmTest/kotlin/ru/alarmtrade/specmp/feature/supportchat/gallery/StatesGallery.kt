package ru.alarmtrade.specmp.feature.supportchat.gallery

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.supportchat.domain.model.SupportChatAttachment
import ru.alarmtrade.specmp.feature.supportchat.domain.model.SupportChatMessage
import ru.alarmtrade.specmp.feature.supportchat.domain.model.SupportChatMessageStatus
import ru.alarmtrade.specmp.feature.supportchat.domain.timeline.SupportChatTimeline
import ru.alarmtrade.specmp.feature.supportchat.presentation.model.SupportChatActions
import ru.alarmtrade.specmp.feature.supportchat.presentation.model.SupportChatConnection
import ru.alarmtrade.specmp.feature.supportchat.presentation.model.SupportChatError
import ru.alarmtrade.specmp.feature.supportchat.presentation.screen.supportchat.SupportChatScreen
import ru.alarmtrade.specmp.feature.supportchat.presentation.screen.supportchat.SupportChatScreenState

/**
 * Состояния ленты чата поддержки на телефоне 412×915, в альбоме 800×360 и на desktop 1280×800, светлая и тёмная
 * тема — PNG в `feature/support-chat/build/state-gallery/support-chat/`:
 * `./gradlew :feature:support-chat:jvmTest --tests '*Gallery*'`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StatesGallery {

    private val out = File("build/state-gallery/support-chat")

    private val actions = SupportChatActions(
        onBack = {},
        onAttachFile = {},
        onAttachPhoto = {},
        onRemoveAttachment = {},
        onSend = {},
        onRetry = {},
        onDeleteFailed = {},
        onHistoryRetry = {},
        onLoadMore = {},
        onMessagesVisible = {},
        onDownloadAttachment = {},
        onOpenAttachment = {},
        onOpenTechRequest = {},
        onHideRequestHint = {},
    )

    private val online = SupportChatScreenState(connection = SupportChatConnection.Online, isRequestHintVisible = false)
    private val loading = SupportChatScreenState(history = LCEState.Loading, isRequestHintVisible = false)
    private val serverError = online.copy(history = LCEState.Error(SupportChatError.Common(ApiError.ServerError)))
    private val empty = online.copy(history = LCEState.Content(SupportChatTimeline.Empty))

    // collectSideEffect уходит в Dispatchers.Main (repeatOnLifecycle): без подмены в тесте без окна эффект роняет
    // рекомпозер, и тема из SideEffect и смена state не применяются.
    @BeforeTest
    fun setUp() {
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `01 loading skeleton`() = render("01-loading", loading)

    @Test
    fun `02 error no connection`() = render(
        "02-error-no-connection",
        online.copy(
            history = LCEState.Error(SupportChatError.Common(ApiError.NoConnection)),
            connection = SupportChatConnection.Offline,
            hasConnectionIssue = true,
        ),
    )

    @Test
    fun `03 error server`() = render("03-error-server", serverError)

    @Test
    fun `04 error history unavailable`() = render(
        "04-error-history-unavailable",
        online.copy(history = LCEState.Error(SupportChatError.HistoryUnavailable)),
    )

    @Test
    fun `05 error while retrying`() = render(
        "05-error-retrying",
        serverError,
        then = online.copy(history = LCEState.Loading),
    )

    @Test
    fun `06 empty chat`() = render("06-empty", empty)

    @Test
    fun `07 feed with messages`() = render(
        "07-feed",
        online.copy(history = LCEState.Content(SupportChatTimeline.of(messages()))),
    )

    @Test
    fun `08 landscape loading`() = render("08-land-loading", loading, width = LAND_W, height = LAND_H)

    @Test
    fun `09 landscape error`() = render("09-land-error", serverError, width = LAND_W, height = LAND_H)

    @Test
    fun `10 landscape empty`() = render("10-land-empty", empty, width = LAND_W, height = LAND_H)

    @Test
    fun `11 desktop loading`() = render("11-desk-loading", loading, width = DESK_W, height = DESK_H)

    @Test
    fun `12 desktop error`() = render("12-desk-error", serverError, width = DESK_W, height = DESK_H)

    @Test
    fun `13 desktop empty`() = render("13-desk-empty", empty, width = DESK_W, height = DESK_H)

    @Test
    fun `14 desktop feed`() = render(
        "14-desk-feed",
        online.copy(history = LCEState.Content(SupportChatTimeline.of(messages()))),
        width = DESK_W,
        height = DESK_H,
    )

    private fun render(
        name: String,
        first: SupportChatScreenState,
        then: SupportChatScreenState? = null,
        width: Int = WIDTH,
        height: Int = HEIGHT,
    ) {
        out.mkdirs()
        listOf(false, true).forEach { dark ->
            val state = mutableStateOf(first)
            val scene = ImageComposeScene(width, height, Density(1f)) {
                AppTheme(onThemeChange = {}) {
                    val isDark = LocalThemeIsDark.current
                    SideEffect { isDark.value = dark }
                    SupportChatScreen(
                        state = state,
                        sideEffect = emptyFlow(),
                        actions = actions,
                        onOpenTechRequest = {},
                    )
                }
            }
            try {
                var frame = 0

                // Без окна снимки не рассылаются сами. `delay` в эффектах (показ загрузки через 450 мс, плашка связи)
                // идёт по настоящим часам, а не по кадрам сцены: кадры — с паузой, всего 2 c.
                fun advance() = repeat(FRAMES) {
                    Thread.sleep(FRAME_NANOS / NANOS_IN_MS)
                    Snapshot.sendApplyNotifications()
                    scene.render(frame++ * FRAME_NANOS)
                }
                advance()
                if (then != null) {
                    state.value = then
                    advance()
                }
                Snapshot.sendApplyNotifications()
                val image = scene.render(frame * FRAME_NANOS)
                val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
                File(out, "$name-${if (dark) "dark" else "light"}.png").writeBytes(bytes)
            } finally {
                scene.close()
            }
        }
    }

    private fun messages(): List<SupportChatMessage> {
        val now = Clock.System.now()
        val yesterday = now - 26.hours
        return listOf(
            message(1, yesterday, mine = true, "Добрый день! Не проходит прошивка CAN-модуля на Kia Sportage V."),
            message(2, yesterday + 4.minutes, mine = false, "Здравствуйте! Пришлите, пожалуйста, лог сеанса."),
            message(
                3,
                yesterday + 6.minutes,
                mine = true,
                text = null,
                attachment = SupportChatAttachment.Document(
                    id = "doc-1",
                    name = "session-log.txt",
                    url = "https://example.invalid/log.txt",
                    mimeType = "text/plain",
                    sizeBytes = 48_213,
                ),
            ),
            message(4, now - 40.minutes, mine = false, "Посмотрели лог: обновите SDK блока до 2.0.133 и повторите."),
            message(5, now - 12.minutes, mine = true, "Обновил, прошивка прошла. Спасибо!"),
            message(6, now - 2.minutes, mine = true, "И ещё вопрос по автозапуску.", SupportChatMessageStatus.Sent),
        )
    }

    private fun message(
        id: Long,
        time: Instant,
        mine: Boolean,
        text: String?,
        status: SupportChatMessageStatus = SupportChatMessageStatus.Read,
        attachment: SupportChatAttachment? = null,
    ) = SupportChatMessage(
        id = id.toString(),
        serverId = id,
        text = text,
        attachment = attachment,
        time = time,
        isMine = mine,
        authorEmail = if (mine) null else "support@example.invalid",
        status = status,
    )

    private companion object {
        const val WIDTH = 412
        const val HEIGHT = 915
        const val LAND_W = 800
        const val LAND_H = 360
        const val DESK_W = 1280
        const val DESK_H = 800
        const val FRAMES = 20
        const val FRAME_NANOS = 100_000_000L
        const val NANOS_IN_MS = 1_000_000L
    }
}
