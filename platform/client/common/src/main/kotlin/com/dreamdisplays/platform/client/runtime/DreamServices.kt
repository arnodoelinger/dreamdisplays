package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.core.runtime.ServiceRegistry
import com.dreamdisplays.core.runtime.DefaultServiceRegistry

/**
 * Process-wide [ServiceRegistry] holder.
 */
object DreamServices {
    val registry: ServiceRegistry = DefaultServiceRegistry()
}
