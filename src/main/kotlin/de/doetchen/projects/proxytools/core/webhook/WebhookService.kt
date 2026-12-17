package de.doetchen.projects.proxytools.core.webhook

import de.doetchen.projects.proxytools.core.ProxyToolsCore
import de.doetchen.projects.proxytools.core.WarnThrottle
import de.doetchen.projects.proxytools.core.text.Text
import java.net.URI

internal enum class WebhookEvent(val configName: String) {
    MAINTENANCE("maintenance"),
    UPDATE("update"),
}

internal object WebhookUrl {
    private val HOSTS = setOf("discord.com", "discordapp.com")

    fun isValid(raw: String): Boolean {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        val knownHost = HOSTS.any { host == it || host.endsWith(".$it") }
        return uri.scheme == "https" && knownHost && uri.path.orEmpty().startsWith("/api/webhooks/")
    }
}

internal class WebhookService(private val core: ProxyToolsCore, private val sender: WebhookSender) {
    private val warnings = WarnThrottle(WARNING_INTERVAL_MILLIS, core.platform::now, core.platform::warn)

    val enabled: Boolean get() = core.config.boolean("discord-webhook.enabled")

    fun send(event: WebhookEvent, messageKey: String, vararg placeholders: Pair<String, String>) {
        if (!enabled || !subscribed(event)) return
        val url = core.config.string("discord-webhook.url").trim()
        if (!WebhookUrl.isValid(url)) return
        val content = Text.strip(core.message(messageKey, *placeholders)).take(MAX_CONTENT_LENGTH)
        val payload = payload(core.config.string("discord-webhook.username", DEFAULT_USERNAME).ifBlank { DEFAULT_USERNAME }, content)
        core.platform.runLater(0) { deliver(url, payload) }
    }

    fun reasonText(reason: String?): String =
        reason?.let { " " + Text.strip(core.message("webhook-reason", "reason" to it)) }.orEmpty()

    private fun subscribed(event: WebhookEvent) =
        core.config.stringList("discord-webhook.events").any { it.equals(event.configName, ignoreCase = true) }

    private fun deliver(url: String, payload: String) {
        try {
            sender.post(url, payload)
        } catch (e: Exception) {
            warnings.warn("Could not post to the Discord webhook: ${e.message}")
        }
    }

    private fun payload(username: String, content: String) =
        """{"username":${quote(username)},"content":${quote(content)},"allowed_mentions":{"parse":[]}}"""

    private fun quote(text: String): String = buildString {
        append('"')
        for (char in text) {
            when {
                char == '"' -> append("\\\"")
                char == '\\' -> append("\\\\")
                char == '\n' -> append("\\n")
                char < ' ' -> append("\\u%04x".format(char.code))
                else -> append(char)
            }
        }
        append('"')
    }

    private companion object {
        const val DEFAULT_USERNAME = "ProxyTools"
        const val MAX_CONTENT_LENGTH = 1900
        const val WARNING_INTERVAL_MILLIS = 60_000L
    }
}
