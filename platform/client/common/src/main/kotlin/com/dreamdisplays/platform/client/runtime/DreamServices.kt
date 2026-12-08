package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.core.runtime.DefaultServiceRegistry
import com.dreamdisplays.core.runtime.ServiceRegistry

/**
 * Process-wide [ServiceRegistry] holder, preloaded with the [BuiltInServices].
 */
object DreamServices {
    val registry: ServiceRegistry = DefaultServiceRegistry().also(BuiltInServices::install)
}
