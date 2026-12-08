package com.dreamdisplays.media.player.nativebridge

import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.util.OsInfo
import org.slf4j.LoggerFactory
import java.io.File

/**
 * Downloads and unpacks `FFmpeg` shared libraries from BtbN for the
 * in-process libav backend.
 */
object LavFfmpeg {
    private val logger = LoggerFactory.getLogger(javaClass)
    private const val FFMPEG_VERSION = "9.1"

    private class Source(val arch: String, val extension: String, val libDir: String)

    private fun url(source: Source): String =
        "${FFmpegBinary.BTBN_RELEASES}/latest/ffmpeg-n$FFMPEG_VERSION-latest-" +
                "${source.arch}-lgpl-shared-$FFMPEG_VERSION.${source.extension}"

    /**
     * Ensures [dir] contains `FFmpeg` libraries, downloading
     * and unpacking them on first run.
     */
    fun ensure(dir: File): Boolean {
        if (hasFfmpeg(dir)) return true
        val source = when {
            OsInfo.isMac -> return false
            OsInfo.isWindows -> if (OsInfo.isArm64) {
                Source("winarm64", "zip", "bin")
            } else {
                Source("win64", "zip", "bin")
            }
            else -> if (OsInfo.isArm64) {
                Source("linuxarm64", "tar.xz", "lib")
            } else {
                Source("linux64", "tar.xz", "lib")
            }
        }
        logger.info("FFmpeg libraries not found — downloading from BtbN builds...")
        val ok = runCatching {
            SourceLoader.downloadAndExtract(url(source), dir.toPath(), "FFmpeg libraries", null) { name ->
                File(name).name.takeIf { wantedEntry(name, source.libDir) }
            }
            hasFfmpeg(dir)
        }.getOrElse { e ->
            logger.warn("Could not provision FFmpeg libraries (${e.javaClass.simpleName}: ${e.message}).")
            false
        }
        return ok
    }

    private fun hasFfmpeg(dir: File): Boolean =
        dir.listFiles()?.any { it.isFile && it.name.lowercase().let { n -> "avcodec" in n && isSharedLibrary(n) } } == true

    private fun isSharedLibrary(name: String): Boolean = name.endsWith(".dll") || name.endsWith(".dylib") || ".so" in name

    private fun wantedEntry(entryName: String, libDir: String): Boolean {
        val parts = entryName.split('/')
        val leaf = parts.last()
        return parts.size >= 2 && parts[parts.size - 2] == libDir && isSharedLibrary(leaf.lowercase()) ||
                leaf.equals("LICENSE.txt", ignoreCase = true) && parts.size <= 2
    }
}
