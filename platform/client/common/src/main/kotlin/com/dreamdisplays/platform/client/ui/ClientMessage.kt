package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent

/**
 * Every translation key the client code addresses by name.
 */
enum class ClientMessage(val key: String) {
    ACCESS_EVERYONE("dreamdisplays.access.everyone"),
    ACCESS_LOCKED("dreamdisplays.access.locked"),
    ACCESS_REGION("dreamdisplays.access.region"),
    ACCESS_STAFF("dreamdisplays.access.staff"),
    BUTTON_ACCESS("dreamdisplays.button.access"),
    BUTTON_ACCESS_TOOLTIP_1("dreamdisplays.button.access.tooltip.1"),
    BUTTON_ACCESS_TOOLTIP_2("dreamdisplays.button.access.tooltip.2"),
    BUTTON_ACCESS_TOOLTIP_3("dreamdisplays.button.access.tooltip.3"),
    BUTTON_ACCESS_TOOLTIP_4("dreamdisplays.button.access.tooltip.4"),
    BUTTON_ACCESS_TOOLTIP_5("dreamdisplays.button.access.tooltip.5"),
    BUTTON_ACCESS_TOOLTIP_6("dreamdisplays.button.access.tooltip.6"),
    BUTTON_ACCESS_TOOLTIP_NO_REGION("dreamdisplays.button.access.tooltip.no_region"),
    BUTTON_AUDIO3D("dreamdisplays.button.audio3d"),
    BUTTON_AUDIO3D_TOOLTIP_1("dreamdisplays.button.audio3d.tooltip.1"),
    BUTTON_AUDIO3D_TOOLTIP_2("dreamdisplays.button.audio3d.tooltip.2"),
    BUTTON_AUDIO3D_TOOLTIP_3("dreamdisplays.button.audio3d.tooltip.3"),
    BUTTON_AUDIO3D_TOOLTIP_4("dreamdisplays.button.audio3d.tooltip.4"),
    BUTTON_AUDIO3D_TOOLTIP_5("dreamdisplays.button.audio3d.tooltip.5"),
    BUTTON_AUDIO3D_TOOLTIP_6("dreamdisplays.button.audio3d.tooltip.6"),
    BUTTON_BRIGHTNESS("dreamdisplays.button.brightness"),
    BUTTON_BRIGHTNESS_TOOLTIP_1("dreamdisplays.button.brightness.tooltip.1"),
    BUTTON_BRIGHTNESS_TOOLTIP_2("dreamdisplays.button.brightness.tooltip.2"),
    BUTTON_BRIGHTNESS_TOOLTIP_3("dreamdisplays.button.brightness.tooltip.3"),
    BUTTON_DELETE("dreamdisplays.button.delete"),
    BUTTON_LOOP("dreamdisplays.button.loop"),
    BUTTON_LOOP_TOOLTIP_1("dreamdisplays.button.loop.tooltip.1"),
    BUTTON_LOOP_TOOLTIP_2("dreamdisplays.button.loop.tooltip.2"),
    BUTTON_LOOP_TOOLTIP_3("dreamdisplays.button.loop.tooltip.3"),
    BUTTON_LOOP_TOOLTIP_4("dreamdisplays.button.loop.tooltip.4"),
    BUTTON_POWERED("dreamdisplays.button.powered"),
    BUTTON_POWERED_TOOLTIP_1("dreamdisplays.button.powered.tooltip.1"),
    BUTTON_POWERED_TOOLTIP_2("dreamdisplays.button.powered.tooltip.2"),
    BUTTON_POWERED_TOOLTIP_3("dreamdisplays.button.powered.tooltip.3"),
    BUTTON_POWERED_TOOLTIP_4("dreamdisplays.button.powered.tooltip.4"),
    BUTTON_AUDIO_RANGE("dreamdisplays.button.audio_range"),
    BUTTON_AUDIO_RANGE_TOOLTIP_1("dreamdisplays.button.audio_range.tooltip.1"),
    BUTTON_AUDIO_RANGE_TOOLTIP_2("dreamdisplays.button.audio_range.tooltip.2"),
    BUTTON_AUDIO_RANGE_TOOLTIP_3("dreamdisplays.button.audio_range.tooltip.3"),
    MODE_AUDIO_RANGE_AUTO("dreamdisplays.mode.audio_range_auto"),
    BUTTON_QUALITY("dreamdisplays.button.quality"),
    BUTTON_QUALITY_TOOLTIP_1("dreamdisplays.button.quality.tooltip.1"),
    BUTTON_QUALITY_TOOLTIP_2("dreamdisplays.button.quality.tooltip.2"),
    BUTTON_QUALITY_TOOLTIP_4("dreamdisplays.button.quality.tooltip.4"),
    BUTTON_QUALITY_TOOLTIP_5("dreamdisplays.button.quality.tooltip.5"),
    BUTTON_REPORT("dreamdisplays.button.report"),
    BUTTON_SUGGESTIONS("dreamdisplays.button.suggestions"),
    BUTTON_SYNCHRONIZATION("dreamdisplays.button.synchronization"),
    BUTTON_SYNCHRONIZATION_TOOLTIP_1("dreamdisplays.button.synchronization.tooltip.1"),
    BUTTON_SYNCHRONIZATION_TOOLTIP_2("dreamdisplays.button.synchronization.tooltip.2"),
    BUTTON_SYNCHRONIZATION_TOOLTIP_3("dreamdisplays.button.synchronization.tooltip.3"),
    BUTTON_SYNCHRONIZATION_TOOLTIP_4("dreamdisplays.button.synchronization.tooltip.4"),
    BUTTON_SYNCHRONIZATION_TOOLTIP_5("dreamdisplays.button.synchronization.tooltip.5"),
    BUTTON_SYNCHRONIZATION_TOOLTIP_6("dreamdisplays.button.synchronization.tooltip.6"),
    ERROR_KIND_DECODE("dreamdisplays.error.kind.decode"),
    ERROR_KIND_GEOBLOCKED("dreamdisplays.error.kind.geoblocked"),
    ERROR_KIND_NETWORK("dreamdisplays.error.kind.network"),
    ERROR_KIND_NOTFOUND("dreamdisplays.error.kind.notfound"),
    ERROR_KIND_TIMEOUT("dreamdisplays.error.kind.timeout"),
    ERROR_KIND_UNKNOWN("dreamdisplays.error.kind.unknown"),
    ERROR_LOADINGERROR_HINT("dreamdisplays.error.loadingerror.hint"),
    MESSAGE_OUTDATED_SERVER("dreamdisplays.message.outdated_server"),
    MODE_AUDIO_ADVANCED("dreamdisplays.mode.audio_advanced"),
    MODE_AUDIO_ENHANCED("dreamdisplays.mode.audio_enhanced"),
    MODE_AUDIO_OFF("dreamdisplays.mode.audio_off"),
    MODE_BROADCAST("dreamdisplays.mode.broadcast"),
    MODE_LOCAL("dreamdisplays.mode.local"),
    MODE_LOOP_ON("dreamdisplays.mode.loop_on"),
    MODE_LOOP_OFF("dreamdisplays.mode.loop_off"),
    MODE_POWERED_ON("dreamdisplays.mode.powered_on"),
    MODE_POWERED_OFF("dreamdisplays.mode.powered_off"),
    MODE_SYNCED("dreamdisplays.mode.synced"),
    MODE_WATCH_PARTY("dreamdisplays.mode.watch_party"),
    SORT_MY_LINKS("dreamdisplays.sort.my_links"),
    SORT_NEWEST("dreamdisplays.sort.newest"),
    SORT_POPULARITY("dreamdisplays.sort.popularity"),
    SORT_RELEVANCE("dreamdisplays.sort.relevance"),
    SORT_STREAMS("dreamdisplays.sort.streams"),
    SORT_UNWATCHED("dreamdisplays.sort.unwatched"),
    SORT_WATCHED("dreamdisplays.sort.watched"),
    SUGGESTIONS_EMPTY("dreamdisplays.suggestions.empty"),
    SUGGESTIONS_ERROR("dreamdisplays.suggestions.error"),
    SUGGESTIONS_LOADING("dreamdisplays.suggestions.loading"),
    SUGGESTIONS_NO_LINKS("dreamdisplays.suggestions.no_links"),
    SUGGESTIONS_SEARCH("dreamdisplays.suggestions.search"),
    SUGGESTIONS_UNAVAILABLE("dreamdisplays.suggestions.unavailable"),
    UI_BILIBILI("dreamdisplays.ui.bilibili"),
    UI_CUSTOM("dreamdisplays.ui.custom"),
    UI_ERROR("dreamdisplays.ui.error"),
    UI_KICK("dreamdisplays.ui.kick"),
    UI_LIKES("dreamdisplays.ui.likes"),
    UI_NEW("dreamdisplays.ui.new"),
    UI_PREVIEW("dreamdisplays.ui.preview"),
    UI_SCHEDULE_PAUSE("dreamdisplays.ui.schedule_pause"),
    UI_SCHEDULE_PLAY("dreamdisplays.ui.schedule_play"),
    UI_SETTINGS("dreamdisplays.ui.settings"),
    UI_SETTINGS_SEARCH("dreamdisplays.ui.settings_search"),
    UI_SETTINGS_SEARCH_EMPTY("dreamdisplays.ui.settings_search_empty"),
    UI_SUBTITLES_OFF("dreamdisplays.ui.subtitles_off"),
    UI_TITLE("dreamdisplays.ui.title"),
    UI_TWITCH("dreamdisplays.ui.twitch"),
    UI_VIEWS_SHORT("dreamdisplays.ui.views_short"),
    UI_VIMEO("dreamdisplays.ui.vimeo"),
    UI_WAITING("dreamdisplays.ui.waiting"),
    UI_WATCHING("dreamdisplays.ui.watching"),

    ;

    /**
     * This message as a translatable component, with [args] filling its
     * placeholders.
     */
    fun component(vararg args: Any): MutableComponent = translatableText(key, *args)

    /**
     * This message translated to the current language, with [args] filling its
     * placeholders.
     */
    fun text(vararg args: Any): String = component(*args).string
}
