package com.dreamdisplays.media.source.youtube.cookie

import com.dreamdisplays.media.runtime.system.Processes
import com.dreamdisplays.media.source.youtube.ResolverConfig
import com.dreamdisplays.media.source.youtube.binary.YtDlpBinary
import com.dreamdisplays.util.DreamCoroutines
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import org.slf4j.LoggerFactory
import java.io.RandomAccessFile
import java.net.URI
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit

/**
 * Everything cookie-related for YouTube access: resolving which browser to export from (opt-in via config),
 * maintaining the exported cookie file.
 */
class YtCookieManager {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val cookieFile: Path get() = YtDlpBinary.bundledDir.resolve("cookies.txt")

    @Volatile
    private var resolvedBrowser: String? = null

    @Volatile
    private var browserResolved: Boolean = false

    @Volatile
    private var browserResolvedAt: Long = 0

    @Volatile
    private var cachedHeader: String? = null

    @Volatile
    private var headerExportedAt: Long = 0

    @Volatile
    private var unavailableThisSession = false

    @Volatile
    private var masterSanitized = false
    private val refreshInProgress = atomic(false)

    /**
     * True when the user explicitly disabled browser cookies in the config.
     */
    fun disabledByConfig(): Boolean =
        ResolverConfig.ytdlpCookieSource.isDisabled

    /**
     * Resolves the browser and exports the header in the background to cut first-fetch latency.
     */
    fun prewarm() {
        resolveBrowser()
        header()
    }

    /**
     * Appends proxy and cookie arguments to the `yt-dlp` command [args]. Prefers a materialized
     * cookies.txt (copied to a temp file so concurrent processes don't clobber each other); falls
     * back to `--cookies-from-browser`. Returns the temp copy to delete after the process exits.
     */
    fun appendArgs(args: MutableList<String>, url: String): Path? {
        val proxy = ResolverConfig.ytdlpProxy.trim()
        if (proxy.isNotEmpty()) {
            args.add("--proxy")
            args.add(proxy)
        }
        if (disabledByConfig()) return null
        if (!isYouTubeUrl(url)) return null

        val master = cookieFile
        if (!Files.exists(master) && !unavailableThisSession) ensureMaterialized(master)
        if (Files.exists(master)) {
            if (!masterSanitized) {
                restrictToYouTube(master)
                masterSanitized = true
            }
            val tempCopy = runCatching {
                val target = Files.createTempFile(YtDlpBinary.bundledDir, "cookies-", ".txt")
                Files.copy(master, target, StandardCopyOption.REPLACE_EXISTING)
                target
            }.onFailure { e ->
                logger.warn("Failed to create temp cookies copy, using master file: ${e.message}")
            }.getOrNull()
            args.add("--cookies")
            args.add((tempCopy ?: master).toString())
            runCatching {
                val age = System.currentTimeMillis() - Files.getLastModifiedTime(master).toMillis()
                if (age >= COOKIE_REFRESH_MS) refreshAsync()
            }
            return tempCopy
        }
        if (!unavailableThisSession) {
            resolveBrowser()?.let {
                args.add("--cookies-from-browser")
                args.add(it)
            }
        }
        return null
    }

    /**
     * Returns the cached cookie header for plain HTTP clients, re-exporting if the TTL has expired.
     */
    fun header(): String? {
        if (disabledByConfig()) return null
        val cached = cachedHeader
        val now = System.currentTimeMillis()
        if (cached != null && (now - headerExportedAt) < COOKIE_REFRESH_MS) return cached
        synchronized(this) {
            if (cachedHeader != null && (System.currentTimeMillis() - headerExportedAt) < COOKIE_REFRESH_MS) {
                return cachedHeader
            }
            return runCatching {
                val header = exportHeader()
                cachedHeader = header
                headerExportedAt = System.currentTimeMillis()
                header
            }.getOrElse { e ->
                logger.warn("Cookie export failed: ${e.message}")
                cachedHeader
            }
        }
    }

    private fun ensureMaterialized(master: Path) {
        if (resolveBrowser() == null) return
        runCatching {
            Files.createDirectories(EXPORT_LOCK_FILE.parent)
            RandomAccessFile(EXPORT_LOCK_FILE.toFile(), "rw").use { raf ->
                raf.channel.lock().use {
                    if (Files.exists(master)) return
                    runCatching { exportHeader() }.onFailure { e ->
                        logger.warn("Synchronous cookie export failed: ${e.message}")
                    }
                    if (!Files.exists(master)) {
                        unavailableThisSession = true
                        logger.warn(
                            "Cookie export produced no file. Disabling browser cookie lookups for this session. Public videos will still work."
                        )
                    }
                }
            }
        }.onFailure { e ->
            logger.warn("Could not acquire cookie export lock: ${e.message}")
        }
    }

    private fun refreshAsync() {
        if (!refreshInProgress.compareAndSet(expect = false, update = true)) return
        DreamCoroutines.clientIo.launch {
            try {
                exportHeader()
            } catch (_: Exception) {
            } finally {
                refreshInProgress.value = false
            }
        }
    }

    @Throws(IOException::class)
    private fun exportHeader(): String? {
        val browser = resolveBrowser() ?: return null
        val binary = YtDlpBinary.resolve()
        val master = cookieFile
        Files.createDirectories(master.parent)

        val pb = ProcessBuilder(
            binary,
            "--cookies-from-browser", browser,
            "--cookies", master.toString(),
            "--simulate", "--quiet", "--no-warnings",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        )
        pb.redirectErrorStream(true)
        val p = pb.start()
        runCatching { p.outputStream.close() }
        val drainer = Processes.drainAsync(p.inputStream)
        runCatching {
            if (!p.waitFor(15, TimeUnit.SECONDS)) {
                Processes.destroyTree(p)
                unavailableThisSession = true
                throw IOException("Cookie export timed out.")
            }
        }.onFailure { e ->
            if (e !is InterruptedException) throw e
            Processes.destroyTree(p)
            Thread.currentThread().interrupt()
            throw IOException("Interrupted", e)
        }
        runCatching { drainer.join(500) }

        if (!Files.exists(master)) return null
        restrictToYouTube(master)
        masterSanitized = true
        val lines = Files.readAllLines(master, StandardCharsets.UTF_8)
        val sb = StringBuilder()
        for (line in lines) {
            if (line.startsWith("#") || line.isBlank()) continue
            val parts = line.split("\t")
            if (parts.size < 7) continue
            if (!isYouTubeCookieDomain(parts[0])) continue
            if (sb.isNotEmpty()) sb.append("; ")
            sb.append(parts[5]).append("=").append(parts[6])
        }
        val result = sb.toString()
        if (result.isEmpty()) return null
        logger.debug("Exported ${lines.size} cookie lines, header ${result.length} chars.")
        return result
    }

    private fun resolveBrowser(): String? {
        val now = System.currentTimeMillis()
        if (browserResolved && resolvedBrowser != null) return resolvedBrowser
        if (browserResolved && (now - browserResolvedAt) < BROWSER_RETRY_MS) return null
        synchronized(this) {
            if (browserResolved && resolvedBrowser != null) return resolvedBrowser
            if (browserResolved && (now - browserResolvedAt) < BROWSER_RETRY_MS) return null
            val cookieSource = ResolverConfig.ytdlpCookieSource

            if (disabledByConfig()) {
                browserResolved = true
                resolvedBrowser = null
                // Set the timestamp so the early-return guards above short-circuit later calls;
                // otherwise this branch re-runs (and re-logs) on every fetch.
                browserResolvedAt = System.currentTimeMillis()
                logger.debug("Cookies-from-browser disabled via config.")
                return null
            }

            // Cookies are opt-in, so "configured" is always a single explicit browser name here
            // (see disabledByConfig). No auto-detection sweep -> no macOS keychain popup.
            val binary: String = runCatching {
                YtDlpBinary.resolve()
            }.getOrElse { e ->
                if (e !is IOException) throw e
                browserResolved = true
                return null
            }
            val browser = cookieSource.browserName ?: return null
            if (testBrowser(binary, browser)) {
                logger.info("Using cookies from browser: $browser...")
                resolvedBrowser = browser
                browserResolved = true
                browserResolvedAt = System.currentTimeMillis()
                return browser
            }
            logger.warn(
                "Browser '$browser' not found or has no YouTube cookies. " +
                        "YouTube may rate-limit or refuse requests. " +
                        "Set 'ytdlp-cookies-from-browser' to 'none' to disable."
            )
            browserResolvedAt = System.currentTimeMillis()
            browserResolved = true
            return null
        }
    }

    private fun testBrowser(binary: String, browser: String): Boolean {
        return runCatching {
            val safeName = browser.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val testFile = YtDlpBinary.bundledDir.resolve("cookie-test-$safeName.txt")
            Files.createDirectories(testFile.parent)
            Files.deleteIfExists(testFile)

            try {
                val pb = ProcessBuilder(
                    binary,
                    "--cookies-from-browser", browser,
                    "--cookies", testFile.toString(),
                    "--dump-user-agent", "--quiet", "--no-warnings",
                )
                pb.redirectErrorStream(true)
                val p = pb.start()
                runCatching { p.outputStream.close() }
                val drainer = Processes.drainAsync(p.inputStream)
                if (!p.waitFor(10, TimeUnit.SECONDS)) {
                    Processes.destroyTree(p)
                    runCatching { drainer.join(500) }
                    return false
                }
                runCatching { drainer.join(500) }
                if (!Files.exists(testFile)) {
                    return p.exitValue() == 0
                }
                val lines = Files.readAllLines(testFile, StandardCharsets.UTF_8)
                lines.any { !it.startsWith("#") && it.count { c -> c == '\t' } >= 6 }
            } finally {
                runCatching { Files.deleteIfExists(testFile) }
            }
        }.getOrDefault(false)
    }

    private fun restrictToYouTube(file: Path) {
        runCatching {
            val kept = Files.readAllLines(file, StandardCharsets.UTF_8).filter { line ->
                if (line.isBlank()) return@filter true
                val cookieLine = line.removePrefix("#HttpOnly_")
                if (cookieLine.startsWith("#")) return@filter true
                isYouTubeCookieDomain(cookieLine.substringBefore('\t'))
            }
            Files.write(file, kept, StandardCharsets.UTF_8)
            restrictPermissions(file)
        }.onFailure { e ->
            logger.warn("Could not restrict the exported cookie file, deleting it: ${e.message}.")
            runCatching { Files.deleteIfExists(file) }
        }
    }

    private fun restrictPermissions(file: Path) {
        runCatching {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"))
        }
    }

    companion object {
        private const val COOKIE_REFRESH_MS: Long = 2L * 60L * 60L * 1_000L
        private const val BROWSER_RETRY_MS: Long = 60L * 60L * 1_000L

        private val YOUTUBE_HOSTS = ["youtube.com", "youtu.be", "youtube-nocookie.com"]
        private val COOKIE_DOMAINS = ["youtube.com", "google.com"]

        internal fun isYouTubeUrl(url: String): Boolean {
            val host = runCatching { URI(url.trim()).host }.getOrNull() ?: return false
            return matchesDomain(host, YOUTUBE_HOSTS)
        }

        internal fun isYouTubeCookieDomain(domain: String): Boolean = matchesDomain(domain, COOKIE_DOMAINS)

        private fun matchesDomain(host: String, domains: List<String>): Boolean {
            val h = host.trim().trimStart('.').lowercase()
            return domains.any { h == it || h.endsWith(".$it") }
        }

        private val EXPORT_LOCK_FILE: Path =
            Path.of(System.getProperty("java.io.tmpdir"), "dreamdisplays-yt-cookies.lock")
    }
}
