package de.doetchen.projects.proxytools.core

import de.doetchen.projects.proxytools.api.ProxyToolsApi
import de.doetchen.projects.proxytools.core.maintenance.TimerResult
import de.doetchen.projects.proxytools.core.maintenance.ToggleResult
import java.util.UUID

internal class CoreApi(private val core: ProxyToolsCore) : ProxyToolsApi {
    override fun isMaintenanceEnabled(): Boolean = core.maintenance.enabled

    override fun enableMaintenance(reason: String?): Boolean =
        core.maintenance.setEnabled(true, reason?.ifBlank { null }) is ToggleResult.Changed

    override fun enableMaintenanceFor(durationMillis: Long, reason: String?): Boolean =
        core.maintenance.enableFor(durationMillis, reason?.ifBlank { null }) is TimerResult.Started

    override fun disableMaintenance(): Boolean = core.maintenance.setEnabled(false) is ToggleResult.Changed

    override fun getMaintenanceEndMillis(): Long = core.store.maintenanceUntil?.takeIf { core.maintenance.enabled } ?: -1

    override fun isMaintenanceWhitelisted(playerId: UUID): Boolean = core.store.isWhitelisted(playerId)

    override fun broadcast(message: String) = core.broadcast(core.message("broadcast", "message" to message))

    override fun isVanished(playerId: UUID): Boolean = core.platform.findPlayer(playerId)?.let(core.vanish::isHidden) == true

    override fun isIgnoring(ownerId: UUID, otherId: UUID): Boolean = core.playerData.isIgnoring(ownerId, otherId)

    override fun getLastSeenMillis(playerId: UUID): Long {
        val visibleOnline = core.platform.findPlayer(playerId)?.takeUnless(core.vanish::isHidden)
        return if (visibleOnline != null) core.platform.now() else core.playerData.seen(playerId)?.lastSeen ?: -1
    }
}
