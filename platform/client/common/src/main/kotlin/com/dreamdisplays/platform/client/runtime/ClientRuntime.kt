package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.api.addon.AddonSide
import com.dreamdisplays.api.internal.ApiHolder
import com.dreamdisplays.core.addon.AddonManager
import com.dreamdisplays.core.addon.ClientAddonBinder
import com.dreamdisplays.core.api.DefaultApiBackend
import com.dreamdisplays.core.runtime.DefaultModuleContext
import com.dreamdisplays.core.runtime.DefaultRuntime
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.display.placement.MovedDisplays
import com.dreamdisplays.platform.client.display.registry.ConfiguredBudget
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import com.dreamdisplays.platform.client.runtime.modules.AudioModule
import com.dreamdisplays.platform.client.runtime.modules.CapabilityModule
import com.dreamdisplays.platform.client.runtime.modules.DisplayModule
import com.dreamdisplays.platform.client.runtime.modules.InputModule
import com.dreamdisplays.platform.client.runtime.modules.OverlayModule
import com.dreamdisplays.platform.client.runtime.modules.PlaybackModule
import com.dreamdisplays.platform.client.runtime.modules.ResolverModule
import com.dreamdisplays.util.DreamCoroutines

/**
 * Config, stores, service modules, the public API and addons:
 * everything other systems build on.
 */
object ClientRuntime : ClientSystem("runtime", Stage.CORE) {
    private val runtime = DefaultRuntime(DefaultModuleContext(DreamServices.registry))
    private val addons = AddonManager(AddonSide.CLIENT, [ClientAddonBinder { ApiHolder.current!!.displays }])

    private val modules: List<DreamDisplaysModule> = [
        DisplayModule,
        PlaybackModule,
        AudioModule,
        ResolverModule,
        OverlayModule,
        InputModule,
        CapabilityModule,
    ]

    override fun onStart() {
        val config = DreamDisplaysInit.config
        config.reload()
        ClientState.current.displaysEnabled = config.displaysEnabled
        Stores.settings.load()
        Stores.watched.load()
        Stores.custom.load()

        modules.forEach(runtime::registerModule)
        runCatching { runtime.start() }.onFailure {
            runtime.stop()
            throw it
        }
        ApiHolder.attach(DefaultApiBackend(DreamServices.registry, ConfiguredBudget, addons, MovedDisplays.hub))
        addons.start()
    }

    override fun onStop() {
        addons.stop()
        ApiHolder.detach()
        runtime.stop()
        DreamCoroutines.shutdown()
    }
}
