package de.doetchen.projects.proxytools.core.player

import de.doetchen.projects.proxytools.core.PlatformPlayer
import de.doetchen.projects.proxytools.core.ProxyToolsCore
import de.doetchen.projects.proxytools.core.TitleTiming
import de.doetchen.projects.proxytools.core.text.Text
import java.util.UUID

internal class WelcomeService(private val core: ProxyToolsCore) {
    private class Content(val lines: List<String>, val title: String, val subtitle: String, val actionBar: String) {
        val hasTitle: Boolean get() = title.isNotBlank() || subtitle.isNotBlank()
        val isEmpty: Boolean get() = lines.isEmpty() && !hasTitle && actionBar.isBlank()
    }

    val enabled: Boolean get() = core.config.boolean("welcome.enabled")

    fun greet(player: PlatformPlayer, firstJoin: Boolean) {
        if (!enabled) return
        val content = content(firstJoin) ?: return
        val delayMillis = core.config.int("welcome.delay-seconds", DEFAULT_DELAY_SECONDS).coerceAtLeast(0) * 1000L
        val id = player.uniqueId
        core.platform.runLater(delayMillis) { show(id, content) }
    }

    private fun content(firstJoin: Boolean): Content? {
        val firstJoinContent = if (firstJoin) read("welcome.first-join") else null
        return firstJoinContent ?: read("welcome.join")
    }

    private fun read(base: String): Content? {
        val config = core.config.withoutDefaults()
        return Content(
            lines = config.stringList("$base.message"),
            title = config.string("$base.title"),
            subtitle = config.string("$base.subtitle"),
            actionBar = config.string("$base.actionbar"),
        ).takeUnless { it.isEmpty }
    }

    private fun show(id: UUID, content: Content) {
        val player = core.platform.findPlayer(id) ?: return
        val fill = { text: String -> Text.colorize(Text.replace(text, "player" to player.name, "online" to core.platform.onlineCount.toString())) }
        content.lines.forEach { player.sendMessage(fill(it)) }
        if (content.hasTitle) player.sendTitle(fill(content.title), fill(content.subtitle), timing())
        if (content.actionBar.isNotBlank()) player.sendActionBar(fill(content.actionBar))
    }

    private fun timing(): TitleTiming {
        val config = core.config
        return TitleTiming(
            fadeInTicks = config.int("welcome.timing.fade-in", DEFAULT_FADE_TICKS).coerceAtLeast(0),
            stayTicks = config.int("welcome.timing.stay", DEFAULT_STAY_TICKS).coerceAtLeast(0),
            fadeOutTicks = config.int("welcome.timing.fade-out", DEFAULT_FADE_TICKS).coerceAtLeast(0),
        )
    }

    private companion object {
        const val DEFAULT_DELAY_SECONDS = 1
        const val DEFAULT_FADE_TICKS = 10
        const val DEFAULT_STAY_TICKS = 60
    }
}
