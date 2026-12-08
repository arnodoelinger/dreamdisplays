package com.dreamdisplays.platform.client.lifecycle.scope

import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Coroutine scopes bound to the lifecycle: [client] lives until the game stops, [world] until
 * the player leaves the current world.
 *
 * Work launched there cannot outlive what it touches.
 */
object ClientScopes : ClientSystem("scopes", Stage.CORE) {
    private val clientJob = SupervisorJob()

    @Volatile
    private var worldScope: CoroutineScope = closedScope()

    val client: CoroutineScope = CoroutineScope(clientJob + Dispatchers.IO + CoroutineName("DD-Client"))
    val world: CoroutineScope get() = worldScope

    /**
     * A child of [client] for one owner, e.g. one video load;
     * cancel it to drop that owner's work.
     */
    fun child(name: String): CoroutineScope =
        CoroutineScope(SupervisorJob(clientJob) + Dispatchers.IO + CoroutineName(name))

    override fun onWorldJoin(serverId: String) {
        worldScope.cancel()
        worldScope = CoroutineScope(SupervisorJob(clientJob) + Dispatchers.IO + CoroutineName("DD-World"))
    }

    override fun onWorldLeave() {
        worldScope.cancel()
        worldScope = closedScope()
    }

    override fun onStop() {
        clientJob.cancel()
    }

    private fun closedScope(): CoroutineScope = CoroutineScope(Job().apply { cancel() })
}
