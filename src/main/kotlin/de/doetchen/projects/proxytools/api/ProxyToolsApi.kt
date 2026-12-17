package de.doetchen.projects.proxytools.api

import java.util.UUID

/**
 * Entry point for other plugins. Get it with [ProxyToolsProvider.get] after ProxyTools has been enabled.
 * All methods can be called from any thread.
 */
interface ProxyToolsApi {
    fun isMaintenanceEnabled(): Boolean

    /** Enables maintenance without a timer. Returns false if it was already enabled. */
    fun enableMaintenance(reason: String?): Boolean

    /**
     * Enables maintenance for [durationMillis]. Returns false if a timer is already running.
     * @throws IllegalArgumentException if [durationMillis] is not positive
     */
    fun enableMaintenanceFor(durationMillis: Long, reason: String?): Boolean

    /** Disables maintenance. Returns false if it was already disabled. */
    fun disableMaintenance(): Boolean

    /** The epoch millis at which a running maintenance timer ends, or -1 if there is none. */
    fun getMaintenanceEndMillis(): Long

    fun isMaintenanceWhitelisted(playerId: UUID): Boolean

    /** Sends a message with &-color codes to everybody on the network, formatted like /broadcast. */
    fun broadcast(message: String)

    fun isVanished(playerId: UUID): Boolean

    /** Whether [ownerId] ignores [otherId] in private messages. */
    fun isIgnoring(ownerId: UUID, otherId: UUID): Boolean

    /** Epoch millis of the last time the player was on the network, now for online players, or -1 if unknown. */
    fun getLastSeenMillis(playerId: UUID): Long
}
