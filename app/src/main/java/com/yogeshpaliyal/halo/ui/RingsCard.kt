package com.yogeshpaliyal.halo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.RingConfig
import com.yogeshpaliyal.halo.data.Rings
import cu.axel.smartdock.R
import kotlin.math.roundToInt

private const val RING_COLUMNS = 4
private val ringSlotShape = RoundedCornerShape(16.dp)

/**
 * Uncluttered single card for configuring up to [Rings.MAX_RINGS] Radial rings.
 * Only the selected ring's grid and options are shown at once.
 */
@Composable
fun RingsCard(
    rings: List<RingConfig>,
    selectedIndex: Int,
    pinnedEntries: List<AppEntry>,
    onSelectRing: (Int) -> Unit,
    onAddRing: () -> Unit,
    onRemoveRing: (Int) -> Unit,
    onEditApps: () -> Unit,
    onRemoveApp: (AppEntry) -> Unit,
    onMoveApp: (Int, Int) -> Unit,
    onSwapApps: (Int, Int) -> Unit,
    onEditSpecial: (AppEntry) -> Unit,
    onFillRecents: (Boolean) -> Unit,
    onShowActiveSplit: (Boolean) -> Unit,
) {
    val safeIndex = selectedIndex.coerceIn(0, rings.lastIndex.coerceAtLeast(0))
    val ring = rings.getOrNull(safeIndex) ?: return
    val maxSlots = Rings.maxSlots(safeIndex)

    val haptics = LocalHapticFeedback.current
    val gapPx = with(LocalDensity.current) { 8.dp.toPx() }
    var slotSize by remember { mutableStateOf(IntSize.Zero) }
    var dragIndex by remember(safeIndex) { mutableIntStateOf(-1) }
    var dragOffset by remember(safeIndex) { mutableStateOf(Offset.Zero) }

    val count by rememberUpdatedState(pinnedEntries.size)
    val swap by rememberUpdatedState(onSwapApps)

    fun targetIndex(): Int {
        if (dragIndex < 0 || slotSize == IntSize.Zero || count == 0) return -1
        val col = dragIndex % RING_COLUMNS + (dragOffset.x / (slotSize.width + gapPx)).roundToInt()
        val row = dragIndex / RING_COLUMNS + (dragOffset.y / (slotSize.height + gapPx)).roundToInt()
        return (row.coerceAtLeast(0) * RING_COLUMNS + col.coerceIn(0, RING_COLUMNS - 1))
            .coerceIn(0, count - 1)
    }

    val roleRes = when {
        rings.size == 1 -> R.string.ring_role_only
        safeIndex == 0 -> R.string.ring_role_inner
        safeIndex == rings.lastIndex -> R.string.ring_role_outer
        else -> R.string.ring_role_middle
    }

    DockCard {
        Column(Modifier.padding(vertical = 14.dp)) {
            // Ring selector bar (Ring 1 | Ring 2 | ... | +)
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rings.forEachIndexed { idx, _ ->
                    FilterChip(
                        selected = idx == safeIndex,
                        onClick = { onSelectRing(idx) },
                        label = { Text(stringResource(R.string.ring_tab_label, idx + 1)) },
                    )
                }
                if (rings.size < Rings.MAX_RINGS) {
                    FilterChip(
                        selected = false,
                        onClick = onAddRing,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.ring_add),
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(stringResource(R.string.ring_add)) },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Selected ring header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.ring_header, safeIndex + 1, stringResource(roleRes)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.ring_slot_count, pinnedEntries.size, maxSlots),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (rings.size > Rings.MIN_RINGS) {
                    IconButton(onClick = { onRemoveRing(safeIndex) }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.ring_remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                TextButton(onClick = onEditApps) {
                    Text(stringResource(R.string.edit))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Compact 4-column drag-to-reorder grid for the selected ring only
            Column(Modifier.padding(horizontal = 16.dp)) {
                val target = targetIndex()
                (0 until maxSlots).chunked(RING_COLUMNS).forEach { row ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .zIndex(if (dragIndex in row) 1f else 0f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { index ->
                            val app = pinnedEntries.getOrNull(index)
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
                                            shadowElevation = 10.dp.toPx()
                                            shape = ringSlotShape
                                            clip = true
                                        }
                                    },
                            ) {
                                if (app != null) {
                                    RingFilledSlot(
                                        app = app,
                                        isDropTarget = dragIndex >= 0 && !dragging && index == target,
                                        canMoveUp = index > 0,
                                        canMoveDown = index < pinnedEntries.lastIndex,
                                        onMove = { delta -> onMoveApp(index, delta) },
                                        onRemove = { onRemoveApp(app) },
                                        onEdit = if (app.isFolder || app.isShortcut) ({ onEditSpecial(app) }) else null,
                                        dragModifier = Modifier.pointerInput(app.key, safeIndex, index) {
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
                                    RingEmptySlot(
                                        isAutoRecent = ring.fillRecents,
                                        onAdd = onEditApps,
                                    )
                                }
                            }
                        }
                        repeat(RING_COLUMNS - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Spacer(Modifier.height(4.dp))

            RingToggleRow(
                title = stringResource(R.string.ring_fill_recents_title),
                subtitle = stringResource(R.string.ring_fill_recents_body),
                checked = ring.fillRecents,
                onCheckedChange = onFillRecents,
            )
            RingToggleRow(
                title = stringResource(R.string.ring_active_split_title),
                subtitle = stringResource(R.string.ring_active_split_body),
                checked = ring.showActiveSplit,
                onCheckedChange = onShowActiveSplit,
            )
        }
    }
}

@Composable
private fun RingFilledSlot(
    app: AppEntry,
    isDropTarget: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    onEdit: (() -> Unit)?,
    dragModifier: Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(ringSlotShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(
                    width = 2.dp,
                    color = if (isDropTarget) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = ringSlotShape,
                )
                .then(dragModifier)
                .clickable { menuOpen = true }
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(app, 36.dp, alpha = if (app.available) 1f else 0.4f)
            Spacer(Modifier.height(4.dp))
            Text(
                app.label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = DockStyle.PopupShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                DockStyle.CardStrokeWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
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
private fun RingEmptySlot(
    isAutoRecent: Boolean,
    onAdd: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(ringSlotShape)
            .border(
                width = 1.2.dp,
                color = if (isAutoRecent) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = ringSlotShape,
            )
            .clickable(onClick = onAdd)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = stringResource(R.string.add_favourite),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isAutoRecent) 0.65f else 0.9f),
            modifier = Modifier.size(20.dp),
        )
        if (isAutoRecent) {
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.ring_slot_recent),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
