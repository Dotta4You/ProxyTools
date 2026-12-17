package de.doetchen.projects.proxytools.core.config

import java.nio.file.Path

internal object ConfigFiles {
    const val GENERAL = "config.yml"

    val ALL = listOf(GENERAL) + listOf("motd", "network", "chat", "welcome", "discord-webhook").map { "modules/$it.yml" }

    private val owners: Map<String, String> by lazy {
        ALL.flatMap { file -> YamlConfig.bundled(file).topLevelKeys.map { it to file } }.toMap()
    }

    fun bundled(): YamlConfig = YamlConfig.combined(ALL.map(YamlConfig::bundled))

    fun fileOf(path: String): String = owners[path.substringBefore('.')] ?: GENERAL

    fun load(folder: Path, onBroken: ((file: String, cause: Exception) -> Unit)? = null): YamlConfig {
        val parts = ALL.reversed().map { file ->
            try {
                YamlConfig.readFile(folder, file)
            } catch (e: Exception) {
                if (onBroken == null) throw e
                onBroken(file, e)
                YamlConfig.bundled(file)
            }
        }
        return YamlConfig.combined(parts, bundled())
    }
}
