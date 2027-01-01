package com.yogeshpaliyal.halo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yogeshpaliyal.halo.overlay.BubbleCharacter
import com.yogeshpaliyal.halo.overlay.BubblePalette
import cu.axel.smartdock.R

/** Pages behind the settings list on the Radial tab. */
enum class Page { HOME, APPEARANCE }

/** Sub-tabs inside the Radial tab separating Bubble and Side bar settings. */
enum class TriggerTab { BUBBLE, SIDEBAR }

/** Styled as a standard Smart Dock bordered card so it matches every other row in the app. */
@Composable
fun StyleTeaserCard(
    character: BubbleCharacter,
    palette: BubblePalette,
    accessory: com.yogeshpaliyal.halo.overlay.Accessory,
    onCustomise: () -> Unit,
) {
    DockCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onCustomise)) {
        Row(
            Modifier.padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorResource(R.color.ubk_surface_elevated)),
                contentAlignment = Alignment.Center,
            ) {
                BubblePreview(character, palette, Modifier.size(48.dp), live = true, accessory = accessory)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.style_card_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.style_card_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onCustomise,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorResource(R.color.ubk_icon_purple_bg),
                        contentColor = colorResource(R.color.ubk_icon_purple_fg),
                    ),
                ) { Text(stringResource(R.string.customise)) }
            }
        }
    }
}

/** Uppercase section header matching Smart Dock's `res/layout/ubk_preference_category.xml`. */
@Composable
fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.06.em,
            color = colorResource(R.color.ubk_accent_bright),
            modifier = Modifier.padding(start = 6.dp, top = 10.dp),
        )
        content()
    }
}

/** Segmented `Bubble | Side bar` tab switcher inside the Radial tab. */
@Composable
fun TriggerTabBar(
    selected: TriggerTab,
    bubbleEnabled: Boolean,
    sidebarEnabled: Boolean,
    onSelect: (TriggerTab) -> Unit,
) {
    val surface = colorResource(R.color.ubk_surface)
    val stroke = colorResource(R.color.ubk_card_stroke)
    val activeBg = colorResource(R.color.ubk_icon_purple_bg)
    val activeFg = colorResource(R.color.ubk_icon_purple_fg)
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant
    val dotOn = colorResource(R.color.ubk_status_running_accent)

    Surface(
        color = surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(DockStyle.CardStrokeWidth, stroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TriggerTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val isOn = if (tab == TriggerTab.BUBBLE) bubbleEnabled else sidebarEnabled
                val labelRes = if (tab == TriggerTab.BUBBLE) R.string.bubble else R.string.sidebar_title
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) activeBg else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isOn) dotOn else inactiveFg.copy(alpha = 0.35f)),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        stringResource(labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) activeFg else inactiveFg,
                    )
                }
            }
        }
    }
}

/**
 * Visually mutes and blocks all pointer interactions inside [content] when [enabled] is false.
 * Keeps layouts stable with zero jump when toggling a trigger on or off.
 */
@Composable
fun MutedWhenDisabled(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = if (enabled) 1f else 0.4f
        },
    ) {
        content()
        if (!enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        val slop = viewConfiguration.touchSlop
                        awaitPointerEventScope {
                            while (true) {
                                // Wait for DOWN without consuming so parent LazyColumn sees the gesture natively.
                                val downEvent = awaitPointerEvent(PointerEventPass.Main)
                                val down = downEvent.changes.firstOrNull { it.pressed } ?: continue
                                val pointerId = down.id
                                val startPos = down.position
                                var verticalScroll = false
                                var horizontalDrag = false

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    val dx = kotlin.math.abs(change.position.x - startPos.x)
                                    val dy = kotlin.math.abs(change.position.y - startPos.y)

                                    if (!verticalScroll && !horizontalDrag) {
                                        if (dy > slop && dy > dx) {
                                            verticalScroll = true
                                        } else if (dx > slop && dx >= dy) {
                                            horizontalDrag = true
                                        }
                                    }

                                    when {
                                        verticalScroll -> {
                                            // Let LazyColumn handle every move and up untouched for native scroll & fling.
                                        }
                                        horizontalDrag -> {
                                            // Block horizontal drags (e.g., sliders).
                                            event.changes.forEach { it.consume() }
                                        }
                                        !change.pressed -> {
                                            // Block tap release from activating rows/buttons/switches underneath.
                                            event.changes.forEach { it.consume() }
                                        }
                                    }

                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                    },
            )
        }
    }
}
