package com.yogeshpaliyal.halo.overlay

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import cu.axel.smartdock.R

/** How the radial menu looks. */
enum class DialTheme(@StringRes val labelRes: Int) {
    CLASSIC(R.string.dial_classic),
    MATCH(R.string.dial_match),
    GLASS(R.string.dial_glass),
    NEON(R.string.dial_neon),
    DAYLIGHT(R.string.dial_daylight),
    EXPRESSIVE(R.string.dial_expressive),
}

/**
 * The colours one theme resolves to. Shared by the real dial and the previews in settings.
 * [edgeOuter]/[edgeInner] are thin lines along the band's edges (0 = none); [edgeGlow] makes
 * them glow; [blur] asks Android to blur the screen behind the dial where supported.
 */
data class DialColors(
    val scrim: Int,
    val scrimAlpha: Int,
    val band: Int,
    val edgeOuter: Int = 0,
    val edgeInner: Int = 0,
    val edgeGlow: Boolean = false,
    val glow: Int,
    val pill: Int,
    val pillText: Int,
    val hintText: Int,
    val blur: Boolean = false,
) {
    companion object {
        // Live-refreshed tokens for DialTheme.EXPRESSIVE (curated fallback on Android 11).
        @Volatile private var expScrim: Int = 0xFF101319.toInt()
        @Volatile private var expScrimAlpha: Int = 175
        @Volatile private var expBand: Int = 0xF2171B23.toInt()
        @Volatile private var expEdgeOuter: Int = 0x55AFC6FF
        @Volatile private var expGlow: Int = 0x50AFC6FF
        @Volatile private var expPill: Int = 0xFFAFC6FF.toInt()
        @Volatile private var expPillText: Int = 0xFF0A2A66.toInt()
        @Volatile private var expHintText: Int = 0xFFE3E7F0.toInt()

        /** Refreshes dynamic Material You tokens for [DialTheme.EXPRESSIVE] when supported (Android 12+). */
        fun refresh(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val isDark = nightMode != Configuration.UI_MODE_NIGHT_NO
            if (isDark) {
                val surface = context.getColor(android.R.color.system_neutral1_900)
                val accent = context.getColor(android.R.color.system_accent1_200)
                val onAccent = context.getColor(android.R.color.system_accent1_900)
                val onSurface = context.getColor(android.R.color.system_neutral1_100)
                expScrim = ColorUtils.blendARGB(surface, 0xFF000000.toInt(), 0.25f)
                expScrimAlpha = 175
                expBand = withAlpha(surface, 0xF2)
                expEdgeOuter = withAlpha(accent, 0x55)
                expGlow = withAlpha(accent, 0x50)
                expPill = accent
                expPillText = onAccent
                expHintText = onSurface
            } else {
                val surface = context.getColor(android.R.color.system_neutral1_50)
                val accent = context.getColor(android.R.color.system_accent1_600)
                val onSurface = context.getColor(android.R.color.system_neutral1_900)
                expScrim = surface
                expScrimAlpha = 145
                expBand = withAlpha(surface, 0xF5)
                expEdgeOuter = withAlpha(accent, 0x3D)
                expGlow = withAlpha(accent, 0x38)
                expPill = accent
                expPillText = 0xFFFFFFFF.toInt()
                expHintText = onSurface
            }
        }

        fun of(theme: DialTheme, palette: BubblePalette): DialColors = when (theme) {
            DialTheme.CLASSIC -> DialColors(
                scrim = 0xFF111318.toInt(), scrimAlpha = 185,
                band = 0xF01A1E26.toInt(),
                edgeOuter = 0xFF2E3542.toInt(),
                glow = 0x59AFC6FE,
                pill = 0xFFAFC6FE.toInt(), pillText = 0xFF111318.toInt(), hintText = 0xFFE4E2E6.toInt(),
            )
            DialTheme.MATCH -> DialColors(
                scrim = 0xFF000000.toInt(), scrimAlpha = 160,
                band = withAlpha(palette.bottom, 0xEB),
                edgeOuter = withAlpha(palette.top, 0xCC),
                glow = withAlpha(palette.top, 0x80),
                pill = palette.top, pillText = palette.face, hintText = 0xFFFFFFFF.toInt(),
            )
            DialTheme.GLASS -> DialColors(
                scrim = 0xFF000000.toInt(), scrimAlpha = 70,
                band = 0x4DFFFFFF,
                edgeOuter = 0x99FFFFFF.toInt(), edgeInner = 0x66FFFFFF,
                glow = 0x66FFFFFF,
                pill = 0xEBFFFFFF.toInt(), pillText = 0xFF14121F.toInt(), hintText = 0xFFFFFFFF.toInt(),
                blur = true,
            )
            DialTheme.NEON -> DialColors(
                scrim = 0xFF05050A.toInt(), scrimAlpha = 215,
                band = 0xF00B0B14.toInt(),
                edgeOuter = 0xFF00F0FF.toInt(), edgeInner = 0xFFFF2BD6.toInt(), edgeGlow = true,
                glow = 0x6600F0FF,
                pill = 0xFF00F0FF.toInt(), pillText = 0xFF05050A.toInt(), hintText = 0xFF00F0FF.toInt(),
            )
            DialTheme.DAYLIGHT -> DialColors(
                scrim = 0xFFF4F2FA.toInt(), scrimAlpha = 150,
                band = 0xF7FFFFFF.toInt(),
                edgeOuter = 0x1F000000, edgeInner = 0x14000000,
                glow = 0x402D7FF9,
                pill = 0xFF1B1530.toInt(), pillText = 0xFFFFFFFF.toInt(), hintText = 0xFF1B1530.toInt(),
            )
            DialTheme.EXPRESSIVE -> DialColors(
                scrim = expScrim, scrimAlpha = expScrimAlpha,
                band = expBand,
                edgeOuter = expEdgeOuter,
                glow = expGlow,
                pill = expPill, pillText = expPillText, hintText = expHintText,
            )
        }

        private fun withAlpha(color: Int, alpha: Int) = (color and 0x00FFFFFF) or (alpha shl 24)
    }
}
