package com.dreamdisplays.core.server.utils.net

import com.dreamdisplays.shared.policy.CustomMediaPolicy
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * The single place that decides whether a player may point a display at
 * a custom link.
 */
object CustomMediaGate {
    private const val KEY_DISABLED = "customMediaDisabled"
    private const val KEY_HOST = "customMediaHostBlocked"
    private const val KEY_PERMISSION = "customMediaNoPermission"
    private const val KEY_INVALID = "invalidURL"
    private const val KEY_TOO_FAST = "customMediaTooFast"

    private const val CUSTOM_LINKS_PER_WINDOW = 8
    private const val WINDOW_MILLIS = 60_000L
    private const val MAX_TRACKED_PLAYERS = 1024

    private val recentCustomLinks = ConcurrentHashMap<UUID, ArrayDeque<Long>>()

    /**
     * @return the message key explaining why [url] is refused, or `null` when
     * it may be applied.
     */
    fun refusalKey(
        url: String,
        settings: CustomMediaPolicy.Settings,
        hasPermission: Boolean,
        playerId: UUID? = null,
    ): String? {
        val verdict = when (CustomMediaPolicy.evaluate(url, settings)) {
            CustomMediaPolicy.Verdict.ALLOWED ->
                if (!hasPermission && CustomMediaPolicy.isCustom(url)) KEY_PERMISSION else null

            CustomMediaPolicy.Verdict.DISABLED -> KEY_DISABLED
            CustomMediaPolicy.Verdict.HOST_BLOCKED, CustomMediaPolicy.Verdict.HOST_NOT_ALLOWED -> KEY_HOST
            CustomMediaPolicy.Verdict.MALFORMED -> KEY_INVALID
        }
        if (verdict != null) return verdict
        if (playerId == null || !CustomMediaPolicy.isCustom(url)) return null
        return if (recordAndCheck(playerId, System.currentTimeMillis())) null else KEY_TOO_FAST
    }

    /** Records one custom link for [playerId] at [nowMillis]. */
    private fun recordAndCheck(playerId: UUID, nowMillis: Long): Boolean {
        if (recentCustomLinks.size > MAX_TRACKED_PLAYERS) recentCustomLinks.clear()
        val stamps = recentCustomLinks.computeIfAbsent(playerId) { ArrayDeque() }
        synchronized(stamps) {
            while (stamps.isNotEmpty() && nowMillis - stamps.first() >= WINDOW_MILLIS) stamps.removeFirst()
            if (stamps.size >= CUSTOM_LINKS_PER_WINDOW) return false
            stamps.addLast(nowMillis)
            return true
        }
    }
}
