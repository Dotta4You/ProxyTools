package de.doetchen.projects.proxytools.core.player

import de.doetchen.projects.proxytools.core.Platform

internal object ServerPicker {
    const val FIRST = "first"
    const val LEAST_PLAYERS = "least-players"

    fun pick(platform: Platform, servers: List<String>, mode: String): String? {
        val available = servers.filter(platform::hasServer)
        return if (mode == LEAST_PLAYERS) available.minByOrNull(platform::playerCount) else available.firstOrNull()
    }
}
