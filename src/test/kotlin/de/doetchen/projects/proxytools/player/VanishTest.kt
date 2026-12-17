package de.doetchen.projects.proxytools.player

import de.doetchen.projects.proxytools.core.Permissions
import de.doetchen.projects.proxytools.testing.CoreTestBase
import de.doetchen.projects.proxytools.testing.run
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class VanishTest : CoreTestBase() {
    private val staffPermissions = setOf(Permissions.VANISH, Permissions.TEAMCHAT, Permissions.FIND, Permissions.LIST, Permissions.SEEN)

    @Test
    fun `a hidden player disappears from find, glist, seen and messages for normal players`() {
        val core = core()
        val hidden = chatter("Hidden", staffPermissions)
        val viewer = chatter("Viewer", setOf(Permissions.FIND, Permissions.LIST, Permissions.SEEN))
        val inspector = chatter("Inspector", setOf(Permissions.FIND, Permissions.LIST, Permissions.VANISH_SEE))

        core.run(hidden.actor, "pvanish on")
        assertTrue(hidden.actor.messages.last().contains("hidden"))

        core.run(viewer.actor, "find Hidden")
        assertTrue(viewer.actor.messages.last().contains("not online"))
        viewer.actor.messages.clear()
        core.run(viewer.actor, "glist all")
        assertFalse(viewer.actor.messages.any { it.contains("Hidden") })
        core.run(viewer.actor, "msg Hidden hi")
        assertTrue(viewer.actor.messages.last().contains("not online"))
        assertTrue(hidden.player.received.none { it.contains("hi") })

        core.run(inspector.actor, "find Hidden")
        assertTrue(inspector.actor.messages.last().contains("lobby"))
        core.run(hidden.actor, "find Hidden")
        assertTrue(hidden.actor.messages.last().contains("lobby"), "a hidden player still sees themself")
    }

    @Test
    fun `seen shows a hidden player as offline to normal players`() {
        val core = core()
        val hidden = chatter("Hidden", staffPermissions)
        val viewer = chatter("Viewer", setOf(Permissions.SEEN))
        core.playerJoined(hidden.player)
        core.run(hidden.actor, "pvanish on")

        core.run(viewer.actor, "seen Hidden")

        assertTrue(viewer.actor.messages.last().contains("offline"))
    }

    @Test
    fun `team members are told when a hidden team member leaves and returns, and not when they join hidden`() {
        val core = core()
        val lead = chatter("Lead", setOf(Permissions.TEAMCHAT))
        val staff = chatter("Staff", staffPermissions)
        core.teamAlerts.joined(staff.player)
        assertEquals(1, lead.player.received.size)

        core.run(staff.actor, "pvanish on")
        assertEquals(2, lead.player.received.size)
        assertTrue(lead.player.received.last().contains("Staff"), "hiding looks like leaving to the team")
        core.run(staff.actor, "pvanish on")
        assertEquals(2, lead.player.received.size, "hiding twice changes nothing")

        core.run(staff.actor, "pvanish off")
        assertEquals(3, lead.player.received.size)
        assertTrue(lead.player.received.last().contains("+"))
    }

    @Test
    fun `the hidden state survives a restart, is announced silently and reminds the player`() {
        val first = core()
        val staff = chatter("Staff", staffPermissions)
        first.run(staff.actor, "pvanish")
        platform.advance(5_000)
        first.shutdown()
        platform.players.clear()

        val lead = chatter("Lead", setOf(Permissions.TEAMCHAT))
        val second = core()
        val returning = staff.player
        platform.players += returning
        second.teamAlerts.joined(returning)
        second.playerJoined(returning)

        assertTrue(lead.player.received.isEmpty(), "no join alert for a hidden player")
        assertTrue(returning.received.last().contains("still hidden"))
        second.playerLeft(returning)
        assertTrue(lead.player.received.isEmpty(), "and no leave alert either")
    }

    @Test
    fun `losing the permission makes a player visible again and plain players cannot hide`() {
        val core = core()
        val former = chatter("Former", setOf(Permissions.VANISH))
        core.run(former.actor, "pvanish on")
        assertTrue(core.vanish.isHidden(former.player))

        val demoted = chatter("Demoted").also { core.playerData.setVanished(it.player.uniqueId, true) }
        assertFalse(core.vanish.isHidden(demoted.player))

        core.run(demoted.actor, "pvanish on")
        assertTrue(demoted.actor.messages.single().contains("permission"))
    }
}
