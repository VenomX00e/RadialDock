package com.yogeshpaliyal.halo.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.data.SidebarColorMode
import com.yogeshpaliyal.halo.data.SidebarCornerStyle
import com.yogeshpaliyal.halo.data.TapAction

/**
 * Fixed slim edge handle that triggers the same radial dial as [BubbleView], with its own
 * independent look, gestures, and auto-hide settings.
 *
 * Applies Android's [setSystemGestureExclusionRects] (max 200 dp per edge):
 * - When height <= 200 dp, the entire handle is excluded from system Back gestures.
 * - When height > 200 dp, the 200 dp exclusion rect is centered vertically on the handle.
 */
class SidebarHandleView(
    context: Context,
    var onRightEdge: Boolean,
    private val listener: Listener,
) : View(context) {

    interface Listener {
        fun onTap()
        fun onDoubleTap()
        fun onMenuOpen(rawX: Float, rawY: Float)
        fun onMenuMove(rawX: Float, rawY: Float)
        fun onMenuRelease(rawX: Float, rawY: Float)
        fun onMenuCancel()
        fun onSlideStart(rawY: Float): Boolean = false
        fun onSlideMove(rawY: Float, deltaY: Float) {}
        fun onSlideEnd() {}
    }

    private val density = context.resources.displayMetrics.density
    private val main = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barRect = RectF()
    private val barPath = Path()
    private val exclusionRect = Rect()
    private val exclusionList = listOf(exclusionRect)

    private var pressed = false
    private var menuOpen = false
    private var sliding = false
    private var hidden = false
    private var downX = 0f
    private var downY = 0f
    private var slideAnchorY = 0f
    private var waitingSecondTap = false
    private var lastShaderKey = ""

    private val openMenuRunnable = Runnable {
        if (!pressed || menuOpen || sliding) return@Runnable
        menuOpen = true
        tick()
        listener.onMenuOpen(downX, downY)
    }

    private val singleTapRunnable = Runnable {
        waitingSecondTap = false
        listener.onTap()
    }

    init {
        isClickable = true
        refreshStyle()
    }

    fun setHidden(hide: Boolean) {
        if (hidden == hide) return
        hidden = hide
        animate().cancel()
        if (hide) {
            alpha = 0f
            visibility = INVISIBLE
        } else {
            visibility = VISIBLE
            animate().alpha(1f).setDuration(180L).start()
        }
    }

    fun refreshStyle() {
        lastShaderKey = ""
        invalidate()
        updateExclusion()
    }

    fun tick() {
        if (Prefs.sidebarHaptics(context)) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post { updateExclusion() }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        updateExclusion()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        lastShaderKey = ""
        updateExclusion()
    }

    /** Protects up to 200 dp vertically, centered when the handle is taller than 200 dp. */
    private fun updateExclusion() {
        if (width <= 0 || height <= 0) return
        val maxExclusionPx = (Prefs.SIDEBAR_SAFE_HEIGHT_DP * density).toInt()
        if (height <= maxExclusionPx) {
            exclusionRect.set(0, 0, width, height)
        } else {
            val top = (height - maxExclusionPx) / 2
            exclusionRect.set(0, top, width, top + maxExclusionPx)
        }
        systemGestureExclusionRects = exclusionList
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val thicknessPx = (Prefs.sidebarThicknessDp(context) * density).coerceAtMost(w)
        val left = if (onRightEdge) w - thicknessPx else 0f
        val right = if (onRightEdge) w else thicknessPx
        barRect.set(left, 0f, right, h)

        val cornerStyle = Prefs.sidebarCornerStyle(context)
        val r = when (cornerStyle) {
            SidebarCornerStyle.PILL -> thicknessPx / 2f
            SidebarCornerStyle.FLAT -> (4f * density).coerceAtMost(thicknessPx / 2f)
        }
        // Flush on the screen edge, rounded on the inner edge facing the screen.
        val radii = if (onRightEdge) {
            floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        } else {
            floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
        }
        barPath.reset()
        barPath.addRoundRect(barRect, radii, Path.Direction.CW)

        val colorMode = Prefs.sidebarColorMode(context)
        val restingAlpha = Prefs.sidebarOpacity(context)
        val drawAlpha = if (pressed || menuOpen || sliding) 1f else restingAlpha

        when (colorMode) {
            SidebarColorMode.ACCENT -> {
                paint.shader = null
                paint.color = COLOR_ACCENT
            }
            SidebarColorMode.SUBTLE_GRAY -> {
                paint.shader = null
                paint.color = COLOR_GRAY
            }
            SidebarColorMode.BUBBLE_PALETTE -> {
                BubblePalette.refresh(context)
                val pal = Prefs.bubblePalette(context)
                val key = "${pal.name}|$h"
                if (key != lastShaderKey) {
                    paint.shader = LinearGradient(0f, 0f, 0f, h, pal.top, pal.bottom, Shader.TileMode.CLAMP)
                    lastShaderKey = key
                }
                paint.color = Color.WHITE
            }
        }
        paint.alpha = (drawAlpha * 255).toInt().coerceIn(0, 255)
        canvas.drawPath(barPath, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (hidden) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = true
                menuOpen = false
                sliding = false
                downX = event.rawX
                downY = event.rawY
                slideAnchorY = event.rawY
                invalidate()
                tick()
                main.removeCallbacks(openMenuRunnable)
                main.postDelayed(openMenuRunnable, Prefs.sidebarHoldDelay(context).millis)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (sliding) {
                    listener.onSlideMove(event.rawY, event.rawY - slideAnchorY)
                } else if (menuOpen) {
                    listener.onMenuMove(event.rawX, event.rawY)
                } else {
                    val absDx = kotlin.math.abs(event.rawX - downX)
                    val absDy = kotlin.math.abs(event.rawY - downY)
                    val inwardDx = if (onRightEdge) downX - event.rawX else event.rawX - downX
                    val inwardThreshold = touchSlop * 1.6f
                    val slideMinDist = maxOf(touchSlop * 3f, 28f * density)
                    when {
                        inwardDx > inwardThreshold -> {
                            // Pulling inward opens the dial promptly even before hold completes.
                            main.removeCallbacks(openMenuRunnable)
                            menuOpen = true
                            tick()
                            listener.onMenuOpen(event.rawX, event.rawY)
                        }
                        absDy >= slideMinDist && absDx <= absDy * TAN_5_DEG -> {
                            // Strict ±5° vertical cone measured over >= 28dp locks this swipe as a slider.
                            if (listener.onSlideStart(event.rawY)) {
                                main.removeCallbacks(openMenuRunnable)
                                sliding = true
                                slideAnchorY = event.rawY
                                invalidate()
                            }
                        }
                        absDy >= slideMinDist && inwardDx > 0f -> {
                            // Diagonal downward/upward swipe outside ±5° opens the rings instead of sliding.
                            main.removeCallbacks(openMenuRunnable)
                            menuOpen = true
                            tick()
                            listener.onMenuOpen(event.rawX, event.rawY)
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                main.removeCallbacks(openMenuRunnable)
                pressed = false
                invalidate()
                when {
                    sliding -> {
                        sliding = false
                        listener.onSlideEnd()
                    }
                    menuOpen -> {
                        menuOpen = false
                        listener.onMenuRelease(event.rawX, event.rawY)
                    }
                    else -> handleTapUp()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                main.removeCallbacks(openMenuRunnable)
                pressed = false
                invalidate()
                when {
                    sliding -> {
                        sliding = false
                        listener.onSlideEnd()
                    }
                    menuOpen -> {
                        menuOpen = false
                        listener.onMenuCancel()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleTapUp() {
        val doubleAction = Prefs.sidebarDoubleTapAction(context)
        if (doubleAction == TapAction.NOTHING) {
            main.removeCallbacks(singleTapRunnable)
            waitingSecondTap = false
            listener.onTap()
            return
        }
        if (waitingSecondTap) {
            main.removeCallbacks(singleTapRunnable)
            waitingSecondTap = false
            listener.onDoubleTap()
        } else {
            waitingSecondTap = true
            main.postDelayed(singleTapRunnable, DOUBLE_TAP_TIMEOUT_MS)
        }
    }

    override fun onDetachedFromWindow() {
        main.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    private companion object {
        const val DOUBLE_TAP_TIMEOUT_MS = 240L
        /** tan(5°) ≈ 0.087489 — strict vertical cone along the side bar. */
        const val TAN_5_DEG = 0.087489f
        const val COLOR_ACCENT = 0xFFAFC6FE.toInt()
        const val COLOR_GRAY = 0xFF8B95A6.toInt()
    }
}
