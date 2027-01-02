package com.yogeshpaliyal.halo.ui.dock

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Color as AndroidColor
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.yogeshpaliyal.halo.ui.BadgeTone
import com.yogeshpaliyal.halo.ui.DockStyle
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupContainer
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition
import com.yogeshpaliyal.halo.ui.theme.ExpressiveMotion
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSegmentedTabs
import com.yogeshpaliyal.halo.ui.theme.ExpressiveStatusPill
import com.yogeshpaliyal.halo.ui.theme.LocalReducedMotion
import com.yogeshpaliyal.halo.ui.theme.TabularLabelStyle
import cu.axel.smartdock.R
import cu.axel.smartdock.models.App
import cu.axel.smartdock.preferences.NAV_LONG_ACTIONS
import cu.axel.smartdock.utils.AppUtils
import cu.axel.smartdock.utils.ColorUtils
import cu.axel.smartdock.utils.IconPackUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tonal 40dp icon badge rendered from an existing vector drawable resource. */
@Composable
fun DockIconBadge(
    @DrawableRes iconRes: Int,
    tone: BadgeTone = BadgeTone.BLUE,
    tintOverride: Color? = null,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = tone.resolve()
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(DockStyle.IconBadgeShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tintOverride ?: fg,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Connected M3 Expressive navigation/action row supporting drawable resource icons. */
@Composable
fun DockActionRow(
    position: ExpressiveGroupPosition,
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String? = null,
    tone: BadgeTone = BadgeTone.BLUE,
    enabled: Boolean = true,
    showChevron: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) ExpressiveMotion.PRESS_SCALE else 1f,
        animationSpec = ExpressiveMotion.spatial(reducedMotion),
        label = "dock_action_scale",
    )

    ExpressiveGroupContainer(
        position = position,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else 0.5f
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DockIconBadge(iconRes = iconRes, tone = tone)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null) trailing()
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Connected M3 Expressive switch row with drawable icon badge and full-row touch target. */
@Composable
fun DockSwitchRow(
    position: ExpressiveGroupPosition,
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    tone: BadgeTone = BadgeTone.BLUE,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) ExpressiveMotion.PRESS_SCALE else 1f,
        animationSpec = ExpressiveMotion.spatial(reducedMotion),
        label = "dock_switch_scale",
    )

    ExpressiveGroupContainer(
        position = position,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else 0.5f
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Switch,
                    onClick = { onCheckedChange(!checked) },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DockIconBadge(iconRes = iconRes, tone = tone)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        }
    }
}

/**
 * Replaces `NavActionChooserPreference`:
 * row tap edits `${key}_long_action`, while the switch toggles `key`.
 */
@Composable
fun DockNavActionRow(
    position: ExpressiveGroupPosition,
    @DrawableRes iconRes: Int,
    title: String,
    prefKey: String,
    defaultEnabled: Boolean,
    tone: BadgeTone = BadgeTone.BLUE,
    store: DockPrefsStore,
) {
    val enabled = store.getBool(prefKey, defaultEnabled)
    val longAction = store.getString("${prefKey}_long_action", "none")
    val labels = stringArrayResource(R.array.nav_long_actions)
    val actionIndex = NAV_LONG_ACTIONS.indexOf(longAction).coerceAtLeast(0)
    val actionLabel = labels.getOrElse(actionIndex) { labels.firstOrNull().orEmpty() }
    var showDialog by remember { mutableStateOf(false) }

    ExpressiveGroupContainer(position = position) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(role = Role.Button) { showDialog = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DockIconBadge(iconRes = iconRes, tone = tone)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${stringResource(R.string.long_press_action)}: $actionLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { store.setBool(prefKey, it) },
            )
        }
    }

    if (showDialog) {
        DockSingleChoiceDialog(
            title = stringResource(R.string.long_press_action),
            options = labels.toList(),
            selectedIndex = actionIndex,
            onSelect = { idx ->
                store.setString("${prefKey}_long_action", NAV_LONG_ACTIONS[idx])
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

/** Connected M3 Expressive slider row with drawable icon badge and tabular value pill. */
@Composable
fun DockSliderRow(
    position: ExpressiveGroupPosition,
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String? = null,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    tone: BadgeTone = BadgeTone.BLUE,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    ExpressiveGroupContainer(
        position = position,
        modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.5f },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DockIconBadge(iconRes = iconRes, tone = tone)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = valueLabel,
                        style = TabularLabelStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                ),
                modifier = Modifier.padding(start = 54.dp),
            )
        }
    }
}

/** Tonal info note card replacing legacy `ic_info` Preference rows. */
@Composable
fun DockInfoBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** File-chooser row with optional reset button to restore `"default"`. */
@Composable
fun DockFileChooserRow(
    position: ExpressiveGroupPosition,
    @DrawableRes iconRes: Int,
    title: String,
    value: String,
    tone: BadgeTone = BadgeTone.TEAL,
    onPick: () -> Unit,
    onReset: () -> Unit,
) {
    val isDefault = value.isEmpty() || value == "default"
    val subtitle = if (isDefault) stringResource(R.string.tap_to_set)
    else value.substringAfterLast('/').ifBlank { value }

    DockActionRow(
        position = position,
        iconRes = iconRes,
        title = title,
        subtitle = subtitle,
        tone = tone,
        showChevron = isDefault,
        trailing = if (!isDefault) {
            {
                IconButton(onClick = onReset) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else null,
        onClick = onPick,
    )
}

/** Single-choice Expressive AlertDialog. */
@Composable
fun DockSingleChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DockStyle.DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(title, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(options.size) { index ->
                    val selected = index == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) { onSelect(index) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(
                            text = options[index],
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/** Validated text/number input dialog replacing `EditTextPreference`. */
@Composable
fun DockTextInputDialog(
    title: String,
    initialValue: String,
    hint: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    validator: ((String) -> Boolean)? = null,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    val valid = validator?.invoke(text) ?: true

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DockStyle.DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = if (hint.isNotEmpty()) ({ Text(hint) }) else null,
                singleLine = true,
                isError = !valid,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    capitalization = capitalization,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onConfirm(text)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/** Drawable preview inside Compose for installed app icons without duplicating bitmap conversion logic. */
@Composable
private fun AppDrawableIcon(
    drawable: Drawable,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        },
        update = { view ->
            view.setImageDrawable(drawable)
        },
        modifier = modifier,
    )
}

/** Single-app chooser dialog loading installed apps off the main thread. */
@Composable
fun DockAppPickerDialog(
    title: String,
    onPick: (App) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<App>?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            AppUtils.getInstalledApps(context).sortedBy { it.name.lowercase() }
        }
    }

    val filtered = remember(apps, query) {
        val list = apps ?: return@remember emptyList()
        if (query.isBlank()) list
        else {
            val q = query.trim().lowercase()
            list.filter { it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DockStyle.DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                if (apps == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(filtered, key = { it.packageName + (it.componentName?.flattenToShortString() ?: "") }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onPick(app)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppDrawableIcon(app.icon, modifier = Modifier.size(34.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Multi-app chooser dialog persisting a `Set<String>` (selected apps sorted first). */
@Composable
fun DockMultiAppPickerDialog(
    title: String,
    includeAllPackages: Boolean,
    initialSelected: Set<String>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<App>?>(null) }
    var query by remember { mutableStateOf("") }
    val selected = remember(initialSelected) { mutableStateListOf<String>().apply { addAll(initialSelected) } }

    LaunchedEffect(includeAllPackages) {
        apps = withContext(Dispatchers.IO) {
            val loaded = if (includeAllPackages) AppUtils.getInstalledPackages(context)
            else AppUtils.getInstalledApps(context)
            loaded.sortedWith(compareByDescending<App> { initialSelected.contains(it.packageName) }.thenBy { it.name.lowercase() })
        }
    }

    val filtered = remember(apps, query) {
        val list = apps ?: return@remember emptyList()
        if (query.isBlank()) list
        else {
            val q = query.trim().lowercase()
            list.filter { it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DockStyle.DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                ExpressiveStatusPill(
                    text = selected.size.toString(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                if (apps == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(filtered, key = { it.packageName + (it.componentName?.flattenToShortString() ?: "") }) { app ->
                            val isChecked = selected.contains(app.packageName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(role = Role.Checkbox) {
                                        if (isChecked) selected.remove(app.packageName)
                                        else selected.add(app.packageName)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Checkbox(checked = isChecked, onCheckedChange = null)
                                AppDrawableIcon(app.icon, modifier = Modifier.size(30.dp))
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(selected.toSet())
                onDismiss()
            }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/** Expressive layout preset dialog mirroring `DockLayoutDialog` exactly. */
@Composable
fun DockLayoutPickerDialog(
    store: DockPrefsStore,
    onDismiss: () -> Unit,
) {
    val labels = stringArrayResource(R.array.layouts).toList()
    val current = store.getInt("dock_layout", -1)
    DockSingleChoiceDialog(
        title = stringResource(R.string.choose_dock_layout),
        options = labels,
        selectedIndex = current,
        onSelect = { which ->
            store.applyDockLayout(which)
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

/** Auto-pin dialog writing `pin_dock`, `auto_pin`, and `auto_unpin` just like `DockPreferences`. */
@Composable
fun DockAutoPinDialog(
    store: DockPrefsStore,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DockStyle.DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.auto_pin_summary), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DockSwitchRow(
                    position = ExpressiveGroupPosition.TOP,
                    iconRes = R.drawable.ic_pin,
                    title = stringResource(R.string.pin_startup),
                    checked = store.getBool("pin_dock", true),
                    onCheckedChange = { store.setBool("pin_dock", it) },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.MIDDLE,
                    iconRes = R.drawable.ic_maximized,
                    title = stringResource(R.string.pin_windowed),
                    checked = store.getBool("auto_pin", true),
                    onCheckedChange = { store.setBool("auto_pin", it, commit = true) },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.BOTTOM,
                    iconRes = R.drawable.ic_fullscreen,
                    title = stringResource(R.string.unpin_fullscreen),
                    checked = store.getBool("auto_unpin", true),
                    onCheckedChange = { store.setBool("auto_unpin", it, commit = true) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
        },
    )
}

/** Custom color picker dialog writing `theme_main_color` (Hex) and `theme_main_alpha` (0–255). */
@Composable
fun DockColorPickerDialog(
    initialHex: String,
    initialAlpha: Int,
    onConfirm: (hex: String, alpha: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val presets = stringArrayResource(R.array.default_color_values).toList()
    var tab by remember { mutableStateOf(0) }
    var hexText by remember(initialHex) { mutableStateOf(initialHex.ifBlank { "#212121" }) }
    val parsed = remember(hexText) {
        if (hexText.length == 7) ColorUtils.toColor(hexText) else -1
    }
    val initialColorInt = remember(initialHex) {
        ColorUtils.toColor(initialHex).takeIf { it != -1 } ?: "#212121".toColorInt()
    }
    var alpha by remember(initialAlpha) { mutableFloatStateOf(initialAlpha.coerceIn(0, 255).toFloat()) }
    var red by remember(initialHex) { mutableFloatStateOf(AndroidColor.red(initialColorInt).toFloat()) }
    var green by remember(initialHex) { mutableFloatStateOf(AndroidColor.green(initialColorInt).toFloat()) }
    var blue by remember(initialHex) { mutableFloatStateOf(AndroidColor.blue(initialColorInt).toFloat()) }

    val previewColor = Color(
        red = red.toInt() / 255f,
        green = green.toInt() / 255f,
        blue = blue.toInt() / 255f,
        alpha = alpha.toInt() / 255f,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DockStyle.DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.theme_main_color_title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(previewColor),
                        )
                    }
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { input ->
                            hexText = input.uppercase().take(7)
                            val c = if (hexText.length == 7) ColorUtils.toColor(hexText) else -1
                            if (c != -1) {
                                red = AndroidColor.red(c).toFloat()
                                green = AndroidColor.green(c).toFloat()
                                blue = AndroidColor.blue(c).toFloat()
                            }
                        },
                        label = { Text("HEX") },
                        isError = parsed == -1,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                ExpressiveSegmentedTabs(
                    labels = listOf("Presets", "Custom"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                )

                if (tab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(40.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(presets) { hex ->
                            val swatch = Color(hex.toColorInt())
                            val selected = hex.equals(hexText, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        hexText = hex.uppercase()
                                        val c = hex.toColorInt()
                                        red = AndroidColor.red(c).toFloat()
                                        green = AndroidColor.green(c).toFloat()
                                        blue = AndroidColor.blue(c).toFloat()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ColorChannelSlider("A", alpha, Color(0xFF9EA8BA)) { alpha = it }
                        ColorChannelSlider("R", red, Color(0xFFEF5350)) {
                            red = it
                            hexText = ColorUtils.toHexColor(AndroidColor.rgb(red.toInt(), green.toInt(), blue.toInt()))
                        }
                        ColorChannelSlider("G", green, Color(0xFF66BB6A)) {
                            green = it
                            hexText = ColorUtils.toHexColor(AndroidColor.rgb(red.toInt(), green.toInt(), blue.toInt()))
                        }
                        ColorChannelSlider("B", blue, Color(0xFF42A5F5)) {
                            blue = it
                            hexText = ColorUtils.toHexColor(AndroidColor.rgb(red.toInt(), green.toInt(), blue.toInt()))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsed != -1,
                onClick = {
                    onConfirm(hexText, alpha.toInt())
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Float,
    tint: Color,
    onValueChange: (Float) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, style = TabularLabelStyle, color = tint, modifier = Modifier.width(16.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
            modifier = Modifier.weight(1f),
        )
        Text(value.toInt().toString(), style = TabularLabelStyle, modifier = Modifier.width(30.dp))
    }
}

private val ICON_PACK_INTENTS = arrayOf(
    "com.fede.launcher.THEME_ICONPACK",
    "com.anddoes.launcher.THEME",
    "com.teslacoilsw.launcher.THEME",
    "com.gau.go.launcherex.theme",
    "org.adw.launcher.THEMES",
    "org.adw.launcher.icons.ACTION_PICK_ICON",
    "net.oneplus.launcher.icons.ACTION_PICK_ICON",
)

/** Icon pack chooser matching `IconPackPreference` (System, Monochrome, and installed icon packs). */
@Composable
fun DockIconPackDialog(
    currentPack: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val systemLabel = stringResource(R.string.system)
    val monoLabel = stringResource(R.string.icon_style_monochrome)
    var entries by remember { mutableStateOf<List<Pair<String, String>>?>(null) }

    LaunchedEffect(Unit) {
        entries = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val seen = HashSet<String>()
            val list = mutableListOf<Pair<String, String>>()
            list += "" to systemLabel
            seen += context.packageName
            list += IconPackUtils.MONOCHROME_ICON_PACK to monoLabel
            seen += IconPackUtils.MONOCHROME_ICON_PACK
            val resolved = mutableListOf<ResolveInfo>()
            for (action in ICON_PACK_INTENTS) {
                resolved += pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
            }
            for (ri in resolved) {
                val pkg = ri.activityInfo.packageName
                if (seen.add(pkg)) {
                    list += pkg to AppUtils.getPackageLabel(context, pkg)
                }
            }
            list
        }
    }

    val loaded = entries
    if (loaded == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = DockStyle.DialogShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.icon_pack), style = MaterialTheme.typography.headlineSmall) },
            text = {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            },
        )
    } else {
        val selectedIndex = loaded.indexOfFirst { it.first == currentPack }.coerceAtLeast(0)
        DockSingleChoiceDialog(
            title = stringResource(R.string.icon_pack),
            options = loaded.map { it.second },
            selectedIndex = selectedIndex,
            onSelect = { idx ->
                onSelect(loaded[idx].first)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
    }
}
