package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.core.popout.WindowConfig
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.compat.minecraft.window.WindowBackends

import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
//? if >=1.21.11 {
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
//?}
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.search.MediaSearchResult
import com.dreamdisplays.shared.playback.FullscreenMode
import com.dreamdisplays.api.playback.model.AudioRange
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.media.source.youtube.cache.VideoMetadataCache
import com.dreamdisplays.media.source.youtube.cache.VideoTitleCache
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.core.popout.PopoutManager
import com.dreamdisplays.platform.client.render.scrub.ScrubPreview
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.ui.kit.UiScreenBase
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.drawPanel
import com.dreamdisplays.platform.client.ui.menu.*
import com.dreamdisplays.platform.client.ui.widgets.*
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The display configuration screen: video preview with playback controls, the settings rows, and
 * the suggestions panel.
 */
class DisplayMenu private constructor(
    val displayScreen: DisplayScreen,
) : UiScreenBase(ClientMessage.UI_TITLE.component()) {

    private val modLabel = ModTitleLabel()
    private val popout = DreamServices.registry.get(ServiceKeys.POPOUTS)
    private val dropdown = PopoutDropdown(
        onWindow = { popout.openWindow(DisplayId(displayScreen.uuid), WindowConfig(WindowBackends.detectDefault())) },
        onPip = { popout.openPip(DisplayId(displayScreen.uuid)) },
        onFullscreen = { popout.openFullscreen(DisplayId(displayScreen.uuid), FullscreenMode.STANDARD); onClose() },
        onBorderless = { popout.openFullscreen(DisplayId(displayScreen.uuid), FullscreenMode.IMMERSIVE); onClose() },
    )
    private val audioTrackDropdown = AudioTrackDropdown(
        getTracks = { displayScreen.audioTrackList },
        currentUrl = { displayScreen.currentAudioTrackUrl },
        // Routed through the playback service (client-local, per-viewer) like every other control.
        onSelect = {
            DreamServices.registry.get(CoreServices.PLAYBACK)
                .setAudioTrack(DisplayId(displayScreen.uuid), it.url)
        },
    )
    private val subtitleDropdown = SubtitleDropdown(
        getTracks = { displayScreen.subtitleTrackList },
        currentLang = { displayScreen.currentSubtitleLang.takeIf { displayScreen.subtitlesEnabled } },
        onSelect = {
            DreamServices.registry.get(CoreServices.PLAYBACK)
                .setSubtitleTrack(DisplayId(displayScreen.uuid), it?.lang)
        },
    )

    private lateinit var volume: ValueSlider
    private lateinit var quality: ValueSlider
    private lateinit var brightness: ValueSlider
    private lateinit var audioRange: ValueSlider
    private lateinit var audio3d: ModeSlider<AcousticQuality>
    private lateinit var sync: ModeSlider<PlaybackMode>
    private lateinit var access: ModeSlider<DisplayAccess>
    private lateinit var progress: SeekBar
    private lateinit var suggestions: SuggestionsPanel
    private lateinit var preview: PreviewSection
    private lateinit var settings: SettingsSection
    private lateinit var settingsSearch: SettingsSearchBox
    private lateinit var errorPanel: ErrorPanel
    private lateinit var popoutButton: IconButton
    private lateinit var audioTrackButton: IconButton
    private lateinit var subtitleButton: IconButton
    private var lastSuggestedVideoId: String? = null
    private var prevQualityListSize = 0
    private var suggestionsRect: UiRect? = null

    override fun init() {
        super.init()
        val ds = displayScreen
        // Playback controls drive the display through the core PlaybackService instead of mutating
        // the DisplayScreen directly, so the UI no longer reaches into the live screen for these actions.
        val displayId = DisplayId(ds.uuid)
        val playback = DreamServices.registry.get(CoreServices.PLAYBACK)
        val watchParty = DreamServices.registry.get(CoreServices.WATCH_PARTY)
        val displays = DreamServices.registry.get(CoreServices.DISPLAY)
        val videoReady = { ds.isVideoStarted && !ds.errored }
        val notErrored = { !ds.errored }

        volume = addUi(
            ValueSlider(
                initial = ds.volume.toDouble(),
                label = { literalText("${(it * 200).roundToInt()}%") },
                // Volume's fraction maps to 0-200%, so a 5%-of-displayed-value stop is 0.025 of the fraction.
                step = 0.025,
            ) { playback.setVolume(displayId, it.toFloat()) })
        volume.enabledWhen = videoReady
        volume.visibleWhen = notErrored

        quality = addUi(
            ValueSlider(
                initial = qualityFraction(ds.quality.serialize()),
                label = {
                    when {
                        // Broadcast pins everyone to the highest quality within the cap; show that, not the saved setting
                        ds.qualityCap > 0 -> literalText("${broadcastQuality()}p")
                        ds.qualityList.isNotEmpty() -> literalText("${qualityFromFraction(it)}p")
                        else -> literalText("${ds.quality.serialize()}p")
                    }
                },
                // One stop per available quality, so the handle can only ever rest exactly on a real option
                step = qualityStep(ds.qualityList.size),
                // Commit on release: applying live would restart the decoder on every stop crossed
                // while dragging, which can drop videoReady() mid-drag and freeze the widget.
                live = false,
            ) {
                if (ds.qualityList.isNotEmpty()) playback.setQuality(
                    displayId,
                    VideoQuality.parse(qualityFromFraction(it))
                )
            })
        quality.enabledWhen = { ds.qualityList.isNotEmpty() && ds.canChangeQualityHere }
        quality.visibleWhen = notErrored

        brightness = addUi(
            ValueSlider(
                initial = ds.brightness.toDouble().coerceIn(0.0, 1.0),
                label = { literalText("${(it * 100).roundToInt()}%") },
                step = 0.05,
            ) { playback.setBrightness(displayId, it.toFloat()) })
        brightness.enabledWhen = { !ds.isSync || ds.canEdit }
        brightness.visibleWhen = notErrored

        audioRange = addUi(
            ValueSlider(
                initial = audioRangeFraction(ds.audioRange),
                label = { literalText(audioRangeLabel(audioRangeFromFraction(it))) },
                step = AUDIO_RANGE_STEP_FRACTION,
            ) { frac -> displays.setAudioRange(displayId, audioRangeFromFraction(frac)) })
        audioRange.enabledWhen = { ds.canChangeAudioRangeHere }
        audioRange.visibleWhen = notErrored

        audio3d = addUi(
            ModeSlider(
                modes = AUDIO_3D_MODES,
                initial = ClientState.current.config.audioAcoustics,
                current = { ClientState.current.config.audioAcoustics },
                enabledFor = { true },
                label = { translatableText(audio3dModeLabel(it)) },
            ) { quality ->
                ClientState.current.config.audioAcoustics = quality
                ClientState.current.config.save()
                DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.setGlobalQuality(quality)
            })
        audio3d.visibleWhen = notErrored

        sync = addUi(
            ModeSlider(
                modes = SYNC_MODES,
                initial = ds.effectiveMode,
                current = { ds.effectiveMode },
                enabledFor = {
                    if (ds.watchParty != null) {
                        it == PlaybackMode.LOCAL && ds.canCloseWatchPartyHere
                    } else {
                        it != PlaybackMode.WATCH_PARTY && ds.canSetModeHere
                    }
                },
                label = { translatableText(syncModeLabel(it)) },
            ) { mode ->
                when {
                    mode == ds.effectiveMode -> Unit
                    ds.watchParty != null && mode == PlaybackMode.LOCAL -> watchParty.close(displayId)
                    PlaybackMode.isBaseMode(mode) -> playback.setMode(displayId, mode)
                }
            })
        sync.enabledWhen = {
            ds.canSetModeHere || (ds.watchParty != null && ds.canCloseWatchPartyHere)
        }
        sync.visibleWhen = notErrored

        access = addUi(
            ModeSlider(
                modes = accessModesFor(ds),
                initial = ds.access ?: DisplayAccess.DEFAULT,
                current = { ds.access ?: DisplayAccess.DEFAULT },
                enabledFor = { ds.canToggleLockHere },
                label = { translatableText(accessLevelLabel(it)) },
            ) { level ->
                if (level != ds.access) displays.setAccess(displayId, level)
            })
        access.enabledWhen = { ds.canToggleLockHere }
        access.visibleWhen = { ds.access != null && !ds.errored }

        val qualityReset = addUi(IconButton("refresh") {
            playback.setQuality(displayId, VideoQuality.DEFAULT)
            quality.value = qualityFraction(VideoQuality.DEFAULT.serialize())
        })
        qualityReset.enabledWhen = { ds.canChangeQualityHere && ds.quality != VideoQuality.DEFAULT }
        qualityReset.visibleWhen = notErrored

        val brightnessReset = addUi(IconButton("refresh") {
            playback.setBrightness(displayId, 1.0f)
            brightness.value = 1.0
        })
        brightnessReset.enabledWhen = { abs(brightness.value - 1.0) > 0.01 }
        brightnessReset.visibleWhen = notErrored

        val audioRangeReset = addUi(IconButton("refresh") {
            if (ds.canChangeAudioRangeHere) displays.setAudioRange(displayId, null)
            audioRange.value = 0.0
        })
        audioRangeReset.enabledWhen = { ds.canChangeAudioRangeHere && ds.audioRange != null }
        audioRangeReset.visibleWhen = notErrored

        val audio3dReset = addUi(IconButton("refresh") {
            ClientState.current.config.audioAcoustics = AUDIO_3D_DEFAULT
            ClientState.current.config.save()
            DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.setGlobalQuality(AUDIO_3D_DEFAULT)
        })
        audio3dReset.enabledWhen = { ClientState.current.config.audioAcoustics != AUDIO_3D_DEFAULT }
        audio3dReset.visibleWhen = notErrored

        val syncReset = addUi(IconButton("refresh") {
            if (ds.canSetModeHere) playback.setMode(displayId, PlaybackMode.LOCAL)
        })
        syncReset.enabledWhen = { ds.canSetModeHere && ds.effectiveMode != PlaybackMode.LOCAL }
        syncReset.visibleWhen = notErrored

        val accessReset = addUi(IconButton("refresh") {
            if (ds.canToggleLockHere) displays.setAccess(displayId, ds.defaultAccess)
        })
        accessReset.enabledWhen = { ds.canToggleLockHere && ds.access != ds.defaultAccess }
        accessReset.visibleWhen = { ds.access != null && !ds.errored }

        val loopButton = addUi(
            IconButton(
                icon = { IconButton.modIcon(if (ds.loop) "loop" else "loop_off") },
            ) { displays.setLoop(displayId, !ds.loop) })
        loopButton.enabledWhen = { ds.canToggleLoopHere && !ds.isLive }
        loopButton.visibleWhen = notErrored

        // Reset-to-default (off). While the current video is live there is no end to loop from, so
        // the whole control locks -- this slot shows a lock icon instead of the usual refresh one.
        val loopReset = addUi(
            IconButton(
                icon = { if (ds.isLive) IconButton.modIcon("lock") else IconButton.modIcon("refresh") },
            ) {
                if (ds.canToggleLoopHere && !ds.isLive) displays.setLoop(displayId, false)
            })
        loopReset.enabledWhen = { ds.canToggleLoopHere && !ds.isLive && ds.loop }
        loopReset.visibleWhen = notErrored

        val poweredSwitch = addUi(ToggleSwitch(value = { ds.powered }, onToggle = { displays.setPowered(displayId, it) }))
        poweredSwitch.enabledWhen = { ds.canTogglePowerHere }
        poweredSwitch.visibleWhen = notErrored

        // Reset-to-default (on). Locked (shown as a lock icon instead of the usual refresh one)
        // while a watch party or broadcast session is live -- those already have their own
        // host-driven notion of when the display is "on".
        val poweredReset = addUi(
            IconButton(
                icon = { if (!ds.canTogglePowerHere) IconButton.modIcon("lock") else IconButton.modIcon("refresh") },
            ) {
                if (ds.canTogglePowerHere) displays.setPowered(displayId, true)
            })
        poweredReset.enabledWhen = { ds.canTogglePowerHere && !ds.powered }
        poweredReset.visibleWhen = notErrored

        val muteButton = addUi(
            IconButton(
                icon = { IconButton.modIcon(if (ds.muted) "mute" else "sound") },
            ) { playback.mute(displayId, !ds.muted) })
        muteButton.enabledWhen = videoReady
        muteButton.visibleWhen = notErrored

        popoutButton = addUi(IconButton("popout") {
            if (ds.displayMode.isPoppedOut) {
                popout.close(displayId)
                dropdown.hide()
            } else {
                dropdown.toggle()
            }
        })
        popoutButton.enabledWhen = { videoReady() && (ds.canPopoutHere || ds.displayMode.isPoppedOut) }
        popoutButton.visibleWhen = notErrored

        audioTrackButton = addUi(IconButton("lang") { audioTrackDropdown.toggle() })
        audioTrackButton.enabledWhen = { videoReady() && ds.audioTrackList.size > 1 }
        audioTrackButton.visibleWhen = notErrored

        subtitleButton = addUi(IconButton("cc") { subtitleDropdown.toggle() })
        subtitleButton.enabledWhen = { videoReady() && ds.subtitleTrackList.isNotEmpty() }
        subtitleButton.visibleWhen = notErrored

        val pauseButton = addUi(
            IconButton(
                icon = { IconButton.modIcon(if (ds.isPaused) "play" else "pause") },
            ) { if (ds.isPaused) playback.play(displayId) else playback.pause(displayId) })
        pauseButton.enabledWhen = { ds.canControlPlayback }
        pauseButton.visibleWhen = notErrored

        progress = addUi(
            SeekBar(
                current = { ds.currentTimeNanos },
                duration = { ds.mediaPlayerDurationNanos },
                previewFrame = { nanos ->
                    if (ds.isLive) null else {
                        val key = ds.videoUrl
                        val rawUrl = ds.scrubPreviewRawUrl
                        val dur = ds.mediaPlayerDurationNanos
                        if (key != null && rawUrl != null) {
                            ScrubPreview.request(key, rawUrl, dur, ds.scrubPreviewSeeksByDecoding)
                        }
                        key?.let { ScrubPreview.frameAt(it, nanos) }
                    }
                },
                waitingLabel = { if (!ds.isVideoStarted) ClientMessage.UI_WAITING.component().string else null },
                scheduleLabel = { scheduleCountdownText() },
                chapters = { DisplayChapters.of(ds) },
            ) { nanos ->
                if (ds.canSeek() && !ds.isLive && ds.canSeekHere) {
                    playback.seek(displayId, nanos / 1_000_000L)
                }
            })
        progress.enabledWhen = { videoReady() && ds.canSeek() && !ds.isLive && ds.canSeekHere }
        progress.visibleWhen = notErrored

        val retryButton = addUi(IconButton("refresh") {
            playback.retry(displayId) // Local re-resolve; the error panel clears itself once it succeeds
        })
        // Only the error panel places it; keep it hidden in the normal menu so it never strays to (0,0)
        retryButton.visibleWhen = { ds.errored }

        val deleteButton = addUi(
            IconButton(
                icon = { IconButton.modIcon("delete") },
                sprites = IconButton.RED_SPRITES,
            ) {
                displays.delete(displayId)
                onClose()
            })
        deleteButton.enabledWhen = { ds.owner || ds.isAdmin }

        val reportButton = if (ClientState.current.isReportingEnabled) {
            addUi(
                IconButton(
                    icon = { IconButton.modIcon("report") },
                    sprites = IconButton.RED_SPRITES,
                ) {
                    displays.report(displayId)
                    onClose()
                })
        } else null

        suggestions = addUi(SuggestionsPanel(::onPickSuggested, ds.suggestionsController, ::onQueueSuggested))
        suggestions.visibleWhen = { !ds.errored && suggestionsRect != null }
        // Locked / Broadcast / Watch party displays only let the owner / admin change the video, so
        // the panel shows an "unavailable" notice to everyone else instead of pickable suggestions.
        suggestions.available = { ds.canSetVideoHere }

        preview =
            PreviewSection(
                ds, muteButton, volume, popoutButton, audioTrackButton, subtitleButton, pauseButton, progress,
                dropdown, audioTrackDropdown, subtitleDropdown,
            )
        settings = SettingsSection(
            rows = settingsRows(
                qualityReset, brightnessReset, audio3dReset, syncReset, accessReset,
                loopButton, loopReset, poweredSwitch, poweredReset, audioRangeReset,
            ),
            ownerActions = [reportButton, deleteButton],
            buttonTooltips = [
                deleteButton to { buttonTooltip(ClientMessage.BUTTON_DELETE.key) },
                reportButton to { buttonTooltip(ClientMessage.BUTTON_REPORT.key) },
            ],
        )
        errorPanel = ErrorPanel(retryButton, deleteButton, reportButton) { ds.mediaError }

        settingsSearch = addUi(SettingsSearchBox())
        settingsSearch.visibleWhen = notErrored
    }

    private fun settingsRows(
        qualityReset: IconButton,
        brightnessReset: IconButton, audio3dReset: IconButton, syncReset: IconButton,
        accessReset: IconButton,
        loopButton: IconButton, loopReset: IconButton,
        poweredSwitch: ToggleSwitch, poweredReset: IconButton,
        audioRangeReset: IconButton,
    ): List<SettingsSection.Row> {
        val ds = displayScreen
        return [
            SettingsSection.Row(ClientMessage.BUTTON_QUALITY.key, quality, qualityReset) {
                val tip = mutableListOf(
                    tooltipTitle(ClientMessage.BUTTON_QUALITY_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_QUALITY_TOOLTIP_2.key),
                    literalText(""),
                    tooltipValue(ClientMessage.BUTTON_QUALITY_TOOLTIP_4.key, qualityFromFraction(quality.value)),
                )
                if ((ds.quality.targetHeight ?: 0) > 1080) {
                    tip.add(
                        ClientMessage.BUTTON_QUALITY_TOOLTIP_5.component()
                            .withStyle { it.withColor(ChatFormatting.YELLOW) },
                    )
                }
                tip
            },
            SettingsSection.Row(ClientMessage.BUTTON_BRIGHTNESS.key, brightness, brightnessReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_BRIGHTNESS_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_BRIGHTNESS_TOOLTIP_2.key),
                    literalText(""),
                    tooltipValue(ClientMessage.BUTTON_BRIGHTNESS_TOOLTIP_3.key, floor(brightness.value * 100).toInt()),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_AUDIO3D.key, audio3d, audio3dReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_AUDIO3D_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_AUDIO3D_TOOLTIP_2.key),
                    literalText(""),
                    tooltipModeBullet(ClientMessage.MODE_AUDIO_OFF.key, ClientMessage.BUTTON_AUDIO3D_TOOLTIP_3.key),
                    tooltipModeBullet(ClientMessage.MODE_AUDIO_ENHANCED.key, ClientMessage.BUTTON_AUDIO3D_TOOLTIP_4.key),
                    tooltipModeBullet(ClientMessage.MODE_AUDIO_ADVANCED.key, ClientMessage.BUTTON_AUDIO3D_TOOLTIP_5.key),
                    literalText(""),
                    tooltipValue(
                        ClientMessage.BUTTON_AUDIO3D_TOOLTIP_6.key,
                        translatableText(audio3dModeLabel(audio3d.mode)),
                    ),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_SYNCHRONIZATION.key, sync, syncReset, extraGapBefore = 6) {
                [
                    tooltipTitle(ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_2.key),
                    literalText(""),
                    tooltipModeBullet(ClientMessage.MODE_LOCAL.key, ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_3.key),
                    tooltipModeBullet(ClientMessage.MODE_SYNCED.key, ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_4.key),
                    tooltipModeBullet(ClientMessage.MODE_BROADCAST.key, ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_6.key),
                    literalText(""),
                    tooltipValue(
                        ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_5.key,
                        translatableText(syncModeLabel(sync.mode)),
                    ),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_ACCESS.key, access, accessReset) {
                buildList {
                    add(tooltipTitle(ClientMessage.BUTTON_ACCESS_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_ACCESS_TOOLTIP_2.key))
                    add(literalText(""))
                    add(tooltipModeBullet(ClientMessage.ACCESS_STAFF.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_3.key))
                    if (ds.supportsRegionAccess) {
                        add(tooltipModeBullet(ClientMessage.ACCESS_REGION.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_4.key))
                    }
                    add(tooltipModeBullet(ClientMessage.ACCESS_LOCKED.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_5.key))
                    if (ds.supportsRegionAccess && !ds.inRegion) {
                        add(literalText(""))
                        add(
                            ClientMessage.BUTTON_ACCESS_TOOLTIP_NO_REGION.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_ACCESS_TOOLTIP_6.key,
                            translatableText(accessLevelLabel(access.mode)),
                        ),
                    )
                }
            },
            SettingsSection.Row(ClientMessage.BUTTON_LOOP.key, loopButton, loopReset) {
                buildList {
                    add(tooltipTitle(ClientMessage.BUTTON_LOOP_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_LOOP_TOOLTIP_2.key))
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_LOOP_TOOLTIP_3.key,
                            translatableText(if (ds.loop) ClientMessage.MODE_LOOP_ON.key else ClientMessage.MODE_LOOP_OFF.key),
                        ),
                    )
                    if (ds.isLive) {
                        add(literalText(""))
                        add(
                            ClientMessage.BUTTON_LOOP_TOOLTIP_4.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                }
            },
            SettingsSection.Row(ClientMessage.BUTTON_POWERED.key, poweredSwitch, poweredReset) {
                buildList {
                    add(tooltipTitle(ClientMessage.BUTTON_POWERED_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_POWERED_TOOLTIP_2.key))
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_POWERED_TOOLTIP_3.key,
                            translatableText(if (ds.powered) ClientMessage.MODE_POWERED_ON.key else ClientMessage.MODE_POWERED_OFF.key),
                        ),
                    )
                    if (!ds.canTogglePowerHere) {
                        add(literalText(""))
                        add(
                            ClientMessage.BUTTON_POWERED_TOOLTIP_4.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                }
            },
            SettingsSection.Row(ClientMessage.BUTTON_AUDIO_RANGE.key, audioRange, audioRangeReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_2.key),
                    literalText(""),
                    tooltipValue(
                        ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_3.key,
                        audioRangeLabel(ds.audioRange),
                    ),
                ]
            },
        ]
    }

    private fun scheduleCountdownText(): String? {
        val at = displayScreen.scheduledStartEpochMillis.takeIf { it > 0 } ?: return null
        val remainingMs = at - System.currentTimeMillis()
        if (remainingMs <= 0) return null
        val key = if (displayScreen.scheduledAction == PlaybackAction.PAUSE.wire) {
            ClientMessage.UI_SCHEDULE_PAUSE.key
        } else {
            ClientMessage.UI_SCHEDULE_PLAY.key
        }
        return translatableText(key, UiText.formatTime(remainingMs * 1_000_000L)).string
    }

    private fun tooltipTitle(key: String): Component =
        translatableText(key).withStyle { it.withColor(ChatFormatting.WHITE).withBold(true) }

    private fun tooltipBody(key: String): Component =
        translatableText(key).withStyle { it.withColor(ChatFormatting.GRAY) }

    private fun tooltipValue(key: String, arg: Any): Component =
        translatableText(key, arg).withStyle { it.withColor(ChatFormatting.GOLD) }

    private fun tooltipModeBullet(modeKey: String, descKey: String): Component =
        literalText("• ").withStyle { it.withColor(ChatFormatting.GRAY) }
            .append(translatableText(modeKey).withStyle { it.withColor(ChatFormatting.GRAY) })
            .append(literalText(": ").withStyle { it.withColor(ChatFormatting.GRAY) })
            .append(translatableText(descKey).withStyle { it.withColor(ChatFormatting.GRAY) })

    private fun buttonTooltip(prefix: String): List<Component> = [
        tooltipTitle("$prefix.tooltip.1"),
        tooltipBody("$prefix.tooltip.2"),
    ]

    private fun onPickSuggested(info: MediaSearchResult) {
        val ds = displayScreen
        if (!ds.canSetVideoHere) return
        DreamServices.registry.get(CoreServices.DISPLAY).setUrl(DisplayId(ds.uuid), info.getWatchUrl(), ds.lang)

        // A pasted link exists nowhere else, so remember it locally the moment it is used
        if (info.isCustom) {
            Stores.custom.remember(info.getWatchUrl(), info.title)
            return
        }

        // Related videos, the title cache, and the metadata cache are all keyed by a YouTube video
        // id. A Twitch / Vimeo / Kick card has none — its id is a URL or a platform key — so feeding
        // those here would fire a bogus YouTube "related" lookup. Only real YouTube picks continue.
        val videoId = DreamServices.registry.getOrNull(CoreServices.SEARCH)?.extractVideoId(info.getWatchUrl())
            ?: return
        VideoTitleCache.put(videoId, info.title)
        VideoMetadataCache.put(videoId, info)
        lastSuggestedVideoId = videoId
        suggestions.setRelatedTo(videoId)
    }

    /**
     * Adds a suggested/searched result (or a pasted link) to the Queue instead of playing it now --
     * the small "+" badge on a [SuggestionsPanel] card. Same permission as [onPickSuggested]
     * (queueing is just a deferred video change); unlike picking, nothing here is playing yet, so
     * there's no related-video list or title/metadata cache to update.
     */
    private fun onQueueSuggested(info: MediaSearchResult) {
        val ds = displayScreen
        if (!ds.canSetVideoHere) return
        DreamServices.registry.get(CoreServices.DISPLAY).queueAdd(DisplayId(ds.uuid), info.getWatchUrl(), ds.lang)

        // A pasted link exists nowhere else, so remember it locally the moment it is used
        if (info.isCustom) {
            Stores.custom.remember(info.getWatchUrl(), info.title)
        }
    }

    override fun drawScreen(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        drawScreenBackground(g)
        val ds = displayScreen

        modLabel.draw(g, UiTheme.SCREEN_PADDING, 6)
        drawHoverHint(g)
        resyncQualitySlider()
        resyncModeSlider()
        audio3d.syncToCurrent()

        if (ds.errored) {
            dropdown.hide()
            suggestionsRect = null
            errorPanel.render(g, width, height)
            drawChildren(g, mouseX, mouseY, partialTick)
            return
        }

        val layout = MenuLayout.compute(width, height, font.lineHeight)
        suggestionsRect = layout.suggestions

        g.drawPanel(font, layout.preview, ClientMessage.UI_PREVIEW.component().string)
        val settingsTitle = ClientMessage.UI_SETTINGS.component().string
        g.drawPanel(font, layout.settings, settingsTitle)
        placeSettingsSearch(layout.settings, settingsTitle)
        settings.filter = settingsSearch.value
        preview.render(g, layout.preview, mouseX, mouseY)
        settings.render(g, layout.settings)

        val suggestionsArea = layout.suggestions
        if (suggestionsArea != null) {
            suggestions.shown = true
            suggestions.setVertical(layout.suggestionsVertical)
            suggestions.setCompactCards(false)
            suggestions.place(suggestionsArea)
        } else {
            suggestions.shown = false
        }
        refreshRelatedVideos()

        drawChildren(g, mouseX, mouseY, partialTick)
        //? if <1.21.11 {
        suggestions.redrawSortDropdownOnTop(g, mouseX, mouseY)
        //?}
        settings.renderTooltips(g, mouseX, mouseY, toRealX(mouseX), toRealY(mouseY))
    }

    /**
     * Draws the "Hover a setting to see what it does." hint right-aligned on the same header row
     * as [modLabel], so the two never collide -- the hint is simply skipped on a window too narrow
     * to fit both, the same graceful-degradation this screen already applies to the settings-search
     * box in [placeSettingsSearch].
     */
    private fun drawHoverHint(g: GuiGraphicsCompat) {
        val hint = ClientMessage.UI_HOVER_HINT.component().withStyle(Style.EMPTY.withBold(true))
        val hintW = font.width(hint)
        val creditsRight = UiTheme.SCREEN_PADDING + modLabel.occupiedWidth
        val hintX = width - UiTheme.SCREEN_PADDING - hintW
        if (hintX <= creditsRight + 16) return
        g.drawText(font, hint, hintX, 6, UiTheme.TEXT_SECONDARY, true)
    }

    /**
     * Right-aligns the settings-search box into the same title row as [title], so it never
     * overlaps the panel's own label -- narrow panels get a correspondingly narrow box instead of
     * clipping or sitting on top of the text. [UiWidget.visibleWhen] (set once in [init], to
     * [notErrored]) already covers the error-panel case; this only ever narrows that further for
     * this one frame, the same pattern [SettingsSection] itself uses to filter its rows.
     */
    private fun placeSettingsSearch(panel: UiRect, title: String) {
        val titleW = font.width(title)
        val boxH = font.lineHeight + 4
        val boxY = panel.y + UiTheme.PANEL_PADDING_Y - 2
        val available = panel.w - UiTheme.PANEL_PADDING_X * 2 - titleW - 10
        val boxW = available.coerceIn(0, 110)
        if (boxW < 40) {
            // Too little room next to the title to be usable -- hide it rather than draw an
            // unreadably narrow sliver.
            settingsSearch.shown = false
            return
        }
        settingsSearch.place(UiRect(panel.right - UiTheme.PANEL_PADDING_X - boxW, boxY, boxW, boxH))
    }

    private fun resyncQualitySlider() {
        val ds = displayScreen
        val qualityList = ds.qualityList
        if (qualityList.size != prevQualityListSize) {
            prevQualityListSize = qualityList.size
            quality.step = qualityStep(qualityList.size)
            if (qualityList.isNotEmpty()) {
                // In Broadcast the handle should sit on the capped quality, not the user's saved value.
                quality.value = qualityFraction(
                    if (ds.qualityCap > 0) broadcastQuality().toString() else ds.quality.serialize()
                )
            }
        }
    }

    private fun resyncModeSlider() {
        sync.syncToCurrent()
        access.syncToCurrent()
    }

    private fun refreshRelatedVideos() {
        val ds = displayScreen
        val currentId = DreamServices.registry.getOrNull(CoreServices.SEARCH)?.extractVideoId(ds.videoUrl ?: "")
        if (currentId != null && currentId != lastSuggestedVideoId) {
            lastSuggestedVideoId = currentId
            suggestions.setRelatedTo(currentId)
        }
    }

    //? if >=1.21.11 {
    override fun keyPressed(event: KeyEvent): Boolean =
        handleHotkey(event.key(), event.modifiers()) || super.keyPressed(event)
    //?} else
    /*override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        handleHotkey(keyCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers)*/

    private fun handleHotkey(key: Int, modifiers: Int): Boolean {
        if (modifiers and (MOD_CONTROL or MOD_ALT or MOD_SUPER) != 0) return false
        val coarse = modifiers and MOD_SHIFT != 0
        val seekStep = if (coarse) SEEK_STEP_COARSE_NANOS else SEEK_STEP_NANOS
        val volumeStep = if (coarse) VOLUME_STEP_COARSE else VOLUME_STEP
        if (::suggestions.isInitialized && suggestions.isTyping) return false
        if (::settingsSearch.isInitialized && settingsSearch.isTyping) return false
        val ds = displayScreen
        if (ds.errored) return false
        val displayId = DisplayId(ds.uuid)
        val playback = DreamServices.registry.get(CoreServices.PLAYBACK)
        val videoReady = ds.isVideoStarted
        val canSeek = videoReady && ds.canSeek() && !ds.isLive && ds.canSeekHere
        fun seekTo(nanos: Long) {
            val target = nanos.coerceIn(0L, ds.mediaPlayerDurationNanos.coerceAtLeast(0L))
            playback.seek(displayId, target / 1_000_000L)
        }
        fun nudgeVolume(delta: Double) {
            val next = (((volume.value + delta) / VOLUME_STEP).roundToInt() * VOLUME_STEP).coerceIn(0.0, 1.0)
            volume.value = next
            playback.setVolume(displayId, next.toFloat())
        }
        when (key) {
            KEY_SPACE -> {
                if (!ds.canControlPlayback) return false
                if (ds.isPaused) playback.play(displayId) else playback.pause(displayId)
            }
            KEY_LEFT -> if (canSeek) seekTo(ds.currentTimeNanos - seekStep) else return false
            KEY_RIGHT -> if (canSeek) seekTo(ds.currentTimeNanos + seekStep) else return false
            KEY_UP -> if (videoReady) nudgeVolume(volumeStep) else return false
            KEY_DOWN -> if (videoReady) nudgeVolume(-volumeStep) else return false
            KEY_M -> if (videoReady) playback.mute(displayId, !ds.muted) else return false
            in DIGIT_KEYS, in NUMPAD_DIGIT_KEYS -> {
                if (!canSeek) return false
                val digit = DIGIT_KEYS.indexOf(key).takeIf { it >= 0 } ?: NUMPAD_DIGIT_KEYS.indexOf(key)
                seekTo(ds.mediaPlayerDurationNanos / 10 * digit)
            }
            KEY_F -> {
                if (!videoReady || !ds.canPopoutHere) return false
                popout.openFullscreen(displayId, FullscreenMode.STANDARD)
                onClose()
            }
            KEY_P -> {
                if (!videoReady) return false
                if (ds.displayMode.isPoppedOut) popout.close(displayId)
                else if (ds.canPopoutHere) popout.openPip(displayId)
                else return false
                dropdown.hide()
            }
            else -> return false
        }
        return true
    }

    override fun onMouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean =
        audioTrackDropdown.handleScroll(mouseX.toInt(), mouseY.toInt(), scrollY) ||
                subtitleDropdown.handleScroll(mouseX.toInt(), mouseY.toInt(), scrollY)

    //? if >=1.21.11 {
    override fun onMouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val mx = event.x().toInt()
        val my = event.y().toInt()
        // Unlike the suggestions panel's own nested search box, this one is a standalone screen
        // child -- clicking a slider or the video preview never calls into it, so it never notices
        // on its own that focus moved elsewhere. Tell it explicitly on every click outside its own
        // bounds, same as every other click dispatched here, before the vanilla child dispatch below.
        if (::settingsSearch.isInitialized && !settingsSearch.isMouseOver(mx.toDouble(), my.toDouble())) {
            settingsSearch.unfocus()
        }
        val onPopoutButton = popoutButton.isMouseOver(mx.toDouble(), my.toDouble())
        if (dropdown.visible && MouseButtons.isLeft(event.button()) && !onPopoutButton && dropdown.handleClick(mx, my)) return true
        val onAudioTrackButton = audioTrackButton.isMouseOver(mx.toDouble(), my.toDouble())
        if (audioTrackDropdown.visible && MouseButtons.isLeft(event.button()) && !onAudioTrackButton && audioTrackDropdown.handleClick(
                mx,
                my
            )
        ) return true
        val onSubtitleButton = subtitleButton.isMouseOver(mx.toDouble(), my.toDouble())
        if (subtitleDropdown.visible && MouseButtons.isLeft(event.button()) && !onSubtitleButton && subtitleDropdown.handleClick(mx, my)) return true
        return modLabel.handleClick(mx, my)
    }

    override fun onMouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean =
        audioTrackDropdown.handleDrag(event.y().toInt()) || subtitleDropdown.handleDrag(event.y().toInt())

    override fun onMouseReleased(event: MouseButtonEvent): Boolean =
        audioTrackDropdown.handleRelease() || subtitleDropdown.handleRelease() || progress.commitDragIfActive()
    //?} else
    /*override fun onMouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        if (::settingsSearch.isInitialized && !settingsSearch.isMouseOver(mx.toDouble(), my.toDouble())) {
            settingsSearch.unfocus()
        }
        val onPopoutButton = popoutButton.isMouseOver(mouseX, mouseY)
        if (dropdown.visible && button == 0 && !onPopoutButton && dropdown.handleClick(mx, my)) return true
        val onAudioTrackButton = audioTrackButton.isMouseOver(mouseX, mouseY)
        if (audioTrackDropdown.visible && button == 0 && !onAudioTrackButton && audioTrackDropdown.handleClick(mx, my)) return true
        val onSubtitleButton = subtitleButton.isMouseOver(mouseX, mouseY)
        if (subtitleDropdown.visible && button == 0 && !onSubtitleButton && subtitleDropdown.handleClick(mx, my)) return true
        return modLabel.handleClick(mx, my)
    }

    override fun onMouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean =
        audioTrackDropdown.handleDrag(mouseY.toInt()) || subtitleDropdown.handleDrag(mouseY.toInt())

    override fun onMouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean =
        audioTrackDropdown.handleRelease() || subtitleDropdown.handleRelease() || progress.commitDragIfActive()*/

    override fun isPauseScreen(): Boolean = false

    override fun removed() {
        if (::preview.isInitialized) preview.close()
        super.removed()
    }

    override fun minContentSize(): Pair<Int, Int> = MIN_CONTENT_W to MIN_CONTENT_H

    private fun broadcastQuality(): Int {
        val ds = displayScreen
        val cap = ds.qualityCap
        return ds.qualityList.filter { it <= cap }.maxOrNull() ?: cap
    }

    private fun qualityStep(size: Int): Double = 1.0 / max(1, size - 1)

    private fun qualityFraction(q: String): Double {
        val list = displayScreen.qualityList
        if (list.isEmpty()) return 0.0
        val target = q.replace("p", "").toIntOrNull() ?: 1080
        val closest = list.minByOrNull { abs(target - it) } ?: return 0.0
        return list.indexOf(closest) / max(1, list.size - 1).toDouble()
    }

    private fun qualityFromFraction(v: Double): String {
        val list = displayScreen.qualityList
        if (list.isEmpty()) return "144"
        val idx = (v * (list.size - 1)).roundToInt().coerceIn(0, list.size - 1)
        return list[idx].toString()
    }

    /** Bottom of the slider (fraction 0.0) always means "Auto": `null`, use each viewer's own default. */
    private fun audioRangeFraction(blocks: Int?): Double {
        if (blocks == null) return 0.0
        val clamped = blocks.coerceIn(AUDIO_RANGE_MIN, AUDIO_RANGE_MAX)
        return (clamped - AUDIO_RANGE_MIN).toDouble() / (AUDIO_RANGE_MAX - AUDIO_RANGE_MIN)
    }

    private fun audioRangeFromFraction(fraction: Double): Int? {
        if (fraction <= AUDIO_RANGE_STEP_FRACTION / 2) return null
        val raw = AUDIO_RANGE_MIN + fraction * (AUDIO_RANGE_MAX - AUDIO_RANGE_MIN)
        return (raw / AUDIO_RANGE_STEP).roundToInt() * AUDIO_RANGE_STEP
    }

    private fun audioRangeLabel(blocks: Int?): String =
        blocks?.toString() ?: ClientMessage.MODE_AUDIO_RANGE_AUTO.component().string

    companion object {
        private const val SEEK_STEP_NANOS = 5_000_000_000L
        private const val VOLUME_STEP = 0.025
        private const val AUDIO_RANGE_MIN = AudioRange.MIN
        private const val AUDIO_RANGE_MAX = AudioRange.MAX
        private const val AUDIO_RANGE_STEP = 8
        private const val AUDIO_RANGE_STEP_FRACTION = AUDIO_RANGE_STEP.toDouble() / (AUDIO_RANGE_MAX - AUDIO_RANGE_MIN)
        private const val SEEK_STEP_COARSE_NANOS = 15_000_000_000L
        private const val VOLUME_STEP_COARSE = 0.05
        private const val KEY_SPACE = InputConstants.KEY_SPACE
        private const val KEY_F = InputConstants.KEY_F
        private const val KEY_M = InputConstants.KEY_M
        private const val KEY_P = InputConstants.KEY_P
        private const val KEY_RIGHT = InputConstants.KEY_RIGHT
        private const val KEY_LEFT = InputConstants.KEY_LEFT
        private const val KEY_DOWN = InputConstants.KEY_DOWN
        private const val KEY_UP = InputConstants.KEY_UP

        private val DIGIT_KEYS = intArrayOf(
            InputConstants.KEY_0, InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3,
            InputConstants.KEY_4, InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7,
            InputConstants.KEY_8, InputConstants.KEY_9,
        )
        private val NUMPAD_DIGIT_KEYS = intArrayOf(
            InputConstants.KEY_NUMPAD0, InputConstants.KEY_NUMPAD1, InputConstants.KEY_NUMPAD2,
            InputConstants.KEY_NUMPAD3, InputConstants.KEY_NUMPAD4, InputConstants.KEY_NUMPAD5,
            InputConstants.KEY_NUMPAD6, InputConstants.KEY_NUMPAD7, InputConstants.KEY_NUMPAD8,
            InputConstants.KEY_NUMPAD9,
        )

        //? if >=1.21.11 {
        private const val MOD_CONTROL = InputConstants.MOD_CONTROL
        private const val MOD_ALT = InputConstants.MOD_ALT
        private const val MOD_SUPER = InputConstants.MOD_SUPER
        private const val MOD_SHIFT = InputConstants.MOD_SHIFT
        //?} else
        /*private const val MOD_CONTROL = 0x2; private const val MOD_ALT = 0x4; private const val MOD_SUPER = 0x8
        private const val MOD_SHIFT = 0x1*/
        private const val MIN_CONTENT_W = 640
        private const val MIN_CONTENT_H = 410

        private fun syncModeLabel(mode: PlaybackMode): String = when (mode) {
            PlaybackMode.LOCAL -> ClientMessage.MODE_LOCAL.key
            PlaybackMode.SYNCED -> ClientMessage.MODE_SYNCED.key
            PlaybackMode.WATCH_PARTY -> ClientMessage.MODE_WATCH_PARTY.key
            PlaybackMode.BROADCAST -> ClientMessage.MODE_BROADCAST.key
        }

        private val AUDIO_3D_MODES = [AcousticQuality.OFF, AcousticQuality.ADVANCED, AcousticQuality.ULTRA]
        private val AUDIO_3D_DEFAULT = AcousticQuality.ADVANCED

        private fun audio3dModeLabel(quality: AcousticQuality): String = when (quality) {
            AcousticQuality.OFF -> ClientMessage.MODE_AUDIO_OFF.key
            AcousticQuality.ULTRA -> ClientMessage.MODE_AUDIO_ADVANCED.key
            else -> ClientMessage.MODE_AUDIO_ENHANCED.key
        }

        private val SYNC_MODES = [PlaybackMode.LOCAL, PlaybackMode.SYNCED, PlaybackMode.BROADCAST]

        private fun accessModesFor(ds: DisplayScreen): List<DisplayAccess> =
            if (ds.supportsRegionAccess || ds.access == DisplayAccess.REGION) {
                [DisplayAccess.STAFF, DisplayAccess.REGION, DisplayAccess.LOCKED]
            } else {
                [DisplayAccess.STAFF, DisplayAccess.LOCKED]
            }

        private fun accessLevelLabel(access: DisplayAccess): String = when (access) {
            // EVERYONE is retired and unreachable post-migration (see DisplayAccess.fromWire) --
            // handled here only so this stays exhaustive.
            DisplayAccess.EVERYONE, DisplayAccess.STAFF -> ClientMessage.ACCESS_STAFF.key
            DisplayAccess.REGION -> ClientMessage.ACCESS_REGION.key
            DisplayAccess.LOCKED -> ClientMessage.ACCESS_LOCKED.key
        }

        /**
         * Opens the menu for [displayScreen].
         */
        fun open(displayScreen: DisplayScreen) {
            Screens.setScreen(Minecraft.getInstance(), DisplayMenu(displayScreen))
        }
    }
}
