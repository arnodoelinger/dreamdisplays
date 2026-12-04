package com.dreamdisplays.platform.client.render.feature

/**
 * Whether a [AbstractRenderFeature] runs, cannot run here, or turned itself off after an error.
 */
enum class FeatureStatus {
    ACTIVE,
    UNAVAILABLE,
    FAILED,
}
