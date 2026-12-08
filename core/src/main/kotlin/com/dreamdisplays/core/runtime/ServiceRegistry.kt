package com.dreamdisplays.core.runtime

/**
 * Services shared by the runtime's modules, looked up by [ServiceKey].
 */
interface ServiceRegistry {
    /**
     * Registers [instance] under [key], replacing any previous binding for that key.
     */
    fun <T : Any> register(key: ServiceKey<T>, instance: T)

    /**
     * @return the instance bound to [key], throwing if nothing was registered.
     */
    fun <T : Any> get(key: ServiceKey<T>): T = getOrNull(key) ?: error("No service registered for $key.")

    /**
     * @return the instance bound to [key], or `null` if none was registered.
     */
    fun <T : Any> getOrNull(key: ServiceKey<T>): T?

    /**
     * @return `true` if an instance is bound to [key].
     */
    fun <T : Any> has(key: ServiceKey<T>): Boolean = getOrNull(key) != null
}
