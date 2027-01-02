package com.yogeshpaliyal.halo.ui.theme

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yogeshpaliyal.halo.data.AppThemeMode

/**
 * Curated expressive fallback palette matching RadialDock's calm blue & teal personality
 * when dynamic color (Material You) is unavailable (Android 11) or disabled by the user.
 */
private val ExpressiveDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFAFC6FF),
    onPrimary = Color(0xFF0A2A66),
    primaryContainer = Color(0xFF1E3A6E),
    onPrimaryContainer = Color(0xFFDAE4FF),
    secondary = Color(0xFFB5C7E8),
    onSecondary = Color(0xFF1F304D),
    secondaryContainer = Color(0xFF283549),
    onSecondaryContainer = Color(0xFFD6E3FA),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF003730),
    tertiaryContainer = Color(0xFF134A43),
    onTertiaryContainer = Color(0xFFB5F7EB),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5A1D1D),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101319),
    onBackground = Color(0xFFE3E7F0),
    surface = Color(0xFF101319),
    onSurface = Color(0xFFE3E7F0),
    surfaceVariant = Color(0xFF232833),
    onSurfaceVariant = Color(0xFF9EA8BA),
    surfaceContainerLowest = Color(0xFF0B0E13),
    surfaceContainerLow = Color(0xFF171B23),
    surfaceContainer = Color(0xFF1C212B),
    surfaceContainerHigh = Color(0xFF232936),
    surfaceContainerHighest = Color(0xFF2B3241),
    outline = Color(0xFF424B5C),
    outlineVariant = Color(0xFF2C3443),
    inverseSurface = Color(0xFFE3E7F0),
    inverseOnSurface = Color(0xFF1A1E26),
    inversePrimary = Color(0xFF2B60C7),
)

private val ExpressiveLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2559B8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF001A48),
    secondary = Color(0xFF4C5D7A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E3F5),
    onSecondaryContainer = Color(0xFF14243D),
    tertiary = Color(0xFF006B60),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA8F2E6),
    onTertiaryContainer = Color(0xFF00201C),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF161B24),
    surface = Color(0xFFF6F8FC),
    onSurface = Color(0xFF161B24),
    surfaceVariant = Color(0xFFE0E5F0),
    onSurfaceVariant = Color(0xFF525B6B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F3FA),
    surfaceContainer = Color(0xFFE9EEF7),
    surfaceContainerHigh = Color(0xFFE2E8F3),
    surfaceContainerHighest = Color(0xFFDCE3EF),
    outline = Color(0xFF747D8E),
    outlineVariant = Color(0xFFC8D0DE),
    inverseSurface = Color(0xFF2A303B),
    inverseOnSurface = Color(0xFFEEF1F8),
    inversePrimary = Color(0xFFAFC6FF),
)

/** Expressive shape scale: generous outer rounding with tight nested item rounding. */
val RadialDockShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Expressive typography scale with clear hierarchy and tabular numeral helper. */
val RadialDockTypography: Typography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleLarge = base.titleLarge.copy(
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMedium = base.titleMedium.copy(
            fontSize = 15.5.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
        ),
        titleSmall = base.titleSmall.copy(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.25.sp,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodySmall = base.bodySmall.copy(
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
        ),
        labelLarge = base.labelLarge.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        labelMedium = base.labelMedium.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        ),
    )
}

/** Tabular-numeral text style for live slider values, counts, and timestamps. */
val TabularLabelStyle = TextStyle(
    fontSize = 13.sp,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum",
)

/** Reduced-motion aware spring motion helpers for Expressive state transitions. */
object ExpressiveMotion {
    fun animatorsEnabled(): Boolean = runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)

    fun <T> spatial(reducedMotion: Boolean = !animatorsEnabled()): FiniteAnimationSpec<T> =
        if (reducedMotion) snap()
        else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)

    fun <T> effects(reducedMotion: Boolean = !animatorsEnabled()): FiniteAnimationSpec<T> =
        if (reducedMotion) snap()
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

    const val PRESS_SCALE = 0.975f
}

/** Indicates whether reduced motion is active for the current composition. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Shared Material 3 Expressive theme for RadialDock's in-app Settings UI.
 * Does not modify or override overlay themes (Rings, Bubble, Side bar, or Dock overlays).
 */
@Composable
fun RadialDockTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveDarkScheme
        else -> ExpressiveLightScheme
    }

    val reducedMotion = !ExpressiveMotion.animatorsEnabled()

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RadialDockTypography,
            shapes = RadialDockShapes,
            content = content,
        )
    }
}
