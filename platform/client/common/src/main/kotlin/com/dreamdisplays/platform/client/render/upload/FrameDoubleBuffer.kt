package com.dreamdisplays.platform.client.render.upload

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Two direct buffers for decoded frames: a decoder thread fills the back one and swaps,
 * the render thread reads [front].
 */
class FrameDoubleBuffer {
    private var back: ByteBuffer = EMPTY

    @Volatile
    var front: ByteBuffer = EMPTY; private set

    /**
     * Copies [size] bytes of [src] from its position, leaving [src] untouched,
     * and makes them [front].
     */
    fun publish(src: ByteBuffer, size: Int) {
        val next = ensureCapacity(back, size)
        next.clear()
        next.put(src.duplicate().limit(src.position() + size) as ByteBuffer)
        next.flip()
        back = front
        front = next
    }

    companion object {
        private val EMPTY: ByteBuffer = directBuffer(0)

        fun directBuffer(size: Int): ByteBuffer = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())

        fun ensureCapacity(buffer: ByteBuffer, size: Int): ByteBuffer =
            if (buffer.capacity() >= size) buffer else directBuffer(size)
    }
}
