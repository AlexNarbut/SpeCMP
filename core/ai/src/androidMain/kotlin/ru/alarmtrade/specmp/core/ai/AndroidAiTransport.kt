package ru.alarmtrade.specmp.core.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.MGF1ParameterSpec
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import kotlinx.coroutines.CoroutineDispatcher

private const val KEYSTORE = "AndroidKeyStore"
private const val ALIAS = "specmp.debug.external-ai"
private const val TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"
private const val KEY_BITS = 2048

class AndroidAiTransport(context: Context, io: CoroutineDispatcher) : AiTransport {
    private val app = context.applicationContext
    private val keys = DebugAiKey(app.noBackupFilesDir)
    private val gateway = GatewayTransport(io, keys::read) { app.assets.open("GigaEdge/pandora.pem") }

    fun preparePairing() {
        if ("pandora.pem" in app.assets.list("GigaEdge").orEmpty()) keys.prepare()
    }

    override suspend fun post(body: String): AiHttpReply = gateway.post(body)
}

private class DebugAiKey(directory: File) {
    private val publicKey = File(directory, "voice-ai.pub")
    private val encrypted = File(directory, "voice-ai.key")

    @Synchronized
    fun prepare() {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        if (!store.containsAlias(ALIAS)) generate()
        val encoded = store.getCertificate(ALIAS).publicKey.encoded
        if (!publicKey.isFile || !publicKey.readBytes().contentEquals(encoded)) {
            val temporary = File(publicKey.parentFile, "voice-ai.tmp")
            temporary.writeBytes(encoded)
            check(temporary.renameTo(publicKey))
        }
    }

    @Synchronized
    fun read(): String? = try {
        if (encrypted.isFile) decrypt() else null
    } catch (ignored: GeneralSecurityException) {
        null
    }

    private fun decrypt(): String {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT)
        cipher.init(Cipher.DECRYPT_MODE, store.getKey(ALIAS, null), spec)
        return cipher.doFinal(encrypted.readBytes()).decodeToString()
    }

    private fun generate() {
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(KEY_BITS)
            .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
            .build()
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, KEYSTORE).run {
            initialize(spec)
            generateKeyPair()
        }
    }
}
