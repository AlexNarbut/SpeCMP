package ru.alarmtrade.specmp.core.ai

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher

private const val SERVICE = "ai.pandora.pri.litellm"

fun desktopAiTransport(io: CoroutineDispatcher): AiTransport = GatewayTransport(
    io = io,
    tokenSource = {
        if (System.getProperty("os.name").startsWith("Mac")) {
            macKey()
        } else {
            System.getenv("VOICE_LLM_API_KEY")
        }
    },
    certificate = {
        val pem = System.getenv("VOICE_LLM_CA_FILE")?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File(System.getProperty("user.home"), ".codex/pandora-ca.pem")
        pem.inputStream()
    },
)

private fun macKey(): String? = try {
    val reader = ProcessBuilder(
        "/usr/bin/security",
        "find-generic-password",
        "-a",
        "codex",
        "-s",
        SERVICE,
        "-w",
    ).redirectError(ProcessBuilder.Redirect.DISCARD).start()
    val key = reader.inputStream.bufferedReader().use { it.readText().trim() }
    key.takeIf { reader.waitFor() == 0 && it.isNotBlank() }
} catch (_: IOException) {
    null
}
