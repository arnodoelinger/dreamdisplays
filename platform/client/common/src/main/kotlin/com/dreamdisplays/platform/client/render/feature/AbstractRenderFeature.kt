package com.dreamdisplays.platform.client.render.feature

import org.slf4j.LoggerFactory
import java.util.concurrent.CopyOnWriteArrayList

/**
 * A feature of the rendering environment that may be unavailable or
 * fail at runtime.
 */
internal abstract class AbstractRenderFeature(val name: String) {
    @Volatile
    var failure: String? = null; private set

    protected abstract val available: Boolean

    val status: FeatureStatus
        get() = when {
            failure != null -> FeatureStatus.FAILED
            !available -> FeatureStatus.UNAVAILABLE
            else -> FeatureStatus.ACTIVE
        }

    val isActive: Boolean get() = failure == null && available

    init {
        registered += this
    }

    /**
     * Runs [block] when active; an error turns the feature off and
     * yields [fallback].
     */
    @Suppress("SameParameterValue")
    protected inline fun <T> guard(fallback: T, block: () -> T): T {
        if (!isActive) return fallback
        return try {
            block()
        } catch (e: Throwable) {
            fail(e)
            fallback
        }
    }

    /**
     * Turns the feature off for the session because of [error].
     */
    protected fun fail(error: Throwable) {
        if (failure != null) return
        failure = error.message ?: error::class.java.name
        logger.warn("{} disabled for this session: {}.", name, failure)
    }

    @Suppress("ConvertToExplicitBackingFields")
    companion object {
        private val logger = LoggerFactory.getLogger(AbstractRenderFeature::class.java)
        private val registered = CopyOnWriteArrayList<AbstractRenderFeature>()

        val all: List<AbstractRenderFeature> get() = registered
    }
}
