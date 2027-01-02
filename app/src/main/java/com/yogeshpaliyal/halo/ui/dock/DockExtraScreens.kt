package com.yogeshpaliyal.halo.ui.dock

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yogeshpaliyal.halo.ui.BadgeTone
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroup
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSectionHeader
import com.yogeshpaliyal.halo.ui.theme.ExpressiveStatusPill
import cu.axel.smartdock.R
import cu.axel.smartdock.utils.AppUtils

/** Migrated `preferences_desktop.xml`. */
@Composable
fun DockDesktopScreen(store: DockPrefsStore) {
    DockScreenScaffold {
        item {
            ExpressiveGroup(itemCount = 1) { _, pos ->
                DockSwitchRow(
                    position = pos,
                    iconRes = R.drawable.ic_desktop,
                    title = stringResource(R.string.show_notes_title),
                    checked = store.getBool("show_notes", false),
                    tone = BadgeTone.PURPLE,
                    onCheckedChange = { store.setBool("show_notes", it) },
                )
            }
        }
    }
}

/** Migrated `preferences_default_apps.xml` (8 `AppChooserPreference` keys). */
@Composable
fun DockDefaultAppsScreen(store: DockPrefsStore) {
    val context = LocalContext.current
    val items = listOf(
        Triple("app_browser", R.string.app_browser_title, R.drawable.ic_link_24 to BadgeTone.BLUE),
        Triple("app_files", R.string.app_files_title, R.drawable.ic_folder to BadgeTone.AMBER),
        Triple("app_music", R.string.app_music_title, R.drawable.ic_audio_music to BadgeTone.PURPLE),
        Triple("app_movies", R.string.app_movies_title, R.drawable.ic_fullscreen to BadgeTone.ORANGE),
        Triple("app_assistant", R.string.app_assistant_title, R.drawable.ic_assistant to BadgeTone.TEAL),
        Triple("app_clock", R.string.app_clock_title, R.drawable.ic_info to BadgeTone.GRAY),
        Triple("app_terminal", R.string.app_terminal_title, R.drawable.ic_adb to BadgeTone.GRAY),
        Triple("app_rec", R.string.app_rec_title, R.drawable.ic_screencap to BadgeTone.ORANGE),
    )
    var pickingKey by remember { mutableStateOf<Pair<String, String>?>(null) }

    DockScreenScaffold {
        item {
            ExpressiveGroup(itemCount = items.size) { i, pos ->
                val (key, titleRes, iconTone) = items[i]
                val pkg = store.getString(key, "")
                val label = remember(pkg) {
                    if (pkg.isEmpty()) null else AppUtils.getPackageLabel(context, pkg)
                }
                val title = stringResource(titleRes)
                DockActionRow(
                    position = pos,
                    iconRes = iconTone.first,
                    title = title,
                    subtitle = label ?: stringResource(R.string.tap_to_set),
                    tone = iconTone.second,
                    onClick = { pickingKey = key to title },
                )
            }
        }
    }

    pickingKey?.let { (key, title) ->
        DockAppPickerDialog(
            title = title,
            onPick = { app -> store.setString(key, app.packageName) },
            onDismiss = { pickingKey = null },
        )
    }
}

/** Migrated `preferences_keyboard.xml` (14 switches across 3 categories). */
@Composable
fun DockKeyboardScreen(store: DockPrefsStore) {
    val general = listOf(
        Triple("enable_open_menu", R.string.enable_open_menu_title, true),
        Triple("enable_lock_desktop", R.string.enable_lock_desktop_title, true),
        Triple("enable_open_settings", R.string.enable_open_settings_title, true),
        Triple("enable_toggle_pin", R.string.enable_toggle_pin_title, true),
        Triple("enable_expand_notifications", R.string.enable_expand_notifications_title, true),
        Triple("enable_f10", R.string.enable_f10_title, true),
    )
    val apps = listOf(
        Triple("enable_open_music", R.string.enable_open_music_title, true),
        Triple("enable_open_browser", R.string.enable_open_browser_title, true),
        Triple("enable_open_assist", R.string.enable_open_assist_title, true),
        Triple("enable_open_terminal", R.string.enable_open_terminal_title, false),
        Triple("enable_open_rec", R.string.enable_open_rec_title, false),
        Triple("enable_new_instance", R.string.enable_new_instance, true),
    )
    val nav = listOf(
        Triple("enable_menu_recents", R.string.enable_menu_recents_title, false),
        Triple("enable_ctrl_back", R.string.enable_ctrl_back_title, true),
    )

    DockScreenScaffold {
        item {
            ExpressiveGroup(title = stringResource(R.string.general), itemCount = general.size) { i, pos ->
                val (key, titleRes, def) = general[i]
                DockSwitchRow(
                    position = pos,
                    iconRes = R.drawable.ic_keyboard,
                    title = stringResource(titleRes),
                    checked = store.getBool(key, def),
                    tone = BadgeTone.BLUE,
                    onCheckedChange = { store.setBool(key, it) },
                )
            }
        }
        item {
            ExpressiveGroup(title = stringResource(R.string.apps), itemCount = apps.size) { i, pos ->
                val (key, titleRes, def) = apps[i]
                DockSwitchRow(
                    position = pos,
                    iconRes = R.drawable.ic_apps_menu,
                    title = stringResource(titleRes),
                    checked = store.getBool(key, def),
                    tone = BadgeTone.TEAL,
                    onCheckedChange = { store.setBool(key, it) },
                )
            }
        }
        item {
            ExpressiveGroup(title = stringResource(R.string.navigation), itemCount = nav.size) { i, pos ->
                val (key, titleRes, def) = nav[i]
                DockSwitchRow(
                    position = pos,
                    iconRes = R.drawable.ic_recents,
                    title = stringResource(titleRes),
                    checked = store.getBool(key, def),
                    tone = BadgeTone.PURPLE,
                    onCheckedChange = { store.setBool(key, it) },
                )
            }
        }
    }
}

/** Migrated `preferences_hot_corners.xml` + `HotCornersPreferences.kt`. */
@Composable
fun DockHotCornersScreen(store: DockPrefsStore) {
    val delay = store.getString("hot_corners_delay", "300")
    var showDelayDialog by remember { mutableStateOf(false) }

    DockScreenScaffold {
        item {
            DockInfoBanner(stringResource(R.string.hot_corners_help))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DockNavActionRow(
                    position = ExpressiveGroupPosition.TOP,
                    iconRes = R.drawable.ic_corners,
                    title = stringResource(R.string.enable_corner_top_right_title),
                    prefKey = "enable_corner_top_right",
                    defaultEnabled = false,
                    tone = BadgeTone.ORANGE,
                    store = store,
                )
                DockNavActionRow(
                    position = ExpressiveGroupPosition.MIDDLE,
                    iconRes = R.drawable.ic_corners,
                    title = stringResource(R.string.enable_corner_bottom_right_title),
                    prefKey = "enable_corner_bottom_right",
                    defaultEnabled = false,
                    tone = BadgeTone.ORANGE,
                    store = store,
                )
                DockActionRow(
                    position = ExpressiveGroupPosition.BOTTOM,
                    iconRes = R.drawable.ic_info,
                    title = stringResource(R.string.hot_corners_delay_title),
                    subtitle = "$delay ms",
                    tone = BadgeTone.BLUE,
                    onClick = { showDelayDialog = true },
                )
            }
        }
    }

    if (showDelayDialog) {
        DockTextInputDialog(
            title = stringResource(R.string.hot_corners_delay_title),
            initialValue = delay,
            hint = "300",
            keyboardType = KeyboardType.Number,
            onConfirm = { store.setString("hot_corners_delay", it.ifBlank { "300" }) },
            onDismiss = { showDelayDialog = false },
        )
    }
}

/** Migrated `preferences_notification.xml` + `NotificationPreferences.kt`. */
@Composable
fun DockNotificationsScreen(store: DockPrefsStore) {
    val context = LocalContext.current
    val showPopups = store.getBool("show_notifications", true)
    val timeout = store.getString("notification_display_time", "5")
    val showOngoing = store.getBool("show_ongoing", false)
    val silenceCurrent = store.getBool("silence_current", true)
    val silencedPopups = store.getStringSet("ignored_notifications_popups")

    val enablePanel = store.getBool("enable_notif_panel", true)
    val hiddenPanel = store.getStringSet("ignored_notifications_panel")

    var showTimeoutDialog by remember { mutableStateOf(false) }
    var pickingMultiKey by remember { mutableStateOf<Pair<String, Int>?>(null) }

    DockScreenScaffold {
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.notification_popups))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> ExpressiveGroupPosition.of(i, 5) }
                    DockSwitchRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_notifications,
                        title = stringResource(R.string.notification_popups),
                        checked = showPopups,
                        tone = BadgeTone.TEAL,
                        onCheckedChange = { store.setBool("show_notifications", it) },
                    )
                    DockActionRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_info,
                        title = stringResource(R.string.notification_timeout_title),
                        subtitle = "$timeout s",
                        enabled = showPopups,
                        tone = BadgeTone.BLUE,
                        onClick = { showTimeoutDialog = true },
                    )
                    DockSwitchRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_pin,
                        title = stringResource(R.string.show_ongoing_title),
                        checked = showOngoing,
                        enabled = showPopups,
                        tone = BadgeTone.AMBER,
                        onCheckedChange = { store.setBool("show_ongoing", it) },
                    )
                    DockSwitchRow(
                        position = pos(3),
                        iconRes = R.drawable.ic_notifications_off,
                        title = stringResource(R.string.silence_current_title),
                        checked = silenceCurrent,
                        enabled = showPopups,
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { store.setBool("silence_current", it) },
                    )
                    DockActionRow(
                        position = pos(4),
                        iconRes = R.drawable.ic_hide,
                        title = stringResource(R.string.silenced_notifications_title),
                        subtitle = if (silencedPopups.isEmpty()) stringResource(R.string.tap_to_set)
                        else "${silencedPopups.size} apps",
                        enabled = showPopups,
                        tone = BadgeTone.GRAY,
                        trailing = if (silencedPopups.isNotEmpty()) {
                            {
                                ExpressiveStatusPill(
                                    text = silencedPopups.size.toString(),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        } else null,
                        onClick = { pickingMultiKey = "ignored_notifications_popups" to R.string.silenced_notifications_title },
                    )
                }
            }
        }
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.enable_notif_panel_title))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DockSwitchRow(
                        position = ExpressiveGroupPosition.TOP,
                        iconRes = R.drawable.ic_notifications,
                        title = stringResource(R.string.enable_notif_panel_title),
                        checked = enablePanel,
                        tone = BadgeTone.BLUE,
                        onCheckedChange = { store.setBool("enable_notif_panel", it) },
                    )
                    DockActionRow(
                        position = ExpressiveGroupPosition.BOTTOM,
                        iconRes = R.drawable.ic_hide,
                        title = stringResource(R.string.hidden_notifications),
                        subtitle = if (hiddenPanel.isEmpty()) stringResource(R.string.tap_to_set)
                        else "${hiddenPanel.size} apps",
                        tone = BadgeTone.GRAY,
                        trailing = if (hiddenPanel.isNotEmpty()) {
                            {
                                ExpressiveStatusPill(
                                    text = hiddenPanel.size.toString(),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        } else null,
                        onClick = { pickingMultiKey = "ignored_notifications_panel" to R.string.hidden_notifications },
                    )
                }
            }
        }
        item {
            ExpressiveGroup(itemCount = 1) { _, pos ->
                DockActionRow(
                    position = pos,
                    iconRes = R.drawable.ic_settings,
                    title = stringResource(R.string.manage_service),
                    tone = BadgeTone.ORANGE,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                )
            }
        }
        item {
            DockInfoBanner(stringResource(R.string.long_press_a_notification_to_a))
        }
    }

    if (showTimeoutDialog) {
        DockTextInputDialog(
            title = stringResource(R.string.notification_timeout_title),
            initialValue = timeout,
            hint = "5",
            keyboardType = KeyboardType.Number,
            validator = { it.toIntOrNull()?.let { n -> n > 0 } == true },
            onConfirm = { store.setString("notification_display_time", it) },
            onDismiss = { showTimeoutDialog = false },
        )
    }
    pickingMultiKey?.let { (key, titleRes) ->
        DockMultiAppPickerDialog(
            title = stringResource(titleRes),
            includeAllPackages = true,
            initialSelected = store.getStringSet(key),
            onConfirm = { store.setStringSet(key, it) },
            onDismiss = { pickingMultiKey = null },
        )
    }
}

/** Migrated `preferences_sounds.xml` + `SoundsPreferences.kt`. */
@Composable
fun DockSoundsScreen(store: DockPrefsStore) {
    val context = LocalContext.current
    val items = listOf(
        "startup_sound" to R.string.startup_sound_title,
        "usb_sound" to R.string.usb_sound_title,
        "notification_sound" to R.string.notification_sound_title,
        "charge_sound" to R.string.charge_sound_title,
        "charge_complete_sound" to R.string.charge_complete_sound_title,
    )
    var pendingKey by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val key = pendingKey
        pendingKey = null
        if (uri != null && key != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            store.setString(key, uri.toString())
        }
    }

    DockScreenScaffold {
        item {
            DockInfoBanner(stringResource(R.string.please_note_that_you_must_prov))
        }
        item {
            ExpressiveGroup(itemCount = items.size) { i, pos ->
                val (key, titleRes) = items[i]
                DockFileChooserRow(
                    position = pos,
                    iconRes = R.drawable.ic_sounds,
                    title = stringResource(titleRes),
                    value = store.getString(key, "default"),
                    tone = BadgeTone.PURPLE,
                    onPick = {
                        pendingKey = key
                        launcher.launch(arrayOf("audio/*"))
                    },
                    onReset = { store.setString(key, "default") },
                )
            }
        }
    }
}
