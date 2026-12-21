package de.doetchen.projects.proxytools.player

import de.doetchen.projects.proxytools.core.config.ConfigValidator
import de.doetchen.projects.proxytools.testing.CoreTestBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class WelcomeTest : CoreTestBase() {
    private val welcomeConfig = """
        welcome:
          enabled: true
          delay-seconds: 2
          join:
            message: ['&aBack %player% (%online%)']
            title: 'Hi %player%'
            subtitle: ''
            actionbar: 'bar'
          first-join:
            title: 'First %player%'
    """.trimIndent() + "\n"

    @Test
    fun `a returning player gets message, title and action bar after the delay`() {
        val core = core(welcomeConfig)
        val alex = chatter("Alex")
        core.seen.joined(alex.player)

        core.playerJoined(alex.player)
        assertTrue(alex.player.received.isEmpty(), "nothing is sent before the delay is over")
        platform.advance(2_000)

        assertEquals(listOf("§aBack Alex (1)"), alex.player.received)
        assertEquals(listOf("Hi Alex" to ""), alex.player.titles)
        assertEquals(listOf("bar"), alex.player.actionBars)
    }

    @Test
    fun `a new player gets the first-join content instead`() {
        val core = core(welcomeConfig)
        val alex = chatter("Alex")

        core.playerJoined(alex.player)
        platform.advance(2_000)

        assertEquals(listOf("First Alex" to ""), alex.player.titles)
        assertTrue(alex.player.received.isEmpty())
        assertTrue(alex.player.actionBars.isEmpty())
    }

    @Test
    fun `first join falls back to the join content, players that left get nothing and it is off by default`() {
        val core = core("welcome:\n  enabled: true\n  delay-seconds: 0\n  join:\n    message: ['hello']\n  first-join:\n    title: ''\n")
        val alex = chatter("Alex")
        core.playerJoined(alex.player)
        platform.advance(0)
        assertEquals(listOf("hello"), alex.player.received)

        val gone = chatter("Gone")
        core.playerJoined(gone.player)
        platform.players -= gone.player
        platform.advance(0)
        assertTrue(gone.player.received.isEmpty())

        val off = core("welcome:\n  enabled: false\n")
        val quiet = chatter("Quiet")
        off.playerJoined(quiet.player)
        platform.advance(5_000)
        assertTrue(quiet.player.received.isEmpty() && quiet.player.titles.isEmpty())
    }

    @Test
    fun `invalid welcome numbers are reported`() {
        val core = core("welcome:\n  delay-seconds: -1\n  timing:\n    stay: abc\n")
        val problems = ConfigValidator.check(core.config).joinToString("\n")
        assertTrue(problems.contains("welcome.delay-seconds") && problems.contains("welcome.timing.stay"))
    }
}
