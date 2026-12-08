package com.dreamdisplays.core.render

import com.dreamdisplays.api.media.sink.DecodedVideoFrame

/**
 * Uploads decoded video frames into platform-owned textures.
 */
interface TextureUploaderService : AutoCloseable {
    /**
     * Uploads [frame] and returns the texture handle that now contains it.
     */
    fun upload(frame: DecodedVideoFrame): TextureHandle

    /**
     * Releases the platform texture represented by [handle].
     */
    fun release(handle: TextureHandle)
}
