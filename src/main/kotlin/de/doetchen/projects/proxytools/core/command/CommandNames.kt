package de.doetchen.projects.proxytools.core.command

internal object CommandNames {
    private val VALID = Regex("[a-z0-9_-]+")

    fun isValid(name: String) = VALID.matches(name)

    fun aliases(raw: Any?, section: String, problems: MutableList<String>): List<String> =
        (raw as? List<*>).orEmpty().map { it.toString().lowercase() }.filter { alias ->
            isValid(alias).also { if (!it) problems += "$section has the invalid alias '$alias', it is ignored." }
        }
}
