package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.event.DisplayEvent
import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.settings.DisplaySettings
import com.dreamdisplays.api.playback.model.DisplayAccess

/**
 * Default core implementation of [DisplayService].
 */
class DefaultDisplayService(
    private val lookup: DisplayLookup,
    private val mutations: DisplayMutationPort,
) : DisplayService {
    override fun getDisplay(id: DisplayId): DisplayInfo? = lookup.getDisplay(id)
    override fun listDisplays(): List<DisplayInfo> = lookup.listDisplays()
    override fun updateSettings(id: DisplayId, settings: DisplaySettings) = mutations.updateSettings(id, settings)
    override fun setUrl(id: DisplayId, url: String?, lang: String?) = mutations.setUrl(id, url, lang)
    override fun setAccess(id: DisplayId, access: DisplayAccess) = mutations.setAccess(id, access)
    override fun delete(id: DisplayId) = mutations.delete(id)
    override fun report(id: DisplayId) = mutations.report(id)
    override fun on(listener: (DisplayEvent) -> Unit): AutoCloseable = lookup.onDisplayEvent(listener)
}
