package de.doetchen.projects.proxytools.api

object ProxyToolsProvider {
    @Volatile
    private var instance: ProxyToolsApi? = null

    @JvmStatic
    fun isLoaded(): Boolean = instance != null

    @JvmStatic
    fun get(): ProxyToolsApi = instance ?: throw IllegalStateException("ProxyTools is not enabled")

    internal fun register(api: ProxyToolsApi) {
        instance = api
    }

    internal fun unregister(api: ProxyToolsApi) {
        if (instance === api) instance = null
    }
}
