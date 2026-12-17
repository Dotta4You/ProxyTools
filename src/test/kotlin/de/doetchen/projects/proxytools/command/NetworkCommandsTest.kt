package de.doetchen.projects.proxytools.command

import de.doetchen.projects.proxytools.core.Permissions
import de.doetchen.projects.proxytools.testing.CoreTestBase
import de.doetchen.projects.proxytools.testing.run
import de.doetchen.projects.proxytools.testing.suggest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class NetworkCommandsTest : CoreTestBase() {
    private val hour = 3_600_000L

    @Test
    fun `find shows the server of an online player and needs the permission`() {
        val core = core()
        val staff = chatter("Staff", setOf(Permissions.FIND))
        chatter("Alex", server = "survival")

        core.run(staff.actor, "find alex")
        assertEquals("§8[§bProxyTools§8] §7§fAlex §7is on §fsurvival§7.", staff.actor.messages.single())

        core.run(staff.actor, "find Nobody")
        assertTrue(staff.actor.messages.last().contains("not online"))
        core.run(staff.actor, "find")
        assertTrue(staff.actor.messages.last().contains("/find"))

        val plain = chatter("Plain")
        core.run(plain.actor, "find Alex")
        assertTrue(plain.actor.messages.single().contains("permission"))
    }

    @Test
    fun `seen tells how long an online player is here and how long an offline player is gone`() {
        val core = core()
        val staff = chatter("Staff", setOf(Permissions.SEEN))
        val alex = chatter("Alex", server = "survival")

        core.playerJoined(alex.player)
        platform.advance(2 * hour)
        core.run(staff.actor, "seen Alex")
        assertTrue(staff.actor.messages.last().contains("online") && staff.actor.messages.last().contains("2h"))

        core.playerLeft(alex.player)
        platform.players -= alex.player
        platform.advance(hour / 2)
        core.run(staff.actor, "seen alex")
        val offline = staff.actor.messages.last()
        assertTrue(offline.contains("offline") && offline.contains("30m") && offline.contains("survival"), offline)

        core.run(staff.actor, "seen Ghost")
        assertTrue(staff.actor.messages.last().contains("never been"))
    }

    @Test
    fun `seen knows offline players after a restart and can be switched off`() {
        val first = core()
        val alex = chatter("Alex")
        first.playerJoined(alex.player)
        first.playerLeft(alex.player)
        platform.players -= alex.player
        first.shutdown()

        val staff = chatter("Staff", setOf(Permissions.SEEN))
        val second = core()
        second.run(staff.actor, "seen ALEX")
        assertTrue(staff.actor.messages.single().contains("offline"))

        Files.writeString(folder.resolve("config.yml"), "seen:\n  enabled: false\n")
        second.reload()
        second.run(staff.actor, "seen Alex")
        assertTrue(staff.actor.messages.last().contains("disabled"))
    }

    @Test
    fun `send moves a player, a whole server or everybody and reports how many moved`() {
        val core = core()
        platform.servers += "survival"
        val staff = chatter("Staff", setOf(Permissions.SEND))
        val one = chatter("One", server = "survival")
        val two = chatter("Two", server = "survival")
        val three = chatter("Three")

        core.run(staff.actor, "send One lobby")
        assertEquals("lobby", one.player.redirectedTo)
        assertTrue(one.player.received.single().contains("lobby"))
        assertTrue(staff.actor.messages.last().contains("1"))

        core.run(staff.actor, "send server:survival lobby")
        assertEquals("lobby", two.player.redirectedTo)

        core.run(staff.actor, "send all survival")
        assertEquals("survival", three.player.redirectedTo)
        assertEquals("survival", staff.player.redirectedTo)

        core.run(staff.actor, "send current lobby")
        assertTrue(staff.actor.messages.last().contains("Nobody"), "everybody on the lobby is already there")
    }

    @Test
    fun `send rejects unknown servers and players, empty results and missing permission`() {
        val core = core()
        val staff = chatter("Staff", setOf(Permissions.SEND))
        val target = chatter("Target")

        core.run(staff.actor, "send Target nowhere")
        assertTrue(staff.actor.messages.last().contains("does not exist"))
        core.run(staff.actor, "send Ghost lobby")
        assertTrue(staff.actor.messages.last().contains("not online"))
        core.run(staff.actor, "send Target LOBBY")
        assertTrue(staff.actor.messages.last().contains("Nobody"), "the player is already there")
        assertNull(target.player.redirectedTo)
        core.run(staff.actor, "send Target")
        assertTrue(staff.actor.messages.last().contains("/send"))

        core.run(target.actor, "send Target lobby")
        assertTrue(target.actor.messages.single().contains("permission"))
    }

    @Test
    fun `glist shows counts, names per server and ignores unknown servers`() {
        val core = core()
        platform.servers += "survival"
        val staff = chatter("Staff", setOf(Permissions.LIST))
        chatter("Bea", server = "survival")
        chatter("Al", server = "survival")

        core.run(staff.actor, "glist")
        val counts = staff.actor.messages.joinToString("\n")
        assertTrue(counts.contains("lobby") && counts.contains("survival") && counts.contains("Players online"))
        assertTrue(!counts.contains("Bea"))

        staff.actor.messages.clear()
        core.run(staff.actor, "glist survival")
        assertTrue(staff.actor.messages.first().contains("Al, Bea"))

        staff.actor.messages.clear()
        core.run(staff.actor, "glist all")
        assertTrue(staff.actor.messages.any { it.contains("Staff") } && staff.actor.messages.any { it.contains("Al, Bea") })

        core.run(staff.actor, "glist nowhere")
        assertTrue(staff.actor.messages.last().contains("does not exist"))
    }

    @Test
    fun `tab completion offers players and servers only to those who may use the command`() {
        val core = core()
        val staff = chatter("Staff", setOf(Permissions.SEND, Permissions.LIST, Permissions.VANISH))
        chatter("Alex")
        val plain = chatter("Plain")

        assertTrue(core.suggest(staff.actor, "send ").containsAll(listOf("all", "current", "Alex", "server:lobby")))
        assertEquals(listOf("lobby"), core.suggest(staff.actor, "send Alex l"))
        assertEquals(listOf("all", "lobby"), core.suggest(staff.actor, "glist "))
        assertEquals(listOf("on", "off"), core.suggest(staff.actor, "pvanish "))
        assertTrue(core.suggest(plain.actor, "send ").isEmpty())
        assertEquals(listOf("Alex"), core.suggest(staff.actor, "find al"))
    }
}
