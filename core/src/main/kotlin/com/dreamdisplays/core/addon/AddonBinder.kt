package com.dreamdisplays.core.addon

import com.dreamdisplays.api.addon.AddonContext

/**
 * Connects an addon's annotated methods to the events of one side.
 */
fun interface AddonBinder {
    fun bind(addon: Any, context: AddonContext)
}
