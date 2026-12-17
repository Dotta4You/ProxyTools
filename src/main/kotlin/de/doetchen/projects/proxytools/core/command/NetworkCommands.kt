package de.doetchen.projects.proxytools.core.command

import de.doetchen.projects.proxytools.core.CommandActor
import de.doetchen.projects.proxytools.core.Permissions
import de.doetchen.projects.proxytools.core.PlatformPlayer
import de.doetchen.projects.proxytools.core.ProxyToolsCore
import de.doetchen.projects.proxytools.core.player.SeenResult
import de.doetchen.projects.proxytools.core.text.DurationText

internal fun List<String>.startingWith(prefix: String): List<String> = filter { it.startsWith(prefix, ignoreCase = true) }

internal class NetworkCommands(private val core: ProxyToolsCore) {
    fun find(actor: CommandActor, args: List<String>) {
        if (!actor.hasPermission(Permissions.FIND)) return core.reply(actor, "no-permission")
        val name = args.firstOrNull() ?: return core.reply(actor, "usage-find")
        val target = core.vanish.find(actor, name) ?: return core.reply(actor, "player-not-found", "player" to name)
        core.reply(actor, "find-found", "player" to target.name, "server" to (target.serverName ?: "-"))
    }

    fun seen(actor: CommandActor, args: List<String>) {
        if (!actor.hasPermission(Permissions.SEEN)) return core.reply(actor, "no-permission")
        if (!core.seen.enabled) return core.reply(actor, "seen-disabled")
        val name = args.firstOrNull() ?: return core.reply(actor, "usage-seen")
        when (val result = core.seen.lookup(actor, name)) {
            is SeenResult.Online -> core.reply(
                actor,
                "seen-online",
                "player" to result.name,
                "server" to (result.server ?: "-"),
                "time" to DurationText.format(result.onlineSeconds),
            )
            is SeenResult.Offline -> core.reply(
                actor,
                "seen-offline",
                "player" to result.name,
                "time" to DurationText.format(result.absentSeconds),
                "server" to result.server?.let { core.message("seen-server-suffix", "server" to it) }.orEmpty(),
            )
            SeenResult.Unknown -> core.reply(actor, "seen-unknown", "player" to name)
        }
    }

    fun send(actor: CommandActor, args: List<String>) {
        if (!actor.hasPermission(Permissions.SEND)) return core.reply(actor, "no-permission")
        if (args.size < 2) return core.reply(actor, "usage-send")
        val server = resolveServer(args[1]) ?: return core.reply(actor, "server-not-found", "server" to args[1])
        val selected = select(actor, args[0]) ?: return

        val moved = selected.filterNot { it.serverName.equals(server, ignoreCase = true) }.filter { it.redirectTo(server) }
        moved.forEach { it.sendMessage(core.message("send-notice", "server" to server)) }
        if (moved.isEmpty()) {
            core.reply(actor, "send-nobody")
        } else {
            core.reply(actor, "send-done", "count" to moved.size.toString(), "server" to server)
        }
    }

    fun glist(actor: CommandActor, args: List<String>) {
        if (!actor.hasPermission(Permissions.LIST)) return core.reply(actor, "no-permission")
        val visible = core.vanish.visiblePlayers(actor)
        val byServer = visible.groupBy { it.serverName?.lowercase() }
        val occupied = core.platform.serverNames.sortedBy { it.lowercase() }.filter { it.lowercase() in byServer }
        val requested = args.firstOrNull()

        when {
            requested == null -> occupied.forEach { server ->
                core.reply(actor, "glist-count", "server" to server, "count" to byServer.getValue(server.lowercase()).size.toString())
            }
            requested.equals("all", ignoreCase = true) -> occupied.forEach { listPlayers(actor, it, byServer[it.lowercase()].orEmpty()) }
            else -> {
                val server = resolveServer(requested) ?: return core.reply(actor, "server-not-found", "server" to requested)
                listPlayers(actor, server, byServer[server.lowercase()].orEmpty())
            }
        }
        core.reply(actor, "glist-total", "count" to visible.size.toString())
    }

    fun vanish(actor: CommandActor, args: List<String>) {
        if (!actor.hasPermission(Permissions.VANISH)) return core.reply(actor, "no-permission")
        val player = actor.uniqueId?.let(core.platform::findPlayer) ?: return core.reply(actor, "players-only")
        val hide = when (args.firstOrNull()?.lowercase()) {
            null -> null
            "on" -> true
            "off" -> false
            else -> return core.reply(actor, "usage-vanish")
        }
        core.reply(actor, if (core.vanish.toggle(player, hide)) "vanish-on" else "vanish-off")
    }

    fun suggestPlayers(actor: CommandActor, args: List<String>): List<String> {
        if (args.size > 1) return emptyList()
        return core.vanish.visiblePlayers(actor).map { it.name }.startingWith(args.firstOrNull().orEmpty())
    }

    fun suggestSend(actor: CommandActor, args: List<String>): List<String> {
        if (!actor.hasPermission(Permissions.SEND)) return emptyList()
        val typed = args.lastOrNull().orEmpty()
        return when (args.size) {
            0, 1 -> listOf("all", "current") + core.platform.serverNames.map { "server:$it" } + core.vanish.visiblePlayers(actor).map { it.name }
            2 -> core.platform.serverNames.toList()
            else -> emptyList()
        }.startingWith(typed)
    }

    fun suggestServers(actor: CommandActor, args: List<String>): List<String> {
        if (args.size > 1 || !actor.hasPermission(Permissions.LIST)) return emptyList()
        return (listOf("all") + core.platform.serverNames).startingWith(args.firstOrNull().orEmpty())
    }

    fun suggestVanish(actor: CommandActor, args: List<String>): List<String> {
        if (args.size > 1 || !actor.hasPermission(Permissions.VANISH)) return emptyList()
        return listOf("on", "off").startingWith(args.firstOrNull().orEmpty())
    }

    private fun listPlayers(actor: CommandActor, server: String, players: List<PlatformPlayer>) {
        val names = players.map { it.name }.sortedBy { it.lowercase() }.joinToString(", ").ifEmpty { "-" }
        core.reply(actor, "glist-players", "server" to server, "count" to players.size.toString(), "players" to names)
    }

    private fun resolveServer(input: String): String? = core.platform.serverNames.firstOrNull { it.equals(input, ignoreCase = true) }

    private fun select(actor: CommandActor, selector: String): List<PlatformPlayer>? {
        val visible = core.vanish.visiblePlayers(actor)
        return when {
            selector.equals("all", ignoreCase = true) -> visible
            selector.equals("current", ignoreCase = true) -> {
                val current = actor.serverName
                if (current == null) {
                    core.reply(actor, "players-only")
                    return null
                }
                visible.filter { it.serverName.equals(current, ignoreCase = true) }
            }
            selector.startsWith("server:", ignoreCase = true) -> {
                val server = selector.substringAfter(':')
                visible.filter { it.serverName.equals(server, ignoreCase = true) }
            }
            else -> {
                val target = core.vanish.find(actor, selector)
                if (target == null) {
                    core.reply(actor, "player-not-found", "player" to selector)
                    return null
                }
                listOf(target)
            }
        }
    }
}
