package com.yogeshpaliyal.halo.ui

import androidx.compose.ui.platform.LocalContext
import cu.axel.smartdock.R
import com.yogeshpaliyal.halo.overlay.BubblePalette
import com.yogeshpaliyal.halo.overlay.BubbleCharacter
import androidx.annotation.PluralsRes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.roundToInt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.BubbleSize
import com.yogeshpaliyal.halo.data.HoldDelay
import com.yogeshpaliyal.halo.data.IconShapes
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.data.RecentWindow
import android.os.Build
import com.yogeshpaliyal.halo.data.TapAction
import android.util.LruCache
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

/** Quantity string ("1 app" / "3 apps") in the current language. */
@Composable
fun plural(@PluralsRes id: Int, count: Int): String =
    LocalContext.current.resources.getQuantityString(id, count, count)

/** Rendered icons, so scrolling back or reopening a sheet shows them instantly. */
private val iconBitmaps = LruCache<String, ImageBitmap>(400)

/**
 * The app's icon as a bitmap, rendered in the background. Null for the first frame or two
 * while it loads; [AppIcon] shows a placeholder meanwhile.
 */
@Composable
fun rememberIcon(app: AppEntry): ImageBitmap? {
    // Folder icons are drawn from their apps, so they change when the folder is edited.
    // The icon shape is part of the key too, so picking another shape redraws icons at once.
    val context = LocalContext.current
    val styleVersion = IconShapes.version
    val style = remember(styleVersion) { IconShapes.style(context).cacheKey }
    val cacheKey = remember(app.key, app.label, app.children, style) {
        app.key + "|" + app.label + "|" + app.children.joinToString(",") { it.key } + "#" + style
    }
    // Keyed on the app, not just its place in the layout: slots are reused when favourites are
    // reordered, and a produceState would keep showing the icon of the app that used to be there.
    val bitmap = remember(cacheKey) { mutableStateOf(iconBitmaps.get(cacheKey)) }
    LaunchedEffect(cacheKey) {
        if (bitmap.value == null) {
            bitmap.value = withContext(Dispatchers.Default) {
                // Loaded again rather than app.icon, which keeps the shape it was first drawn in.
                // One drawable can be shown in two places at once; don't render it twice in parallel.
                val icon = app.iconLoader().mutate()
                synchronized(icon) {
                    icon.alpha = 255
                    icon.toBitmap(128, 128).asImageBitmap()
                }
            }.also { iconBitmaps.put(cacheKey, it) }
        }
    }
    return bitmap.value
}

/** App icon with a soft placeholder while it loads. */
@Composable
fun AppIcon(app: AppEntry, size: Dp, alpha: Float = 1f) {
    val bitmap = rememberIcon(app)
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(size), alpha = alpha)
    } else {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

// --- Hero: on/off switch plus a live preview of the menu ---------------------------------

@Composable
fun HeroCard(
    bubbleEnabled: Boolean,
    sidebarEnabled: Boolean,
    canOverlay: Boolean,
    ringEntries: List<List<AppEntry>>,
    ringFillRecents: List<Boolean>,
    selectedRing: Int,
    onToggleBubble: (Boolean) -> Unit,
    onToggleSidebar: (Boolean) -> Unit,
) {
    val active = canOverlay && (bubbleEnabled || sidebarEnabled)
    val titleRes = when {
        !canOverlay -> R.string.hero_off
        bubbleEnabled && sidebarEnabled -> R.string.hero_both_on
        bubbleEnabled -> R.string.hero_on
        sidebarEnabled -> R.string.hero_sidebar_on
        else -> R.string.hero_off
    }
    val subtitleRes = when {
        !canOverlay -> R.string.hero_need_overlay
        active -> R.string.hero_dual_hint
        else -> R.string.hero_off_hint
    }
    val contentColor = if (active) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onSurface
    val subtleColor = if (active) MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
    else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (active) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.surface,
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = DockStyle.CardStrokeWidth,
            color = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
        ),
        shape = DockStyle.StatusCardShape,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 20.dp, end = 4.dp, top = 20.dp, bottom = 18.dp),
            ) {
                Text(
                    stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = subtleColor,
                )
                Spacer(Modifier.height(14.dp))
                HeroToggleRow(
                    label = stringResource(R.string.hero_toggle_bubble),
                    checked = canOverlay && bubbleEnabled,
                    labelColor = contentColor,
                    onCheckedChange = onToggleBubble,
                )
                Spacer(Modifier.height(6.dp))
                HeroToggleRow(
                    label = stringResource(R.string.hero_toggle_sidebar),
                    checked = canOverlay && sidebarEnabled,
                    labelColor = contentColor,
                    onCheckedChange = onToggleSidebar,
                )
            }
            val ringIcons = ringEntries.map { list -> list.map { rememberIcon(it) } }
            RadialPreview(
                ringIcons = ringIcons,
                ringFillRecents = ringFillRecents,
                selectedRing = selectedRing,
                showBubble = !canOverlay || bubbleEnabled || !sidebarEnabled,
                showSidebar = canOverlay && sidebarEnabled,
                modifier = Modifier
                    .width(156.dp)
                    .height(250.dp),
            )
        }
    }
}

@Composable
private fun HeroToggleRow(
    label: String,
    checked: Boolean,
    labelColor: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** HeroCard-style status & toggle banner for the Dock tab, matching Radial's [HeroCard]. */
@Composable
fun DockHeroCard(
    dockEnabled: Boolean,
    serviceActive: Boolean,
    ready: Boolean,
    onToggleDock: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val active = ready && serviceActive && dockEnabled
    val titleRes = when {
        !ready -> R.string.dock_hero_setup
        !serviceActive -> R.string.dock_hero_paused
        dockEnabled -> R.string.dock_hero_on
        else -> R.string.dock_hero_off
    }
    val subtitleRes = when {
        !ready -> R.string.dock_hero_setup_hint
        !serviceActive -> R.string.dock_hero_paused_hint
        dockEnabled -> R.string.dock_hero_on_hint
        else -> R.string.dock_hero_off_hint
    }
    val contentColor = if (active) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onSurface
    val subtleColor = if (active) MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
    else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (active) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.surface,
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = DockStyle.CardStrokeWidth,
            color = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
        ),
        shape = DockStyle.StatusCardShape,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenPermissions() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 20.dp, end = 8.dp, top = 18.dp, bottom = 16.dp),
            ) {
                Text(
                    stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = subtleColor,
                )
                Spacer(Modifier.height(12.dp))
                HeroToggleRow(
                    label = stringResource(R.string.dock_hero_toggle),
                    checked = active,
                    labelColor = contentColor,
                    onCheckedChange = onToggleDock,
                )
            }
            DockPreview(
                active = active,
                modifier = Modifier
                    .width(156.dp)
                    .height(140.dp)
                    .padding(end = 12.dp),
            )
        }
    }
}

/** Miniature preview of the bottom dock bar to mirror [RadialPreview] inside [DockHeroCard]. */
@Composable
private fun DockPreview(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val barBg = MaterialTheme.colorScheme.surface.copy(alpha = if (active) 0.9f else 0.55f)
    val barStroke = MaterialTheme.colorScheme.outline.copy(alpha = if (active) 0.85f else 0.45f)
    val accent = MaterialTheme.colorScheme.primary.copy(alpha = if (active) 1f else 0.35f)
    val runningDot = MaterialTheme.colorScheme.tertiary.copy(alpha = if (active) 1f else 0.3f)
    val slot = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (active) 0.28f else 0.14f)
    val tray = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (active) 0.22f else 0.12f)

    Canvas(modifier) {
        val barH = 32.dp.toPx()
        val barW = size.width - 8.dp.toPx()
        val barX = (size.width - barW) / 2f
        val barY = size.height - barH - 18.dp.toPx()
        val barRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())

        // Subtle floating mini-window cards above the dock
        val winW = 52.dp.toPx()
        val winH = 34.dp.toPx()
        val winY = barY - winH - 16.dp.toPx()
        drawRoundRect(
            color = barBg,
            topLeft = Offset(barX + 10.dp.toPx(), winY),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = barStroke,
            topLeft = Offset(barX + 10.dp.toPx(), winY),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
        drawRoundRect(
            color = barBg,
            topLeft = Offset(barX + barW - winW - 8.dp.toPx(), winY - 10.dp.toPx()),
            size = Size(winW, winH + 6.dp.toPx()),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = if (active) accent.copy(alpha = 0.55f) else barStroke,
            topLeft = Offset(barX + barW - winW - 8.dp.toPx(), winY - 10.dp.toPx()),
            size = Size(winW, winH + 6.dp.toPx()),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )

        // Dock bar container
        drawRoundRect(
            color = barBg,
            topLeft = Offset(barX, barY),
            size = Size(barW, barH),
            cornerRadius = barRadius,
        )
        drawRoundRect(
            color = barStroke,
            topLeft = Offset(barX, barY),
            size = Size(barW, barH),
            cornerRadius = barRadius,
            style = Stroke(width = 1.dp.toPx()),
        )

        val cy = barY + barH / 2f
        // App drawer button on left
        drawCircle(color = accent, radius = 6.dp.toPx(), center = Offset(barX + 14.dp.toPx(), cy))

        // App icons + running dots
        val iconSize = 13.dp.toPx()
        val startX = barX + 29.dp.toPx()
        val step = 19.dp.toPx()
        repeat(4) { i ->
            val ix = startX + i * step
            val iconColor = when (i) {
                0 -> accent.copy(alpha = if (active) 0.8f else 0.25f)
                2 -> runningDot.copy(alpha = if (active) 0.85f else 0.25f)
                else -> slot
            }
            drawRoundRect(
                color = iconColor,
                topLeft = Offset(ix, cy - iconSize / 2f - 1.dp.toPx()),
                size = Size(iconSize, iconSize),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            if (i == 0 || i == 2) {
                drawCircle(
                    color = if (i == 0) accent else runningDot,
                    radius = 1.8.dp.toPx(),
                    center = Offset(ix + iconSize / 2f, barY + barH - 4.5.dp.toPx()),
                )
            }
        }

        // System tray pill on right
        val trayW = 24.dp.toPx()
        val trayH = 12.dp.toPx()
        drawRoundRect(
            color = tray,
            topLeft = Offset(barX + barW - trayW - 8.dp.toPx(), cy - trayH / 2f),
            size = Size(trayW, trayH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
    }
}

/** A miniature of the real menu: bubble and/or side bar handle on the right, 1–4 configurable rings. */
@Composable
fun RadialPreview(
    ringIcons: List<List<ImageBitmap?>>,
    ringFillRecents: List<Boolean>,
    selectedRing: Int = -1,
    showBubble: Boolean = true,
    showSidebar: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val band = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
    val bandSelected = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    val emptySlot = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val recent = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    val bubble = MaterialTheme.colorScheme.primary
    val bubbleRing = MaterialTheme.colorScheme.primaryContainer
    val bubbleDot = MaterialTheme.colorScheme.onPrimary

    Canvas(modifier) {
        val count = ringIcons.size.coerceIn(1, 4)
        val cx = size.width - 26.dp.toPx()
        val cy = size.height / 2f
        val maxFit = (size.height / 2f - 18.dp.toPx()).coerceAtLeast(60.dp.toPx())
        val baseInner = 58.dp.toPx()
        val baseStep = 40.dp.toPx()
        val outerBase = baseInner + (count - 1) * baseStep + 14.dp.toPx()
        val fitScale = (maxFit / outerBase).coerceAtMost(1f)
        val inner = baseInner * fitScale
        val stepR = baseStep * fitScale
        val icon = (24.dp.toPx() * fitScale).coerceAtLeast(12.dp.toPx())
        val span = 160f

        fun slot(radius: Float, i: Int, total: Int): Offset {
            val step = span / total
            val angle = Math.toRadians((180f + span / 2f - (i + 0.5f) * step).toDouble())
            return Offset(cx + radius * cos(angle).toFloat(), cy + radius * sin(angle).toFloat())
        }

        ringIcons.take(4).forEachIndexed { ri, icons ->
            val r = inner + ri * stepR
            val isSelected = ri == selectedRing
            val slots = com.yogeshpaliyal.halo.data.Rings.maxSlots(ri)
            drawArc(
                color = if (isSelected) bandSelected else band,
                startAngle = 180f - span / 2f - 4f,
                sweepAngle = span + 8f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(2 * r, 2 * r),
                style = Stroke(width = icon + 10.dp.toPx() * fitScale, cap = StrokeCap.Round),
            )
            val fillRecent = ringFillRecents.getOrNull(ri) == true
            repeat(slots) { i ->
                val c = slot(r, i, slots)
                val image = icons.getOrNull(i)
                if (image != null) {
                    drawImage(
                        image,
                        dstOffset = IntOffset((c.x - icon / 2f).toInt(), (c.y - icon / 2f).toInt()),
                        dstSize = IntSize(icon.toInt(), icon.toInt()),
                    )
                } else if (fillRecent) {
                    drawCircle(recent, radius = icon / 2f * 0.8f, center = c)
                } else {
                    drawCircle(emptySlot, radius = icon / 2f * 0.8f, center = c, style = Stroke(1.2.dp.toPx()))
                }
            }
        }
        if (showSidebar) {
            val barW = 8.dp.toPx()
            val barH = 104.dp.toPx()
            drawRoundRect(
                color = bubble.copy(alpha = 0.9f),
                topLeft = Offset(size.width - barW, cy - barH / 2f),
                size = Size(barW + 4.dp.toPx(), barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
            )
        }
        if (showBubble) {
            val b = 20.dp.toPx()
            drawCircle(bubble, radius = b, center = Offset(cx, cy))
            drawCircle(bubbleRing, radius = b * 0.58f, center = Offset(cx, cy), style = Stroke(b * 0.12f))
            drawCircle(bubbleDot, radius = b * 0.18f, center = Offset(cx, cy))
        }
    }
}

// --- Setup checklist -----------------------------------------------------------------------

data class SetupStep(
    val title: String,
    val body: String,
    val done: Boolean,
    /** Shown under a step that isn't done yet, with a button that opens App info. */
    val restrictedHelp: (() -> Unit)? = null,
    val onGrant: () -> Unit,
)

@Composable
fun SetupCard(steps: List<SetupStep>) {
    val done = steps.count { it.done }
    DockCard {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.setup_progress, done, steps.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { done.toFloat() / steps.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape),
            )
            steps.forEachIndexed { index, step ->
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepBadge(number = index + 1, done = step.done)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(step.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            step.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!step.done) {
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(onClick = step.onGrant) { Text(stringResource(R.string.allow)) }
                    }
                }
                val openAppInfo = step.restrictedHelp
                if (!step.done && openAppInfo != null) {
                    RestrictedHint(onOpenAppInfo = openAppInfo)
                }
            }
        }
    }
}

@Composable
private fun StepBadge(number: Int, done: Boolean) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(
                if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (done) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = stringResource(R.string.done),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text("$number", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Explains Android's "restricted setting" block for sideloaded apps and links to App info,
 * where the ⋮ menu has "Allow restricted settings".
 */
@Composable
private fun RestrictedHint(onOpenAppInfo: () -> Unit) {
    Column(
        Modifier
            .padding(start = 46.dp, top = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(12.dp),
    ) {
        Text(
            stringResource(R.string.restricted_title),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.restricted_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = onOpenAppInfo,
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) { Text(stringResource(R.string.open_app_info)) }
    }
}

// --- Favourites: six ordered slots, hold and drag to reorder ----------------------------

private const val COLUMNS = 3

@Composable
fun FavoritesCard(
    favorites: List<AppEntry>,
    onAdd: () -> Unit,
    onRemove: (AppEntry) -> Unit,
    onMove: (index: Int, delta: Int) -> Unit,
    /** Drag and drop: the dragged favourite and the one it was dropped on trade places. */
    onSwap: (from: Int, to: Int) -> Unit,
    onEditFolder: (AppEntry) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val gapPx = with(LocalDensity.current) { 10.dp.toPx() }
    var slotSize by remember { mutableStateOf(IntSize.Zero) }
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    // The drag gesture outlives the composition it started in; read the latest values.
    val count by rememberUpdatedState(favorites.size)
    val swap by rememberUpdatedState(onSwap)

    /** Slot the dragged favourite would land on, from how far it has moved in whole slots. */
    fun targetIndex(): Int {
        if (dragIndex < 0 || slotSize == IntSize.Zero || count == 0) return -1
        val col = dragIndex % COLUMNS + (dragOffset.x / (slotSize.width + gapPx)).roundToInt()
        val row = dragIndex / COLUMNS + (dragOffset.y / (slotSize.height + gapPx)).roundToInt()
        return (row.coerceAtLeast(0) * COLUMNS + col.coerceIn(0, COLUMNS - 1))
            .coerceIn(0, count - 1)
    }

    DockCard {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.favourites), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.favourites_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onAdd) { Text(stringResource(R.string.edit)) }
            }
            Spacer(Modifier.height(14.dp))
            val target = targetIndex()
            (0 until Prefs.MAX_FAVORITES).chunked(COLUMNS).forEach { row ->
                // The dragged slot must draw above the other row too, so lift its whole row.
                Row(
                    Modifier.zIndex(if (dragIndex in row) 1f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { index ->
                        val app = favorites.getOrNull(index)
                        val dragging = index == dragIndex
                        Box(
                            Modifier
                                .weight(1f)
                                .zIndex(if (dragging) 1f else 0f)
                                .onSizeChanged { slotSize = it }
                                .graphicsLayer {
                                    if (dragging) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        scaleX = 1.06f
                                        scaleY = 1.06f
                                        shadowElevation = 12.dp.toPx()
                                        shape = slotShape
                                        clip = true
                                    }
                                },
                        ) {
                            if (app != null) {
                                FilledSlot(
                                    app = app,
                                    position = index + 1,
                                    isDropTarget = dragIndex >= 0 && !dragging && index == target,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < favorites.lastIndex,
                                    onMove = { delta -> onMove(index, delta) },
                                    onRemove = { onRemove(app) },
                                    onEdit = if (app.isFolder || app.isShortcut) ({ onEditFolder(app) }) else null,
                                    dragModifier = Modifier.pointerInput(app.key, index) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                dragIndex = index
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                            },
                                            onDragEnd = {
                                                val to = targetIndex()
                                                if (to >= 0 && to != dragIndex) swap(dragIndex, to)
                                                dragIndex = -1
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                dragIndex = -1
                                                dragOffset = Offset.Zero
                                            },
                                        )
                                    },
                                )
                            } else {
                                EmptySlot(onAdd)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private val slotShape = RoundedCornerShape(20.dp)

@Composable
private fun FilledSlot(
    app: AppEntry,
    position: Int,
    isDropTarget: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    /** Set for folders. */
    onEdit: (() -> Unit)?,
    dragModifier: Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(slotShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(
                    width = 2.dp,
                    color = if (isDropTarget) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = slotShape,
                )
                .then(dragModifier)
                .clickable { menuOpen = true }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(app, 44.dp, alpha = if (app.available) 1f else 0.4f)
            Spacer(Modifier.height(6.dp))
            Text(
                app.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (app.isWork) {
                Spacer(Modifier.height(4.dp))
                WorkTag(paused = !app.available)
            }
            if (app.isFolder) {
                Text(
                    plural(R.plurals.folder_apps, app.children.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            "$position",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 10.dp, top = 6.dp),
        )
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = DockStyle.PopupShape,
            containerColor = androidx.compose.ui.res.colorResource(R.color.ubk_surface),
            border = androidx.compose.foundation.BorderStroke(
                DockStyle.CardStrokeWidth,
                androidx.compose.ui.res.colorResource(R.color.ubk_card_stroke),
            ),
        ) {
            if (onEdit != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.folder_edit)) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = { menuOpen = false; onEdit() },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.move_earlier)) },
                leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
                enabled = canMoveUp,
                onClick = { menuOpen = false; onMove(-1) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.move_later)) },
                leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
                enabled = canMoveDown,
                onClick = { menuOpen = false; onMove(1) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = { menuOpen = false; onRemove() },
            )
        }
    }
}

@Composable
private fun EmptySlot(onAdd: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(108.dp)
            .clip(slotShape)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, slotShape)
            .clickable(onClick = onAdd),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = stringResource(R.string.add_favourite),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// --- Gestures: two fixed, three configurable --------------------------------------------

/** Icon for a tap action, in its menu. */
private fun tapIcon(action: TapAction) = when (action) {
    TapAction.PREVIOUS_APP -> SettingIcons.Previous
    TapAction.SECOND_APP -> SettingIcons.BeforeLast
    TapAction.OPEN_APP -> SettingIcons.Apps
    TapAction.OPEN_MENU -> SettingIcons.Menu
    TapAction.NOTHING -> SettingIcons.NoAction
}

private fun delayIcon(delay: HoldDelay) = when (delay) {
    HoldDelay.SHORT -> SettingIcons.Bolt
    HoldDelay.MEDIUM -> SettingIcons.Timer
    HoldDelay.LONG -> SettingIcons.Hourglass
}

private fun sizeIcon(size: BubbleSize) = when (size) {
    BubbleSize.SMALL -> SettingIcons.DotSmall
    BubbleSize.MEDIUM -> SettingIcons.DotMedium
    BubbleSize.LARGE -> SettingIcons.DotLarge
}

/** Gestures, as small groups: how-to hints, then tap actions, hold, and the dial's sliders. */
@Composable
fun GesturesCard(
    tapAction: TapAction,
    holdDelay: HoldDelay,
    haptics: Boolean,
    onTapAction: (TapAction) -> Unit,
    doubleTapAction: TapAction,
    onDoubleTapAction: (TapAction) -> Unit,
    tapApp: AppEntry?,
    doubleTapApp: AppEntry?,
    onChooseTapApp: () -> Unit,
    onChooseDoubleTapApp: () -> Unit,
    onHoldDelay: (HoldDelay) -> Unit,
    onHaptics: (Boolean) -> Unit,
    brightnessSlider: Boolean,
    onBrightnessSlider: (Boolean) -> Unit,
    volumeSlider: Boolean,
    onVolumeSlider: (Boolean) -> Unit,
    volumeOnTop: Boolean,
    onVolumeOnTop: (Boolean) -> Unit,
) {
    val res = LocalContext.current.resources
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HintCard(
                SettingIcons.Hold,
                stringResource(R.string.gesture_hold_title),
                stringResource(R.string.gesture_hold_body),
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            HintCard(
                SettingIcons.Drag,
                stringResource(R.string.gesture_drag_title),
                stringResource(R.string.gesture_drag_body),
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        SettingsGroup(stringResource(R.string.group_tap_actions)) {
            ChoiceRow(
                icon = SettingIcons.Tap,
                title = stringResource(R.string.gesture_tap_title),
                value = tapAction,
                options = TapAction.entries,
                label = { res.getString(it.labelRes) },
                detail = { tapDetail(res, it, tapApp) },
                optionIcon = ::tapIcon,
                onSelect = onTapAction,
            )
            if (tapAction == TapAction.OPEN_APP) GestureAppRow(tapApp, onChooseTapApp)
            ChoiceRow(
                icon = SettingIcons.DoubleTap,
                title = stringResource(R.string.gesture_double_title),
                value = doubleTapAction,
                options = TapAction.entries,
                label = { res.getString(it.labelRes) },
                detail = { tapDetail(res, it, doubleTapApp) },
                optionIcon = ::tapIcon,
                onSelect = onDoubleTapAction,
            )
            if (doubleTapAction == TapAction.OPEN_APP) GestureAppRow(doubleTapApp, onChooseDoubleTapApp)
        }

        SettingsGroup(stringResource(R.string.group_hold)) {
            ChoiceRow(
                icon = SettingIcons.Timer,
                title = stringResource(R.string.hold_delay),
                value = holdDelay,
                options = HoldDelay.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(R.string.unit_ms, it.millis.toInt()) },
                optionIcon = ::delayIcon,
                onSelect = onHoldDelay,
            )
            SwitchRow(
                SettingIcons.Haptics,
                stringResource(R.string.haptics),
                stringResource(R.string.haptics_body),
                haptics,
                onHaptics,
            )
        }

        SettingsGroup(stringResource(R.string.group_dial_sliders)) {
            SwitchRow(
                SettingIcons.Brightness,
                stringResource(R.string.brightness_slider),
                stringResource(R.string.brightness_slider_body),
                brightnessSlider,
                onBrightnessSlider,
            )
            SwitchRow(
                SettingIcons.Volume,
                stringResource(R.string.volume_slider),
                stringResource(R.string.volume_slider_body),
                volumeSlider,
                onVolumeSlider,
            )
            // Only matters when both sliders are on.
            if (brightnessSlider && volumeSlider) {
                SwitchRow(
                    SettingIcons.Swap,
                    stringResource(R.string.volume_on_top),
                    stringResource(R.string.volume_on_top_body),
                    volumeOnTop,
                    onVolumeOnTop,
                )
            }
        }
    }
}

/** Which part of the bubble settings a page shows. */
enum class BubbleSection {
    /** Character, colours, animations, reactions: the customise screen. */
    APPEARANCE,
    /** Size, opacity, when to hide, notification dots: on the home screen. */
    BASICS,
}

/** How the bubble looks, when it steps aside, and notification dots: one page each. */
@Composable
fun BubbleCard(
    section: BubbleSection,
    character: BubbleCharacter,
    onCharacter: (BubbleCharacter) -> Unit,
    palette: BubblePalette,
    onPalette: (BubblePalette) -> Unit,
    animations: Boolean,
    onAnimations: (Boolean) -> Unit,
    reactions: Boolean,
    onReactions: (Boolean) -> Unit,
    accessory: com.yogeshpaliyal.halo.overlay.Accessory,
    switches: Int,
    onAccessory: (com.yogeshpaliyal.halo.overlay.Accessory) -> Unit,
    size: BubbleSize,
    onSize: (BubbleSize) -> Unit,
    opacity: Float,
    onOpacity: (Float) -> Unit,
    tuck: Boolean,
    onTuck: (Boolean) -> Unit,
    dual: Boolean,
    onDual: (Boolean) -> Unit,
    dualWideOnly: Boolean,
    onDualWideOnly: (Boolean) -> Unit,
    hideFullscreen: Boolean,
    onHideFullscreen: (Boolean) -> Unit,
    hiddenAppsCount: Int,
    hasUsage: Boolean,
    onChooseHiddenApps: () -> Unit,
    dots: Boolean,
    dotsAccess: Boolean,
    onDots: (Boolean) -> Unit,
    enabled: Boolean = true,
    onEnabled: (Boolean) -> Unit = {},
) {
    when (section) {
        BubbleSection.APPEARANCE -> DockCard {
            Column(Modifier.padding(vertical = 12.dp)) {
                Text(
                    stringResource(R.string.style_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(10.dp))
                CharacterRow(character, palette, onCharacter)
                Spacer(Modifier.height(10.dp))
                PaletteRow(palette, onPalette)
                if (character != BubbleCharacter.CLASSIC) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.accessories_title),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Text(
                        plural(R.plurals.accessories_progress, switches),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    AccessoryRow(character, palette, accessory, switches, onAccessory)
                    SwitchRow(
                        SettingIcons.Sparkle,
                        stringResource(R.string.animations_title),
                        stringResource(R.string.animations_body),
                        animations,
                        onAnimations,
                    )
                    SwitchRow(
                        SettingIcons.Mood,
                        stringResource(R.string.reactions_title),
                        stringResource(R.string.reactions_body),
                        reactions,
                        onReactions,
                    )
                }
            }
        }

        BubbleSection.BASICS -> BubbleBasics(
            enabled, onEnabled,
            size, onSize, opacity, onOpacity, tuck, onTuck, dual, onDual, dualWideOnly, onDualWideOnly,
            hideFullscreen, onHideFullscreen,
            hiddenAppsCount, hasUsage, onChooseHiddenApps, dots, dotsAccess, onDots,
        )
    }
}

/** The home screen's bubble settings, as small groups: look, position, auto-hide, dots. */
@Composable
private fun BubbleBasics(
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    size: BubbleSize,
    onSize: (BubbleSize) -> Unit,
    opacity: Float,
    onOpacity: (Float) -> Unit,
    tuck: Boolean,
    onTuck: (Boolean) -> Unit,
    dual: Boolean,
    onDual: (Boolean) -> Unit,
    dualWideOnly: Boolean,
    onDualWideOnly: (Boolean) -> Unit,
    hideFullscreen: Boolean,
    onHideFullscreen: (Boolean) -> Unit,
    hiddenAppsCount: Int,
    hasUsage: Boolean,
    onChooseHiddenApps: () -> Unit,
    dots: Boolean,
    dotsAccess: Boolean,
    onDots: (Boolean) -> Unit,
) {
    val res = LocalContext.current.resources
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DockCard {
            SwitchRow(
                icon = SettingIcons.Menu,
                title = stringResource(R.string.bubble_enabled_title),
                body = stringResource(R.string.bubble_enabled_body),
                checked = enabled,
                onChange = onEnabled,
                tone = BadgeTone.BLUE,
            )
        }
        SettingsGroup(stringResource(R.string.group_look)) {
            ChoiceRow(
                icon = SettingIcons.Size,
                title = stringResource(R.string.size),
                value = size,
                options = BubbleSize.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(R.string.unit_dp, it.dp) },
                optionIcon = ::sizeIcon,
                onSelect = onSize,
            )
            SettingRow(
                SettingIcons.Opacity,
                stringResource(R.string.opacity),
                stringResource(R.string.opacity_body),
            ) {
                Text(
                    stringResource(R.string.unit_percent, (opacity * 100).roundToInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = opacity,
                onValueChange = onOpacity,
                valueRange = 0.3f..1f,
                steps = 6, // 30, 40, ... 100
                modifier = Modifier.padding(start = RowTextIndent, end = 20.dp),
            )
        }

        SettingsGroup(stringResource(R.string.group_position)) {
            SwitchRow(
                SettingIcons.Edge,
                stringResource(R.string.tuck_bubble),
                stringResource(R.string.tuck_bubble_body),
                tuck,
                onTuck,
            )
            SwitchRow(
                SettingIcons.BothEdges,
                stringResource(R.string.dual_bubble),
                stringResource(R.string.dual_bubble_body),
                dual,
                onDual,
            )
            if (dual) {
                SwitchRow(
                    SettingIcons.Tablet,
                    stringResource(R.string.dual_bubble_wide_only),
                    stringResource(R.string.dual_bubble_wide_only_body),
                    dualWideOnly,
                    onDualWideOnly,
                )
            }
        }

        SettingsGroup(stringResource(R.string.group_auto_hide)) {
            SwitchRow(
                SettingIcons.Fullscreen,
                stringResource(R.string.hide_fullscreen),
                stringResource(R.string.hide_fullscreen_body),
                hideFullscreen,
                onHideFullscreen,
            )
            ActionRow(
                SettingIcons.Apps,
                stringResource(R.string.hide_in_apps),
                when {
                    !hasUsage -> stringResource(R.string.hide_in_needs_usage)
                    hiddenAppsCount == 0 -> stringResource(R.string.hide_in_pick)
                    else -> plural(R.plurals.hidden_in_apps, hiddenAppsCount)
                },
                enabled = hasUsage,
                onClick = onChooseHiddenApps,
            )
        }

        SettingsGroup(stringResource(R.string.group_notifications)) {
            val dotsOn = dots && dotsAccess
            SwitchRow(
                SettingIcons.Dots,
                stringResource(R.string.dots_title),
                if (dots && !dotsAccess) stringResource(R.string.dots_need_access) else stringResource(R.string.dots_body),
                dotsOn,
                onDots,
            )
        }
    }
}

/**
 * Outer ring settings: whether recents show at all, how many and how far back, a best-guess
 * filter for apps closed from Recents, and which apps never appear as recents.
 */
@Composable
fun RecentsCard(
    showRecents: Boolean,
    onShowRecents: (Boolean) -> Unit,
    hiddenCount: Int,
    hasUsage: Boolean,
    onChooseHidden: () -> Unit,
    recentCount: Int,
    onRecentCount: (Int) -> Unit,
    recentWindow: RecentWindow,
    onRecentWindow: (RecentWindow) -> Unit,
    hideClosed: Boolean,
    onHideClosed: (Boolean) -> Unit,
) {
    val res = LocalContext.current.resources
    DockCard {
        Column(Modifier.padding(vertical = 8.dp)) {
            SwitchRow(
                SettingIcons.Apps,
                stringResource(R.string.show_recents),
                stringResource(
                    when {
                        !showRecents -> R.string.show_recents_off
                        hasUsage -> R.string.recents_hint
                        else -> R.string.recents_need_usage
                    },
                ),
                showRecents,
                onShowRecents,
            )
            if (showRecents) {
                ChoiceRow(
                    icon = SettingIcons.Menu,
                    title = stringResource(R.string.recent_count_title),
                    value = recentCount,
                    options = (1..Prefs.MAX_RECENTS).toList(),
                    label = { it.toString() },
                    detail = { res.getQuantityString(R.plurals.recent_count_detail, it, it) },
                    optionIcon = { SettingIcons.Menu },
                    onSelect = onRecentCount,
                )
                ChoiceRow(
                    icon = SettingIcons.History,
                    title = stringResource(R.string.recent_window_title),
                    value = recentWindow,
                    options = RecentWindow.entries,
                    label = { res.getString(it.labelRes) },
                    detail = { res.getString(R.string.recent_window_detail, res.getString(it.labelRes)) },
                    optionIcon = { SettingIcons.History },
                    onSelect = onRecentWindow,
                )
                // Needs the "screen closed" events Android 10 added to usage data.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    SwitchRow(
                        SettingIcons.Closed,
                        stringResource(R.string.hide_closed_title),
                        stringResource(R.string.hide_closed_body),
                        hideClosed,
                        onHideClosed,
                    )
                }
                ActionRow(
                    SettingIcons.NoAction,
                    stringResource(R.string.hide_recents_title),
                    when (hiddenCount) {
                        0 -> stringResource(R.string.hide_recents_none)
                        else -> plural(R.plurals.hide_recents_count, hiddenCount)
                    },
                    onClick = onChooseHidden,
                )
            }
        }
    }
}

/** Small "Action" chip for quick actions (flashlight, volume, play/pause) in the picker. */
@Composable
fun ActionTag() {
    Text(
        stringResource(R.string.tag_action),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Small "Work" / "Work · paused" chip shown next to work-profile apps. */
@Composable
fun WorkTag(paused: Boolean) {
    Text(
        stringResource(if (paused) R.string.tag_work_paused else R.string.tag_work),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun PrivateSpaceNote() {
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.Top) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.private_space_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Opens Instagram" once an app is picked for that gesture. */
private fun tapDetail(res: android.content.res.Resources, action: TapAction, app: AppEntry?): String =
    if (action == TapAction.OPEN_APP && app != null) res.getString(R.string.tap_opens, app.label)
    else res.getString(action.descriptionRes)

/** Under a tap gesture set to "Open an app": the chosen app, and a button to change it. */
@Composable
private fun GestureAppRow(app: AppEntry?, onChoose: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onChoose)
            .padding(start = RowTextIndent, end = 20.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app != null) {
            AppIcon(app, 28.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            app?.label ?: stringResource(R.string.gesture_app_none),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        TextButton(onClick = onChoose) {
            Text(stringResource(if (app == null) R.string.choose else R.string.gesture_app_change))
        }
    }
}
