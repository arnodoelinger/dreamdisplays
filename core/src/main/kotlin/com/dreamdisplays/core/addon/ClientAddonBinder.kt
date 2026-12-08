package com.dreamdisplays.core.addon

import com.dreamdisplays.api.Display
import com.dreamdisplays.api.Displays
import com.dreamdisplays.api.addon.AddonContext
import com.dreamdisplays.api.addon.OnDisplay
import com.dreamdisplays.api.addon.OnFailed
import com.dreamdisplays.api.addon.OnPlaying
import com.dreamdisplays.api.display.model.property.DisplayState
import com.dreamdisplays.api.lifecycle
import com.dreamdisplays.api.media.model.DreamMediaException
import org.slf4j.LoggerFactory

/**
 * Binds `@OnDisplay`, `@OnPlaying` and `@OnFailed` on the client.
 */
class ClientAddonBinder(private val displays: () -> Displays) : AddonBinder {
    private val logger = LoggerFactory.getLogger(ClientAddonBinder::class.java)

    override fun bind(addon: Any, context: AddonContext) {
        findAnnotated(addon, OnDisplay::class.java, Display::class.java).forEach { method ->
            context.own(displays().each { display -> method.callSafely(logger, display) })
        }
        findAnnotated(addon, OnPlaying::class.java, Display::class.java, DisplayState.Playing::class.java).forEach { method ->
            context.own(displays().each { display ->
                context.own(display.lifecycle { onPlaying { state -> method.callSafely(logger, display, state) } })
            })
        }
        findAnnotated(addon, OnFailed::class.java, Display::class.java, DreamMediaException::class.java).forEach { method ->
            context.own(displays().each { display ->
                context.own(display.lifecycle { onFailed { error -> method.callSafely(logger, display, error) } })
            })
        }
    }
}
