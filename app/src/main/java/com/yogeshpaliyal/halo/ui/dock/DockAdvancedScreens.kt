package com.yogeshpaliyal.halo.ui.dock

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.yogeshpaliyal.halo.overlay.RadialHost
import com.yogeshpaliyal.halo.ui.BadgeTone
import com.yogeshpaliyal.halo.ui.DockStyle
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSectionHeader
import com.yogeshpaliyal.halo.ui.theme.ExpressiveStatusPill
import cu.axel.smartdock.R
import cu.axel.smartdock.services.DockService
import cu.axel.smartdock.utils.AppUtils
import cu.axel.smartdock.utils.BackupManager
import cu.axel.smartdock.utils.DeviceUtils
import cu.axel.smartdock.utils.IconPackUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

/** Migrated `preferences_advanced.xml` + `AdvancedPreferences.kt` with M3E Backup & Restore sheets. */
@Composable
fun DockAdvancedScreen(store: DockPrefsStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var rootAvailable by remember { mutableStateOf(false) }
    var hasWriteSecure by remember { mutableStateOf(DeviceUtils.hasWriteSettingsPermission(context)) }
    var headsUpDisabled by remember {
        mutableStateOf(DeviceUtils.getGlobalSetting(context, DeviceUtils.HEADS_UP_ENABLED, 1) == 0)
    }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            val isRoot = DeviceUtils.runAsRoot("cat /system/build.prop") != "error"
            var secure = DeviceUtils.hasWriteSettingsPermission(context)
            if (isRoot && !secure) {
                DeviceUtils.grantPermission(Manifest.permission.WRITE_SECURE_SETTINGS, context.packageName)
                secure = DeviceUtils.hasWriteSettingsPermission(context)
            }
            val hu = if (secure) {
                DeviceUtils.getGlobalSetting(context, DeviceUtils.HEADS_UP_ENABLED, 1) == 0
            } else {
                headsUpDisabled
            }
            Triple(isRoot, secure, hu)
        }
        rootAvailable = result.first
        hasWriteSecure = result.second
        headsUpDisabled = result.third
    }

    val preferLastDisplay = store.getBool("prefer_last_display", false)
    val customToasts = store.getBool("custom_toasts", false)
    val dockHeight = store.getString("dock_height", "56").toFloatOrNull() ?: 56f
    val iconPack = store.getString("icon_pack", "")
    val iconPackLabel = when (iconPack) {
        "" -> stringResource(R.string.system)
        IconPackUtils.MONOCHROME_ICON_PACK -> stringResource(R.string.icon_style_monochrome)
        else -> remember(iconPack) { AppUtils.getPackageLabel(context, iconPack) }
    }
    val scaleFactor = store.getString("scale_factor", "1.0")
    val iconPadding = store.getString("icon_padding", "5")

    var showIconPackDialog by remember { mutableStateOf(false) }
    var showDisplaySizeDialog by remember { mutableStateOf(false) }
    var showBlacklistDialog by remember { mutableStateOf(false) }
    var showRebootDialog by remember { mutableStateOf(false) }
    var showScaleDialog by remember { mutableStateOf(false) }
    var showPaddingDialog by remember { mutableStateOf(false) }

    // Backup & Restore state
    var showBackupSheet by remember { mutableStateOf(false) }
    var pendingBackupSections by remember { mutableStateOf(BackupManager.BackupSections()) }
    var pendingRestore by remember { mutableStateOf<Pair<android.net.Uri, BackupManager.BackupPreview>?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            val sections = pendingBackupSections
            val appCtx = context.applicationContext
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    BackupManager.createBackup(appCtx, uri, sections)
                }
                val msg = if (res.success) context.getString(R.string.preferences_saved)
                else context.getString(R.string.backup_failed, res.error ?: "unknown error")
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val appCtx = context.applicationContext
            scope.launch {
                val preview = withContext(Dispatchers.IO) {
                    BackupManager.inspectBackup(appCtx, uri)
                }
                if (preview == null) {
                    Toast.makeText(context, R.string.restore_invalid, Toast.LENGTH_LONG).show()
                } else {
                    pendingRestore = uri to preview
                }
            }
        }
    }

    DockScreenScaffold {
        item {
            DockInfoBanner(stringResource(R.string.these_settings_are_intended_fo))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val pos = { i: Int -> ExpressiveGroupPosition.of(i, 4) }
                DockSwitchRow(
                    position = pos(0),
                    iconRes = R.drawable.ic_screen,
                    title = stringResource(R.string.prefer_last_display),
                    subtitle = stringResource(R.string.prefer_last_display_summary),
                    checked = preferLastDisplay,
                    tone = BadgeTone.BLUE,
                    onCheckedChange = { store.setBool("prefer_last_display", it) },
                )
                DockSwitchRow(
                    position = pos(1),
                    iconRes = R.drawable.ic_info,
                    title = stringResource(R.string.custom_toasts),
                    subtitle = stringResource(R.string.custom_toasts_summary),
                    checked = customToasts,
                    tone = BadgeTone.TEAL,
                    onCheckedChange = { store.setBool("custom_toasts", it) },
                )
                DockSliderRow(
                    position = pos(2),
                    iconRes = R.drawable.ic_dock,
                    title = stringResource(R.string.dock_height),
                    valueLabel = "${dockHeight.roundToInt()} dp",
                    value = dockHeight.coerceIn(50f, 70f),
                    valueRange = 50f..70f,
                    tone = BadgeTone.PURPLE,
                    onValueChange = { store.setString("dock_height", it.roundToInt().toString()) },
                )
                DockActionRow(
                    position = pos(3),
                    iconRes = R.drawable.ic_appearance,
                    title = stringResource(R.string.icon_pack),
                    subtitle = iconPackLabel,
                    tone = BadgeTone.AMBER,
                    onClick = { showIconPackDialog = true },
                )
            }
        }
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.backup_restore))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DockActionRow(
                        position = ExpressiveGroupPosition.TOP,
                        iconRes = R.drawable.ic_action_save_layout,
                        title = stringResource(R.string.backup_preferences),
                        subtitle = "Create a .zip backup bundle",
                        tone = BadgeTone.BLUE,
                        onClick = { showBackupSheet = true },
                    )
                    DockActionRow(
                        position = ExpressiveGroupPosition.BOTTOM,
                        iconRes = R.drawable.ic_restart,
                        title = stringResource(R.string.restore_preferences),
                        subtitle = "Restore .zip bundle or legacy .sdp",
                        tone = BadgeTone.TEAL,
                        onClick = { openRestoreLauncher.launch(arrayOf("*/*")) },
                    )
                }
            }
        }
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExpressiveSectionHeader(
                        title = stringResource(R.string.secure_settings),
                        modifier = Modifier.weight(1f),
                    )
                    if (!hasWriteSecure) {
                        ExpressiveStatusPill(
                            text = "Locked",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp, top = 6.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> ExpressiveGroupPosition.of(i, 3) }
                    DockActionRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_screen,
                        title = stringResource(R.string.custom_display_size_title),
                        subtitle = stringResource(R.string.custom_display_size_summary),
                        enabled = hasWriteSecure,
                        tone = BadgeTone.ORANGE,
                        onClick = { showDisplaySizeDialog = true },
                    )
                    DockActionRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_hide,
                        title = stringResource(R.string.icon_blacklist),
                        subtitle = stringResource(R.string.icon_blacklist_summary),
                        enabled = hasWriteSecure,
                        tone = BadgeTone.GRAY,
                        onClick = { showBlacklistDialog = true },
                    )
                    DockSwitchRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_notifications_off,
                        title = stringResource(R.string.disable_heads_up),
                        subtitle = stringResource(R.string.disable_heads_up_summary),
                        checked = headsUpDisabled,
                        enabled = hasWriteSecure,
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { checked ->
                            headsUpDisabled = checked
                            DeviceUtils.putGlobalSetting(
                                context,
                                DeviceUtils.HEADS_UP_ENABLED,
                                if (checked) 0 else 1,
                            )
                        },
                    )
                }
            }
        }
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExpressiveSectionHeader(
                        title = stringResource(R.string.root_required),
                        modifier = Modifier.weight(1f),
                    )
                    if (!rootAvailable) {
                        ExpressiveStatusPill(
                            text = "No root",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp, top = 6.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> ExpressiveGroupPosition.of(i, 6) }
                    DockSwitchRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_power,
                        title = stringResource(R.string.enable_power_menu_title),
                        subtitle = stringResource(R.string.enable_power_menu_summary),
                        checked = store.getBool("enable_power_menu", false),
                        enabled = rootAvailable,
                        tone = BadgeTone.ORANGE,
                        onCheckedChange = { store.setBool("enable_power_menu", it) },
                    )
                    DockSwitchRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_freeze,
                        title = stringResource(R.string.allow_app_freeze_title),
                        subtitle = stringResource(R.string.allow_app_freeze_summary),
                        checked = store.getBool("allow_app_freeze", false),
                        enabled = rootAvailable,
                        tone = BadgeTone.BLUE,
                        onCheckedChange = { store.setBool("allow_app_freeze", it) },
                    )
                    DockSwitchRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_uninstall,
                        title = stringResource(R.string.allow_sysapp_uninstall_title),
                        subtitle = stringResource(R.string.allow_sysapp_uninstall_summary),
                        checked = store.getBool("allow_sysapp_uninstall", false),
                        enabled = rootAvailable,
                        tone = BadgeTone.ORANGE,
                        onCheckedChange = { store.setBool("allow_sysapp_uninstall", it) },
                    )
                    DockSwitchRow(
                        position = pos(3),
                        iconRes = R.drawable.ic_snap_left,
                        title = stringResource(R.string.enable_tiling_shortcut),
                        checked = store.getBool("enable_tiling", true),
                        enabled = rootAvailable,
                        tone = BadgeTone.TEAL,
                        onCheckedChange = { store.setBool("enable_tiling", it) },
                    )
                    DockSwitchRow(
                        position = pos(4),
                        iconRes = R.drawable.ic_soft_restart,
                        title = stringResource(R.string.enable_soft_reboot_title),
                        subtitle = stringResource(R.string.enable_soft_reboot_summary),
                        checked = store.getBool("enable_soft_reboot", false),
                        enabled = rootAvailable,
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { store.setBool("enable_soft_reboot", it) },
                    )
                    DockActionRow(
                        position = pos(5),
                        iconRes = R.drawable.ic_soft_restart,
                        title = stringResource(R.string.soft_reboot_title),
                        subtitle = stringResource(R.string.soft_reboot_summary),
                        enabled = rootAvailable,
                        tone = BadgeTone.ORANGE,
                        onClick = { DeviceUtils.softReboot() },
                    )
                }
            }
        }
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.development_tools))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> ExpressiveGroupPosition.of(i, 3) }
                    DockActionRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_maximized,
                        title = stringResource(R.string.scale_factor_title),
                        subtitle = "$scaleFactor · ${stringResource(R.string.scale_factor_summary)}",
                        tone = BadgeTone.BLUE,
                        onClick = { showScaleDialog = true },
                    )
                    DockActionRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_apps_menu,
                        title = stringResource(R.string.icon_padding_title),
                        subtitle = "$iconPadding · ${stringResource(R.string.icon_padding_summary)}",
                        tone = BadgeTone.TEAL,
                        onClick = { showPaddingDialog = true },
                    )
                    DockActionRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_screen,
                        title = "Share display info",
                        tone = BadgeTone.GRAY,
                        onClick = {
                            val info = buildString {
                                DeviceUtils.getDisplays(context).forEach { appendLine(it) }
                            }
                            context.startActivity(
                                Intent(Intent.ACTION_SEND)
                                    .putExtra(Intent.EXTRA_TEXT, info)
                                    .setType("text/plain"),
                            )
                        },
                    )
                }
            }
        }
    }

    if (showIconPackDialog) {
        DockIconPackDialog(
            currentPack = iconPack,
            onSelect = { store.setString("icon_pack", it) },
            onDismiss = { showIconPackDialog = false },
        )
    }
    if (showDisplaySizeDialog) {
        val current = remember { DeviceUtils.getSecureSetting(context, DeviceUtils.DISPLAY_SIZE, "") ?: "" }
        DockTextInputDialog(
            title = stringResource(R.string.custom_display_size_title),
            initialValue = current,
            hint = stringResource(R.string.custom_display_size_hint),
            keyboardType = KeyboardType.Number,
            onConfirm = { value ->
                val size = if (value == "0") "" else value
                if (DeviceUtils.putSecureSetting(context, DeviceUtils.DISPLAY_SIZE, size) && rootAvailable) {
                    showRebootDialog = true
                }
            },
            onDismiss = { showDisplaySizeDialog = false },
        )
    }
    if (showBlacklistDialog) {
        val current = remember { DeviceUtils.getSecureSetting(context, DeviceUtils.ICON_BLACKLIST, "") ?: "" }
        DockTextInputDialog(
            title = stringResource(R.string.icon_blacklist),
            initialValue = current,
            hint = "battery,clock,headset,...",
            onConfirm = { DeviceUtils.putSecureSetting(context, DeviceUtils.ICON_BLACKLIST, it) },
            onDismiss = { showBlacklistDialog = false },
        )
    }
    if (showRebootDialog) {
        AlertDialog(
            onDismissRequest = { showRebootDialog = false },
            shape = DockStyle.DialogShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.reboot_required_title)) },
            text = { Text(stringResource(R.string.reboot_required_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showRebootDialog = false
                    DeviceUtils.softReboot()
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showRebootDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (showScaleDialog) {
        DockTextInputDialog(
            title = stringResource(R.string.scale_factor_title),
            initialValue = scaleFactor,
            hint = "1.0",
            keyboardType = KeyboardType.Decimal,
            validator = { it.toFloatOrNull()?.let { f -> f > 0f } == true },
            onConfirm = { store.setString("scale_factor", it) },
            onDismiss = { showScaleDialog = false },
        )
    }
    if (showPaddingDialog) {
        DockTextInputDialog(
            title = stringResource(R.string.icon_padding_title),
            initialValue = iconPadding,
            hint = "5",
            keyboardType = KeyboardType.Number,
            validator = { it.isNotEmpty() && it.toIntOrNull() != null },
            onConfirm = { store.setString("icon_padding", it) },
            onDismiss = { showPaddingDialog = false },
        )
    }
    if (showBackupSheet) {
        BackupSectionsSheet(
            onConfirm = { sections ->
                showBackupSheet = false
                pendingBackupSections = sections
                createBackupLauncher.launch(BackupManager.defaultFileName())
            },
            onDismiss = { showBackupSheet = false },
        )
    }
    pendingRestore?.let { (uri, preview) ->
        RestorePreviewSheet(
            preview = preview,
            onConfirm = { sections, skipUninstalled ->
                pendingRestore = null
                val appCtx = context.applicationContext
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        BackupManager.restoreBackup(appCtx, uri, sections, skipUninstalled)
                    }
                    if (res.success) {
                        DockService.reloadAfterRestore()
                        RadialHost.reloadAfterRestore()
                    }
                    val msg = when {
                        !res.success -> context.getString(R.string.restore_failed, res.error ?: "unknown error")
                        res.skippedApps > 0 -> context.getString(R.string.restore_restored_skipped, res.skippedApps)
                        else -> context.getString(R.string.preferences_restored)
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { pendingRestore = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupSectionsSheet(
    onConfirm: (BackupManager.BackupSections) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dock by remember { mutableStateOf(true) }
    var radial by remember { mutableStateOf(true) }
    var pinned by remember { mutableStateOf(true) }
    var layouts by remember { mutableStateOf(true) }
    val any = dock || radial || pinned || layouts

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = stringResource(R.string.backup_choose_sections),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DockSwitchRow(
                    position = ExpressiveGroupPosition.TOP,
                    iconRes = R.drawable.ic_dock,
                    title = stringResource(R.string.backup_section_dock),
                    checked = dock,
                    tone = BadgeTone.BLUE,
                    onCheckedChange = { dock = it },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.MIDDLE,
                    iconRes = R.drawable.ic_radial_tile,
                    title = stringResource(R.string.backup_section_radial),
                    checked = radial,
                    tone = BadgeTone.PURPLE,
                    onCheckedChange = { radial = it },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.MIDDLE,
                    iconRes = R.drawable.ic_pin,
                    title = stringResource(R.string.backup_section_pinned),
                    checked = pinned,
                    tone = BadgeTone.TEAL,
                    onCheckedChange = { pinned = it },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.BOTTOM,
                    iconRes = R.drawable.ic_layouts,
                    title = stringResource(R.string.backup_section_layouts),
                    checked = layouts,
                    tone = BadgeTone.AMBER,
                    onCheckedChange = { layouts = it },
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    enabled = any,
                    onClick = { onConfirm(BackupManager.BackupSections(dock, radial, pinned, layouts)) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.backup_continue))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestorePreviewSheet(
    preview: BackupManager.BackupPreview,
    onConfirm: (BackupManager.BackupSections, skipUninstalled: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dock by remember(preview) { mutableStateOf(preview.hasDock) }
    var radial by remember(preview) { mutableStateOf(preview.hasRadial) }
    var pinned by remember(preview) { mutableStateOf(preview.hasPinned) }
    var layouts by remember(preview) { mutableStateOf(preview.hasLayoutsAndShortcuts) }
    var skipUninstalled by remember(preview) { mutableStateOf(!preview.isLegacySdp) }
    val any = dock || radial || pinned || layouts

    val summaryLines = remember(preview) {
        buildList {
            if (preview.createdAt != null && !preview.isLegacySdp) {
                val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(preview.createdAt))
                add("Created: $formatted")
            }
            if (preview.hasDock) {
                val modes = if (preview.dockLaunchModesCount > 0) " · ${preview.dockLaunchModesCount} launch modes" else ""
                add("Dock: ${preview.dockPrefsCount} settings$modes")
            }
            if (preview.hasRadial) {
                val rings = if (preview.ringsCount > 0) " · ${preview.ringsCount} rings" else ""
                add("Radial: ${preview.radialPrefsCount} settings$rings")
            }
            if (preview.hasPinned) {
                add("Pinned: ${preview.dockPinnedCount} dock · ${preview.menuPinnedCount} menu · ${preview.desktopPinnedCount} desktop")
            }
            if (preview.hasLayoutsAndShortcuts) {
                add("Extras: ${preview.layoutsCount} layouts · ${preview.foldersCount} folders · ${preview.shortcutsCount} shortcuts")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.restore_confirm_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            if (preview.isLegacySdp) {
                DockInfoBanner(stringResource(R.string.restore_legacy_note))
                Spacer(Modifier.height(10.dp))
            }
            if (summaryLines.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        summaryLines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DockSwitchRow(
                    position = ExpressiveGroupPosition.TOP,
                    iconRes = R.drawable.ic_dock,
                    title = stringResource(R.string.backup_section_dock),
                    checked = dock,
                    enabled = preview.hasDock,
                    tone = BadgeTone.BLUE,
                    onCheckedChange = { dock = it },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.MIDDLE,
                    iconRes = R.drawable.ic_radial_tile,
                    title = stringResource(R.string.backup_section_radial),
                    checked = radial,
                    enabled = preview.hasRadial,
                    tone = BadgeTone.PURPLE,
                    onCheckedChange = { radial = it },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.MIDDLE,
                    iconRes = R.drawable.ic_pin,
                    title = stringResource(R.string.backup_section_pinned),
                    checked = pinned,
                    enabled = preview.hasPinned,
                    tone = BadgeTone.TEAL,
                    onCheckedChange = { pinned = it },
                )
                DockSwitchRow(
                    position = ExpressiveGroupPosition.BOTTOM,
                    iconRes = R.drawable.ic_layouts,
                    title = stringResource(R.string.backup_section_layouts),
                    checked = layouts,
                    enabled = preview.hasLayoutsAndShortcuts,
                    tone = BadgeTone.AMBER,
                    onCheckedChange = { layouts = it },
                )
            }
            if (!preview.isLegacySdp) {
                Spacer(Modifier.height(10.dp))
                DockSwitchRow(
                    position = ExpressiveGroupPosition.SINGLE,
                    iconRes = R.drawable.ic_hide,
                    title = stringResource(R.string.restore_skip_uninstalled),
                    checked = skipUninstalled,
                    tone = BadgeTone.GRAY,
                    onCheckedChange = { skipUninstalled = it },
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    enabled = any,
                    onClick = { onConfirm(BackupManager.BackupSections(dock, radial, pinned, layouts), skipUninstalled) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.restore_continue))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Migrated `preferences_help_about.xml` + `HelpAboutPreferences.kt`. */
@Composable
fun DockHelpAboutScreen() {
    val context = LocalContext.current
    var showHelpDialog by remember { mutableStateOf(false) }

    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
        }
    }

    DockScreenScaffold {
        item {
            Surface(
                shape = DockStyle.CardShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    DockIconBadge(
                        iconRes = R.drawable.ic_radial_tile,
                        tone = BadgeTone.BLUE,
                        modifier = Modifier.size(48.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.a_launcher_for_android_x86_by_),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val pos = { i: Int -> ExpressiveGroupPosition.of(i, 6) }
                DockActionRow(
                    position = pos(0),
                    iconRes = R.drawable.ic_info,
                    title = stringResource(R.string.help),
                    subtitle = stringResource(R.string.show_help_summary),
                    tone = BadgeTone.BLUE,
                    onClick = { showHelpDialog = true },
                )
                DockActionRow(
                    position = pos(1),
                    iconRes = R.drawable.ic_notifications,
                    title = stringResource(R.string.join_telegram_title),
                    subtitle = stringResource(R.string.join_telegram_summary),
                    tone = BadgeTone.TEAL,
                    onClick = { openUrl("tg://resolve?domain=smartdock358") },
                )
                DockActionRow(
                    position = pos(2),
                    iconRes = R.drawable.ic_link_24,
                    title = stringResource(R.string.github),
                    subtitle = stringResource(R.string.smart_dock_its_free_and_open_),
                    tone = BadgeTone.GRAY,
                    onClick = { openUrl("https://github.com/axel358/smartdock") },
                )
                DockActionRow(
                    position = pos(3),
                    iconRes = R.drawable.ic_star,
                    title = stringResource(R.string.donate),
                    subtitle = stringResource(R.string.support_the_project),
                    tone = BadgeTone.AMBER,
                    onClick = { openUrl("https://github.com/axel358/smartdock/blob/main/README.md#support-the-project") },
                )
                DockActionRow(
                    position = pos(4),
                    iconRes = R.drawable.ic_user,
                    title = stringResource(R.string.contributors),
                    subtitle = stringResource(R.string.tap_to_see_the_list_of_great_p),
                    tone = BadgeTone.PURPLE,
                    onClick = { openUrl("https://github.com/axel358/smartdock/blob/main/Contributors.md") },
                )
                DockActionRow(
                    position = pos(5),
                    iconRes = R.drawable.ic_secure_settings,
                    title = stringResource(R.string.license),
                    subtitle = stringResource(R.string.gnu_general_public_licence_v3),
                    tone = BadgeTone.ORANGE,
                    showChevron = false,
                    onClick = {},
                )
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            shape = DockStyle.DialogShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.help)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.app_help),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showHelpDialog = false
                    openUrl("https://github.com/axel358/smartdock")
                }) { Text(stringResource(R.string.more_help)) }
            },
        )
    }
}
