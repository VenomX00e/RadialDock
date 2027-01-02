package com.yogeshpaliyal.halo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.RadialFloatingStyle
import com.yogeshpaliyal.halo.data.RadialLaunchMode
import cu.axel.smartdock.R

/**
 * Settings card for Radial's shared launch mode (Bubble + Side bar, kept separate from Dock).
 */
@Composable
fun LaunchModeCard(
    defaultMode: RadialLaunchMode,
    onDefaultMode: (RadialLaunchMode) -> Unit,
    floatingStyle: RadialFloatingStyle,
    onFloatingStyle: (RadialFloatingStyle) -> Unit,
    floatingOverridesCount: Int,
    normalOverridesCount: Int,
    defaultOverridesCount: Int,
    onOpenAppList: () -> Unit,
) {
    val res = LocalContext.current.resources
    DockCard {
        Column(Modifier.padding(vertical = 4.dp)) {
            ChoiceRow(
                icon = SettingIcons.Fullscreen,
                title = stringResource(R.string.launch_mode_default_title),
                value = defaultMode,
                options = RadialLaunchMode.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(it.descriptionRes) },
                optionIcon = {
                    when (it) {
                        RadialLaunchMode.DEFAULT -> SettingIcons.History
                        RadialLaunchMode.NORMAL -> SettingIcons.Fullscreen
                        RadialLaunchMode.FLOATING -> SettingIcons.Apps
                    }
                },
                onSelect = onDefaultMode,
                tone = BadgeTone.BLUE,
            )
            ChoiceRow(
                icon = SettingIcons.Size,
                title = stringResource(R.string.launch_mode_style_title),
                value = floatingStyle,
                options = RadialFloatingStyle.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(it.descriptionRes) },
                optionIcon = { SettingIcons.Size },
                onSelect = onFloatingStyle,
                tone = BadgeTone.PURPLE,
            )
            ActionRow(
                icon = SettingIcons.Apps,
                title = stringResource(R.string.launch_mode_apps_title),
                body = if (floatingOverridesCount == 0 && normalOverridesCount == 0 && defaultOverridesCount == 0) {
                    res.getString(R.string.launch_mode_apps_none, res.getString(defaultMode.labelRes))
                } else {
                    res.getString(
                        R.string.launch_mode_apps_count,
                        floatingOverridesCount,
                        normalOverridesCount,
                        defaultOverridesCount,
                    )
                },
                tone = BadgeTone.TEAL,
                onClick = onOpenAppList,
            )
        }
    }
}

/**
 * Reuses the same grouped bottom-sheet design as [AppPickerSheet], letting each app choose
 * Auto / Default / Normal / Float independently from Smart Dock's own per-app launch modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchModeSheet(
    apps: List<AppEntry>,
    defaultMode: RadialLaunchMode,
    floatingApps: Set<String>,
    normalApps: Set<String>,
    defaultApps: Set<String>,
    loading: Boolean = false,
    onSetOverride: (packageName: String, mode: RadialLaunchMode?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    // Deduplicate by package name (personal + work share the per-package override set)
    // and float initially overridden apps to the top without jumping while tapped.
    val initialOverridden = remember { floatingApps + normalApps + defaultApps }
    val uniqueApps = remember(apps) { apps.distinctBy { it.packageName } }
    val filtered = remember(uniqueApps, query) {
        uniqueApps
            .filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }
            .sortedWith(
                compareByDescending<AppEntry> { it.packageName in initialOverridden }
                    .thenBy { it.label.lowercase() },
            )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = DockStyle.SheetShape,
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.launch_mode_sheet_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.launch_mode_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = onDismiss) { Text(stringResource(R.string.done)) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.launch_mode_freeform_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_apps)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(14.dp))
        val count = filtered.size
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            itemsIndexed(filtered, key = { _, app -> app.packageName }) { i, app ->
                val override: RadialLaunchMode? = when (app.packageName) {
                    in floatingApps -> RadialLaunchMode.FLOATING
                    in normalApps -> RadialLaunchMode.NORMAL
                    in defaultApps -> RadialLaunchMode.DEFAULT
                    else -> null
                }
                val top = if (i == 0) 20.dp else 4.dp
                val bottom = if (i == count - 1) 20.dp else 4.dp
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 2.dp)
                        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                            val subtitle = if (override != null) {
                                stringResource(override.labelRes)
                            } else {
                                stringResource(R.string.launch_mode_auto_effective, stringResource(defaultMode.labelRes))
                            }
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (override != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LaunchModeMultiToggle(
                        selected = override,
                        onSelect = { onSetOverride(app.packageName, it) },
                    )
                }
            }
            if (loading) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchModeMultiToggle(
    selected: RadialLaunchMode?,
    onSelect: (RadialLaunchMode?) -> Unit,
) {
    val bg = MaterialTheme.colorScheme.surfaceContainerHigh
    val stroke = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val activeBg = MaterialTheme.colorScheme.primaryContainer
    val activeFg = MaterialTheme.colorScheme.onPrimaryContainer
    val floatBg = MaterialTheme.colorScheme.tertiaryContainer
    val floatFg = MaterialTheme.colorScheme.onTertiaryContainer
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant

    val options = listOf(
        null to R.string.launch_mode_chip_auto,
        RadialLaunchMode.DEFAULT to R.string.launch_mode_chip_default,
        RadialLaunchMode.NORMAL to R.string.launch_mode_chip_normal,
        RadialLaunchMode.FLOATING to R.string.launch_mode_chip_floating,
    )

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, stroke, RoundedCornerShape(10.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (mode, labelRes) ->
            val isSelected = selected == mode
            val pillBg = when {
                !isSelected -> Color.Transparent
                mode == RadialLaunchMode.FLOATING -> floatBg
                else -> activeBg
            }
            val pillFg = when {
                !isSelected -> inactiveFg
                mode == RadialLaunchMode.FLOATING -> floatFg
                else -> activeFg
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(pillBg)
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(labelRes),
                    color = pillFg,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}
