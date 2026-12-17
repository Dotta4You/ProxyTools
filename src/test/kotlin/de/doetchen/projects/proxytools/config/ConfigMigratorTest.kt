package de.doetchen.projects.proxytools.config

import de.doetchen.projects.proxytools.core.config.ConfigMigrator
import de.doetchen.projects.proxytools.core.config.MigrationStep
import de.doetchen.projects.proxytools.testing.CoreTestBase
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ConfigMigratorTest : CoreTestBase() {
    private val general = folder.resolve("config.yml")
    private val network = folder.resolve("modules/network.yml")

    @Test
    fun `config migrator stamps a fresh config with the current version`() {
        Files.writeString(general, "language: en\n")
        ConfigMigrator.migrate(folder)
        assertTrue(Files.readString(general).contains("config-version: ${ConfigMigrator.CURRENT_VERSION}"))
        assertTrue(Files.readString(general).contains("language: en"), "existing settings must survive the migration")
    }

    @Test
    fun `config migrator leaves an already-current file untouched`() {
        val content = "config-version: ${ConfigMigrator.CURRENT_VERSION}\nlanguage: en\n"
        Files.writeString(general, content)
        ConfigMigrator.migrate(folder)
        assertEquals(content, Files.readString(general))
    }

    @Test
    fun `config migrator does nothing if the config does not exist yet`() {
        ConfigMigrator.migrate(folder)
        assertFalse(Files.exists(general))
    }

    @Test
    fun `config migrator move, remove and transform helpers work on nested paths`() {
        val root: MutableMap<String, Any?> = linkedMapOf(
            "motd" to linkedMapOf<String, Any?>("old-name" to 5, "drop-me" to "x"),
        )
        with(ConfigMigrator) {
            root.moveValue("motd.old-name", "motd.new-name")
            root.removeValue("motd.drop-me")
            root.transformValue("motd.new-name") { (it as Int) * 2 }
        }
        @Suppress("UNCHECKED_CAST")
        val motd = root["motd"] as Map<String, Any?>
        assertEquals(10, motd["new-name"])
        assertFalse(motd.containsKey("old-name"))
        assertFalse(motd.containsKey("drop-me"))
    }

    @Test
    fun `config migrator runs every step from the file's version and keeps unrelated values`() {
        Files.writeString(general, "config-version: 1\nold: 5\nkeep: x\n")
        val steps = listOf<MigrationStep>(
            { documents -> with(ConfigMigrator) { documents["config.yml"].moveValue("old", "new") } },
            { documents -> with(ConfigMigrator) { documents["config.yml"].transformValue("new") { (it as Int) * 2 } } },
        )
        ConfigMigrator.migrate(folder, steps)
        val text = Files.readString(general)
        assertTrue(text.contains("config-version: 3"))
        assertTrue(text.contains("new: 10"))
        assertTrue(text.contains("keep: x"))
        assertFalse(text.contains("old:"))
    }

    @Test
    fun `a step can move a section into a module file that did not exist yet`() {
        Files.writeString(general, "config-version: 1\nhub:\n  servers: [lobby-1]\n  mode: least-players\n")
        val steps = listOf<MigrationStep>({ documents -> documents.moveValue("config.yml", "hub", "modules/network.yml") })

        ConfigMigrator.migrate(folder, steps)

        val moved = Files.readString(network)
        assertTrue(moved.contains("lobby-1") && moved.contains("least-players"))
        assertFalse(Files.readString(general).contains("hub:"))
        assertTrue(Files.readString(general).contains("config-version: 2"))
        assertTrue(moved.contains("slots:"), "the rest of the new file keeps its defaults")
    }

    @Test
    fun `a migration keeps a copy of every file it replaces and leaves untouched files alone`() {
        Files.writeString(general, "config-version: 1\nold: 5\n")
        Files.createDirectories(network.parent)
        Files.writeString(network, "# my note\nslots:\n  enabled: true\n")
        val steps = listOf<MigrationStep>({ documents -> with(ConfigMigrator) { documents["config.yml"].moveValue("old", "new") } })

        ConfigMigrator.migrate(folder, steps)

        assertEquals("config-version: 1\nold: 5\n", Files.readString(folder.resolve("backup/config-v1/config.yml")))
        assertTrue(Files.readString(folder.resolve("backup/config-v1/modules/network.yml")).contains("# my note"))
        assertTrue(Files.readString(network).contains("# my note"), "a file the migration did not change keeps its comments")
    }

    @Test
    fun `a broken file stops the migration before anything is written`() {
        Files.writeString(general, "config-version: 1\nold: 5\n")
        Files.createDirectories(network.parent)
        Files.writeString(network, "slots: [unclosed")
        val steps = listOf<MigrationStep>({ documents -> with(ConfigMigrator) { documents["config.yml"].moveValue("old", "new") } })

        runCatching { ConfigMigrator.migrate(folder, steps) }

        assertEquals("config-version: 1\nold: 5\n", Files.readString(general))
    }

    @Test
    fun `stamping a config without steps keeps its comments`() {
        Files.writeString(general, "# my note\nlanguage: de\n")
        ConfigMigrator.migrate(folder)
        val text = Files.readString(general)
        assertTrue(text.contains("# my note"))
        assertTrue(text.contains("config-version: ${ConfigMigrator.CURRENT_VERSION}"))
    }
}
