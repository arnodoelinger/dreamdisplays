package com.dreamdisplays.media.source.direct

import com.dreamdisplays.api.media.model.DreamMediaException
import com.dreamdisplays.api.media.source.CustomMediaKind
import com.dreamdisplays.api.media.source.MediaMetadata
import com.dreamdisplays.api.media.source.MediaSource
import com.dreamdisplays.api.media.source.ResolvedMedia
import com.dreamdisplays.api.media.source.MediaResolverService
import com.dreamdisplays.api.media.source.CustomMediaUrls
import com.dreamdisplays.api.media.stream.MediaStream
import com.dreamdisplays.api.media.stream.MediaStreamType
import com.dreamdisplays.shared.policy.MediaHosts
import com.dreamdisplays.media.runtime.security.MediaHostGuard
import com.dreamdisplays.util.net.DreamHttpClient
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import org.slf4j.LoggerFactory
import java.util.concurrent.TimeUnit

/**
 * Plays a URL that already is the media: a video file, an HLS playlist,
 * or a DASH manifest.
 */
object DirectStreamResolver : MediaResolverService {
    private val logger = LoggerFactory.getLogger(javaClass)

    override val priority: Int = 20

    private val cache: Cache<String, ResolvedMedia> = Caffeine.newBuilder()
        .maximumSize(64)
        .expireAfterWrite(CACHE_MINUTES, TimeUnit.MINUTES)
        .build()

    private val notDirect: Cache<String, Boolean> = Caffeine.newBuilder()
        .maximumSize(256)
        .expireAfterWrite(CACHE_MINUTES, TimeUnit.MINUTES)
        .build()

    private const val MAX_PLAYLIST_BYTES = 1 * 1024 * 1024
    private const val CACHE_MINUTES = 10L

    override fun canResolve(source: MediaSource): Boolean =
        source is MediaSource.DirectStream || source is MediaSource.Remote

    override fun prefetch(source: MediaSource): Boolean = runCatching { resolve(source) }.isSuccess

    override fun resolve(source: MediaSource): ResolvedMedia {
        val url = source.toResolvableUrl()
            ?: throw UnsupportedOperationException("$source has no resolvable URL.")
        cache.getIfPresent(url)?.let { return it }

        val declaredKind = (source as? MediaSource.DirectStream)?.kind
            ?: CustomMediaUrls.classify(url)
        if (!declaredKind.isDirect && notDirect.getIfPresent(url) != null) {
            throw DreamMediaException.NotFound("Not a direct media URL: $url.")
        }

        // Walk the redirect chain through the SSRF guard first, so the probe (which follows no
        // redirects itself) only ever talks to a host the guard has cleared - closing the blind-SSRF
        // hole where a public URL 302s to an internal address.
        val safeUrl = runCatching { MediaHostGuard.resolveSafeUrl(url) }.getOrElse { e ->
            if (declaredKind.isDirect) {
                throw DreamMediaException.Network(
                    "Could not reach this link. Check that it is public and still valid.",
                    e
                )
            }
            notDirect.put(url, true)
            throw DreamMediaException.NotFound("Not a direct media URL: $url.", e)
        }

        // A host nobody vouched for has to prove what it serves: its headers are whatever it chose
        // to write, so the probe reads the leading bytes and names the container itself.
        val firstParty = MediaHosts.isFirstParty(safeUrl)
        val probe = DirectMediaProbe.probe(safeUrl, requireBytes = !firstParty)

        if (probe == null) {
            logger.debug("Probe of {} got no answer (declared {}).", CustomMediaUrls.hostOf(safeUrl), declaredKind)
            // A direct link that cannot even be probed is worth reporting as such; an unrecognized
            // remote URL just moves on to the extractors, which may well know how to open it.
            if (declaredKind.isDirect) {
                throw DreamMediaException.Network("Could not reach this link. Check that it is public and still valid.")
            }
            notDirect.put(url, true)
            throw DreamMediaException.NotFound("Not a direct media URL: $url.")
        }

        val effectiveKind = effectiveKind(declaredKind, probe)

        // A refusal on a speculative Remote probe is a permanent fact about that URL, so record it
        // once: re-probing on every quality switch would tax every extractor video in the game.
        runCatching { rejectNonVideo(probe, declaredKind, effectiveKind, firstParty) }.onFailure {
            if (!declaredKind.isDirect) notDirect.put(url, true)
            throw it
        }

        val resolved = when (effectiveKind) {
            CustomMediaKind.HLS -> resolveHls(probe.finalUrl)
            else -> resolveFile(probe, url, effectiveKind)
        }
        cache.put(url, resolved)
        return resolved
    }

    /**
     * Drops [url]'s cached verdicts, so the next open re-probes instead
     * of re-serving a dead link.
     */
    fun invalidate(url: String) {
        cache.invalidate(url)
        notDirect.invalidate(url)
    }

    private fun rejectNonVideo(
        probe: DirectMediaProbe.Result, declared: CustomMediaKind, effective: CustomMediaKind,
        firstParty: Boolean,
    ) {
        if (probe.isHtml) {
            if (CustomMediaUrls.hostOf(probe.finalUrl)?.endsWith("google.com") == true) {
                logger.debug("Google Drive answered with a web page instead of the file (host {}).", CustomMediaUrls.hostOf(probe.finalUrl))
                throw DreamMediaException.NotFound(
                    "Google Drive did not hand out this file. Share it as \"Anyone with the link\"; " +
                        "if it already is, Drive has hit its download limit for it, so try again later.",
                )
            }
            throw DreamMediaException.NotFound(
                "This link opens a web page, not a video file. Use the link to the file itself.",
            )
        }
        // audio/... means an audio file only when the response really is the media. A manifest is
        // just a text index of renditions, and HLS's own legacy content type lives in that namespace.
        if (declared == CustomMediaKind.AUDIO_ONLY || (probe.isAudioType && !effective.isManifest)) {
            throw DreamMediaException.NotFound(
                "This link is an audio file. A display needs a video to show.",
            )
        }
        if (!declared.isDirect && !probe.isMediaType) {
            // Speculative Remote probe that came back as something else entirely: nothing
            // user-facing to say, just step aside for the extractor chain.
            throw DreamMediaException.NotFound("Not direct media.")
        }
        // The link looking like a file is not evidence that it is one: a URL ending in .mp4 can
        // serve anything at all, and until now nothing checked. Everything a display will decode
        // off a pasted host must have been recognized from its own leading bytes.
        if (!firstParty && !probe.verifiedByBytes) {
            throw DreamMediaException.NotFound(
                "This link does not serve a video file. Check that it points straight at the media.",
            )
        }
    }

    private fun effectiveKind(declared: CustomMediaKind, probe: DirectMediaProbe.Result): CustomMediaKind {
        val type = probe.contentType
        return when {
            type == "application/vnd.apple.mpegurl" || type == "application/x-mpegurl" ||
                    type == "audio/mpegurl" -> CustomMediaKind.HLS

            type == "application/dash+xml" -> CustomMediaKind.DASH
            declared.isDirect -> declared
            else -> CustomMediaKind.PROGRESSIVE
        }
    }

    private fun resolveFile(
        probe: DirectMediaProbe.Result,
        originalUrl: String,
        kind: CustomMediaKind,
    ): ResolvedMedia {
        // The bundled FFmpeg is built without libxml2, so it has no DASH demuxer at all
        if (kind == CustomMediaKind.DASH) {
            throw DreamMediaException.NotFound("DASH manifests need the extractor chain, not the direct player.")
        }
        val durationNanos = if (probe.acceptsRanges) {
            DirectMediaDuration.probe(probe.finalUrl, containerExtension(probe, originalUrl), probe.contentLength)
        } else {
            null
        }
        logger.debug(
            "Direct file {}: type={} length={} ranges={} duration={}ns name={}.",
            CustomMediaUrls.hostOf(originalUrl), probe.contentType, probe.contentLength, probe.acceptsRanges,
            durationNanos, probe.fileName,
        )
        return ResolvedMedia(
            streams = [muxedStream(probe.finalUrl)],
            metadata = metadataFor(originalUrl, durationNanos, probe.fileName),
            // A file the server will not range-seek behaves like a stream: it can only play forward
            isLive = false,
            isSeekable = probe.acceptsRanges,
        )
    }

    internal fun containerExtension(probe: DirectMediaProbe.Result, originalUrl: String): String? =
        CustomMediaUrls.extensionOf(originalUrl)
            ?: probe.fileName?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotEmpty() }
            ?: when (probe.contentType) {
                "video/mp4", "audio/mp4", "video/quicktime", "video/x-m4v" -> "mp4"
                "video/webm", "audio/webm", "video/x-matroska" -> "mkv"
                else -> null
            }

    private fun resolveHls(playlistUrl: String): ResolvedMedia {
        val text = fetchPlaylist(playlistUrl)
            ?: throw DreamMediaException.Network("Could not read this playlist.")

        if (!DirectHlsPlaylist.looksLikePlaylist(text)) {
            throw DreamMediaException.NotFound("This link is not a valid HLS playlist.")
        }

        val parsed = DirectHlsPlaylist.parse(text, playlistUrl)
        // A master says nothing about liveness or container on its own, so one of its renditions is
        // read too. That answers both questions for the price of a few kilobytes, and both change
        // what the player may do: whether a seek bar is offered at all, and whether a seek may be
        // handed to the demuxer.
        val rendition = if (parsed.isMaster) probeRendition(parsed) else parsed
        val isLive = rendition?.isLive ?: parsed.isLive
        val seekByDecoding = rendition?.hasInitSegment == true && !isLive

        val streams =
            if (parsed.isMaster) masterStreams(parsed, seekByDecoding)
            else [muxedStream(playlistUrl, seekByDecoding)]

        // Summed from the rendition's own segment list. Without it the player has no timeline, and a
        // VOD with no timeline has no seek bar — the stream plays, but it cannot be scrubbed at all.
        val durationNanos = rendition?.totalDurationNanos?.takeIf { it > 0L && !isLive }

        logger.debug(
            "Direct HLS {}: {} stream(s), live={}, fragmentedMp4={}, duration={}ns.",
            playlistUrl.take(120), streams.size, isLive, rendition?.hasInitSegment, durationNanos,
        )
        return ResolvedMedia(
            streams = streams,
            metadata = metadataFor(playlistUrl, durationNanos, fileName = null),
            isLive = isLive,
            isSeekable = !isLive,
        )
    }

    private fun probeRendition(master: DirectHlsPlaylist.Parsed): DirectHlsPlaylist.Parsed? {
        val url = master.audioRenditions.firstOrNull()?.url
            ?: master.variants.firstOrNull()?.url
            ?: return null
        val safeUrl = runCatching { MediaHostGuard.resolveSafeUrl(url) }.getOrNull() ?: return null
        val text = fetchPlaylist(safeUrl)?.takeIf(DirectHlsPlaylist::looksLikePlaylist) ?: return null
        return DirectHlsPlaylist.parse(text, safeUrl)
    }

    private fun fetchPlaylist(url: String): String? = runCatching {
        DreamHttpClient.executeLimited(
            url,
            maxBytes = MAX_PLAYLIST_BYTES,
            options = DreamHttpClient.RequestOptions(readTimeoutMs = 10_000L, callTimeoutMs = 12_000L),
        ).bodyString()
    }.getOrNull()

    private fun masterStreams(parsed: DirectHlsPlaylist.Parsed, seekByDecoding: Boolean): List<MediaStream> {
        // Every rendition with its own playlist, not just the group of the variant that survived
        // de-duplication — otherwise a master that lists its languages as separate groups would keep
        // only the first one, and the rest would silently vanish from the audio-track picker.
        val separateAudio = parsed.audioRenditions.distinctBy { it.url }
        val videoOnly = separateAudio.isNotEmpty() && parsed.variants.any { it.audioGroupId != null }
        val video = parsed.variants.map { variant ->
            MediaStream(
                url = variant.url,
                type = if (videoOnly) MediaStreamType.VIDEO else MediaStreamType.VIDEO_AUDIO,
                codec = variant.codecs,
                width = variant.width,
                height = variant.height,
                fps = variant.fps,
                bitrate = variant.bandwidthBps,
                audioTrackName = null,
                audioTrackLang = null,
                seekByDecoding = seekByDecoding,
            )
        }
        if (!videoOnly) return video
        val audio = separateAudio.map { rendition ->
            MediaStream(
                url = rendition.url,
                type = MediaStreamType.AUDIO,
                codec = null,
                width = null,
                height = null,
                fps = null,
                bitrate = null,
                audioTrackName = rendition.name,
                audioTrackLang = rendition.language,
                isDefault = rendition.isDefault,
                seekByDecoding = seekByDecoding,
            )
        }
        logger.debug("Direct HLS master carries {} separate audio rendition(s).", audio.size)
        return video + audio
    }

    private fun muxedStream(url: String, seekByDecoding: Boolean = false): MediaStream = MediaStream(
        url = url,
        type = MediaStreamType.VIDEO_AUDIO,
        codec = null,
        width = null,
        height = null,
        fps = null,
        bitrate = null,
        audioTrackName = null,
        audioTrackLang = null,
        seekByDecoding = seekByDecoding,
    )

    private fun metadataFor(url: String, durationNanos: Long?, fileName: String?): MediaMetadata =
        MediaMetadata.UNKNOWN.copy(
            title = fileName?.let(CustomMediaUrls::cleanFileName)?.takeIf { it.isNotBlank() }
                ?: CustomMediaUrls.displayName(url),
            uploader = CustomMediaUrls.hostOf(url),
            durationMs = durationNanos?.takeIf { it > 0L }?.div(1_000_000L),
        )
}
