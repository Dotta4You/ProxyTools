package de.doetchen.projects.proxytools.config

import de.doetchen.projects.proxytools.testing.CoreTestBase
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ConfigTest : CoreTestBase() {
    @Test
    fun `default files are created and valid`() {
        val core = core()
        assertTrue(Files.exists(folder.resolve("config.yml")))
        assertTrue(Files.exists(folder.resolve("lang/en.yml")))
        assertTrue(core.config.mapList("motd.entries").isNotEmpty())
        assertTrue(core.config.boolean("maintenance.kick-on-enable"))
    }

    @Test
    fun `every module gets its own file and the general file stays small`() {
        core()
        listOf("motd", "network", "chat", "welcome", "discord-webhook").forEach {
            assertTrue(Files.exists(folder.resolve("modules/$it.yml")), it)
        }
        assertFalse(Files.readString(folder.resolve("config.yml")).contains("\nmotd:"))
    }

    @Test
    fun `a module file that was deleted is created again on reload`() {
        val core = core()
        Files.delete(folder.resolve("modules/chat.yml"))
        assertTrue(core.reload())
        assertTrue(Files.exists(folder.resolve("modules/chat.yml")))
    }

    @Test
    fun `settings in a module file are read and a broken module only loses its own settings`() {
        Files.createDirectories(folder.resolve("modules"))
        Files.writeString(folder.resolve("modules/network.yml"), "slots:\n  enabled: true\n  max-players: 7\n  reserved: 1\n")
        Files.writeString(folder.resolve("modules/chat.yml"), "msg: [unclosed")

        val core = core()

        assertEquals(7, core.config.int("slots.max-players"))
        assertTrue(core.config.boolean("teamchat.enabled"), "the broken file falls back to its defaults")
        assertTrue(core.config.mapList("motd.entries").isNotEmpty())
        assertEquals(1, platform.warnings.size, platform.warnings.toString())
        assertTrue(platform.warnings.single().startsWith("modules/chat.yml is not valid"))
    }

    @Test
    fun `missing keys fall back to bundled defaults`() {
        val core = core("motd:\n  max-players: 42\n")
        assertEquals(42, core.config.int("motd.max-players"))
        assertTrue(core.config.mapList("maintenance-motd.entries").isNotEmpty())
    }

    @Test
    fun `broken config keeps previous values on reload`() {
        val core = core()
        Files.writeString(folder.resolve("config.yml"), "motd: [unclosed")
        assertFalse(core.reload())
        assertTrue(core.config.mapList("motd.entries").isNotEmpty())
    }

    @Test
    fun `german language file is used when configured, unknown language falls back to english`() {
        val german = core("language: de\n")
        assertTrue(german.message("reloaded").contains("neu geladen"))

        val fallback = core("language: fr\n")
        assertTrue(fallback.message("reloaded").contains("reloaded"))
    }

    @Test
    fun `a broken config still fails reload cleanly even with the migrator in front of it`() {
        val core = core()
        Files.writeString(folder.resolve("config.yml"), "motd: [unclosed")
        assertFalse(core.reload())
        assertTrue(core.config.mapList("motd.entries").isNotEmpty())
    }

    @Test
    fun `a config with a syntax error at startup gives one clear warning and runs on the defaults`() {
        val core = core("info-commands: {\n    discord:\n    aliases: [dc]\n}\n")
        assertEquals(1, platform.warnings.size, platform.warnings.toString())
        assertTrue(platform.warnings.single().startsWith("config.yml is not valid"))
        assertTrue(core.config.mapList("motd.entries").isNotEmpty())
        assertTrue(Files.readString(folder.resolve("config.yml")).contains("discord"), "the broken file is left alone")
    }

    @Test
    fun `a custom language file is used and falls back to english for missing keys`() {
        Files.createDirectories(folder.resolve("lang"))
        Files.writeString(folder.resolve("lang/fr.yml"), "prefix: \"\"\nmessages:\n  reloaded: \"rechargé\"\n")
        val core = core("language: fr\n")
        assertEquals("fr", core.language)
        assertTrue(core.message("reloaded").contains("rechargé"))
        assertTrue(core.message("already-on").contains("already"))
    }

    @Test
    fun `invalid settings are logged at startup and on reload`() {
        core("motd:\n  mode: shuffle\n")
        assertTrue(platform.warnings.any { it.startsWith("modules/motd.yml: motd.mode") })

        platform.warnings.clear()
        val core = core("language: en\n")
        assertTrue(platform.warnings.isEmpty())
        Files.writeString(folder.resolve("config.yml"), "hub:\n  mode: random\n")
        assertTrue(core.reload())
        assertTrue(platform.warnings.any { it.contains("hub.mode") })
    }
}
