package com.dreamdisplays.platform.client.feature.warmpark

import com.dreamdisplays.core.display.WarmParkPolicy
import com.dreamdisplays.core.display.WarmParkTuning
import com.dreamdisplays.platform.client.platform.MemoryProbe

/**
 * [WarmPark] whose policy is built from [tuning] and the probed memory
 * on first use.
 */
abstract class AbstractWarmPark(private val tuning: WarmParkTuning) : WarmPark {
    override val policy: WarmParkPolicy by lazy { WarmParkPolicy(MemoryProbe.detected, tuning) }
}
