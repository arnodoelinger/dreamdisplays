package com.dreamdisplays.api.media.stream

interface StreamSelector {
    /**
     * Select a stream.
     */
    fun select(streams: List<MediaStream>, preferences: StreamPreferences): StreamSet
}
