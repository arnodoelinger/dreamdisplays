package com.dreamdisplays.core.runtime

/**
 * What a module sees while it is installed or uninstalled.
 */
interface ModuleContext {
    val services: ServiceRegistry
}
