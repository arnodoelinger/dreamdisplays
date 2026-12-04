package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Re-picks every display's stream quality on a fixed interval as distance
 * and budget change.
 */
object QualityRefresh : ClientSystem("quality-refresh", Stage.BACKGROUND) {
    private val interval = 2500.milliseconds
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStart() {
        scope.launch {
            while (isActive) {
                runCatching { LiveDisplays.current.getScreens().forEach(DisplayScreen::reloadQuality) }
                    .onFailure { e -> logger.warn("Quality refresh failed.", e) }
                delay(interval)
            }
        }
    }

    override fun onStop() {
        scope.cancel()
    }
}
