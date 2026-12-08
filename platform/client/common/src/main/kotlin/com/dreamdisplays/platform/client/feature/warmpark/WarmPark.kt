package com.dreamdisplays.platform.client.feature.warmpark

import com.dreamdisplays.core.display.WarmParkPolicy
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys

/**
 * How many out-of-range displays stay decoded, and for how long.
 */
interface WarmPark {
    val policy: WarmParkPolicy

    companion object {
        val current: WarmPark get() = DreamServices.registry.get(ServiceKeys.WARM_PARK)
    }
}
