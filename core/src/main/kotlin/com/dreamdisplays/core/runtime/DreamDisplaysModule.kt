package com.dreamdisplays.core.runtime

/**
 * `Dream Displays` module; registers services, providers,
 * or listeners through [ModuleContext].
 */
interface DreamDisplaysModule {
    val id: String
    val dependencies: List<String> get() = []
    fun install(context: ModuleContext)
    fun uninstall(context: ModuleContext) {}
}
