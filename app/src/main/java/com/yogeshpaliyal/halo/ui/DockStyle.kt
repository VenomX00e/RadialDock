package com.yogeshpaliyal.halo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import cu.axel.smartdock.R

/**
 * Shared Material 3 Expressive styling tokens for RadialDock's Compose UI.
 * Adapts cleanly to Light, Dark, and Dynamic Color (Material You).
 */
object DockStyle {
    val CardShape = RoundedCornerShape(24.dp)
    val StatusCardShape = RoundedCornerShape(24.dp)
    val DialogShape = RoundedCornerShape(28.dp)
    val PopupShape = RoundedCornerShape(20.dp)
    val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val IconBadgeShape = RoundedCornerShape(14.dp)
    val CardMarginHorizontal = 16.dp
    val CardStrokeWidth = 0.5.dp
}

/** Semantic icon badge tones resolving cleanly for both Light and Dark M3 Expressive schemes. */
enum class BadgeTone(val bgRes: Int, val fgRes: Int) {
    BLUE(R.color.ubk_icon_blue_bg, R.color.ubk_icon_blue_fg),
    TEAL(R.color.ubk_icon_teal_bg, R.color.ubk_icon_teal_fg),
    PURPLE(R.color.ubk_icon_purple_bg, R.color.ubk_icon_purple_fg),
    AMBER(R.color.ubk_icon_amber_bg, R.color.ubk_icon_amber_fg),
    ORANGE(R.color.ubk_icon_orange_bg, R.color.ubk_icon_orange_fg),
    GRAY(R.color.ubk_icon_gray_bg, R.color.ubk_icon_gray_fg);

    @Composable
    fun resolve(): Pair<Color, Color> {
        val scheme = MaterialTheme.colorScheme
        val isDark = scheme.background.luminance() < 0.5f
        return when (this) {
            BLUE -> scheme.primaryContainer to scheme.onPrimaryContainer
            TEAL -> scheme.tertiaryContainer to scheme.onTertiaryContainer
            PURPLE -> if (isDark) Color(0xFF2D2345) to Color(0xFFD0BCFF)
            else Color(0xFFECE2FF) to Color(0xFF3E2873)
            AMBER -> if (isDark) Color(0xFF3C3012) to Color(0xFFFCD34D)
            else Color(0xFFFFF1C2) to Color(0xFF5D4300)
            ORANGE -> if (isDark) Color(0xFF3E2816) to Color(0xFFFDBA74)
            else Color(0xFFFFE6D1) to Color(0xFF663200)
            GRAY -> scheme.secondaryContainer to scheme.onSecondaryContainer
        }
    }
}

/** Expressive tonal surface container card adapting automatically to Light, Dark, and Dynamic Color. */
@Composable
fun DockCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = DockStyle.CardShape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(DockStyle.CardStrokeWidth, borderColor),
        content = content,
    )
}
