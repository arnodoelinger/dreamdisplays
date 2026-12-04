package com.dreamdisplays.platform.client.render.upload

import com.dreamdisplays.api.media.model.FramePixelFormat
import com.mojang.blaze3d.platform.NativeImage
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL30

/**
 * Describes the pixel format of a decoded video frame for GPU upload.
 */
enum class UploadPixelFormat(
    val bytesPerPixel: Int,
    val glFormat: Int,
    val nativeImageFormat: NativeImage.Format,
    val unpackAlignment: Int,
) {
    RGB24(
        bytesPerPixel = 3,
        glFormat = GL11.GL_RGB,
        nativeImageFormat = NativeImage.Format.RGB,
        unpackAlignment = 1
    ),
    RGBA32(
        bytesPerPixel = 4,
        glFormat = GL11.GL_RGBA,
        nativeImageFormat = NativeImage.Format.RGBA,
        unpackAlignment = 4
    ),
    R8(
        bytesPerPixel = 1,
        glFormat = GL30.GL_RED,
        nativeImageFormat = NativeImage.Format.LUMINANCE,
        unpackAlignment = 1
    ),
}

/**
 * Converts a [FramePixelFormat] to the corresponding [UploadPixelFormat] for GPU upload.
 */
fun FramePixelFormat.toUploadFormat(): UploadPixelFormat = when (this) {
    FramePixelFormat.RGB24 -> UploadPixelFormat.RGB24
    FramePixelFormat.RGBA32 -> UploadPixelFormat.RGBA32
    FramePixelFormat.R8 -> UploadPixelFormat.R8
}
