package de.doetchen.projects.proxytools.core.storage

import de.doetchen.projects.proxytools.core.config.YamlFiles
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal class YamlPlayerStorage(private val file: Path) : PlayerStorage {
    override val name = "YAML (${file.fileName})"
    override val lazy = false
    override val saveDelayMillis = 5_000L

    private val known = ConcurrentHashMap<UUID, PlayerRecord>()

    override fun loadAll(): Map<UUID, PlayerRecord> {
        known.clear()
        if (Files.exists(file)) {
            val players = YamlFiles.readOrQuarantine(file)?.get("players") as? Map<*, *> ?: return emptyMap()
            players.forEach { (key, value) ->
                val id = runCatching { UUID.fromString(key.toString()) }.getOrNull() ?: return@forEach
                val data = value as? Map<*, *> ?: return@forEach
                known[id] = readRecord(data)
            }
        }
        return known.toMap()
    }

    override fun load(id: UUID): PlayerRecord? = known[id]

    @Synchronized
    override fun save(changes: Map<UUID, PlayerRecord>) {
        changes.forEach { (id, record) -> if (record.isDefault) known.remove(id) else known[id] = record }
        val players = known.entries.associate { (id, record) -> id.toString() to writeRecord(record) }
        Files.createDirectories(file.parent)
        YamlFiles.write(file, mapOf("players" to players))
    }

    private fun readRecord(data: Map<*, *>): PlayerRecord {
        val ignored = (data["ignored"] as? Map<*, *>).orEmpty().mapNotNull { (other, name) ->
            runCatching { UUID.fromString(other.toString()) }.getOrNull()?.let { it to name.toString() }
        }.toMap()
        return PlayerRecord(
            lastServer = data["last-server"] as? String,
            messagesDisabled = data["messages-disabled"] as? Boolean ?: false,
            ignored = ignored,
            seen = (data["seen"] as? Map<*, *>)?.let(::readSeen),
            vanished = data["vanished"] as? Boolean ?: false,
        )
    }

    private fun readSeen(data: Map<*, *>): SeenInfo? {
        val name = data["name"] as? String ?: return null
        return SeenInfo(name, (data["at"] as? Number)?.toLong() ?: 0L, data["server"] as? String)
    }

    private fun writeRecord(record: PlayerRecord): Map<String, Any?> = buildMap {
        record.lastServer?.let { put("last-server", it) }
        if (record.messagesDisabled) put("messages-disabled", true)
        if (record.ignored.isNotEmpty()) put("ignored", record.ignored.entries.associate { it.key.toString() to it.value })
        if (record.vanished) put("vanished", true)
        record.seen?.let { seen ->
            put(
                "seen",
                buildMap<String, Any?> {
                    put("name", seen.name)
                    put("at", seen.lastSeen)
                    seen.server?.let { put("server", it) }
                },
            )
        }
    }
}
