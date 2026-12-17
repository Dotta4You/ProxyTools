package de.doetchen.projects.proxytools.core.webhook

import java.net.HttpURLConnection
import java.net.URI

internal fun interface WebhookSender {
    fun post(url: String, json: String)
}

internal object DiscordHttpSender : WebhookSender {
    private const val TIMEOUT_MILLIS = 5_000

    override fun post(url: String, json: String) {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("User-Agent", "ProxyTools-Webhook")
            connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            check(code in 200..299) { "Discord answered with HTTP $code" }
        } finally {
            connection.disconnect()
        }
    }
}
