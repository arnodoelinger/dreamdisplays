package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import com.dreamdisplays.platform.client.lifecycle.scope.ClientScopes
import com.dreamdisplays.platform.client.lifecycle.scope.MainThread
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Re-picks every display's stream quality on a fixed interval as distance
 * and budget change.
 *
 * Runs on the client thread, only while in a world.
 */
object QualityRefresh : ClientSystem("quality-refresh", Stage.BACKGROUND) {
    private val interval = 2500.milliseconds

    override fun onWorldJoin(serverId: String) {
        ClientScopes.world.launch(MainThread) {
            while (isActive) {
                runCatching { LiveDisplays.current.getScreens().forEach(DisplayScreen::reloadQuality) }
                    .onFailure { e -> logger.warn("Quality refresh failed.", e) }
                delay(interval)
            }
        }
    }
}
