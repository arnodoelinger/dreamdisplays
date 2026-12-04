@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.managers

import com.dreamdisplays.platform.client.net.ProtocolRouter
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.core.input.DisplayInteraction
import com.dreamdisplays.core.input.InputAction

import com.dreamdisplays.platform.client.runtime.ClientServices

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.platform.client.audio.ListenerPoseTracker
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.input.*
import com.dreamdisplays.platform.client.ui.FullscreenOverlayManager
import com.dreamdisplays.platform.client.utils.MinecraftScreenUtil
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.multiplayer.ClientPacketListener
import java.util.*

/**
 * Handles per-tick client display state: level changes, hover, unloading, and shortcuts.
 */
object ClientTickManager {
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

    /**
     * Main per-tick update: level changes, hover, render-distance (un)loading,
     * and the menu shortcut.
     */
    fun tick(minecraft: Minecraft) {
        FullscreenOverlayManager.onClientTick(minecraft)
        FullscreenController.onClientTick()
        DisplayRegistry.tickReconfirm()

        val level = minecraft.level
        if (level != null && (minecraft.currentServer != null || minecraft.isLocalServer)) {
            val connection = minecraft.connection
            val newBackend = connection != null && lastConnection != null && connection !== lastConnection
            if (connection != null) lastConnection = connection
            if (lastLevel == null) {
                lastLevel = level
                if (newBackend) {
                    DisplayRegistry.unloadAllForServerSwitch(newBackend = true)
                    hoveredDisplayScreen = null
                }
                checkVersionAndSendPacket()
            }
            if (level !== lastLevel) {
                lastLevel = level
                DisplayRegistry.unloadAllForServerSwitch(newBackend)
                hoveredDisplayScreen = null
                checkVersionAndSendPacket()
            }
            retryHello()
            wasInMultiplayer = true
        } else {
            val screen = MinecraftScreenUtil.currentScreen(minecraft)
            val leftForGood = screen is TitleScreen || screen is JoinMultiplayerScreen
            if (wasInMultiplayer && leftForGood) {
                wasInMultiplayer = false
                DisplayRegistry.unloadAll()
                DreamServices.registry.getOrNull(ClientServices.OVERLAYS)?.closeAll()
                FullscreenOverlayManager.closeAll()
                hoveredDisplayScreen = null
                lastLevel = null
                lastConnection = null
                return
            }
            lastLevel = null
            return
        }

        // Display under the crosshair, resolved through the DisplayInteractionService contract
        // (replaces the inline RayCastingUtil + isInScreen mapping this manager used to duplicate).
        val hoveredId = DreamServices.registry.getOrNull(ClientServices.DISPLAY_INTERACTION)
            ?.getCurrentTarget()?.displayId?.uuid
        notifyHoverChange(hoveredId)
        hoveredDisplayScreen = null
        ClientStateManager.isOnScreen = false
        val player = minecraft.player ?: return
        val playerPos = player.blockPosition()
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)
            ?.updateListener(ListenerPoseTracker.currentPose(minecraft))

        unloadCheckTick++
        if (unloadCheckTick >= 10 && ClientStateManager.displaysEnabled && DisplayRegistry.unloadedScreens.isNotEmpty()) {
            unloadCheckTick = 0
            DisplayLifecycleManager.restoreVisibleUnloadedScreens(playerPos)
        }

        val overBudget = DisplayLifecycleManager.overBudget(playerPos)
        for (displayScreen in DisplayRegistry.getScreens()) {
            val threshold = if (displayScreen.isDormant) {
                displayScreen.renderDistance - DORMANT_HYSTERESIS_BLOCKS
            } else {
                displayScreen.renderDistance + DORMANT_HYSTERESIS_BLOCKS
            }
            val outOfRange = threshold < displayScreen.getDistanceToScreen(playerPos) || displayScreen in overBudget
            val shouldUnload = (outOfRange || !ClientStateManager.displaysEnabled) &&
                    !displayScreen.isPopoutActive && !displayScreen.virtual

            // Already parked warm: wake it when back in range, or tear it down once it has been dormant
            // past the pool TTL (freeing its decoder + texture; the snapshot cache then bridges a return).
            // demoteAfterNanos is not a second, earlier TTL here — it only makes a display a preferred
            // eviction victim in reserveWarmSlot once a newer candidate needs its slot (see below).
            if (displayScreen.isDormant) {
                if (!shouldUnload) displayScreen.wake()
                else if (displayScreen.dormantExpired(ClientWarmPark.policy.ttlNanos)) compressDormant(displayScreen)
                continue
            }

            if (shouldUnload) {
                // Keep a bounded pool of Local VOD displays warm (decoder + audio open, frozen), so walking
                // back is instant. Older / out-of-budget warm parks are compressed into replay snapshots.
                // Only the natural "left render distance" case parks; disabling displays tears down fully.
                val warmEligible = outOfRange && ClientStateManager.displaysEnabled
                if (warmEligible && displayScreen.canWarmPark() && reserveWarmSlot(displayScreen)) {
                    displayScreen.goDormant()
                } else {
                    DisplayRegistry.saveScreenData(displayScreen)
                    DisplayRegistry.unregisterScreen(displayScreen)
                }
                if (hoveredDisplayScreen === displayScreen) {
                    hoveredDisplayScreen = null
                    ClientStateManager.isOnScreen = false
                }
            } else {
                if (displayScreen.uuid == hoveredId) {
                    hoveredDisplayScreen = displayScreen
                    ClientStateManager.isOnScreen = true
                }
                displayScreen.tick(playerPos)
            }
        }

        // The menu-open button comes from the KeyBindingRegistry; the click itself is routed
        // through the InputHandler chain (DisplayMenuInputHandler consumes sneak + click-on-display).
        // 26.3 only updates isRightPressed while no screen is open, so ignore the shortcut (and
        // freeze wasPressed) whenever a GUI is showing.
        if (MinecraftScreenUtil.currentScreen(minecraft) != null) {
            wasPressed = MouseButtons.hardwareRightDown()
        } else {
            val menuButton = DreamServices.registry.getOrNull(ClientServices.KEY_BINDINGS)
                ?.findById(DisplayMenuInputHandler.OPEN_MENU_BINDING_ID)?.defaultKey
                ?: DisplayMenuInputHandler.OPEN_MENU_BINDING.defaultKey
            val pressed = MouseButtons.hardwareRightDown()
            if (pressed && !wasPressed) {
                //? if >=26.4 {
                val mouse = minecraft.mouseHandler
                val window = minecraft.window
                DreamServices.registry.getOrNull(ClientServices.INPUT_HANDLER)?.handle(
                    InputAction.MouseClicked(mouse.getScaledXPos(window), mouse.getScaledYPos(window), menuButton)
                )
                //?} else
                /*DreamServices.registry.getOrNull(ClientServices.INPUT_HANDLER)?.handle(
                    InputAction.MouseClicked(minecraft.mouseHandler.xpos(), minecraft.mouseHandler.ypos(), menuButton)
                )*/
            }
            wasPressed = pressed
        }
    }

    private fun compressDormant(displayScreen: DisplayScreen) {
        DisplayRegistry.saveScreenData(displayScreen)
        DisplayRegistry.unregisterScreen(displayScreen)
    }

    private fun reserveWarmSlot(candidate: DisplayScreen): Boolean {
        if (ClientWarmPark.policy.maxFullWarmDisplays <= 0) return false
        repeat(ClientWarmPark.policy.maxFullWarmDisplays + 1) {
            val dormant = DisplayRegistry.dormantScreens()
            if (ClientWarmPark.policy.fits(dormant, candidate) { it.estimatedTextureBytes() }) return true
            val victim = dormant.filter { it.dormantExpired(ClientWarmPark.policy.demoteAfterNanos) }
                .minByOrNull { it.dormantSinceNanos() }
                ?: dormant.minByOrNull { it.dormantSinceNanos() }
                ?: return false
            compressDormant(victim)
        }
        return false
    }

    private fun notifyHoverChange(hoveredId: UUID?) {
        if (hoveredId == lastHoveredId) return
        val service = DreamServices.registry.getOrNull(ClientServices.DISPLAY_INTERACTION)
        lastHoveredId?.let { service?.emit(DisplayInteraction.LookedAway(DisplayId(it))) }
        hoveredId?.let { service?.emit(DisplayInteraction.Looked(DisplayId(it))) }
        lastHoveredId = hoveredId
    }

    private fun checkVersionAndSendPacket() {
        helloRetriesLeft = HELLO_RETRIES
        helloRetryIn = HELLO_RETRY_TICKS
        DreamServices.registry.getOrNull(ClientServices.CAPABILITIES)?.advertise()
    }

    private fun retryHello() {
        if (helloRetriesLeft <= 0 || ProtocolRouter.v2Negotiated || --helloRetryIn > 0) return
        helloRetriesLeft--
        helloRetryIn = HELLO_RETRY_TICKS
        DreamServices.registry.getOrNull(ClientServices.CAPABILITIES)?.advertise()
    }
}
