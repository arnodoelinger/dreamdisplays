package com.dreamdisplays.platform.client.display.command

/**
 * Every command [ScreenCommands] applies to a display, as seen by
 * [DisplayCommandHandler]s.
 */
enum class DisplayCommand {
    UPDATE_SETTINGS,
    SET_URL,
    SET_ACCESS,
    SET_LOOP,
    SET_POWERED,
    SET_AUDIO_RANGE,
    QUEUE_ADD,
    DELETE,
    REPORT,
    PLAY,
    PAUSE,
    STOP,
    SEEK,
    SEEK_RELATIVE,
    SET_VOLUME,
    SET_QUALITY,
    SET_AUDIO_TRACK,
    SET_SUBTITLE_TRACK,
    SET_BRIGHTNESS,
    MUTE,
    RESTART,
    SET_MODE,
    RETRY,
    START_WATCH_PARTY,
    SET_WATCH_PARTY_READY,
    BEGIN_WATCH_PARTY,
    END_WATCH_PARTY,
    RESTART_WATCH_PARTY,
    CLOSE_WATCH_PARTY,
}
