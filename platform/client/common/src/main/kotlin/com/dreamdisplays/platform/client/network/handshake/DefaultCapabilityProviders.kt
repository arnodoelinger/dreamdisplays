package com.dreamdisplays.platform.client.network.handshake

import com.dreamdisplays.platform.client.network.handshake.provider.FeatureCapabilities
import com.dreamdisplays.platform.client.network.handshake.provider.MediaCapabilities
import com.dreamdisplays.platform.client.network.handshake.provider.RenderCapabilities
import com.dreamdisplays.platform.client.network.handshake.provider.SystemCapabilities

/**
 * [CapabilityProviders] preloaded with the feature, media, render
 * and system probes.
 */
class DefaultCapabilityProviders : AbstractCapabilityProviders() {
    init {
        register(FeatureCapabilities)
        register(MediaCapabilities)
        register(RenderCapabilities)
        register(SystemCapabilities)
    }
}
