package de.doetchen.projects.proxytools.core.command

import de.doetchen.projects.proxytools.core.ProxyToolsCore
import de.doetchen.projects.proxytools.core.player.ServerPicker

internal class ServerCommand(
    val name: String,
    val aliases: List<String>,
    val servers: List<String>,
    val mode: String,
    val permission: String?,
)

internal class ServerCommandParse(val commands: List<ServerCommand>, val problems: List<String>)

internal object ServerCommandParser {
    private val MODES = setOf(ServerPicker.FIRST, ServerPicker.LEAST_PLAYERS)

    fun parse(raw: Any?): ServerCommandParse {
        val commands = mutableListOf<ServerCommand>()
        val problems = mutableListOf<String>()
        (raw as? Map<*, *>).orEmpty().forEach { (key, value) ->
            val label = key.toString()
            val name = label.lowercase()
            val data = value as? Map<*, *>
            val servers = serverList(data)
            when {
                !CommandNames.isValid(name) -> problems += "server-commands.$label is skipped, names may only contain a-z, 0-9, _ and -."
                servers.isEmpty() -> problems += "server-commands.$label is skipped, it needs a server or a list of servers."
                else -> {
                    val aliases = CommandNames.aliases(data?.get("aliases"), "server-commands.$label", problems)
                    val mode = data?.get("mode")?.toString()?.trim()?.lowercase() ?: ServerPicker.FIRST
                    if (mode !in MODES) problems += "server-commands.$label.mode is '$mode', expected ${MODES.joinToString(", ")}. '${ServerPicker.FIRST}' is used."
                    commands += ServerCommand(
                        name = name,
                        aliases = aliases,
                        servers = servers,
                        mode = mode.takeIf { it in MODES } ?: ServerPicker.FIRST,
                        permission = data?.get("permission")?.toString()?.takeIf { it.isNotBlank() },
                    )
                }
            }
        }
        return ServerCommandParse(commands, problems)
    }

    private fun serverList(data: Map<*, *>?): List<String> = when (val servers = data?.get("servers") ?: data?.get("server")) {
        is List<*> -> servers.mapNotNull { it?.toString()?.trim()?.ifEmpty { null } }
        null -> emptyList()
        else -> listOfNotNull(servers.toString().trim().ifEmpty { null })
    }
}

internal class ServerCommandService(private val core: ProxyToolsCore) {
    private val startupNames = names(definitions())

    fun definitions(): List<ServerCommand> = ServerCommandParser.parse(core.config.get("server-commands")).commands

    fun find(name: String): ServerCommand? = definitions().firstOrNull { it.name == name }

    fun target(command: ServerCommand): String? = ServerPicker.pick(core.platform, command.servers, command.mode)

    fun isOn(command: ServerCommand, serverName: String?): Boolean =
        serverName != null && command.servers.any { it.equals(serverName, ignoreCase = true) }

    fun warnIfChanged() {
        if (names(definitions()) != startupNames) {
            core.platform.warn("server-commands names or aliases changed, restart the proxy to register them.")
        }
    }

    private fun names(commands: List<ServerCommand>) = commands.map { it.name to it.aliases }.toSet()
}
