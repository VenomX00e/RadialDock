package com.yogeshpaliyal.halo.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yogeshpaliyal.halo.ui.SettingIcons
import com.yogeshpaliyal.halo.ui.theme.ExpressiveActionRow
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroup
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSegmentedTabs
import com.yogeshpaliyal.halo.ui.theme.ExpressiveStatusPill
import cu.axel.smartdock.R

/** Snapshot of all permission states shown inside [PermissionsSheet]. */
data class PermissionsState(
    val overlay: Boolean,
    val accessibility: Boolean,
    val recentApps: Boolean,
    val notifications: Boolean,
    val storage: Boolean,
    val settingsOverlays: Boolean,
    val writeSecure: Boolean,
    val shizuku: Boolean,
    val writeSystemSettings: Boolean,
) {
    val requiredGrantedCount: Int
        get() = listOf(overlay, accessibility, recentApps, notifications).count { it }
    val allRequiredGranted: Boolean
        get() = overlay && accessibility && recentApps && notifications
}

/** Actions triggered when the user taps a permission row in [PermissionsSheet]. */
interface PermissionsActions {
    fun onOverlay()
    fun onAccessibility()
    fun onRecentApps()
    fun onNotifications()
    fun onStorage()
    fun onSettingsOverlays()
    fun onWriteSecure()
    fun onShizuku()
    fun onWriteSystemSettings()
}

private data class PermissionEntry(
    val titleRes: Int,
    val granted: Boolean,
    val infoOnly: Boolean = false,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit,
)

/** Material 3 Expressive modal sheet replacing the legacy XML permissions dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsSheet(
    state: PermissionsState,
    actions: PermissionsActions,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val requiredEntries = listOf(
        PermissionEntry(R.string.display_over_other_apps, state.overlay, icon = SettingIcons.Apps, onClick = actions::onOverlay),
        PermissionEntry(R.string.accessibility_service, state.accessibility, icon = SettingIcons.Hold, onClick = actions::onAccessibility),
        PermissionEntry(R.string.recent_apps, state.recentApps, icon = SettingIcons.History, onClick = actions::onRecentApps),
        PermissionEntry(R.string.notification_access, state.notifications, icon = SettingIcons.Dots, onClick = actions::onNotifications),
    )
    val optionalEntries = listOf(
        PermissionEntry(R.string.storage, state.storage, icon = SettingIcons.Size, onClick = actions::onStorage),
        PermissionEntry(R.string.overlays_in_settings, state.settingsOverlays, infoOnly = true, icon = SettingIcons.Fullscreen, onClick = actions::onSettingsOverlays),
        PermissionEntry(R.string.write_secure, state.writeSecure, infoOnly = true, icon = SettingIcons.Bolt, onClick = actions::onWriteSecure),
        PermissionEntry(R.string.shizuku_permission, state.shizuku, icon = SettingIcons.Tablet, onClick = actions::onShizuku),
        PermissionEntry(R.string.modify_system_settings, state.writeSystemSettings, icon = SettingIcons.Brightness, onClick = actions::onWriteSystemSettings),
    )
    val entries = if (tab == 0) requiredEntries else optionalEntries

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.manage_permissions),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (state.allRequiredGranted) {
                            stringResource(R.string.shell_perm_summary_ready)
                        } else {
                            stringResource(R.string.shell_perm_summary_missing, state.requiredGrantedCount, 4)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveStatusPill(
                    text = "${state.requiredGrantedCount}/4",
                    containerColor = if (state.allRequiredGranted) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (state.allRequiredGranted) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            Spacer(Modifier.height(16.dp))

            ExpressiveSegmentedTabs(
                labels = listOf(stringResource(R.string.required), stringResource(R.string.optional)),
                selectedIndex = tab,
                onSelect = { tab = it },
            )

            Spacer(Modifier.height(14.dp))

            ExpressiveGroup(itemCount = entries.size) { index, pos ->
                val item = entries[index]
                val pillBg = when {
                    item.granted -> MaterialTheme.colorScheme.tertiaryContainer
                    item.infoOnly -> MaterialTheme.colorScheme.surfaceContainerHighest
                    else -> MaterialTheme.colorScheme.errorContainer
                }
                val pillFg = when {
                    item.granted -> MaterialTheme.colorScheme.onTertiaryContainer
                    item.infoOnly -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onErrorContainer
                }
                val pillText = when {
                    item.granted -> stringResource(R.string.shell_perm_granted)
                    item.infoOnly -> stringResource(R.string.shell_perm_info)
                    else -> stringResource(R.string.shell_perm_needed)
                }
                ExpressiveActionRow(
                    position = pos,
                    icon = item.icon,
                    title = stringResource(item.titleRes),
                    onClick = item.onClick,
                    iconContainerColor = if (item.granted) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    iconContentColor = if (item.granted) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    trailing = {
                        ExpressiveStatusPill(
                            text = pillText,
                            containerColor = pillBg,
                            contentColor = pillFg,
                        )
                    },
                    showChevron = false,
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
