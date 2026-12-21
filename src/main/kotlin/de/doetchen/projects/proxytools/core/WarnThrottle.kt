package de.doetchen.projects.proxytools.core

internal class WarnThrottle(
    private val intervalMillis: Long,
    private val now: () -> Long,
    private val sink: (String) -> Unit,
) {
    @Volatile
    private var lastWarning = Long.MIN_VALUE / 2

    fun warn(message: String) {
        val time = now()
        if (time - lastWarning < intervalMillis) return
        lastWarning = time
        sink(message)
    }
}
