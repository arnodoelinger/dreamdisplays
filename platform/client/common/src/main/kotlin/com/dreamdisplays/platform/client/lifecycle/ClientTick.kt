@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.lifecycle

import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.compat.minecraft.input.MousePosition
import com.dreamdisplays.platform.client.display.registry.DisplayLoader
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.registry.UnloadReason
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenSessions
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.feature.warmpark.WarmPark
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.network.protocol.ProtocolRouter
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.core.input.DisplayInteraction
import com.dreamdisplays.core.input.InputAction

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.platform.client.acoustics.CameraListener
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.input.*
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.multiplayer.ClientPacketListener
import java.util.*

/**
 * Handles per-tick client display state: level changes, hover, unloading, and shortcuts.
 */
object ClientTick : ClientSystem("tick", Stage.DISPLAYS) {
    private var helloRetriesLeft = 0
    private var helloRetryIn = 0
    private var wasPressed = false
    private var wasInMultiplayer = false

    @Volatile
    private var lastLevel: ClientLevel? = null

    private var lastConnection: ClientPacketListener? = null
    private var unloadCheckTick = 0
    private var hoveredDisplayScreen: DisplayScreen? = null
    private var lastHoveredId: UUID? = null

    private const val DORMANT_HYSTERESIS_BLOCKS = 4
    private const val HELLO_RETRY_TICKS = 80
    private const val HELLO_RETRIES = 4

    override fun onTick(minecraft: Minecraft) {
        DisplayRenderTypes.solidColorType()
        FullscreenOverlays.current.onClientTick(minecraft)
        FullscreenSessions.current.onClientTick()
        LiveDisplays.current.tickReconfirm()

        val level = minecraft.level
        if (level != null && (minecraft.currentServer != null || minecraft.isLocalServer)) {
            val connection = minecraft.connection
            val newBackend = connection != null && lastConnection != null && connection !== lastConnection
            if (connection != null) lastConnection = connection
            if (lastLevel == null) {
                lastLevel = level
                if (newBackend) {
                    LiveDisplays.current.unloadAll(UnloadReason.SERVER_SWITCH)
                    hoveredDisplayScreen = null
                }
                checkVersionAndSendPacket()
            }
            if (level !== lastLevel) {
                lastLevel = level
                LiveDisplays.current.unloadAll(if (newBackend) UnloadReason.SERVER_SWITCH else UnloadReason.LEVEL_CHANGE)
                hoveredDisplayScreen = null
                checkVersionAndSendPacket()
            }
            retryHello()
            wasInMultiplayer = true
        } else {
            val screen = Screens.currentScreen(minecraft)
            val leftForGood = screen is TitleScreen || screen is JoinMultiplayerScreen
            if (wasInMultiplayer && leftForGood) {
                wasInMultiplayer = false
                LiveDisplays.current.unloadAll(UnloadReason.LEFT_TO_MENU)
                DreamServices.registry.getOrNull(ServiceKeys.OVERLAYS)?.closeAll()
                FullscreenOverlays.current.closeAll()
                hoveredDisplayScreen = null
                lastLevel = null
                lastConnection = null
                return
            }
            lastLevel = null
            return
        }

        val hoveredId = DreamServices.registry.getOrNull(ServiceKeys.DISPLAY_INTERACTION)
            ?.getCurrentTarget()?.displayId?.uuid
        notifyHoverChange(hoveredId)
        hoveredDisplayScreen = null
        ClientState.current.isOnScreen = false
        val player = minecraft.player ?: return
        val playerPos = player.blockPosition()
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)
            ?.updateListener(CameraListener.currentPose(minecraft))

        unloadCheckTick++
        if (unloadCheckTick >= 10 && ClientState.current.displaysEnabled && LiveDisplays.current.unloadedScreens.isNotEmpty()) {
            unloadCheckTick = 0
            DisplayLoader.current.restoreVisibleUnloadedScreens(playerPos)
        }

        val overBudget = DisplayLoader.current.overBudget(playerPos)
        for (displayScreen in LiveDisplays.current.getScreens()) {
            val threshold = if (displayScreen.isDormant) {
                displayScreen.renderDistance - DORMANT_HYSTERESIS_BLOCKS
            } else {
                displayScreen.renderDistance + DORMANT_HYSTERESIS_BLOCKS
            }
            val outOfRange = threshold < displayScreen.getDistanceToScreen(playerPos) || displayScreen in overBudget
            val shouldUnload = (outOfRange || !ClientState.current.displaysEnabled) &&
                    !displayScreen.displayMode.isPoppedOut && !displayScreen.virtual

            if (displayScreen.isDormant) {
                if (!shouldUnload) displayScreen.wake()
                else if (displayScreen.dormantExpired(WarmPark.current.policy.ttlNanos)) compressDormant(displayScreen)
                continue
            }

            if (shouldUnload) {
                val warmEligible = outOfRange && ClientState.current.displaysEnabled
                if (warmEligible && displayScreen.canWarmPark() && reserveWarmSlot(displayScreen)) {
                    displayScreen.goDormant()
                } else {
                    LiveDisplays.current.saveScreenData(displayScreen)
                    LiveDisplays.current.unregisterScreen(displayScreen)
                }
                if (hoveredDisplayScreen === displayScreen) {
                    hoveredDisplayScreen = null
                    ClientState.current.isOnScreen = false
                }
            } else {
                if (displayScreen.uuid == hoveredId) {
                    hoveredDisplayScreen = displayScreen
                    ClientState.current.isOnScreen = true
                }
                displayScreen.tick(playerPos)
            }
        }
        if (Screens.currentScreen(minecraft) != null) {
            wasPressed = MouseButtons.hardwareRightDown()
        } else {
            val menuButton = DreamServices.registry.getOrNull(ServiceKeys.KEY_BINDINGS)
                ?.findById(MenuKey.OPEN_MENU_BINDING_ID)?.defaultKey
                ?: MenuKey.OPEN_MENU_BINDING.defaultKey
            val pressed = MouseButtons.hardwareRightDown()
            if (pressed && !wasPressed) {
                DreamServices.registry.getOrNull(ServiceKeys.INPUT_HANDLER)?.handle(
                    InputAction.MouseClicked(MousePosition.clickX(minecraft), MousePosition.clickY(minecraft), menuButton)
                )
            }
            wasPressed = pressed
        }
    }

    private fun compressDormant(displayScreen: DisplayScreen) {
        LiveDisplays.current.saveScreenData(displayScreen)
        LiveDisplays.current.unregisterScreen(displayScreen)
    }

    private fun reserveWarmSlot(candidate: DisplayScreen): Boolean {
        if (WarmPark.current.policy.maxFullWarmDisplays <= 0) return false
        repeat(WarmPark.current.policy.maxFullWarmDisplays + 1) {
            val dormant = LiveDisplays.current.dormantScreens()
            if (WarmPark.current.policy.fits(dormant, candidate) { it.estimatedTextureBytes() }) return true
            val victim = dormant.filter { it.dormantExpired(WarmPark.current.policy.demoteAfterNanos) }
                .minByOrNull { it.dormantSinceNanos() }
                ?: dormant.minByOrNull { it.dormantSinceNanos() }
                ?: return false
            compressDormant(victim)
        }
        return false
    }

    private fun notifyHoverChange(hoveredId: UUID?) {
        if (hoveredId == lastHoveredId) return
        val service = DreamServices.registry.getOrNull(ServiceKeys.DISPLAY_INTERACTION)
        lastHoveredId?.let { service?.emit(DisplayInteraction.LookedAway(DisplayId(it))) }
        hoveredId?.let { service?.emit(DisplayInteraction.Looked(DisplayId(it))) }
        lastHoveredId = hoveredId
    }

    private fun checkVersionAndSendPacket() {
        helloRetriesLeft = HELLO_RETRIES
        helloRetryIn = HELLO_RETRY_TICKS
        DreamServices.registry.getOrNull(ServiceKeys.CAPABILITIES)?.advertise()
    }

    private fun retryHello() {
        if (helloRetriesLeft <= 0 || ProtocolRouter.v2Negotiated || --helloRetryIn > 0) return
        helloRetriesLeft--
        helloRetryIn = HELLO_RETRY_TICKS
        DreamServices.registry.getOrNull(ServiceKeys.CAPABILITIES)?.advertise()
    }
}
