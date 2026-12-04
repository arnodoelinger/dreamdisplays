package com.dreamdisplays.platform.client.feature.focus

import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage

/** Runs the [FocusMute] thread for the client's whole life. */
object FocusWatch : ClientSystem("focus-watch", Stage.FEATURES) {
    override fun onStart() {
        FocusMute().start()
    }

    override fun onStop() {
        FocusMute.instance?.interrupt()
    }
}
