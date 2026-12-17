package de.doetchen.projects.proxytools.core

import de.doetchen.projects.proxytools.testing.CoreTestBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class MetricsTest : CoreTestBase() {
    @Test
    fun `statistics are on by default and can be switched off in the config`() {
        assertTrue(core().metricsEnabled)
        assertFalse(core("bstats: false\n").metricsEnabled)
    }

    @Test
    fun `the charts only carry general settings`() {
        val charts = core().metricCharts.mapValues { it.value() }
        assertEquals(setOf("language", "maintenance_enabled", "storage_type"), charts.keys)
        assertEquals("YAML", charts.getValue("storage_type"))
    }

    @Test
    fun `the module chart lists only the switched on modules by name`() {
        val modules = core("welcome:\n  enabled: true\nseen:\n  enabled: false\nserver-commands:\n  sv:\n    server: lobby\n")
            .metricModuleCharts.getValue("enabled_modules")()

        assertEquals(1, modules["welcome"])
        assertEquals(1, modules["server-commands"])
        assertEquals(1, modules["hub"])
        assertFalse(modules.containsKey("seen"))
        assertFalse(modules.containsKey("discord-webhook"))
        assertTrue(modules.values.all { it == 1 })
    }
}
