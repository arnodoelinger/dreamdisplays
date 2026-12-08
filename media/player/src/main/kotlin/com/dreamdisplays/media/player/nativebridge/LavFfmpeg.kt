package com.dreamdisplays.media.player.nativebridge

import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.util.OsInfo
import com.dreamdisplays.util.net.DreamHttpClient
import kotlinx.io.IOException
import org.slf4j.LoggerFactory
import java.io.File
import java.net.URI

/**
 * Downloads and unpacks `FFmpeg` shared libraries from BtbN for the
 * in-process libav backend.
 */
object LavFfmpeg {
    private val logger = LoggerFactory.getLogger(javaClass)
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/BtbN/FFmpeg-Builds/releases/latest"
    private const val FFMPEG_BRANCH_SUFFIX = "9.0"

    private class Source(val arch: String, val extension: String, val libDir: String, val pinnedSha256: String)

    private fun pinnedUrl(source: Source): String =
        "${FFmpegBinary.BTBN_RELEASES}/${FFmpegBinary.BTBN_PINNED_TAG}/ffmpeg-${FFmpegBinary.BTBN_PINNED_BUILD}-" +
                "${source.arch}-lgpl-shared-$FFMPEG_BRANCH_SUFFIX.${source.extension}"

    /**
     * Ensures [dir] contains `FFmpeg` libraries, downloading
     * and unpacking them on first run.
     */
    fun ensure(dir: File): Boolean {
        if (hasFfmpeg(dir)) return true
        val source = when {
            OsInfo.isMac -> return false
            OsInfo.isWindows -> if (OsInfo.isArm64) {
                Source("winarm64", "zip", "bin", "ecc92575ff78c2c6e3cc24e05de9b5f34ed93fb3b78c5d829f6c98317707011a")
            } else {
                Source("win64", "zip", "bin", "499fa5e468f9ea6a4d38647f81f9ca4a9ac33655f30faf54b7a800ca9f4d6e5f")
            }
            else -> if (OsInfo.isArm64) {
                Source("linuxarm64", "tar.xz", "lib", "2231a5b173be5961c628220de93f28ddd0316674148e8564dd8241704bb23fb4")
            } else {
                Source("linux64", "tar.xz", "lib", "6e3fc3aaabeff05d18c48a1353a67354b530d5d8d3d93aa0698e3b548b59ef5a")
            }
        }
        logger.info("FFmpeg libraries not found — downloading from BtbN builds...")
        val attempts: List<() -> Pair<String, String?>> = [
            { pinnedUrl(source) to source.pinnedSha256 },
            { resolveLatestAssetUrl(source) to null },
        ]
        for (attempt in attempts) {
            val ok = runCatching {
                val (url, sha256) = attempt()
                SourceLoader.downloadAndExtract(url, dir.toPath(), "FFmpeg libraries", sha256) { name ->
                    File(name).name.takeIf { wantedEntry(name, source.libDir) }
                }
                hasFfmpeg(dir)
            }.getOrElse { e ->
                logger.warn("Could not provision FFmpeg libraries (${e.javaClass.simpleName}: ${e.message}).")
                false
            }
            if (ok) return true
        }
        return false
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

    @Throws(IOException::class)
    private fun resolveLatestAssetUrl(source: Source): String {
        val pattern = Regex(
            "^ffmpeg-n9\\..*-${Regex.escape(source.arch)}-lgpl-shared-${Regex.escape(FFMPEG_BRANCH_SUFFIX)}\\.${Regex.escape(source.extension)}$"
        )
        val json = DreamHttpClient.readText(
            LATEST_RELEASE_API,
            DreamHttpClient.RequestOptions(
                headers = DreamHttpClient.headersOf(
                    "User-Agent" to "DreamDisplays-bootstrap",
                    "Accept" to "application/vnd.github+json",
                ),
                connectTimeoutMs = 15_000,
                readTimeoutMs = 60_000,
            ),
        )
        return Regex(""""browser_download_url"\s*:\s*"([^"]+)"""")
            .findAll(json)
            .map { it.groupValues[1].replace("\\/", "/") }
            .firstOrNull { pattern.matches(File(URI.create(it).path).name) }
            ?: throw IOException("No BtbN FFmpeg asset matched ${pattern.pattern}.")
    }
}
