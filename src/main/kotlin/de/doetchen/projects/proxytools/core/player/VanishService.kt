package de.doetchen.projects.proxytools.core.player

import de.doetchen.projects.proxytools.core.CommandActor
import de.doetchen.projects.proxytools.core.Permissions
import de.doetchen.projects.proxytools.core.PlatformPlayer
import de.doetchen.projects.proxytools.core.ProxyToolsCore

internal class VanishService(private val core: ProxyToolsCore) {
    fun isHidden(player: PlatformPlayer): Boolean =
        core.playerData.isVanished(player.uniqueId) && player.hasPermission(Permissions.VANISH)

    fun canSee(viewer: CommandActor, target: PlatformPlayer): Boolean =
        !isHidden(target) || viewer.uniqueId == target.uniqueId || viewer.hasPermission(Permissions.VANISH_SEE)

    fun find(viewer: CommandActor, name: String): PlatformPlayer? =
        core.platform.findPlayer(name)?.takeIf { canSee(viewer, it) }

    fun visiblePlayers(viewer: CommandActor): List<PlatformPlayer> =
        core.platform.onlinePlayers.filter { canSee(viewer, it) }

    fun toggle(player: PlatformPlayer, hide: Boolean?): Boolean {
        val wasHidden = core.playerData.isVanished(player.uniqueId)
        val nowHidden = hide ?: !wasHidden
        if (nowHidden == wasHidden) return nowHidden
        core.playerData.setVanished(player.uniqueId, nowHidden)
        if (nowHidden) core.teamAlerts.left(player) else core.teamAlerts.joined(player)
        return nowHidden
    }

    fun remind(player: PlatformPlayer) {
        if (isHidden(player)) player.sendMessage(core.message("vanish-reminder"))
    }
}
