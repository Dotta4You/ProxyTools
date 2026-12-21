package de.doetchen.projects.proxytools.core.config

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

internal class ConfigDocuments(private val documents: Map<String, MutableMap<String, Any?>>) {
    operator fun get(file: String): MutableMap<String, Any?> = documents[file] ?: error("Unknown config file $file")

    fun moveValue(fromFile: String, fromPath: String, toFile: String, toPath: String = fromPath) {
        with(ConfigMigrator) {
            val value = get(fromFile).removeValue(fromPath) ?: return
            get(toFile).putValue(toPath, value)
        }
    }
}

internal typealias MigrationStep = (ConfigDocuments) -> Unit

internal object ConfigMigrator {
    private val steps: List<MigrationStep> = emptyList()

    val CURRENT_VERSION = steps.size + 1

    private val VERSION_LINE = Regex("(?m)^config-version:.*$")

    fun migrate(folder: Path, steps: List<MigrationStep> = this.steps) {
        val general = folder.resolve(ConfigFiles.GENERAL)
        if (Files.notExists(general)) return
        val version = (runCatching { YamlFiles.read(general) }.getOrNull()?.get("config-version") as? Number)?.toInt() ?: 0

        val target = steps.size + 1
        if (version >= target) return

        val pending = steps.drop((version - 1).coerceAtLeast(0))
        if (pending.isEmpty()) return stamp(general, target)

        backUp(folder, version)
        val documents = ConfigFiles.ALL.associateWith { mutableValuesOf(folder, it) }
        val before = ConfigFiles.ALL.associateWith { mutableValuesOf(folder, it) }
        val view = ConfigDocuments(documents)
        pending.forEach { it(view) }
        view[ConfigFiles.GENERAL]["config-version"] = target
        ConfigFiles.ALL.asReversed().forEach { file ->
            if (documents.getValue(file) != before.getValue(file)) YamlFiles.write(folder.resolve(file), documents.getValue(file))
        }
    }

    private fun mutableValuesOf(folder: Path, file: String): MutableMap<String, Any?> =
        LinkedHashMap(YamlFiles.read(YamlConfig.ensureFile(folder, file)).orEmpty().entries.associate { it.key.toString() to it.value })

    private fun backUp(folder: Path, version: Int) {
        val backup = folder.resolve("backup/config-v$version")
        ConfigFiles.ALL.map { it to folder.resolve(it) }.filter { Files.exists(it.second) }.forEach { (name, file) ->
            val copy = backup.resolve(name)
            Files.createDirectories(copy.parent)
            Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun stamp(file: Path, version: Int) {
        val text = Files.readString(file)
        val line = "config-version: $version"
        YamlFiles.writeText(file, if (VERSION_LINE.containsMatchIn(text)) VERSION_LINE.replace(text, line) else "$line\n$text")
    }

    fun MutableMap<String, Any?>.moveValue(fromPath: String, toPath: String) {
        putValue(toPath, removeValue(fromPath) ?: return)
    }

    fun MutableMap<String, Any?>.putValue(path: String, value: Any?) {
        val keys = path.split('.')
        val parent = walk(keys.dropLast(1), createMissing = true) ?: error("Cannot write $path, a value on the way is not a section")
        parent[keys.last()] = value
    }

    fun MutableMap<String, Any?>.removeValue(path: String): Any? {
        val keys = path.split('.')
        return walk(keys.dropLast(1))?.remove(keys.last())
    }

    fun MutableMap<String, Any?>.transformValue(path: String, transform: (Any?) -> Any?) {
        val keys = path.split('.')
        val parent = walk(keys.dropLast(1)) ?: return
        if (parent.containsKey(keys.last())) parent[keys.last()] = transform(parent[keys.last()])
    }

    @Suppress("UNCHECKED_CAST")
    private fun MutableMap<String, Any?>.walk(keys: List<String>, createMissing: Boolean = false): MutableMap<String, Any?>? {
        var current: MutableMap<String, Any?> = this
        for (key in keys) {
            val existing = current[key]
            current = when {
                existing is MutableMap<*, *> -> existing as MutableMap<String, Any?>
                existing == null && createMissing -> LinkedHashMap<String, Any?>().also { current[key] = it }
                else -> return null
            }
        }
        return current
    }
}
