package de.doetchen.projects.proxytools.command

import de.doetchen.projects.proxytools.core.config.ConfigValidator
import de.doetchen.projects.proxytools.testing.CoreTestBase
import de.doetchen.projects.proxytools.testing.FakeActor
import de.doetchen.projects.proxytools.testing.run
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ServerCommandTest : CoreTestBase() {
    private val serverConfig = """
        server-commands:
          Survival:
            aliases: [SV, 'bad name']
            servers: [survival, survival2]
            mode: least-players
          creative:
            server: creative
            permission: vip.creative
            mode: wrong
          broken:
            aliases: [x]
          'bad name':
            server: lobby
    """.trimIndent() + "\n"

    @Test
    fun `server commands are read from the config and problems are reported`() {
        val core = core(serverConfig)

        val definitions = core.serverCommands.definitions().associateBy { it.name }
        assertEquals(setOf("survival", "creative"), definitions.keys)
        assertEquals(listOf("sv"), definitions.getValue("survival").aliases)
        assertEquals(listOf("survival", "survival2"), definitions.getValue("survival").servers)
        assertEquals("least-players", definitions.getValue("survival").mode)
        assertEquals("first", definitions.getValue("creative").mode)
        assertEquals("vip.creative", definitions.getValue("creative").permission)
        assertNull(definitions.getValue("survival").permission)

        val problems = ConfigValidator.check(core.config).joinToString("\n")
        assertTrue(problems.contains("bad name") && problems.contains("broken") && problems.contains("creative.mode"))
    }

    @Test
    fun `a server command connects the player to the first or the emptiest server`() {
        platform.servers += listOf("survival", "survival2")
        platform.serverPlayers["survival"] = 8
        platform.serverPlayers["survival2"] = 2
        val core = core(serverConfig)
        val actor = FakeActor(emptySet(), "Alex", "lobby", knownServers = setOf("survival", "survival2", "creative"))

        core.run(actor, "survival")

        assertEquals("survival2", actor.connectedTo)
        assertTrue(actor.messages.single().contains("survival2"))
    }

    @Test
    fun `a server command answers when the player is there already, nothing is online, or a permission is missing`() {
        platform.servers += "creative"
        val core = core(serverConfig)

        val there = FakeActor(emptySet(), "Alex", "creative")
        core.run(there, "creative")
        assertTrue(there.messages.last().contains("permission"))

        val vip = FakeActor(setOf("vip.creative"), "Vip", "creative")
        core.run(vip, "creative")
        assertTrue(vip.messages.single().contains("already"))

        val lobby = FakeActor(emptySet(), "Alex", "lobby")
        core.run(lobby, "sv")
        assertTrue(lobby.messages.single().contains("not available"), "no survival server is registered")

        val console = FakeActor(emptySet(), "Console", null, null)
        core.run(console, "survival")
        assertTrue(console.messages.single().contains("Only players"))
    }

    @Test
    fun `changed server command names ask for a restart and removed commands answer politely`() {
        val core = core(serverConfig)
        Files.writeString(folder.resolve("config.yml"), "server-commands: {}\n")
        core.reload()

        assertTrue(platform.warnings.any { it.contains("server-commands") && it.contains("restart") })
        val actor = FakeActor()
        core.commands.serverCommand("survival", actor)
        assertTrue(actor.messages.single().contains("no longer available"))
    }

    @Test
    fun `the example in the bundled config works when enabled as described`() {
        val lines = javaClass.getResourceAsStream("/modules/network.yml")!!.reader().readText().lines()
        val start = lines.indexOfFirst { it.startsWith("# server-commands:") }
        val example = lines.drop(start).takeWhile { it.startsWith("#") }.map { it.removePrefix("# ") }
        val enabled = (lines.take(start) + example + lines.drop(start + example.size).filterNot { it == "server-commands: {}" })
            .joinToString("\n")

        val core = core(enabled)

        val survival = core.serverCommands.definitions().single()
        assertEquals("survival", survival.name)
        assertEquals(listOf("sv"), survival.aliases)
        assertNull(survival.permission)
        assertEquals(emptyList(), ConfigValidator.check(core.config))
    }

    @Test
    fun `a server command that reuses a built-in command name is reported`() {
        core("server-commands:\n  hub:\n    server: lobby\n")
        assertTrue(platform.warnings.any { it.contains("/hub is defined more than once") })
    }
}
