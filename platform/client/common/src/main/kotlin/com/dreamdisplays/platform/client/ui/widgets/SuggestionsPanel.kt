package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.core.ui.UiRect

import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.compat.minecraft.sound.buttonClickUiSound
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.api.media.search.MediaSearchResult
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.render.thumbnail.Thumbnails
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
//? if <1.21.11 {
import com.dreamdisplays.platform.client.ui.enableScissorPoseAware
//?}
import com.dreamdisplays.platform.client.ui.kit.*
import com.dreamdisplays.platform.client.ui.widgets.SuggestionsPanel.Companion.THUMB_H
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.components.EditBox
//? if >=1.21.11 {
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.RenderPipelines
//?}
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines
//?}
//?}
import net.minecraft.network.chat.Component
//? if >=1.21.11 {
import net.minecraft.resources.Identifier
//?} else
/*import net.minecraft.resources.ResourceLocation as Identifier*/
import net.minecraft.sounds.SoundEvents
//? if >=26.3 {
import com.mojang.blaze3d.platform.InputConstants
//?} else
/*import org.lwjgl.glfw.GLFW*/
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Scrollable search / related-videos panel: a search row (edit box + clear + search buttons) above a strip of result
 * cards.
 */
class SuggestionsPanel(
    private val onPick: (MediaSearchResult) -> Unit,
    private val controller: SuggestionsController,
    // Picking a card still plays it immediately by default (onPick, whole-card click, unchanged);
    // this is the small "+" badge in a card's corner for adding it to the Queue instead.
    private val onQueue: (MediaSearchResult) -> Unit = {},
) : UiWidget(ClientMessage.BUTTON_SUGGESTIONS.component()) {

    init {
        controller.onResults = { scrollOffset = 0; scrollOffsetF = 0f; targetScroll = 0 }
    }

    private val searchBox: EditBox
    private val clearButton: IconButton
    private val sortButton: IconButton
    private val sortDropdown: SortDropdown = SortDropdown(
        current = { controller.sortOption },
        onSelect = { controller.setSort(it) },
    )
    private val searchButton: IconButton

    /**
     * When this returns false the panel is locked: it shows an "unavailable" notice and ignores input.
     */
    var available: () -> Boolean = { true }

    private var scrollOffset: Int = 0
    private var scrollOffsetF: Float = 0f
    private var targetScroll: Int = 0
    private var lastScrollFrameNanos = 0L
    private var hoveredCard: Int = -1

    // Per-card "add to queue" badge hit-rects, rebuilt from scratch each draw -- only the
    // currently-hovered card gets an entry, since the badge only shows on hover.
    private val queueBadgeRects = HashMap<Int, UiRect>()
    private var sbActive = false
    private var sbVertical = true
    private var sbStart = 0        // track origin along the scroll axis (stripTop / stripLeft)
    private var sbViewport = 0     // track length along the scroll axis
    private var sbThumbLen = 0
    private var sbMaxOff = 0
    private var sbCross = 0        // the bar's fixed cross-axis coordinate (barX / barY)
    private var draggingScrollbar = false
    private var vertical: Boolean = false
    private var compactCards: Boolean = false
    private var lastStripH: Int = CARD_H

    override fun handlesWholeWidgetCursor(): Boolean = false

    init {
        val f = Minecraft.getInstance().font
        searchBox = EditBox(
            f, 0, 0, 100, SEARCH_H,
            ClientMessage.SUGGESTIONS_SEARCH.component(),
        )
        //? if >=1.19.3 {
        searchBox.setHint(ClientMessage.SUGGESTIONS_SEARCH.component())
        //?}
        searchBox.setMaxLength(200)
        clearButton = IconButton(icon = { IconButton.modIcon("cross") }, margin = 4) {
            searchBox.value = ""
            //? if >=1.19.4 {
            searchBox.isFocused = true
            //?}
            //? if <1.19.4 {
            searchBox.setFocus(true)
            //?}
        }
        sortButton = IconButton(icon = { IconButton.modIcon("filter") }, margin = 4) {
            sortDropdown.toggle()
        }
        searchButton = IconButton(icon = { IconButton.modIcon("search") }, margin = 4) {
            controller.runSearch(searchBox.value)
        }
    }

    /**
     * Switches between vertical sidebar and horizontal strip card layout.
     */
    fun setVertical(v: Boolean) {
        vertical = v
    }

    /**
     * Toggles compact cards (thumbnail only, no title/meta text).
     */
    fun setCompactCards(c: Boolean) {
        compactCards = c
    }

    /**
     * Shows videos related to [videoId]; clears the panel when null.
     */
    fun setRelatedTo(videoId: String?) = controller.setRelatedTo(videoId)

    private fun searchRowY(): Int = y + 10 + HEADER_H + 6
    private fun stripTop(): Int = searchRowY() + SEARCH_H + 8
    private fun stripBottom(): Int = y + height - 10
    private fun stripLeft(): Int = x + 10
    private fun stripRight(): Int = x + width - 10

    private fun layoutChildren() {
        searchBox.x = x + 10
        searchBox.y = searchRowY()
        searchBox.width = width - 20 - (ACTION_W + ACTION_GAP) * 3
        clearButton.place(UiRect(x + width - 10 - ACTION_W * 3 - ACTION_GAP * 2, searchRowY(), ACTION_W, SEARCH_H))
        sortButton.place(UiRect(x + width - 10 - ACTION_W * 2 - ACTION_GAP, searchRowY(), ACTION_W, SEARCH_H))
        searchButton.place(UiRect(x + width - 10 - ACTION_W, searchRowY(), ACTION_W, SEARCH_H))
    }

    private fun cardW(viewportW: Int): Int =
        if (vertical) max(CARD_W, viewportW) else dynCardW()

    private fun thumbH(viewportW: Int): Int =
        if (vertical) max(THUMB_H, (cardW(viewportW) * 180.0 / 320.0).toInt()) else dynThumbH()

    private fun cardH(viewportW: Int, info: MediaSearchResult): Int = when {
        !vertical -> dynCardH()
        compactCards -> THUMB_H + 4
        else -> thumbH(viewportW) + textBlockH(titleLineCount(Minecraft.getInstance().font, info, cardW(viewportW)))
    }

    private fun maxCardH(viewportW: Int): Int = when {
        !vertical -> dynCardH()
        compactCards -> THUMB_H + 4
        else -> thumbH(viewportW) + textBlockH(2)
    }

    private fun titleLineCount(f: Font, info: MediaSearchResult, cw: Int): Int =
        UiText.wrap(f, info.title, cw - 8, 2).size.coerceAtLeast(1)

    private fun textBlockH(lines: Int): Int {
        val lh = Minecraft.getInstance().font.lineHeight
        return 4 + lines * (lh + 1) + 1 + lh + BOTTOM_PAD
    }

    private fun dynThumbH(): Int {
        val available = lastStripH - 2 - 3 - CARD_TEXT_H - 2 - BOTTOM_MARGIN
        return max(30, min(THUMB_H, available))
    }

    private fun dynCardH(): Int = dynThumbH() + 2 + 3 + CARD_TEXT_H + 2

    /**
     * Where a card's thumbnail sits within its [x]/[y]/[w] box -- the same calculation
     * [drawCard] does, factored out so the queue-badge hit-rect can be derived without
     * duplicating (and risking drifting from) that math.
     */
    private fun thumbRect(x: Int, y: Int, w: Int, thumbH: Int): UiRect {
        val thumbW = if (vertical) w else (thumbH.toDouble() * CARD_W / THUMB_H).roundToInt().coerceAtMost(w)
        return UiRect(x + (w - thumbW) / 2, y, thumbW, thumbH)
    }

    private fun dynCardW(): Int {
        val th = dynThumbH()
        if (th >= THUMB_H) return CARD_W
        return max(80, (th * CARD_W / THUMB_H.toDouble()).toInt())
    }

    private fun contentExtent(viewportW: Int): Int {
        val cards = controller.visibleCards
        if (cards.isEmpty()) return 0
        if (!vertical) return cards.size * (cardW(viewportW) + CARD_GAP) - CARD_GAP
        return cards.sumOf { cardH(viewportW, it) + CARD_GAP } - CARD_GAP
    }

    private fun maxScroll(viewportW: Int, viewportH: Int): Int =
        max(0, contentExtent(viewportW) - if (vertical) viewportH else viewportW)

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        val r = UiRect(x, y, width, height)
        g.drawPanelSprite(r)

        val f = Minecraft.getInstance().font
        g.drawText(f, message, x + 10, y + 10, UiTheme.TEXT_PRIMARY, false)

        if (!available()) {
            val notice = ClientMessage.SUGGESTIONS_UNAVAILABLE.component().string
            g.drawText(f, notice, x + 10, stripTop() + 6, UiTheme.TEXT_SECONDARY, false)
            return
        }

        layoutChildren()
        searchBox.renderChild(g, mouseX, mouseY, partialTick)
        clearButton.renderChild(g, mouseX, mouseY, partialTick)
        sortButton.renderChild(g, mouseX, mouseY, partialTick)
        searchButton.renderChild(g, mouseX, mouseY, partialTick)

        val stripTop = stripTop()
        val stripBottom = stripBottom()
        val stripH = stripBottom - stripTop
        if (stripH < 40) {
            drawSortDropdown(g, mouseX, mouseY)
            return
        }
        lastStripH = stripH

        controller.statusKey?.let { key ->
            val base = translatableText(key).string
            val msg = if (controller.isLoading) {
                val elapsed = maxOf(0L, (System.currentTimeMillis() - controller.loadStartedAtMs) / 1000L)
                base.replace(Regex("\\.+$"), "") + " • " + elapsed + "s"
            } else base
            g.drawText(f, msg, x + 10, stripTop + 6, UiTheme.TEXT_SECONDARY, false)
            drawSortDropdown(g, mouseX, mouseY)
            return
        }

        val stripLeft = stripLeft()
        val stripRight = stripRight()
        val viewportW = stripRight - stripLeft
        val viewportH = stripBottom - stripTop
        val cw = cardW(viewportW)
        val th = thumbH(viewportW)
        val refCh = maxCardH(viewportW)
        val maxOff = maxScroll(viewportW, viewportH)
        targetScroll = targetScroll.coerceIn(0, maxOff)
        scrollOffsetF = easeScroll(scrollOffsetF.coerceIn(0f, maxOff.toFloat()), targetScroll.toFloat())
        scrollOffset = scrollOffsetF.roundToInt()

        val cards = controller.visibleCards
        //? if >=1.21.11 {
        g.enableScissor(stripLeft, stripTop, stripRight, stripBottom)
        //?} else
        /*g.enableScissorPoseAware(stripLeft, stripTop, stripRight, stripBottom)*/
        hoveredCard = -1
        queueBadgeRects.clear()
        val rowY = if (vertical) 0 else stripTop + max(0, (viewportH - refCh) / 2)
        var pos = (if (vertical) stripTop else stripLeft) - scrollOffset
        for (i in cards.indices) {
            val info = cards[i]
            val ch = cardH(viewportW, info)
            val cardX = if (vertical) stripLeft else pos
            val cardY = if (vertical) pos else rowY
            val visibleOnAxis = if (vertical) {
                cardY + ch >= stripTop && cardY <= stripBottom
            } else {
                cardX + cw >= stripLeft && cardX <= stripRight
            }
            if (visibleOnAxis) {
                val hover = mouseX >= max(cardX, stripLeft) && mouseX < min(cardX + cw, stripRight) &&
                        mouseY >= max(cardY, stripTop) && mouseY < min(cardY + ch, stripBottom)
                if (hover) hoveredCard = i
                drawCard(g, f, info, cardX, cardY, cw, th, ch, hover)
                if (cardThumbnail(info) == null) requestCardThumbnail(info)
                info.channelAvatarUrl?.let { url -> if (Thumbnails.get(url) == null) Thumbnails.request(url, url) }
                // "Add to queue" badge: only drawn (and only clickable) while the card is hovered,
                // so it reads as a secondary action and doesn't clutter the grid at rest.
                if (hover) {
                    val thumb = thumbRect(cardX, cardY, cw, th)
                    val badge = UiRect(thumb.x + 2, thumb.bottom - QUEUE_BADGE_SIZE - 2, QUEUE_BADGE_SIZE, QUEUE_BADGE_SIZE)
                    queueBadgeRects[i] = badge
                    val badgeHover = mouseX >= badge.x && mouseX < badge.x + badge.w &&
                            mouseY >= badge.y && mouseY < badge.y + badge.h
                    drawQueueBadge(g, f, badge, badgeHover)
                }
            }
            pos += (if (vertical) ch else cw) + CARD_GAP
        }
        if (controller.isLoadingMore) {
            val phantomX = if (vertical) stripLeft else pos
            val phantomY = if (vertical) pos else rowY
            val visibleOnAxis = if (vertical) phantomY <= stripBottom else phantomX <= stripRight
            if (visibleOnAxis) {
                g.drawShimmer(
                    phantomX, phantomY, phantomX + cw, phantomY + refCh,
                    UiTheme.PLACEHOLDER_BG, UiTheme.PLACEHOLDER_SHIMMER,
                )
            }
        }
        g.disableScissor()
        if (cards.isNotEmpty() && targetScroll >= maxOff / 2) {
            controller.loadMoreIfNeeded()
        }
        //? if >=1.21.11 {
        if (hoveredCard in cards.indices) g.requestCursor(CursorTypes.POINTING_HAND)
        //?}

        drawScrollbar(g, stripLeft, stripTop, stripRight, stripBottom, maxOff, viewportW, viewportH)
        //? if >=1.21.11 {
        if (draggingScrollbar || overScrollbar(mouseX.toDouble(), mouseY.toDouble())) {
            g.requestCursor(if (sbVertical) CursorTypes.RESIZE_NS else CursorTypes.RESIZE_EW)
        }
        //?}
        drawSortDropdown(g, mouseX, mouseY)
    }

    private fun drawSortDropdown(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int) {
        sortDropdown.draw(g, sortButton.x + sortButton.width / 2, sortButton.y + sortButton.height, mouseX, mouseY)
    }

    /**
     * Re-issues the sort dropdown's own draw call after the whole screen has finished its normal
     * widget pass.
     */
    fun redrawSortDropdownOnTop(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int) {
        if (!visible) return
        drawSortDropdown(g, mouseX, mouseY)
    }

    private fun drawScrollbar(
        g: GuiGraphicsCompat,
        stripLeft: Int, stripTop: Int, stripRight: Int, stripBottom: Int,
        maxOff: Int, viewportW: Int, viewportH: Int,
    ) {
        if (maxOff <= 0) {
            sbActive = false
            return
        }
        sbActive = true
        sbVertical = vertical
        sbMaxOff = maxOff
        if (vertical) {
            val content = maxOff + viewportH
            val barX = stripRight + 1
            g.fill(barX, stripTop, barX + 2, stripBottom, UiTheme.SCROLLBAR_TRACK)
            val barH = max(20, (viewportH.toFloat() / content * viewportH).toInt())
            val barY = stripTop + (scrollOffset.toFloat() / maxOff * (viewportH - barH)).toInt()
            g.fill(barX, barY, barX + 2, barY + barH, UiTheme.SCROLLBAR_THUMB)
            sbStart = stripTop; sbViewport = viewportH; sbThumbLen = barH; sbCross = barX
        } else {
            val content = maxOff + viewportW
            val barY = stripBottom + 1
            g.fill(stripLeft, barY, stripRight, barY + 2, UiTheme.SCROLLBAR_TRACK)
            val barW = max(20, (viewportW.toFloat() / content * viewportW).toInt())
            val barX = stripLeft + (scrollOffset.toFloat() / maxOff * (viewportW - barW)).toInt()
            g.fill(barX, barY, barX + barW, barY + 2, UiTheme.SCROLLBAR_THUMB)
            sbStart = stripLeft; sbViewport = viewportW; sbThumbLen = barW; sbCross = barY
        }
    }

    private fun overScrollbar(mx: Double, my: Double): Boolean {
        if (!sbActive) return false
        val along = if (sbVertical) my else mx
        val cross = if (sbVertical) mx else my
        return along >= sbStart && along <= sbStart + sbViewport &&
                cross >= sbCross - SB_GRAB && cross <= sbCross + 2 + SB_GRAB
    }

    private fun scrollFromPos(pos: Double) {
        val travel = sbViewport - sbThumbLen
        if (travel <= 0) {
            scrollOffset = 0
            scrollOffsetF = 0f
            targetScroll = 0
            return
        }
        val rel = (pos - sbStart - sbThumbLen / 2.0).coerceIn(0.0, travel.toDouble())
        val offset = ((rel / travel) * sbMaxOff).roundToInt().coerceIn(0, sbMaxOff)
        scrollOffset = offset
        scrollOffsetF = offset.toFloat()
        targetScroll = offset
    }

    private fun easeScroll(current: Float, target: Float): Float {
        val now = System.nanoTime()
        val dt = if (lastScrollFrameNanos == 0L) 0.016f else ((now - lastScrollFrameNanos) / 1e9f).coerceIn(0f, 0.1f)
        lastScrollFrameNanos = now
        val diff = target - current
        if (abs(diff) < 0.05f) return target
        return current + diff * minOf(1f, dt * SCROLL_EASE_RATE)
    }

    private fun cardThumbnail(info: MediaSearchResult) = when {
        // An overridden thumbnail (Twitch / Vimeo / Kick) is registered under the raw id key
        info.thumbnailUrlOverride != null -> Thumbnails.get(info.id)
        // Only real YouTube results derive an image from the id; everything else has none to show
        info.isYouTubeResult -> Thumbnails.get(info.id, Thumbnails.Quality.LOW)
        else -> null
    }

    private fun cardThumbnailFailed(info: MediaSearchResult): Boolean = when {
        info.thumbnailUrlOverride != null -> Thumbnails.isFailed(info.id)
        info.isYouTubeResult -> Thumbnails.isFailed(info.id, Thumbnails.Quality.LOW)
        else -> false
    }

    private fun requestCardThumbnail(info: MediaSearchResult) {
        val url = info.thumbnailUrlOverride
        when {
            url != null -> Thumbnails.request(info.id, url)
            info.isYouTubeResult -> Thumbnails.request(info.id, Thumbnails.Quality.LOW)
        }
    }

    private fun drawCard(
        g: GuiGraphicsCompat, f: Font, info: MediaSearchResult,
        x: Int, y: Int, w: Int, thumbH: Int, cardH: Int, hover: Boolean,
    ) {
        // On hover, tint the card to the video's own dominant color (ambient), falling back to the
        // neutral grey highlight until the thumbnail (and thus its average color) has decoded.
        val ambient = if (hover) Thumbnails.averageColor(info.id) else null
        val hoverBg = ambient?.let { (0xC0 shl 24) or (darkenRgb(it, 0.45f) and 0x00FFFFFF) } ?: UiTheme.CARD_BG_HOVER
        val hoverBorder = ambient?.let { lightenRgb(it, 0.40f) } ?: UiTheme.CARD_BORDER_HOVER
        g.fill(x, y, x + w, y + cardH, if (hover) hoverBg else UiTheme.CARD_BG)

        val tr = thumbRect(x, y, w, thumbH)
        val thumbX = tr.x
        val thumbY = tr.y
        val thumbW = tr.w
        val thumb = cardThumbnail(info)

        // A card still has an image on the way when it is a custom-art card, a YouTube result whose
        // thumbnail is downloading, or a platform result carrying a thumbnail URL. Anything else has
        // nothing to load, so a shimmer would promise an image that never arrives - draw the plate.
        // A URL that has already failed (e.g. a Kick CDN 403) counts the same way - it is never
        // coming, so keep showing an eternal shimmer would be a lie.
        val awaitingThumbnail =
            (info.isYouTubeResult || info.thumbnailUrlOverride != null) && !cardThumbnailFailed(info)
        if (thumb != null) {
            blitTexture(g, thumb, thumbX, thumbY, thumbW, thumbH)
        } else if (info.isCustom || !awaitingThumbnail) {
            drawCustomCardArt(g, f, info, thumbX, thumbY, thumbW, thumbH)
        } else {
            // Animated shimmer while the thumbnail is still downloading, instead of a dead black box.
            g.drawShimmer(
                thumbX, thumbY, thumbX + thumbW, thumbY + thumbH,
                UiTheme.PLACEHOLDER_BG, UiTheme.PLACEHOLDER_SHIMMER,
            )
        }

        // A platform tag (Twitch / Vimeo / Kick / Link) takes precedence over the generic "New"
        // badge, since knowing where a result comes from matters more than its age
        val badge = PlatformBadge.forResult(info)
        when {
            badge != null -> drawCardTag(
                g,
                f,
                translatableText(badge.labelKey).string,
                badge.bgColor,
                badge.textColor,
                thumbX,
                thumbY
            )

            info.isRecent(7) -> drawCardTag(
                g,
                f,
                ClientMessage.UI_NEW.component().string,
                UiTheme.ACCENT_NEW_TAG,
                UiTheme.TEXT_PRIMARY,
                thumbX,
                thumbY
            )
        }

        val dur = info.formatDuration()
        if (dur.isNotEmpty()) {
            // Soft bottom-up gradient across the thumbnail (YouTube-style) instead of a hard black
            // box, so the duration reads on any frame without an ugly rectangle.
            val scrimH = (thumbH * 2) / 5
            g.fillVGradient(
                thumbX, thumbY + thumbH - scrimH, thumbX + thumbW, thumbY + thumbH,
                0x00000000, 0xB0000000.toInt(),
            )
            val dx = thumbX + thumbW - f.width(dur) - 4
            val dy = thumbY + thumbH - f.lineHeight - 3
            g.drawText(f, dur, dx, dy, UiTheme.TEXT_PRIMARY, true)
        }

        // Draw the hover frame over the full card (including the full-bleed thumbnail's edges) so the
        // selection reads as one crisp outline instead of an animated flicker.
        if (hover) g.drawOutline(UiRect(x, y, w, cardH), hoverBorder)

        if (compactCards) return

        val textX = x + 4
        val textW = w - 8
        var textY = thumbY + thumbH + 4
        for (line in UiText.wrap(f, info.title, textW, 2)) {
            g.drawText(f, line, textX, textY, UiTheme.TEXT_PRIMARY, true)
            textY += f.lineHeight + 1
        }

        textY += 1
        var metaX = textX
        var metaW = textW
        val avatar = info.channelAvatarUrl?.let { Thumbnails.get(it) }
        if (avatar != null) {
            val iconSize = f.lineHeight
            metaX += iconSize + 3
            metaW -= iconSize + 3
        }
        if (info.isVerified) {
            val badgeSize = f.lineHeight - 1
            metaX += badgeSize + 3
            metaW -= badgeSize + 3
        }

        var meta = info.uploader ?: ""
        val showViews = w >= CARD_W
        val views = if (showViews) info.formatViews() else ""
        if (views.isNotEmpty()) {
            meta = if (meta.isEmpty()) {
                if (f.width(views) <= metaW) views else ""
            } else {
                val viewsW = f.width(" • $views")
                val combined = if (viewsW >= metaW) null else "${UiText.trim(f, meta, metaW - viewsW)} • $views"
                if (combined != null && f.width(combined) <= metaW) combined else meta
            }
        }
        if (meta.isNotEmpty()) {
            if (avatar != null) blitTexture(g, avatar, textX, textY - 1, f.lineHeight, f.lineHeight)
            if (info.isVerified) {
                val badgeSize = f.lineHeight - 1
                val badgeX = textX + if (avatar != null) f.lineHeight + 3 else 0
                g.drawVerifiedBadge(badgeX, textY - 1, badgeSize, UiTheme.ACCENT)
            }
            g.drawText(f, UiText.trim(f, meta, metaW), metaX, textY, UiTheme.TEXT_META, true)
        }
    }

    private fun drawCardTag(
        g: GuiGraphicsCompat,
        f: Font,
        label: String,
        bg: Int,
        textColor: Int,
        thumbX: Int,
        thumbY: Int
    ) {
        val tw = f.width(label) + 6
        val tagH = f.lineHeight + 4
        g.fill(thumbX + 2, thumbY + 2, thumbX + 2 + tw, thumbY + 2 + tagH, bg)
        // No drop shadow: the tag already sits on its own solid plate, and a shadow only muddies
        // dark-on-bright tags (Vimeo / Kick) into a smeared double-stroke look. Matches PreviewSection's
        // badge, which never shadowed its text.
        g.drawText(f, label, thumbX + 5, thumbY + 4, textColor, false)
    }

    /**
     * The small "+" badge in a hovered card's corner that adds it to the Queue instead of
     * playing it now (the whole-card click, [onPick], still does that).
     */
    private fun drawQueueBadge(g: GuiGraphicsCompat, f: Font, rect: UiRect, hovered: Boolean) {
        g.fill(rect.x, rect.y, rect.right, rect.bottom, if (hovered) UiTheme.ACCENT else 0xB0000000.toInt())
        if (hovered) g.drawOutline(rect, UiTheme.ACCENT)
        val plus = "+"
        g.drawText(
            f, plus,
            rect.x + (rect.w - f.width(plus)) / 2, rect.y + (rect.h - f.lineHeight) / 2 + 1,
            UiTheme.TEXT_PRIMARY, false,
        )
    }

    private fun drawCustomCardArt(
        g: GuiGraphicsCompat, f: Font, info: MediaSearchResult,
        x: Int, y: Int, w: Int, h: Int,
    ) {
        g.fillVGradient(x, y, x + w, y + h, UiTheme.CUSTOM_ART_TOP, UiTheme.CUSTOM_ART_BOTTOM)
        val host = info.uploader.orEmpty().ifEmpty { return }
        val label = UiText.trim(f, host, w - 8)
        g.drawText(f, label, x + (w - f.width(label)) / 2, y + (h - f.lineHeight) / 2, UiTheme.TEXT_SECONDARY, true)
    }

    private fun blitTexture(g: GuiGraphicsCompat, id: Identifier, x: Int, y: Int, w: Int, h: Int) {
        //? if >=1.21.11 {
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h)
        //?} else
        /*g.blit(id, x, y, 0f, 0f, w, h, w, h)*/
    }

    //? if >=1.20.2 {
    override fun mouseScrolled(mouseX: Double, mouseY: Double, dx: Double, dy: Double): Boolean {
        //?} else
        /*override fun mouseScrolled(mouseX: Double, mouseY: Double, delta: Double): Boolean =
            mouseScrolled(mouseX, mouseY, 0.0, delta)

        fun mouseScrolled(mouseX: Double, mouseY: Double, dx: Double, dy: Double): Boolean {*/
        if (!available()) return false
        if (!isMouseOver(mouseX, mouseY)) return false
        val stripTop = stripTop()
        val stripBottom = stripBottom()
        if (mouseY < stripTop || mouseY > stripBottom) return false
        val viewportW = stripRight() - stripLeft()
        val maxOff = maxScroll(viewportW, stripBottom - stripTop)
        val axis =
            if (vertical) dy
            else if (dx != 0.0)
                //? if >=26.3 {
                -dx
                //?} else
                /*dx*/
            else dy
        val delta = axis * 32
        targetScroll = (targetScroll - delta.toInt()).coerceIn(0, maxOff)
        return true
    }

    //? if >=1.21.11 {
    override fun mouseClicked(event: MouseButtonEvent, dbl: Boolean): Boolean {
        if (!available()) return false
        val mouseX = event.x()
        val mouseY = event.y()
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        val onSortButton = sortButton.isMouseOver(mouseX, mouseY)
        if (sortDropdown.visible && MouseButtons.isLeft(event.button()) && !onSortButton && sortDropdown.handleClick(
                mx,
                my
            )
        ) return true
        if (clearButton.isMouseOver(mouseX, mouseY)) return clearButton.mouseClicked(event, dbl)
        if (onSortButton) return sortButton.mouseClicked(event, dbl)
        if (searchButton.isMouseOver(mouseX, mouseY)) return searchButton.mouseClicked(event, dbl)
        if (searchBox.isMouseOver(mouseX, mouseY)) {
            val handled = searchBox.mouseClicked(event, dbl)
            //? if >=1.19.4 {
            searchBox.isFocused = true
            //?}
            //? if <1.19.4 {
            searchBox.setFocus(true)
            //?}
            return handled
        }
        //? if >=1.19.4 {
        searchBox.isFocused = false
        //?}
        //? if <1.19.4 {
        searchBox.setFocus(false)
        //?}
        if (MouseButtons.isLeft(event.button()) && overScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true
            scrollFromPos(if (sbVertical) mouseY else mouseX)
            return true
        }
        if (MouseButtons.isLeft(event.button()) && queueBadgeClickedAt(mx, my)) return true
        // Right-clicking a remembered link removes it from "My links"; a plain left-click plays it.
        if (MouseButtons.isRight(event.button()) && forgetCardAt(mx, my)) return true
        val card = if (MouseButtons.isLeft(event.button())) cardAt(mouseX, mouseY) else -1
        if (card in controller.visibleCards.indices) {
            val s = buttonClickUiSound(1.0f)
            Minecraft.getInstance().soundManager.play(s)
            onPick(controller.visibleCards[card])
            return true
        }
        return false
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        if (draggingScrollbar) {
            scrollFromPos(if (sbVertical) event.y() else event.x())
            return true
        }
        return super.mouseDragged(event, dragX, dragY)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (draggingScrollbar) {
            draggingScrollbar = false
            return true
        }
        return super.mouseReleased(event)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!available()) return false
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        val onSortButton = sortButton.isMouseOver(mouseX, mouseY)
        if (sortDropdown.visible && button == 0 && !onSortButton && sortDropdown.handleClick(mx, my)) return true
        if (clearButton.isMouseOver(mouseX, mouseY)) return clearButton.mouseClicked(mouseX, mouseY, button)
        if (onSortButton) return sortButton.mouseClicked(mouseX, mouseY, button)
        if (searchButton.isMouseOver(mouseX, mouseY)) return searchButton.mouseClicked(mouseX, mouseY, button)
        if (searchBox.isMouseOver(mouseX, mouseY)) {
            val handled = searchBox.mouseClicked(mouseX, mouseY, button)
            //? if >=1.19.4 {
            searchBox.isFocused = true
            //?}
            //? if <1.19.4 {
            searchBox.setFocus(true)
            //?}
            return handled
        }
        //? if >=1.19.4 {
        searchBox.isFocused = false
        //?}
        //? if <1.19.4 {
        searchBox.setFocus(false)
        //?}
        if (button == 0 && overScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true
            scrollFromPos(if (sbVertical) mouseY else mouseX)
            return true
        }
        if (button == 0 && queueBadgeClickedAt(mx, my)) return true
        // Right-clicking a remembered link removes it from "My links"; a plain left-click plays it.
        if (button == 1 && forgetCardAt(mx, my)) return true
        val card = if (button == 0) cardAt(mouseX, mouseY) else -1
        if (card in controller.visibleCards.indices) {
            val s = buttonClickUiSound(1.0f)
            Minecraft.getInstance().soundManager.play(s)
            onPick(controller.visibleCards[card])
            return true
        }
        return false
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
        if (draggingScrollbar) {
            scrollFromPos(if (sbVertical) mouseY else mouseX)
            return true
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (draggingScrollbar) {
            draggingScrollbar = false
            return true
        }
        return super.mouseReleased(mouseX, mouseY, button)
    }*/

    /**
     * If [mx]/[my] lands on the currently-drawn "add to queue" badge of some card, queues that
     * card's video and reports the click as handled -- checked ahead of the whole-card pick so the
     * badge wins when both overlap.
     */
    private fun queueBadgeClickedAt(mx: Int, my: Int): Boolean {
        for ((idx, rect) in queueBadgeRects) {
            if (mx >= rect.x && mx < rect.x + rect.w && my >= rect.y && my < rect.y + rect.h) {
                val info = controller.visibleCards.getOrNull(idx) ?: return false
                val s = buttonClickUiSound(0.8f)
                Minecraft.getInstance().soundManager.play(s)
                onQueue(info)
                return true
            }
        }
        return false
    }

    private fun forgetCardAt(mx: Int, my: Int): Boolean {
        val card = cardAt(mx.toDouble(), my.toDouble())
        val result = controller.visibleCards.getOrNull(card) ?: return false
        if (!controller.forgetCustom(result)) return false
        val s = buttonClickUiSound(0.7f)
        Minecraft.getInstance().soundManager.play(s)
        return true
    }

    private fun cardAt(mouseX: Double, mouseY: Double): Int {
        if (controller.statusKey != null) return -1
        val stripTop = stripTop()
        val stripBottom = stripBottom()
        val stripLeft = stripLeft()
        val stripRight = stripRight()
        if (mouseX < stripLeft || mouseX >= stripRight || mouseY < stripTop || mouseY >= stripBottom) return -1

        val viewportW = stripRight - stripLeft
        val viewportH = stripBottom - stripTop
        if (viewportW <= 0 || viewportH <= 0) return -1

        val cw = cardW(viewportW)
        val rowY = if (vertical) 0 else stripTop + max(0, (viewportH - maxCardH(viewportW)) / 2)
        var pos = (if (vertical) stripTop else stripLeft) - scrollOffset
        for ((i, info) in controller.visibleCards.withIndex()) {
            val ch = cardH(viewportW, info)
            val cardX = if (vertical) stripLeft else pos
            val cardY = if (vertical) pos else rowY
            if (mouseX >= max(cardX, stripLeft) && mouseX < min(cardX + cw, stripRight) &&
                mouseY >= max(cardY, stripTop) && mouseY < min(cardY + ch, stripBottom)
            ) {
                return i
            }
            pos += (if (vertical) ch else cw) + CARD_GAP
        }
        return -1
    }

    /**
     * True while the search box has keyboard focus, so screen-level hotkeys must stand aside.
     */
    val isTyping: Boolean get() = searchBox.isFocused

    //? if >=1.21.11 {
    override fun keyPressed(event: KeyEvent): Boolean {
        if (!available()) return super.keyPressed(event)
        if (searchBox.isFocused) {
            if (event.key() ==
                //? if >=26.3 {
                InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER
                //?} else
                /*GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER*/
            ) {
                controller.runSearch(searchBox.value)
                return true
            }
            return searchBox.keyPressed(event)
        }
        return super.keyPressed(event)
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (searchBox.isFocused) return searchBox.charTyped(event)
        return super.charTyped(event)
    }
    //?} else
    /*override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (!available()) return super.keyPressed(keyCode, scanCode, modifiers)
        if (searchBox.isFocused) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                controller.runSearch(searchBox.value)
                return true
            }
            return searchBox.keyPressed(keyCode, scanCode, modifiers)
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (searchBox.isFocused) return searchBox.charTyped(chr, modifiers)
        return super.charTyped(chr, modifiers)
    }*/

    companion object {
        private const val HEADER_H = 14
        private const val SCROLL_EASE_RATE = 8f
        private const val SB_GRAB = 4
        private const val CARD_GAP = 6
        private const val QUEUE_BADGE_SIZE = 14
        private const val CARD_W = 152
        private const val CARD_TEXT_H = 32
        private const val THUMB_H = 86
        private const val BOTTOM_PAD = 4
        private const val CARD_H = THUMB_H + CARD_TEXT_H
        private const val SEARCH_H = 22
        private const val ACTION_W = SEARCH_H
        private const val ACTION_GAP = 4
        private const val CARD_INNER_PAD = 2 + 3 + 2
        private const val BOTTOM_MARGIN = 6

        /**
         * Vertical space the panel spends on its title + search row before the card strip begins,
         * plus the bottom padding below it. Keep in sync with [stripTop]/[stripBottom].
         */
        const val STRIP_CHROME_H = 10 + HEADER_H + 6 + SEARCH_H + 8 + 10

        /**
         * Strip viewport height at which horizontal cards reach their full [THUMB_H] thumbnails.
         */
        const val FULL_CARD_VIEWPORT_H = CARD_H + CARD_INNER_PAD + BOTTOM_MARGIN

        /**
         * Smallest strip viewport that still shows a card (min 30px thumbnail) without clipping it.
         */
        const val MIN_CARD_VIEWPORT_H = 30 + CARD_TEXT_H + CARD_INNER_PAD + BOTTOM_MARGIN
    }
}
