@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.display.screen

import com.dreamdisplays.platform.client.compat.minecraft.client.ClientCompat
import com.dreamdisplays.platform.client.display.mode.DisplayMode
import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.platform.client.display.placement.MovedDisplays
import com.dreamdisplays.platform.client.display.playback.CLIENT_DISTANCE_QUALITY_TUNING
import com.dreamdisplays.platform.client.display.playback.CLIENT_TIMELINE_TUNING
import com.dreamdisplays.platform.client.display.playback.FramePump
import com.dreamdisplays.platform.client.display.playback.ScreenMedia
import com.dreamdisplays.platform.client.display.playback.ReplayCache
import com.dreamdisplays.platform.client.display.playback.ScreenTimeline
import com.dreamdisplays.platform.client.display.playback.ScreenWatchParty
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.audio.SourceAcousticState
import com.dreamdisplays.api.media.audio.SourcePlane
import com.dreamdisplays.api.media.model.DreamMediaException
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.stream.MediaStream
import com.dreamdisplays.api.media.stream.SubtitleTrack
import com.dreamdisplays.api.playback.model.*
import com.dreamdisplays.api.watchparty.WatchPartySession
import com.dreamdisplays.core.audio.AcousticEnvironmentTracker
import com.dreamdisplays.core.audio.ProbeSource
import com.dreamdisplays.core.display.DistanceQualityLadder
import com.dreamdisplays.core.display.acceptedCustomData
import com.dreamdisplays.core.overlay.PipCorner
import com.dreamdisplays.core.playback.TimelineFollower
import com.dreamdisplays.core.protocol.common.hasFeature
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.watchparty.WatchPartyCommands
import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.acoustics.CLIENT_ACOUSTIC_PROBE_TUNING
import com.dreamdisplays.platform.client.acoustics.CameraListener
import com.dreamdisplays.platform.client.acoustics.VoxelProbe
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.network.packet.Packets
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.feature.popout.ScreenPopout
import com.dreamdisplays.platform.client.render.subtitle.SubtitleOverlayTexture
import com.dreamdisplays.platform.client.render.upload.UploadPixelFormat
import com.dreamdisplays.platform.client.render.upload.toUploadFormat
import com.dreamdisplays.platform.client.render.texture.DisplayTextureResource
import com.dreamdisplays.platform.client.render.texture.PreviewFrameTexture
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.platform.client.ui.DisplayMenu
import com.dreamdisplays.platform.client.ui.widgets.SuggestionsController
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.shared.capability.ServerFeature
import com.dreamdisplays.shared.playback.FullscreenMode
import com.dreamdisplays.shared.playback.PlaybackContext
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.util.FacingUtil
import net.minecraft.client.Minecraft
import com.dreamdisplays.platform.client.compat.render.texture.DynamicTexture
import net.minecraft.core.BlockPos
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.util.*
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Represents a video display screen in the game world.
 */
class DisplayScreen(
    var x: Int,
    var y: Int,
    var z: Int,
    val uuid: UUID,
    val ownerUuid: UUID,
    var facing: DisplayFacing,
    var width: Int,
    var height: Int,
    var mode: PlaybackMode,
    var qualityCap: Int = 0,
    var rotation: DisplayRotation = DisplayRotation.NONE,
    val dimensionKey: String = "",
    var depth: Int = 1,
    var conforming: Boolean = false,
) {
    private var clientUrlOverride: Boolean = false

    @Volatile
    private var lastRetryMark: TimeSource.Monotonic.ValueTimeMark? = null

    private val media = ScreenMedia(this)
    private val popoutManager = ScreenPopout(this)
    private val textureResource = DisplayTextureResource(uuid)

    @Transient
    private var previewFrameCache: PreviewFrameTexture? = null

    @Transient
    private var subtitleOverlayCache: SubtitleOverlayTexture? = null

    @Transient
    private var blockPos: BlockPos? = null

    private var viewerInRegion: Boolean = false
    private var lastPacketLang: String? = null
    private val mediaPlayer: MediaPlayer? get() = media.player
    private var qualityWriteIsViewerAction = false
    private var focusMuted: Boolean = false
    private val watchPartyCommands = WatchPartyCommands(ScreenWatchParty(this))
    private val distanceQuality = DistanceQualityLadder(CLIENT_DISTANCE_QUALITY_TUNING)

    private val acousticTracker = AcousticEnvironmentTracker(
        VoxelProbe(CLIENT_ACOUSTIC_PROBE_TUNING),
        CLIENT_ACOUSTIC_PROBE_TUNING,
        uuid.hashCode(),
    )

    @Transient
    @Volatile
    private var hasEverRendered = false

    @Transient
    @Volatile
    private var firstFrameNanos = 0L

    private val frameUploader = FramePump(uuid)
    private val onRendered: () -> Unit = ::markRendered
    private var dormantSinceNanos = 0L

    @Transient
    @Volatile
    private var waitingForInitialTimeline = false

    @Transient
    @Volatile
    private var waitingSinceNanos = 0L

    private val savedSettings = Stores.settings.getSettings(uuid, defaultVolume())
    private var pendingAudioTrackLangRestore: String? = savedSettings.audioTrackLang

    private var pendingSubtitleLangRestore: String? =
        savedSettings.subtitleTrackLang.takeIf { savedSettings.subtitlesEnabled }

    private var publishedVideoStarted = false
    private var cachedPlane: SourcePlane? = null
    private var planeKey: StoredDisplay? = null

    @Transient
    private var storedCache: StoredDisplay? = null

    private val effectiveLocked: Boolean get() = PlaybackPermissions.isEffectivelyLocked(effectiveMode, lockedForMe())
    private val effectiveVolume: Float get() = if (muted || focusMuted) 0f else volume

    internal var paused: Boolean = savedSettings.paused
    internal val timelineFollower = TimelineFollower(ScreenTimeline(this), CLIENT_TIMELINE_TUNING)
    internal val videoStarted: Boolean get() = media.videoStarted

    @Volatile
    internal var lastFullscreenState: FullscreenState? = null

    internal val playbackQuality: VideoQuality get() = effectiveQuality()
    internal val isWaitingForInitialTimeline: Boolean get() = stillWaitingForInitialTimeline()
    internal val mediaGeneration: Long get() = media.generationNow

    var videoUrl: String? = null; private set
    var lang: String? = null; private set
    val canSetVideoHere: Boolean get() = PlaybackPermissions.canSetVideo(ctx())
    val texture: DynamicTexture? get() = textureResource.current?.rgba()
    var virtual: Boolean = false
    var customData: Map<String, ByteArray> = emptyMap()
    var isLocked: Boolean? = null
    var access: DisplayAccess? = null
    var loop: Boolean = true

    /**
     * Whether the display is turned on. While `false`, the screen blanks and its local
     * [MediaPlayer] is torn down (same as [retryVideo]'s reload path, run in reverse); the
     * stored [videoUrl] is untouched, so flipping this back to `true` resumes the same video
     * right where the authoritative timeline (if any) says it should be.
     */
    var powered: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            if (!value) {
                val currentPlayer = media.shutdown()
                currentPlayer?.stop()
            } else {
                videoUrl?.let { url -> media.load(url, lang ?: "", preservePausedState = true) }
            }
        }
    var audioRange: Int? = null
    var inRegion: Boolean = false
    var scheduledStartEpochMillis: Long = 0
    var scheduledAction: Int = -1
    var owner: Boolean = isLocalPlayer(ownerUuid)
    var savedTimeNanos: Long = 0

    @Volatile
    var watchParty: WatchPartySession? = null; internal set

    @Volatile
    var localWatchPartyReady: Boolean = false; internal set

    val isPaused: Boolean get() = paused
    val canControlPlayback: Boolean get() = PlaybackPermissions.canPlayPause(ctx())
    val canSeekHere: Boolean get() = PlaybackPermissions.canSeek(ctx())

    var quality: VideoQuality = VideoQuality.parse(savedSettings.quality)
        set(value) {
            field = value
            mediaPlayer?.setQuality(effectiveQuality(value), userInitiated = qualityWriteIsViewerAction)
            persistSettings()
        }

    var muted: Boolean = savedSettings.muted

    var volume: Float = savedSettings.volume
        set(value) {
            field = value
            applyEffectiveVolume()
            persistSettings()
        }

    var brightness: Float = savedSettings.brightness
        set(value) {
            field = value.coerceIn(0f, 2f)
            mediaPlayer?.setBrightness(field)
            persistSettings()
        }

    val canSetModeHere: Boolean get() = PlaybackPermissions.canSetMode(ctx())
    val currentTimeNanos: Long get() = mediaPlayer?.getResumePositionNanos() ?: 0L
    val pos: BlockPos; get() = blockPos ?: BlockPos(x, y, z).also { blockPos = it }
    val displayMode: DisplayMode get() = popoutManager.mode
    val renderDistance: Int get() = clientRenderDistanceBlocks()
    var acousticsEnabled: Boolean = savedSettings.acousticsEnabled

    val stored: StoredDisplay get() {
            val w = width.coerceAtLeast(1)
            val h = height.coerceAtLeast(1)
            val d = depth.coerceAtLeast(1)
            storedCache?.let { cached ->
                val b = cached.box
                if (b.minX == x && b.minY == y && b.minZ == z && b.width == w && b.height == h && b.depth == d &&
                    b.facing == facing
                ) return cached
            }
            return StoredDisplay(DisplayId(uuid), dimensionKey, DisplayBox(x, y, z, w, h, facing, d))
                .also { storedCache = it }
        }

    val box: DisplayBox get() = stored.box
    val canPopoutHere: Boolean get() = PlaybackPermissions.canPopout(ctx())
    val textureWidth: Int get() = textureResource.pending?.width ?: textureResource.width
    val textureHeight: Int get() = textureResource.pending?.height ?: textureResource.height

    @Volatile
    var videoContentAspect: Double = 0.0

    val isLive: Boolean get() = mediaPlayer?.isLive() == true

    @Volatile
    var isDormant: Boolean = false; private set

    val effectiveMode: PlaybackMode get() = if (watchParty != null) PlaybackMode.WATCH_PARTY else mode
    val audioTrackList: List<MediaStream> get() = mediaPlayer?.getAvailableAudioTracks() ?: []
    val currentAudioTrackUrl: String get() = mediaPlayer?.getCurrentAudioTrack() ?: ""

    var audioTrack: String = ""
        set(value) {
            field = value
            pendingAudioTrackLangRestore = null
            mediaPlayer?.setAudioTrack(value)
        }

    val subtitleTrackList: List<SubtitleTrack> get() = mediaPlayer?.getAvailableSubtitleTracks() ?: []

    var subtitleTrack: String? = null
        set(value) {
            field = value
            pendingSubtitleLangRestore = null
            mediaPlayer?.setSubtitleTrack(value)
        }

    val isVideoStarted: Boolean get() = !stillWaitingForInitialTimeline() && (hasEverRendered || mediaPlayer?.textureFilled() == true)
    val isAdmin: Boolean get() = ClientState.current.isAdmin

    @Volatile
    var mediaError: DreamMediaException? = null
        set(value) {
            if (value != null && lastRetryMark?.elapsedNow()?.let { it < ERROR_RETRY_COOLDOWN } == true) return
            field = value
        }

    val suggestionsController = SuggestionsController()
    val defaultAccess: DisplayAccess get() = if (inRegion) DisplayAccess.REGION else DisplayAccess.DEFAULT
    val supportsRegionAccess: Boolean get() = Packets.current.serverSnapshot.hasFeature(ServerFeature.REGION_ACCESS)
    val errored: Boolean get() = mediaError != null
    // Staff access excludes the owner entirely -- same suppression as the server's
    // PlaybackContexts.of, so the UI's own "can I edit this" mirror matches the enforced one.
    private val effectiveOwner: Boolean get() = owner && access != DisplayAccess.STAFF
    val canEdit: Boolean get() = effectiveOwner || isAdmin || !effectiveLocked
    val isSync: Boolean get() = mode == PlaybackMode.SYNCED
    val canChangeQualityHere: Boolean get() = PlaybackPermissions.canChangeQuality(ctx())
    val canToggleLockHere: Boolean get() = PlaybackPermissions.canToggleLock(ctx())
    val canToggleLoopHere: Boolean get() = PlaybackPermissions.canToggleLoop(ctx())
    val canTogglePowerHere: Boolean get() = PlaybackPermissions.canTogglePower(ctx())
    val canChangeAudioRangeHere: Boolean get() = PlaybackPermissions.canChangeAudioRange(ctx())
    val canStartWatchPartyHere: Boolean get() = PlaybackPermissions.canStartWatchParty(ctx())
    val canCloseWatchPartyHere: Boolean get() = PlaybackPermissions.canCloseWatchParty(ctx())
    val textureId: Identifier? get() = textureResource.current?.rgbaId
    val renderType: RenderType? get() = textureResource.current?.renderType
    val hasTexture: Boolean get() = (textureResource.current != null)
    val isYuvTexture: Boolean get() = (textureResource.current?.isYuv == true)
    val mediaPlayerDurationNanos: Long get() = mediaPlayer?.getDuration() ?: 0L
    val scrubPreviewRawUrl: String? get() = mediaPlayer?.capturedStreamRawUrl()
    val scrubPreviewSeeksByDecoding: Boolean get() = mediaPlayer?.capturedStreamSeeksByDecoding() == true
    val qualityList: List<Int> get() = mediaPlayer?.getAvailableQualities() ?: []
    val currentSubtitleLang: String? get() = mediaPlayer?.getCurrentSubtitleLang()
    val subtitlesEnabled: Boolean get() = mediaPlayer?.isSubtitlesEnabled() == true
    val currentSubtitleText: String? get() = mediaPlayer?.getCurrentSubtitleText()

    init {
        // Ask the server for the current timeline / session; it replies only if it has one
        sendRequestSyncPacket()
    }

    /**
     * Loads a new video from [videoUrl].
     */
    fun loadVideo(videoUrl: String, lang: String) {
        if (!clientUrlOverride) Stores.settings.setUrlOverride(uuid, null, null)
        media.load(videoUrl, lang, preservePausedState = true)
    }

    /**
     * Re-attempts current video after failure.
     */
    fun retryVideo() {
        val url = videoUrl ?: return
        lastRetryMark = TimeSource.Monotonic.markNow()
        media.load(url, lang ?: "", preservePausedState = true)
    }

    /**
     * Requests a server-authoritative video change from a picked suggestion.
     */
    fun playSuggestedVideo(videoUrl: String, lang: String): Boolean {
        if (!canSetVideoHere) return false
        clientUrlOverride = false
        Stores.settings.setUrlOverride(uuid, null, null)
        DreamDisplaysInit.sendPacket(SetVideo(uuid, videoUrl, lang))
        return true
    }

    /**
     * Stops the media player, releases GPU texture, closes any popout, and closes
     * the display menu if open.
     */
    fun unregister() {
        captureReplayCache()
        val currentPlayer = media.shutdown()
        popoutManager.unregister(currentPlayer)
        currentPlayer?.stop()

        textureResource.releaseAsync()
        previewFrameCache?.closeAsync()
        previewFrameCache = null
        subtitleOverlayCache?.dispose()
        subtitleOverlayCache = null

        val mc = Minecraft.getInstance()
        val screen = Screens.currentScreen(mc)
        if (screen is DisplayMenu && screen.displayScreen === this) screen.onClose()
    }

    /**
     * Updates position, dimensions, and video URL from an incoming [DisplayInfo] packet.
     */
    fun updateData(packet: DisplayInfo) {
        virtual = packet.virtual
        customData = acceptedCustomData(packet)
        x = packet.x
        y = packet.y
        z = packet.z
        blockPos = null
        facing = FacingUtil.fromPacket(packet.facing.toByte()).toDisplayFacing()
        rotation = DisplayRotation.fromQuarterTurns(packet.rotation)
        width = packet.width
        height = packet.height
        depth = packet.depth.coerceAtLeast(1)
        conforming = packet.conforming

        mode = if (packet.mode == PlaybackMode.LOCAL.wire && packet.isSync) PlaybackMode.SYNCED
        else PlaybackMode.fromWire(packet.mode)

        qualityCap = packet.qualityCap
        isLocked = packet.isLocked
        access = DisplayAccess.fromWire(packet.access)
        loop = packet.loop
        powered = packet.powered
        audioRange = packet.audioRange.takeIf { it > 0 }
        inRegion = packet.inRegion
        viewerInRegion = packet.viewerInRegion
        scheduledStartEpochMillis = packet.scheduledStartEpochMillis
        scheduledAction = packet.scheduledAction
        owner = isLocalPlayer(packet.ownerId)

        if (videoUrl != packet.url || lastPacketLang != packet.lang) {
            val previousUrl = videoUrl
            lastPacketLang = packet.lang
            if (clientUrlOverride && canSetVideoHere) return
            if (clientUrlOverride) {
                clientUrlOverride = false
                Stores.settings.setUrlOverride(uuid, null, null)
            }

            val ds = Stores.settings.getSettings(uuid)
            val override = ds.urlOverride

            if (!override.isNullOrEmpty() && canSetVideoHere) {
                clientUrlOverride = true
                val overrideLang = ds.langOverride ?: packet.lang
                paused = false
                if (override != previousUrl) savedTimeNanos = 0L
                loadVideo(override, overrideLang)
                return
            } else if (!override.isNullOrEmpty()) {
                Stores.settings.setUrlOverride(uuid, null, null)
            }

            paused = false
            if (packet.url != previousUrl) savedTimeNanos = 0L
            loadVideo(packet.url, ds.audioTrackLang ?: packet.lang)
            sendRequestSyncPacket()
        }
    }

    /**
     * Applies the authoritative server timeline: matches pause state and corrects drift.
     */
    fun updateData(packet: DisplaySync) {
        if (watchParty != null) return
        timelineFollower.apply(packet.currentTimeMs, packet.serverTimeMs, packet.isPaused, packet.loop)
    }

    /**
     * Applies watch-party snapshot: tracks session, loads host video, follows timeline.
     */
    fun updateWatchParty(packet: WatchPartyState) {
        if (packet.sessionId.isEmpty()) {
            watchParty = null
            localWatchPartyReady = false
            sendRequestSyncPacket() // Pull the base-mode timeline back
            return
        }
        if (watchParty?.sessionId != packet.sessionId) localWatchPartyReady = false
        val localId = Minecraft.getInstance().player?.gameProfile?.id
        val state = WatchPartySessionState.fromWire(packet.state)
        watchParty = WatchPartySession(
            sessionId = packet.sessionId,
            state = state,
            isHost = localId != null && localId == packet.hostId,
            hostName = packet.hostName,
            readyCount = packet.readyCount,
            nearbyCount = packet.nearbyCount,
            positionMs = packet.positionMs,
            // Both stamps are server-time, so this is immune to client / server wall-clock skew
            countdownRemainingMs = (packet.countdownStartEpochMs - packet.serverTimeMs)
                .takeIf { state == WatchPartySessionState.COUNTDOWN && it > 0 },
        )

        if (packet.url.isNotEmpty() && packet.url != videoUrl) loadVideo(packet.url, packet.lang)

        when (state) {
            WatchPartySessionState.PLAYING, WatchPartySessionState.PAUSED ->
                timelineFollower.apply(packet.positionMs, packet.serverTimeMs, packet.paused, loop = false)

            else -> if (!isPaused && videoStarted) applyServerPaused(true)
        }
    }

    /**
     * User intent to pause / resume: applied locally for instant feedback and
     * emitted upstream per mode.
     */
    fun setPaused(paused: Boolean) {
        if (!canControlPlayback) return
        applyPausedLocal(paused)
        emitPlaybackIntent(if (paused) PlaybackAction.PAUSE else PlaybackAction.PLAY)
    }

    /**
     * Seeks [seconds] seconds relative to the current playback position
     * (negative = backward).
     */
    fun seekVideoRelative(seconds: Double) {
        if (!canSeekHere) return
        val mp = mediaPlayer ?: return
        if (mp.canSeek()) mp.seekRelative(seconds)
    }

    /**
     * Seeks to [ms] and fires the seek event so [afterSeek] emits the intent upstream.
     */
    fun seekToMillis(ms: Long) {
        if (!canSeekHere) return
        val mp = mediaPlayer ?: return
        if (mp.canSeek()) mp.seekTo(ms * 1_000_000L, true)
    }

    /**
     * Sets the quality to [value].
     */
    fun setQualityByViewer(value: VideoQuality) {
        qualityWriteIsViewerAction = true
        try {
            quality = value
        } finally {
            qualityWriteIsViewerAction = false
        }
    }

    /**
     * Mutes or unmutes the screen; no-op if already in the requested state.
     */
    fun mute(status: Boolean) {
        if (muted == status) return
        muted = status
        applyEffectiveVolume()
        persistSettings()
    }

    /**
     * Applies temporary focus mute without changing the user's persisted
     * mute setting.
     */
    fun setFocusMuted(status: Boolean) {
        if (focusMuted == status) return
        focusMuted = status
        applyEffectiveVolume()
    }

    /**
     * Switches the persistent base mode.
     */
    fun requestMode(newMode: PlaybackMode) {
        if (!canSetModeHere) return
        if (PlaybackMode.isBaseMode(newMode)) {
            DreamDisplaysInit.sendPacket(SetMode(uuid, newMode.wire, currentTimeNanos / 1_000_000L))
        }
    }

    /**
     * Starts a watch party here with the current (or given) video;
     * the local player becomes host.
     */
    fun startWatchParty(url: String = videoUrl ?: "", lang: String = this.lang ?: "") =
        watchPartyCommands.start(url, lang)

    /**
     * Marks the local player ready / not-ready in the active watch party.
     */
    fun setWatchPartyReady(ready: Boolean) = watchPartyCommands.setReady(ready)

    /**
     * Host action: starts the countdown for the active watch party.
     */
    fun beginWatchParty() = watchPartyCommands.begin()

    /**
     * Host action: restarts an ended watch party from preparation.
     */
    fun restartWatchParty() = watchPartyCommands.restart()

    /**
     * Host action: ends the active watch party (freezes on the final frame).
     */
    fun endWatchParty() = watchPartyCommands.end()

    /**
     * Closes the watch party, handing the display back to its base mode
     * (host / owner / admin).
     */
    fun closeWatchParty() = watchPartyCommands.close()

    /**
     * Seeks to the saved playback position after reconnection;
     * only meaningful for Local displays.
     */
    fun restoreSavedTime() {
        if (mode != PlaybackMode.LOCAL) return
        val mp = mediaPlayer ?: return
        if (abs(mp.getCurrentTime() - savedTimeNanos) <= RESTORE_SEEK_TOLERANCE_NS) return
        if (savedTimeNanos > 0) mp.seekTo(savedTimeNanos, false)
    }

    /**
     * Stages new-resolution texture; live frame renders until first
     * new frame (render thread only).
     */
    fun beginQualityHandoff() {
        textureResource.allocatePending(width, height, parseQualityOrDefault())
    }

    /**
     * Drops any staged quality-handoff texture (e.g. when a full session
     * restart supersedes it).
     */
    fun cancelQualityHandoff() {
        textureResource.discardPendingAsync()
    }

    /**
     * Pushes the current quality setting to the media player.
     */
    fun reloadQuality() {
        mediaPlayer?.setQuality(VideoQuality.Fixed(effectiveQuality().targetHeight ?: DEFAULT_QUALITY))
    }

    /**
     * Called every game tick to update distance-based volume attenuation from [pos].
     */
    fun tick(pos: BlockPos) {
        val distance = getDistanceToScreen(pos)
        mediaPlayer?.tick(distance, maxAudibleRadius())
        restoreAudioTrackIfPending()
        restoreSubtitleTrackIfPending()
        publishStartedFlip()
        if (displayMode.isPoppedOut) {
            if (distanceQuality.reset()) reloadQuality()
        } else {
            updateDistanceQuality((distance / renderDistance.coerceAtLeast(1)).toFloat())
        }
        if (ClientState.current.config.audioAcoustics == AcousticQuality.OFF) return
        val plane = sourcePlane()
        val probed = acousticTracker.update(
            tier = ClientState.current.config.audioAcoustics,
            enabled = !displayMode.isPoppedOut && acousticsEnabled,
            silent = muted || focusMuted || volume <= 0f,
            distance = distance,
        ) { resolveProbe(plane) }
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.updateSource(
            uuid,
            SourceAcousticState(
                plane = plane,
                userVolume = volume,
                muted = muted || focusMuted,
                bypassSpatial = displayMode.isPoppedOut,
                acousticsEnabled = acousticsEnabled,
                environment = probed,
            ),
        )
    }

    /**
     * Called after a user-initiated seek completes; emits the seek intent
     * upstream per mode.
     */
    fun afterSeek() {
        if (!canSeekHere) return
        emitPlaybackIntent(PlaybackAction.SEEK)
    }

    /**
     * Attaches or clears the menu preview raw-frame sink on the current player.
     */
    fun setPreviewFrameSink(sink: ((ByteBuffer, Int, Int, UploadPixelFormat) -> Unit)?) {
        mediaPlayer?.setPreviewSink(
            if (sink == null) null else { buf, w, h, fmt -> sink(buf, w, h, fmt.toUploadFormat()) },
        )
    }

    /**
     * Allocates (or reallocates) the GPU texture and render type for
     * the current quality setting.
     */
    fun createTexture() {
        hasEverRendered = false
        firstFrameNanos = 0L
        textureResource.allocate(width, height, parseQualityOrDefault())
    }

    /**
     * Uploads the latest decoded frame to the GPU texture(s).
     *
     * Called on the render thread once per frame.
     */
    fun fitTexture() {
        val mp = mediaPlayer ?: return
        frameUploader.upload(mp, textureResource, onRendered)
    }

    /**
     * Uploads the latest decoded frame to the GPU texture(s) if a new frame is pending.
     */
    fun fitTextureWhileHidden() {
        if (textureResource.pending != null) fitTexture()
    }

    /**
     * @return `true` if the block [pos] is one of the screen's blocks.
     */
    fun isInScreen(pos: BlockPos): Boolean = box.contains(pos.x, pos.y, pos.z)

    /**
     * @return the shortest Euclidean distance from [pos] to the screen's blocks,
     * where they really are.
     */
    fun getDistanceToScreen(pos: BlockPos): Double =
        if (virtual) box.distanceTo(pos.x, pos.y, pos.z) else MovedDisplays.distance(stored, pos)

    /**
     * Returns true if the media player is ready and the stream supports seeking.
     */
    fun canSeek(): Boolean = mediaPlayer?.canSeek() == true

    /**
     * Runs [action] once the current media player is initialized;
     * guards against stale generations.
     */
    fun waitForMFInit(action: () -> Unit) = media.whenInitialized(action)

    /**
     * Renders frame to popout; call after all Minecraft / mod rendering
     * to avoid GL-context corruption.
     */
    fun renderPopout() {
        popoutManager.renderFrame()
    }

    /**
     * Opens or focuses the `GLFW` window mode.
     */
    fun activateWindowMode() {
        if (!canPopoutHere) return
        val mp = mediaPlayer ?: return
        popoutManager.activateWindowMode(mp, textureWidth, textureHeight) { videoContentAspect }
    }

    /**
     * Shows the in-game picture-in-picture overlay at [corner].
     */
    fun activatePipMode(corner: PipCorner = PipCorner.BOTTOM_RIGHT) {
        if (!canPopoutHere) return
        val mp = mediaPlayer ?: return
        popoutManager.activatePipMode(mp, corner) { videoContentAspect }
    }

    /**
     * Closes whichever popout mode is active.
     */
    fun deactivatePopout() {
        popoutManager.deactivate(mediaPlayer)
    }

    /**
     * Shows this display's video as a fullscreen overlay in [mode].
     */
    fun activateFullscreenMode(
        mode: FullscreenMode = FullscreenMode.STANDARD,
        forced: Boolean = false,
        sessionId: String? = null,
        loop: Boolean = false,
    ) {
        if (!canPopoutHere && !forced) return
        val mp = mediaPlayer ?: return
        popoutManager.activateFullscreenMode(mp, mode, forced, sessionId, loop) { videoContentAspect }
    }

    /**
     * Closes the fullscreen overlay, keeping other popout surfaces alive.
     */
    fun deactivateFullscreen() {
        popoutManager.deactivateFullscreen(mediaPlayer)
    }

    /**
     * Swaps fullscreen to non-interactive picture-in-picture mode.
     */
    fun minimizeFullscreenToPip() {
        popoutManager.minimizeFullscreenToPip(mediaPlayer, interactive = false)
    }

    /**
     * Whether this display can be parked warm when it leaves render distance.
     */
    fun canWarmPark(): Boolean =
        mode == PlaybackMode.LOCAL && watchParty == null && !isLive && mediaPlayer?.canPark() == true

    /**
     * Parks the display warm.
     */
    fun goDormant() {
        if (isDormant) return
        mediaPlayer?.park()
        dormantSinceNanos = System.nanoTime()
        isDormant = true
    }

    /**
     * Wakes a [goDormant] display.
     */
    fun wake() {
        if (!isDormant) return
        mediaPlayer?.unpark()
        isDormant = false
    }

    /**
     * `true` once a dormant display has sat parked longer than [ttlNanos]
     * (caller then tears it down).
     */
    fun dormantExpired(ttlNanos: Long): Boolean = isDormant && System.nanoTime() - dormantSinceNanos > ttlNanos

    /**
     * Monotonic timestamp when this display entered full warm park,
     * or [Long.MAX_VALUE] when active.
     */
    fun dormantSinceNanos(): Long = if (isDormant) dormantSinceNanos else Long.MAX_VALUE

    /**
     * Approximate GPU texture bytes held by this display,
     * including staged quality-handoff textures.
     */
    fun estimatedTextureBytes(): Long = textureResource.estimatedBytes()

    /**
     * Primes the player to begin at [positionNanos] so the first frame lands
     * on the synced position.
     */
    internal fun primeTimelineStart(positionNanos: Long) {
        mediaPlayer?.primeStartPosition(positionNanos.coerceAtLeast(0L))
    }

    /**
     * Clears the initial-timeline gate so the video may render.
     */
    internal fun markInitialTimelineReady() {
        waitingForInitialTimeline = false
        waitingSinceNanos = 0L
    }

    /**
     * Forces the pause state and starts playback; used by the sync controller
     * before the video has started.
     */
    internal fun beginPlaybackPaused(desiredPaused: Boolean) {
        paused = desiredPaused
        media.start()
    }

    /**
     * Applies the server's pause state without emitting any upstream intent
     * (timeline-follower path).
     */
    internal fun applyServerPaused(paused: Boolean) = applyPausedLocal(paused)

    /**
     * True if the media player's playback clock is currently advancing.
     */
    internal fun isClockRunning(): Boolean = mediaPlayer?.isClockRunning() == true

    /**
     * Seeks to an absolute position [nanos] without firing the sync event
     * (used for incoming sync packets).
     */
    internal fun seekVideoTo(nanos: Long) {
        val mp = mediaPlayer ?: return
        if (mp.canSeek()) mp.seekTo(nanos, false)
    }

    /**
     * Drops the rendered frame so the screen re-fades in after a timeline-driven seek.
     */
    internal fun clearRenderedFrameForTimeline() {
        hasEverRendered = false
        firstFrameNanos = 0L
        mediaPlayer?.clearFrame()
    }

    /**
     * Marks a local VOD as finished without emitting playback commands upstream;
     * also auto-closes a non-looping fullscreen overlay.
     */
    internal fun onPlaybackEnded(positionNanos: Long) {
        val shown = displayMode
        if (shown is DisplayMode.Fullscreen && !shown.loop) deactivateFullscreen()

        if (effectiveMode != PlaybackMode.LOCAL) return
        savedTimeNanos = positionNanos.coerceAtLeast(0L)
        if (paused) return
        paused = true
        persistSettings()
    }

    /**
     * Records the new [videoUrl] and [lang] when the media controller swaps players.
     */
    internal fun onVideoSwapped(videoUrl: String, lang: String) {
        this.videoUrl = videoUrl
        this.lang = lang
        waitingForInitialTimeline = requiresServerTimeline()
        waitingSinceNanos = if (waitingForInitialTimeline) System.nanoTime() else 0L
        pendingAudioTrackLangRestore = savedSettings.audioTrackLang
        pendingSubtitleLangRestore = savedSettings.subtitleTrackLang.takeIf { savedSettings.subtitlesEnabled }
    }

    /**
     * Applies effective volume (0 if muted/unfocused, else user volume).
     */
    internal fun applyEffectiveVolume() {
        mediaPlayer?.setVolume(effectiveVolume)
    }

    /**
     * Primes player volume before prelude audio to avoid blast on return.
     */
    internal fun primeNewPlayerVolume(mp: MediaPlayer) {
        val player = Minecraft.getInstance().player ?: return
        mp.primeVolume(effectiveVolume, getDistanceToScreen(player.blockPosition()), maxAudibleRadius())
    }

    /**
     * Sizes the GPU texture buffers for the current dimensions and quality before
     * the first frame.
     */
    internal fun prepareTextureDimensions() {
        textureResource.prepareDimensions(width, height, parseQualityOrDefault())
    }

    /**
     * First-frame fade-in progress (0..1 eased); 1 = no fade or replay reappear.
     */
    internal fun appearProgress(): Float {
        val start = firstFrameNanos
        if (start == 0L || mediaPlayer?.isResumingFromReplay() == true) return 1f
        val dt = System.nanoTime() - start
        if (dt >= APPEAR_FADE_NANOS) return 1f
        val t = (dt.toFloat() / APPEAR_FADE_NANOS).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t) // Smoothstep
    }

    /**
     * The display's persistent preview texture, created on first use and
     * released in [unregister].
     */
    internal fun previewFrameTexture(): PreviewFrameTexture =
        previewFrameCache ?: PreviewFrameTexture(uuid).also { previewFrameCache = it }

    /**
     * Subtitle overlay texture.
     */
    internal fun subtitleOverlayTexture(): SubtitleOverlayTexture =
        subtitleOverlayCache ?: SubtitleOverlayTexture().also { subtitleOverlayCache = it }

    /**
     * Re-attaches the popout sink chain to a freshly created [player].
     */
    internal fun attachPopout(player: MediaPlayer) {
        popoutManager.attachTo(player) { videoContentAspect }
    }

    /**
     * Takes a one-shot replay bootstrap matching [url] and this screen's saved restore position.
     */
    internal fun takeReplayBootstrap(url: String): MediaPlayer.ReplayBootstrap? {
        if (mode != PlaybackMode.LOCAL || watchParty != null || savedTimeNanos <= 0L) return null
        return ReplayCache.take(uuid, url, savedTimeNanos)
    }

    private fun persistSettings() {
        Stores.settings.updateSettings(uuid, volume, quality, brightness, muted, paused)
        LiveDisplays.current.recordScreen(this)
    }

    private fun requiresServerTimeline(): Boolean =
        mode == PlaybackMode.SYNCED || mode == PlaybackMode.BROADCAST || watchParty != null

    private fun sendRequestSyncPacket() {
        DreamDisplaysInit.sendPacket(RequestSync(uuid))
    }

    private fun applyPausedLocal(paused: Boolean) {
        if (!videoStarted) {
            this.paused = paused
            LiveDisplays.current.recordScreen(this)
            waitForMFInit { media.start() }
            return
        }
        if (this.paused == paused) return
        this.paused = paused
        if (paused) mediaPlayer?.pause() else mediaPlayer?.play()
        persistSettings()
    }

    private fun emitPlaybackIntent(action: PlaybackAction, positionMs: Long = currentTimeNanos / 1_000_000L) {
        when (effectiveMode) {
            PlaybackMode.SYNCED -> DreamDisplaysInit.sendPacket(PlaybackCommand(uuid, action.wire, positionMs))
            PlaybackMode.WATCH_PARTY -> if (watchParty?.isHost == true)
                DreamDisplaysInit.sendPacket(WatchPartyControl(uuid, action.toWatchPartyAction().wire, positionMs))

            else -> {}
        }
    }

    private fun PlaybackAction.toWatchPartyAction(): WatchPartyAction = when (this) {
        PlaybackAction.PLAY -> WatchPartyAction.RESUME
        PlaybackAction.PAUSE -> WatchPartyAction.PAUSE
        PlaybackAction.SEEK -> WatchPartyAction.SEEK
        PlaybackAction.RESTART -> WatchPartyAction.RESTART
    }

    private fun restoreAudioTrackIfPending() {
        val wanted = pendingAudioTrackLangRestore ?: return
        val tracks = audioTrackList
        if (tracks.isEmpty()) return
        val match = tracks.firstOrNull { it.audioIdentity == wanted }
        pendingAudioTrackLangRestore = null
        if (match != null && match.url != currentAudioTrackUrl) audioTrack = match.url
    }

    private fun restoreSubtitleTrackIfPending() {
        val wanted = pendingSubtitleLangRestore ?: return
        val tracks = subtitleTrackList
        if (tracks.isEmpty()) return
        val match = tracks.firstOrNull { it.lang == wanted }
        pendingSubtitleLangRestore = null
        if (match != null) subtitleTrack = match.lang
    }

    private fun stillWaitingForInitialTimeline(): Boolean {
        if (waitingForInitialTimeline && waitingSinceNanos != 0L &&
            System.nanoTime() - waitingSinceNanos > WAITING_FOR_TIMELINE_TIMEOUT_NANOS
        ) {
            markInitialTimelineReady()
        }
        return waitingForInitialTimeline
    }

    private fun publishStartedFlip() {
        val started = isVideoStarted
        if (started == publishedVideoStarted) return
        publishedVideoStarted = started
        LiveDisplays.current.recordScreen(this)
    }

    private fun markRendered() {
        if (!hasEverRendered) firstFrameNanos = System.nanoTime()
        hasEverRendered = true
    }

    private fun maxAudibleRadius(): Double = if (displayMode.isPoppedOut) {
        Double.MAX_VALUE
    } else {
        // The display's own audioRange only ever narrows this viewer's own cap -- it never lets
        // a display's audio reach farther than this client's own render-distance-derived ceiling.
        minOf(audioRange?.toDouble() ?: Double.MAX_VALUE, audibleRadius())
    }

    private fun effectiveQuality(requested: VideoQuality = quality): VideoQuality {
        val base = if (qualityCap > 0) VideoQuality.Fixed(qualityCap) else requested
        return distanceQuality.apply(base)
    }

    private fun parseQualityOrDefault(): Int = effectiveQuality().targetHeight ?: DEFAULT_QUALITY

    private fun updateDistanceQuality(fraction: Float) {
        if (distanceQuality.update(fraction)) reloadQuality()
    }

    private fun sourcePlane(): SourcePlane {
        MovedDisplays.screenTransform(this, MovedDisplays.partialTick())
            ?.let { return MovedDisplays.sourcePlane(this, it) }
        val key = stored
        cachedPlane?.takeIf { planeKey === key }?.let { return it }
        planeKey = key
        acousticTracker.onPlaneChanged()
        return toSourcePlane().also { cachedPlane = it }
    }

    private fun toSourcePlane(): SourcePlane {
        val pose = box.pose()
        return SourcePlane(
            pose.centerX, pose.centerY, pose.centerZ,
            pose.normalX, pose.normalY, pose.normalZ,
            pose.uAxisX, pose.uAxisY, pose.uAxisZ,
            pose.vAxisX, pose.vAxisY, pose.vAxisZ,
            width.toDouble(), height.toDouble(),
        )
    }

    private fun resolveProbe(plane: SourcePlane): ProbeSource {
        val listener = CameraListener.currentPose(Minecraft.getInstance())
        val local = MovedDisplays.localProbe(this, listener)
        return ProbeSource(local?.plane ?: plane, local?.listener ?: listener)
    }

    private fun captureReplayCache() {
        if (mode != PlaybackMode.LOCAL || watchParty != null || isLive) return
        val url = videoUrl ?: return
        val mp = mediaPlayer ?: return
        val position = currentTimeNanos
        val started = System.nanoTime()
        val snapshot = mp.captureReplaySnapshot() ?: return
        ReplayCache.put(uuid, url, position, snapshot, mp.capturePreparedMedia())
        val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
        logger.debug(
            "{} captured replay snapshot bytes={} at {} ms in {} ms.",
            uuid,
            snapshot.size,
            "%.1f".format(position / 1_000_000.0),
            "%.1f".format(elapsedMs)
        )
    }

    private fun ctx(): PlaybackContext = PlaybackContext(
        mode = effectiveMode,
        isOwner = effectiveOwner,
        isAdmin = isAdmin,
        isLocked = effectiveLocked,
        hasActiveParty = watchParty != null,
        isPartyHost = watchParty?.isHost == true,
    )

    private fun isLocalPlayer(id: UUID): Boolean = Minecraft.getInstance().player?.gameProfile?.id == id

    private fun lockedForMe(): Boolean = when (access) {
        // EVERYONE is retired and unreachable post-migration (see DisplayAccess.fromWire) --
        // kept only so this stays exhaustive -- but treat it the same as STAFF defensively.
        DisplayAccess.EVERYONE, DisplayAccess.STAFF -> !isAdmin
        DisplayAccess.REGION -> !viewerInRegion
        DisplayAccess.LOCKED -> true
        null -> isLocked == true // Pre-hello, or a server too old to send a level
    }

    companion object {
        private val logger = LoggerFactory.getLogger(javaClass)

        private val ERROR_RETRY_COOLDOWN = 15.seconds

        private const val DEFAULT_QUALITY = 1080
        private const val RESTORE_SEEK_TOLERANCE_NS = 250_000_000L
        private const val APPEAR_FADE_NANOS = 260_000_000L
        private const val WAITING_FOR_TIMELINE_TIMEOUT_NANOS = 5_000_000_000L
        private const val MAX_SERVER_DEFAULT_VOLUME = 1.0f
        private const val AUDIBLE_SHARE = 0.6

        internal fun defaultVolume(): Float {
            val serverDefault = Packets.current.serverSnapshot.defaultVolume
            if (serverDefault >= 0f) return serverDefault.coerceIn(0f, MAX_SERVER_DEFAULT_VOLUME) // No to bad servers
            return ClientState.current.config.newDisplayVolume.toFloat().coerceIn(0f, 1f)
        }

        internal fun audibleRadius(): Double =
            minOf(ClientState.current.config.defaultDistance.toDouble(), clientRenderDistanceBlocks() * AUDIBLE_SHARE)
                .coerceAtLeast(1.0)

        internal fun clientRenderDistanceBlocks(): Int {
            val minecraft = Minecraft.getInstance()
            val render = ClientCompat.renderDistanceChunks(minecraft)
            val simulation = minecraft.level?.serverSimulationDistance?.takeIf { it > 0 } ?: render
            val own = ClientState.current.config.displayDistanceChunks.takeIf { it > 0 } ?: render
            return minOf(render, simulation, own) * 16
        }
    }
}
