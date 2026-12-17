package de.doetchen.projects.proxytools.core.storage

import java.util.UUID

internal class SeenInfo(val name: String, val lastSeen: Long, val server: String?)

internal class PlayerRecord(
    val lastServer: String?,
    val messagesDisabled: Boolean,
    val ignored: Map<UUID, String>,
    val seen: SeenInfo? = null,
    val vanished: Boolean = false,
) {
    val isDefault: Boolean
        get() = lastServer == null && !messagesDisabled && ignored.isEmpty() && seen == null && !vanished
}

internal class StoredPlayer(val id: UUID, val record: PlayerRecord)

internal interface PlayerStorage {
    val name: String
    val lazy: Boolean
    val saveDelayMillis: Long

    fun loadAll(): Map<UUID, PlayerRecord>

    fun load(id: UUID): PlayerRecord?

    fun findByName(name: String): StoredPlayer? = null

    fun save(changes: Map<UUID, PlayerRecord>)

    fun close() {}
}
