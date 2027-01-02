package com.yogeshpaliyal.halo.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.yogeshpaliyal.halo.data.Prefs
import cu.axel.smartdock.R

/**
 * Compact toast-style live HUD pill shown beside the Side bar during vertical edge sliding
 * (Volume, Brightness, or Music scrub). Replaces the system volume panel with instant feedback.
 */
@SuppressLint("ViewConstructor")
class EdgeSliderHud(context: Context) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = (v * density).toInt()
    private fun dpf(v: Float) = v * density

    private val iconView: ImageView
    private val barView: ThinProgressBar
    private val labelView: TextView
    private val bgDrawable = GradientDrawable()

    private var accentColor = 0xFF8AB4F8.toInt()
    private var trackColor = 0x33FFFFFF
    private var textColor = 0xFFF3F4F6.toInt()
    private var lastIconRes = 0

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12f), dp(9f), dp(14f), dp(9f))
        elevation = dpf(10f)
        background = bgDrawable

        iconView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        addView(iconView, LayoutParams(dp(18f), dp(18f)).apply { marginEnd = dp(10f) })

        barView = ThinProgressBar(context)
        addView(barView, LayoutParams(dp(84f), dp(6f)).apply { marginEnd = dp(10f) })

        labelView = TextView(context).apply {
            textSize = 12.5f
            isSingleLine = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            minWidth = dp(40f)
            gravity = Gravity.END
        }
        addView(labelView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        refreshTheme()
    }

    fun refreshTheme() {
        val dialTheme = Prefs.dialTheme(context)
        BubblePalette.refresh(context)
        DialColors.refresh(context)
        val theme = DialColors.of(dialTheme, Prefs.bubblePalette(context))
        val alphaInt = (Prefs.dialOpacity(context) * 255).toInt().coerceIn(110, 255)
        val bgColor = when (dialTheme) {
            DialTheme.GLASS -> withAlpha(0xF4F6FA, alphaInt)
            DialTheme.DAYLIGHT -> withAlpha(0xFFFFFF, alphaInt)
            DialTheme.CLASSIC -> withAlpha(0x181C24, alphaInt)
            DialTheme.NEON -> withAlpha(0x0D0D16, alphaInt)
            DialTheme.MATCH, DialTheme.EXPRESSIVE -> withAlpha(theme.band, alphaInt)
        }
        val opaqueBg = withAlpha(bgColor, 255)
        val isLight = ColorUtils.calculateLuminance(opaqueBg) > 0.55
        textColor = if (isLight) 0xFF141820.toInt() else 0xFFF3F4F6.toInt()
        trackColor = if (isLight) 0x22000000 else 0x33FFFFFF
        val strokeColor = if (isLight) 0x28000000 else 0x38FFFFFF
        val candidate = withAlpha(theme.pill, 255)
        accentColor = if (ColorUtils.calculateContrast(candidate, opaqueBg) >= 2.8) candidate
        else if (isLight) 0xFF2563EB.toInt() else 0xFF8AB4F8.toInt()

        bgDrawable.shape = GradientDrawable.RECTANGLE
        bgDrawable.cornerRadius = dpf(20f)
        bgDrawable.setColor(bgColor)
        bgDrawable.setStroke(dp(1f).coerceAtLeast(1), strokeColor)
        labelView.setTextColor(textColor)
        iconView.setColorFilter(textColor)
        barView.invalidate()
    }

    fun update(@DrawableRes iconRes: Int, fraction: Float?, text: String) {
        if (iconRes != lastIconRes) {
            lastIconRes = iconRes
            iconView.setImageDrawable(ContextCompat.getDrawable(context, iconRes)?.mutate())
            iconView.setColorFilter(textColor)
        }
        if (fraction != null) {
            if (barView.visibility != View.VISIBLE) barView.visibility = View.VISIBLE
            barView.fraction = fraction.coerceIn(0f, 1f)
            barView.invalidate()
        } else {
            if (barView.visibility != View.GONE) barView.visibility = View.GONE
        }
        if (labelView.text.toString() != text) {
            labelView.text = text
        }
    }

    private fun withAlpha(color: Int, alpha: Int) = (color and 0x00FFFFFF) or (alpha shl 24)

    private inner class ThinProgressBar(context: Context) : View(context) {
        var fraction = 0f
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            val h = height.toFloat()
            val w = width.toFloat()
            val r = h / 2f
            paint.color = trackColor
            rect.set(0f, 0f, w, h)
            canvas.drawRoundRect(rect, r, r, paint)
            val fillW = (w * fraction.coerceIn(0f, 1f)).coerceAtLeast(if (fraction > 0f) h else 0f)
            if (fillW > 0f) {
                paint.color = accentColor
                rect.set(0f, 0f, fillW, h)
                canvas.drawRoundRect(rect, r, r, paint)
            }
        }
    }

    companion object {
        fun layoutParams(onRight: Boolean, centerY: Int, barOffsetPx: Int): WindowManager.LayoutParams =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or if (onRight) Gravity.END else Gravity.START
                x = barOffsetPx
                y = centerY
            }
    }
}
