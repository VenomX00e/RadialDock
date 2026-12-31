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
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import cu.axel.smartdock.R

/**
 * Single source of truth for RadialDock's Compose UI styling so the Radial tab matches
 * Smart Dock's XML layouts (`bg_ubk_card`, `bg_ubk_dialog`, `bg_ubk_popup`,
 * `bg_ubk_icon_badge`, `ubk_preference_category`, `ubk_preference_item`) identically.
 */
object DockStyle {
    val CardShape = RoundedCornerShape(18.dp)
    val StatusCardShape = RoundedCornerShape(18.dp)
    val DialogShape = RoundedCornerShape(24.dp)
    val PopupShape = RoundedCornerShape(18.dp)
    val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val IconBadgeShape = RoundedCornerShape(10.dp)
    val CardMarginHorizontal = 14.dp
    val CardStrokeWidth = 1.dp
}

/** Matches `PreferenceHeader.kt`'s 6 colored rounded-square badge pairs. */
enum class BadgeTone(val bgRes: Int, val fgRes: Int) {
    BLUE(R.color.ubk_icon_blue_bg, R.color.ubk_icon_blue_fg),
    TEAL(R.color.ubk_icon_teal_bg, R.color.ubk_icon_teal_fg),
    PURPLE(R.color.ubk_icon_purple_bg, R.color.ubk_icon_purple_fg),
    AMBER(R.color.ubk_icon_amber_bg, R.color.ubk_icon_amber_fg),
    ORANGE(R.color.ubk_icon_orange_bg, R.color.ubk_icon_orange_fg),
    GRAY(R.color.ubk_icon_gray_bg, R.color.ubk_icon_gray_fg),
}

/** Bordered surface card matching `res/drawable/bg_ubk_card.xml` (18dp radius, 1dp stroke). */
@Composable
fun DockCard(
    modifier: Modifier = Modifier,
    containerColor: Color = colorResource(R.color.ubk_surface),
    borderColor: Color = colorResource(R.color.ubk_card_stroke),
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
