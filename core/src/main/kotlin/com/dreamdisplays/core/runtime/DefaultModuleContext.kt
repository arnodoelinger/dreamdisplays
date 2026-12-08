package com.dreamdisplays.core.runtime

/**
 * [ModuleContext] over a given [ServiceRegistry].
 */
class DefaultModuleContext(
    override val services: ServiceRegistry,
) : ModuleContext
