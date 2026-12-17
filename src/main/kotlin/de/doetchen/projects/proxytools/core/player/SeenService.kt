package de.doetchen.projects.proxytools.core.player

import de.doetchen.projects.proxytools.core.CommandActor
import de.doetchen.projects.proxytools.core.PlatformPlayer
import de.doetchen.projects.proxytools.core.ProxyToolsCore
import de.doetchen.projects.proxytools.core.storage.SeenInfo

internal sealed class SeenResult {
    data class Online(val name: String, val server: String?, val onlineSeconds: Long) : SeenResult()
    data class Offline(val name: String, val server: String?, val absentSeconds: Long) : SeenResult()
    data object Unknown : SeenResult()
}

internal class SeenService(private val core: ProxyToolsCore) {
    val enabled: Boolean get() = core.config.boolean("seen.enabled", true)

    fun joined(player: PlatformPlayer): Boolean = enabled && record(player)

    fun left(player: PlatformPlayer) {
        if (enabled) record(player)
    }

    fun lookup(viewer: CommandActor, name: String): SeenResult {
        core.vanish.find(viewer, name)?.let { online ->
            val joinedAt = core.playerData.seen(online.uniqueId)?.lastSeen
            return SeenResult.Online(online.name, online.serverName, secondsSince(joinedAt))
        }
        val known = core.playerData.findByName(name) ?: return SeenResult.Unknown
        return SeenResult.Offline(known.seen.name, known.seen.server, secondsSince(known.seen.lastSeen))
    }

    private fun record(player: PlatformPlayer): Boolean {
        val server = player.serverName ?: core.playerData.seen(player.uniqueId)?.server
        return core.playerData.recordSeen(player.uniqueId, SeenInfo(player.name, core.platform.now(), server))
    }

    private fun secondsSince(millis: Long?): Long =
        if (millis == null) 0 else ((core.platform.now() - millis) / 1000).coerceAtLeast(0)
}
