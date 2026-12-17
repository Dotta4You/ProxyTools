package de.doetchen.projects.proxytools.api

import de.doetchen.projects.proxytools.core.Permissions
import de.doetchen.projects.proxytools.testing.CoreTestBase
import de.doetchen.projects.proxytools.testing.run
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ApiTest : CoreTestBase() {
    @Test
    fun `the api is available while ProxyTools is enabled and gone after shutdown`() {
        val core = core()
        assertTrue(ProxyToolsProvider.isLoaded())
        ProxyToolsProvider.get()

        core.shutdown()

        assertFalse(ProxyToolsProvider.isLoaded())
        assertFailsWith<IllegalStateException> { ProxyToolsProvider.get() }
    }

    @Test
    fun `an older instance cannot remove a newer registration`() {
        val old = core()
        val current = core()

        old.shutdown()

        assertTrue(ProxyToolsProvider.isLoaded())
        current.shutdown()
        assertFalse(ProxyToolsProvider.isLoaded())
    }

    @Test
    fun `maintenance can be controlled and read through the api`() {
        core()
        val api = ProxyToolsProvider.get()

        assertFalse(api.isMaintenanceEnabled())
        assertEquals(-1, api.getMaintenanceEndMillis())
        assertTrue(api.enableMaintenance("  "))
        assertFalse(api.enableMaintenance(null))
        assertTrue(api.disableMaintenance())
        assertFalse(api.disableMaintenance())

        assertTrue(api.enableMaintenanceFor(60_000, "reason"))
        assertTrue(api.isMaintenanceEnabled())
        assertEquals(60_000, api.getMaintenanceEndMillis())
        assertFalse(api.enableMaintenanceFor(1_000, null))
        assertFailsWith<IllegalArgumentException> { api.enableMaintenanceFor(0, null) }
        assertFalse(api.isMaintenanceWhitelisted(UUID.randomUUID()))
    }

    @Test
    fun `broadcasts, ignores, vanish and last seen are exposed`() {
        val core = core()
        val api = ProxyToolsProvider.get()
        val staff = chatter("Staff", setOf(Permissions.VANISH))
        val other = chatter("Other")

        api.broadcast("&eHello")
        assertTrue(other.player.received.single().contains("Hello"))

        core.playerData.ignore(other.player.uniqueId, staff.player.uniqueId, "Staff")
        assertTrue(api.isIgnoring(other.player.uniqueId, staff.player.uniqueId))
        assertFalse(api.isIgnoring(staff.player.uniqueId, other.player.uniqueId))

        core.playerJoined(staff.player)
        platform.advance(1_000)
        assertEquals(1_000, api.getLastSeenMillis(staff.player.uniqueId))

        core.run(staff.actor, "pvanish on")
        assertTrue(api.isVanished(staff.player.uniqueId))
        assertEquals(0, api.getLastSeenMillis(staff.player.uniqueId), "a hidden player does not look online")
        assertEquals(-1, api.getLastSeenMillis(UUID.randomUUID()))
    }
}
