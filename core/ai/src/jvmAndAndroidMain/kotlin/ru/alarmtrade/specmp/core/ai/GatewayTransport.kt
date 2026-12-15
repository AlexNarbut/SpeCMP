package ru.alarmtrade.specmp.core.ai

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import java.io.IOException
import java.io.InputStream
import java.net.UnknownHostException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal class GatewayTransport(
    private val io: CoroutineDispatcher,
    private val tokenSource: () -> String?,
    private val certificate: () -> InputStream,
) : AiTransport {
    override suspend fun post(body: String): AiHttpReply = withContext(io) {
        try {
            val token = tokenSource()?.trim()?.takeIf { it.isNotBlank() && it.none(Char::isISOControl) }
                ?: return@withContext AiHttpReply(ACCESS_DENIED, "")
            client().use { client ->
                val response = client.post(URL) {
                    bearerAuth(token)
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
                AiHttpReply(response.status.value, response.bodyAsText())
            }
        } catch (ignored: UnknownHostException) {
            AiHttpReply(DNS_ERROR, "")
        } catch (ignored: SSLException) {
            AiHttpReply(TLS_ERROR, "")
        } catch (ignored: GeneralSecurityException) {
            AiHttpReply(TLS_ERROR, "")
        } catch (ignored: IOException) {
            AiHttpReply(0, "")
        }
    }

    private fun client(): HttpClient {
        val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        val store = KeyStore.getInstance(KeyStore.getDefaultType())
        store.load(null)
        val ca = certificate().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }
        store.setCertificateEntry("pandora", ca)
        trust.init(store)
        val context = SSLContext.getInstance("TLS")
        context.init(null, trust.trustManagers, null)
        return HttpClient(OkHttp) {
            followRedirects = false
            install(HttpTimeout) { requestTimeoutMillis = TIMEOUT_MS }
            engine {
                config {
                    followRedirects(false)
                    followSslRedirects(false)
                    sslSocketFactory(
                        context.socketFactory,
                        trust.trustManagers.filterIsInstance<X509TrustManager>().single(),
                    )
                }
            }
        }
    }

    private companion object {
        const val URL = "https://ai.pandora.pri/litellm/v1/chat/completions"
        const val TIMEOUT_MS = 30_000L
        const val ACCESS_DENIED = 401
        const val DNS_ERROR = -1003
        const val TLS_ERROR = -1200
    }
}
