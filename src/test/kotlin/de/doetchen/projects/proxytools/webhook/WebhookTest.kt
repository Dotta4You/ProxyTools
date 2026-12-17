package de.doetchen.projects.proxytools.webhook

import de.doetchen.projects.proxytools.core.config.ConfigValidator
import de.doetchen.projects.proxytools.core.webhook.WebhookUrl
import de.doetchen.projects.proxytools.testing.CoreTestBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class WebhookTest : CoreTestBase() {
    private val url = "https://discord.com/api/webhooks/123/abc"
    private val config = "discord-webhook:\n  enabled: true\n  url: '$url'\n  username: 'My \"Proxy\"'\n"

    @Test
    fun `only discord webhook links are accepted`() {
        assertTrue(WebhookUrl.isValid(url))
        assertTrue(WebhookUrl.isValid("https://ptb.discord.com/api/webhooks/1/x"))
        assertTrue(WebhookUrl.isValid("https://discordapp.com/api/webhooks/1/x"))
        assertFalse(WebhookUrl.isValid("http://discord.com/api/webhooks/1/x"))
        assertFalse(WebhookUrl.isValid("https://evil.example.com/api/webhooks/1/x"))
        assertFalse(WebhookUrl.isValid("https://notdiscord.com/api/webhooks/1/x"))
        assertFalse(WebhookUrl.isValid("https://discord.com/other"))
        assertFalse(WebhookUrl.isValid(""))
    }

    @Test
    fun `nothing is posted while the webhook is off or its link is invalid`() {
        val off = core()
        off.maintenance.setEnabled(true)
        platform.advance(0)

        val invalid = core("discord-webhook:\n  enabled: true\n  url: 'https://example.com/hook'\n")
        invalid.maintenance.setEnabled(false)
        invalid.maintenance.setEnabled(true)
        platform.advance(0)

        assertTrue(webhookPosts.isEmpty())
        assertTrue(ConfigValidator.check(invalid.config).any { it.contains("discord-webhook.url") })
    }

    @Test
    fun `maintenance changes are posted as escaped json without mentions`() {
        val core = core(config)

        core.maintenance.setEnabled(true, "Update \"v2\"\nline @everyone")
        platform.advance(0)

        val (target, json) = webhookPosts.single()
        assertEquals(url, target)
        assertTrue(json.contains("\"username\":\"My \\\"Proxy\\\"\""), json)
        assertTrue(json.contains("Reason: Update \\\"v2\\\"\\nline @everyone"), json)
        assertTrue(json.contains("\"allowed_mentions\":{\"parse\":[]}"))
        assertFalse(json.contains("§"))
    }

    @Test
    fun `timers, schedules and the end of maintenance are posted too`() {
        val core = core(config)

        core.maintenance.scheduleStart(60_000, 120_000)
        core.maintenance.cancelSchedule()
        core.maintenance.enableFor(30_000)
        platform.advance(30_000)
        platform.advance(0)

        val messages = webhookPosts.map { it.second }
        assertEquals(4, messages.size, messages.toString())
        assertTrue(messages[0].contains("scheduled") && messages[0].contains("1m") && messages[0].contains("2m"))
        assertTrue(messages[1].contains("cancelled"))
        assertTrue(messages[2].contains("enabled") && messages[2].contains("30s"))
        assertTrue(messages[3].contains("timer ended"))
    }

    @Test
    fun `events that are not listed are skipped`() {
        val core = core("$config  events: [update]\n")

        core.maintenance.setEnabled(true)
        platform.advance(0)
        assertTrue(webhookPosts.isEmpty())

        latestTag = "v99.0"
        core.updates.checkNow { }
        platform.advance(0)
        platform.advance(0)
        assertTrue(webhookPosts.single().second.contains("v99.0"))
    }

    @Test
    fun `a failing webhook never breaks maintenance and is logged only once a minute`() {
        webhookFailure = "Discord answered with HTTP 500"
        val core = core(config)

        core.maintenance.setEnabled(true)
        core.maintenance.setEnabled(false)
        platform.advance(0)

        assertFalse(core.maintenance.enabled)
        assertEquals(1, platform.warnings.count { it.contains("Discord webhook") })
        assertTrue(platform.warnings.none { it.contains(url) }, "the secret link must not be logged")

        platform.advance(60_000)
        core.maintenance.setEnabled(true)
        platform.advance(0)
        assertEquals(2, platform.warnings.count { it.contains("Discord webhook") })
    }
}
