package com.dreamdisplays.media.player.process

import com.dreamdisplays.media.player.util.daemon
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.util.OsInfo
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit

/** `FFmpeg` binary downloader. **/
object FFmpegBinary {
    private val logger = LoggerFactory.getLogger(javaClass)
    private const val CACHE_ROOT = "./dreamdisplays/ffmpeg"
    internal const val BTBN_RELEASES = "https://github.com/BtbN/FFmpeg-Builds/releases/download"
    internal const val BTBN_PINNED_TAG = "autobuild-2026-11-21-12-37"
    internal const val BTBN_PINNED_BUILD = "n9.0.2-61-gd59078794d"

    private const val FFMPEG_VERSION = "9.0"

    @Volatile
    private var cachedPath: String? = null

    /** Returns the path to a usable `FFmpeg` binary, resolving and caching it on the first call. */
    fun getPath(): String? {
        cachedPath?.let { return it }
        synchronized(this) {
            cachedPath?.let { return it }
            cachedPath = resolve()
            return cachedPath
        }
    }

    /**
     * Resolves the `FFmpeg` binary in the background to minimize latency on first use, and probes
     * its optional filters while it is there — otherwise that probe spawns its own `ffmpeg -filters`
     * synchronously inside the first playback launch, right where latency is most visible.
     */
    fun prewarmAsync() {
        daemon({
            runCatching {
                val path = getPath()
                if (path != null) FFmpegCapabilities.hasFilter(path, "scale_vt")
                HwAccelBackend.detectDefault()
            }.onFailure { e -> logger.warn("Prewarm failed", e) }
        }, "FFmpeg-prewarm").start()
    }

    private fun resolve(): String? {
        val p = detectPlatform() ?: run {
            logger.warn("No bundled binary URL for this OS / arch; trying system FFmpeg.")
            return findSystemFfmpeg()
        }
        val cacheDir = File("$CACHE_ROOT/${p.key}-$FFMPEG_VERSION")
        val binary = File(cacheDir, p.binaryName)
        if (binary.isFile && binary.length() > 0 && binary.canExecute()) {
            logger.info("Using binary: ${binary.absolutePath}.")
            return binary.absolutePath
        }
        for ((url, sha256) in p.downloads) {
            val downloaded = runCatching {
                SourceLoader.downloadAndExtract(url, cacheDir.toPath(), "FFmpeg", sha256) { name ->
                    p.binaryName.takeIf { name.endsWith(p.entrySuffix) && "__MACOSX" !in name }
                }
                if (!binary.isFile || binary.length() == 0L) throw IOException("Extracted binary is missing or empty.")
                SourceLoader.makeExecutable(binary.toPath())
                deleteStaleBuilds(p.key)
                binary.absolutePath
            }.onFailure { e -> logger.warn("Download from $url failed", e) }.getOrNull()
            if (downloaded != null) return downloaded
        }
        logger.error("All FFmpeg downloads failed, falling back to system ffmpeg.")
        return findSystemFfmpeg()
    }

    private fun deleteStaleBuilds(platformKey: String) {
        val current = "$platformKey-$FFMPEG_VERSION"
        File(CACHE_ROOT).listFiles()
            ?.filter { it.isDirectory && it.name != current && (it.name == platformKey || it.name.startsWith("$platformKey-")) }
            ?.forEach { stale ->
                if (stale.deleteRecursively()) logger.info("Removed stale FFmpeg build: ${stale.name}.")
            }
    }

    private fun findSystemFfmpeg(): String? {
        val candidates = ["ffmpeg", "/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg", "/usr/bin/ffmpeg"]
        for (candidate in candidates) {
            runCatching {
                val p = ProcessBuilder(candidate, "-version").redirectErrorStream(true).start()
                daemon({ runCatching { p.inputStream.transferTo(OutputStream.nullOutputStream()) } }, "FFmpeg-version-drain")
                    .start()
                if (p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    logger.info("Using system ffmpeg: $candidate...")
                    return candidate
                }
                p.destroyForcibly()
            }
        }
        logger.error("FFmpeg not found (no download succeeded, no system binary).")
        return null
    }

    private fun detectPlatform(): Platform? {
        val btbn = { arch: String, ext: String, sha256: String ->
            [
                "$BTBN_RELEASES/$BTBN_PINNED_TAG/ffmpeg-$BTBN_PINNED_BUILD-$arch-gpl-$FFMPEG_VERSION.$ext" to sha256,
                "$BTBN_RELEASES/latest/ffmpeg-n9.1-latest-$arch-gpl-9.1.$ext" to null,
                "$BTBN_RELEASES/latest/ffmpeg-master-latest-$arch-gpl.$ext" to null,
            ]
        }
        return when {
            OsInfo.isWindows -> if (OsInfo.isArm) null else Platform(
                "windows-x64",
                btbn("win64", "zip", "af402c660610929e7bb795013372aef22da756f10b3c0c785aa62fabd328e237"),
                "ffmpeg.exe",
                "/bin/ffmpeg.exe",
            )
            OsInfo.isMac -> if (OsInfo.isArm) {
                Platform(
                    "macos-aarch64",
                    [
                        "https://ffmpeg.martin-riedl.de/download/macos/arm64/1795207104_9.1/ffmpeg.zip" to
                                "1f66e9a690a7f1c9e60b012379f8869c11818d1797f45b21dbb2f2564ba61ae1",
                        "https://ffmpeg.martin-riedl.de/redirect/latest/macos/arm64/release/ffmpeg.zip" to null,
                    ],
                    "ffmpeg",
                    "ffmpeg",
                )
            } else {
                Platform(
                    "macos-x64",
                    [
                        "https://evermeet.cx/ffmpeg/ffmpeg-9.0.2.zip" to
                                "4acc0be580f9b2788029eb7bd4d645ff87968911b0a62aeeb3940d42d54558d5",
                    ],
                    "ffmpeg",
                    "ffmpeg",
                )
            }
            OsInfo.isArm -> Platform(
                "linux-aarch64",
                btbn("linuxarm64", "tar.xz", "beed6cce0226be087e78c691c15ec91e48f78ab2ca6aca0a017365ad9b19eb92"),
                "ffmpeg",
                "/bin/ffmpeg",
            )
            else -> Platform(
                "linux-x64",
                btbn("linux64", "tar.xz", "010499a8a9855e477b1a0ebfa9602832526ec80eb306b58213a2b6cda7149607"),
                "ffmpeg",
                "/bin/ffmpeg",
            )
        }
    }

    private class Platform(
        val key: String,
        val downloads: List<Pair<String, String?>>,
        val binaryName: String,
        val entrySuffix: String,
    )
}
