package com.yogeshpaliyal.halo.ui.dock

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yogeshpaliyal.halo.ui.BadgeTone
import com.yogeshpaliyal.halo.ui.DockHeroCard
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroup
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSectionHeader
import com.yogeshpaliyal.halo.ui.theme.ExpressiveStatusPill
import cu.axel.smartdock.R
import cu.axel.smartdock.utils.AppUtils
import cu.axel.smartdock.utils.ColorUtils
import cu.axel.smartdock.utils.DeviceUtils
import java.util.Locale
import kotlin.math.roundToInt

/** Centered tablet-friendly scrollable container matching the Radial tab's `840.dp` max width. */
@Composable
fun DockScreenScaffold(
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

/** Root Dock settings hub replacing `preferences_main.xml` with grouped M3 Expressive cards. */
@Composable
fun DockMainScreen(
    dockEnabled: Boolean,
    serviceActive: Boolean,
    ready: Boolean,
    onToggleDock: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
    onNavigate: (DockRoute) -> Unit,
) {
    val lookItems = listOf(
        Triple(DockRoute.APPEARANCE, R.drawable.ic_appearance, BadgeTone.BLUE),
        Triple(DockRoute.APP_MENU, R.drawable.ic_apps_menu, BadgeTone.TEAL),
    )
    val dockItems = listOf(
        Triple(DockRoute.DOCK, R.drawable.ic_dock, BadgeTone.BLUE),
        Triple(DockRoute.DESKTOP, R.drawable.ic_desktop, BadgeTone.PURPLE),
        Triple(DockRoute.DEFAULT_APPS, R.drawable.ic_star, BadgeTone.AMBER),
    )
    val inputItems = listOf(
        Triple(DockRoute.KEYBOARD, R.drawable.ic_keyboard, BadgeTone.GRAY),
        Triple(DockRoute.HOT_CORNERS, R.drawable.ic_corners, BadgeTone.ORANGE),
        Triple(DockRoute.NOTIFICATIONS, R.drawable.ic_notifications, BadgeTone.TEAL),
        Triple(DockRoute.SOUNDS, R.drawable.ic_sounds, BadgeTone.PURPLE),
    )
    val toolsItems = listOf(
        Triple(DockRoute.ADVANCED, R.drawable.ic_advanced, BadgeTone.ORANGE),
        Triple(DockRoute.HELP_ABOUT, R.drawable.ic_info, BadgeTone.GRAY),
    )

    DockScreenScaffold {
        item(key = "hero") {
            DockHeroCard(
                dockEnabled = dockEnabled,
                serviceActive = serviceActive,
                ready = ready,
                onToggleDock = onToggleDock,
                onOpenPermissions = onOpenPermissions,
            )
        }
        item(key = "look") {
            ExpressiveGroup(title = "Look & Launch", itemCount = lookItems.size) { i, pos ->
                val (route, icon, tone) = lookItems[i]
                DockActionRow(
                    position = pos,
                    iconRes = icon,
                    title = stringResource(route.titleRes),
                    tone = tone,
                    onClick = { onNavigate(route) },
                )
            }
        }
        item(key = "dock") {
            ExpressiveGroup(title = "Dock & Workspace", itemCount = dockItems.size) { i, pos ->
                val (route, icon, tone) = dockItems[i]
                DockActionRow(
                    position = pos,
                    iconRes = icon,
                    title = stringResource(route.titleRes),
                    tone = tone,
                    onClick = { onNavigate(route) },
                )
            }
        }
        item(key = "input") {
            ExpressiveGroup(title = "Input & Alerts", itemCount = inputItems.size) { i, pos ->
                val (route, icon, tone) = inputItems[i]
                DockActionRow(
                    position = pos,
                    iconRes = icon,
                    title = stringResource(route.titleRes),
                    tone = tone,
                    onClick = { onNavigate(route) },
                )
            }
        }
        item(key = "tools") {
            ExpressiveGroup(title = "Tools & Info", itemCount = toolsItems.size) { i, pos ->
                val (route, icon, tone) = toolsItems[i]
                DockActionRow(
                    position = pos,
                    iconRes = icon,
                    title = stringResource(route.titleRes),
                    tone = tone,
                    onClick = { onNavigate(route) },
                )
            }
        }
    }
}

/** Migrated `preferences_appearance.xml` + `AppearancePreferences.kt`. */
@Composable
fun DockAppearanceScreen(store: DockPrefsStore) {
    val context = LocalContext.current
    val themeLabels = stringArrayResource(R.array.themes).toList()
    val themeValues = stringArrayResource(R.array.theme_values).toList()
    val shapeLabels = stringArrayResource(R.array.icon_shapes).toList()
    val shapeValues = stringArrayResource(R.array.icon_shapes_values).toList()
    val layoutLabels = stringArrayResource(R.array.layouts).toList()

    val currentLayout = store.getInt("dock_layout", -1)
    val theme = store.getString("theme", "dark")
    val themeIdx = themeValues.indexOf(theme).coerceAtLeast(0)
    val mainHex = store.getString("theme_main_color", "#212121")
    val mainAlpha = store.getInt("theme_main_alpha", 255)
    val iconShape = store.getString("icon_shape", "circle")
    val shapeIdx = shapeValues.indexOf(iconShape).coerceAtLeast(0)
    val singleLine = store.getBool("single_line_labels", true)
    val overrideAlpha = store.getBool("override_dock_background_alpha", false)
    val bgAlpha = store.getInt("dock_background_alpha", 255)
    val roundDock = store.getBool("round_dock", false)
    val tintIndicators = store.getBool("tint_indicators", false)
    val showTintIndicators = remember(context) {
        AppUtils.isSystemApp(context, context.packageName) || DeviceUtils.hasShizukuPermission()
    }

    var showLayoutDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showShapeDialog by remember { mutableStateOf(false) }

    DockScreenScaffold {
        item {
            val generalCount = if (theme == "custom") 5 else 4
            Column {
                ExpressiveSectionHeader(stringResource(R.string.general))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    var idx = 0
                    fun nextPos() = com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(idx++, generalCount)

                    DockActionRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_layouts,
                        title = stringResource(R.string.dock_layout),
                        subtitle = layoutLabels.getOrNull(currentLayout),
                        tone = BadgeTone.BLUE,
                        onClick = { showLayoutDialog = true },
                    )
                    DockActionRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_appearance,
                        title = stringResource(R.string.theme_title),
                        subtitle = themeLabels.getOrElse(themeIdx) { theme },
                        tone = BadgeTone.PURPLE,
                        onClick = { showThemeDialog = true },
                    )
                    if (theme == "custom") {
                        val swatchInt = ColorUtils.toColor(mainHex)
                        val swatchColor = if (swatchInt != -1) Color(swatchInt).copy(alpha = mainAlpha / 255f)
                        else MaterialTheme.colorScheme.primary
                        DockActionRow(
                            position = nextPos(),
                            iconRes = R.drawable.ic_wallpaper,
                            title = stringResource(R.string.theme_main_color_title),
                            subtitle = stringResource(R.string.theme_main_color_summary),
                            tone = BadgeTone.TEAL,
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor),
                                )
                            },
                            onClick = { showColorDialog = true },
                        )
                    }
                    DockActionRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_standard,
                        title = stringResource(R.string.icon_shape_title),
                        subtitle = shapeLabels.getOrElse(shapeIdx) { iconShape },
                        tone = BadgeTone.AMBER,
                        onClick = { showShapeDialog = true },
                    )
                    DockSwitchRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_apps_menu,
                        title = stringResource(R.string.single_line_labels),
                        checked = singleLine,
                        tone = BadgeTone.GRAY,
                        onCheckedChange = { store.setBool("single_line_labels", it) },
                    )
                }
            }
        }
        item {
            val dockCount = if (showTintIndicators) 4 else 3
            Column {
                ExpressiveSectionHeader(stringResource(R.string.dock))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    var idx = 0
                    fun nextPos() = com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(idx++, dockCount)

                    DockSwitchRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_overlay,
                        title = stringResource(R.string.override_dock_background_opacity),
                        checked = overrideAlpha,
                        tone = BadgeTone.BLUE,
                        onCheckedChange = { store.setBool("override_dock_background_alpha", it) },
                    )
                    DockSliderRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_brightness,
                        title = stringResource(R.string.dock_background_opacity),
                        valueLabel = "${((bgAlpha / 255f) * 100f).roundToInt()}%",
                        value = bgAlpha.toFloat(),
                        valueRange = 10f..255f,
                        enabled = overrideAlpha,
                        tone = BadgeTone.TEAL,
                        onValueChange = { store.setInt("dock_background_alpha", it.roundToInt()) },
                    )
                    DockSwitchRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_dock,
                        title = stringResource(R.string.round_dock),
                        checked = roundDock,
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { store.setBool("round_dock", it) },
                    )
                    if (showTintIndicators) {
                        DockSwitchRow(
                            position = nextPos(),
                            iconRes = R.drawable.ic_star,
                            title = stringResource(R.string.tint_indicators_title),
                            checked = tintIndicators,
                            tone = BadgeTone.ORANGE,
                            onCheckedChange = { store.setBool("tint_indicators", it) },
                        )
                    }
                }
            }
        }
    }

    if (showLayoutDialog) {
        DockLayoutPickerDialog(store = store, onDismiss = { showLayoutDialog = false })
    }
    if (showThemeDialog) {
        DockSingleChoiceDialog(
            title = stringResource(R.string.theme_title),
            options = themeLabels,
            selectedIndex = themeIdx,
            onSelect = { idx ->
                store.setString("theme", themeValues[idx])
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
    if (showColorDialog) {
        DockColorPickerDialog(
            initialHex = mainHex,
            initialAlpha = mainAlpha,
            onConfirm = { hex, alpha ->
                store.setString("theme_main_color", hex)
                store.setInt("theme_main_alpha", alpha)
            },
            onDismiss = { showColorDialog = false },
        )
    }
    if (showShapeDialog) {
        DockSingleChoiceDialog(
            title = stringResource(R.string.icon_shape_title),
            options = shapeLabels,
            selectedIndex = shapeIdx,
            onSelect = { idx ->
                store.setString("icon_shape", shapeValues[idx])
                showShapeDialog = false
            },
            onDismiss = { showShapeDialog = false },
        )
    }
}

/** Migrated `preferences_app_menu.xml` + `AppMenuPreferences.kt`. */
@Composable
fun DockAppMenuScreen(store: DockPrefsStore) {
    val context = LocalContext.current
    val isSystemApp = remember(context) { AppUtils.isSystemApp(context, context.packageName) }

    val menuIconUri = store.getString("menu_icon_uri", "default")
    val fullscreen = store.getBool("app_menu_fullscreen", false)
    val height = store.getString("app_menu_height", "540")
    val width = store.getString("app_menu_width", "650")
    val centerMenu = store.getBool("center_app_menu", false)
    val numColumns = store.getString("num_columns", "5")

    val launchLabels = stringArrayResource(R.array.launch_modes).toList()
    val launchValues = stringArrayResource(R.array.launch_mode_values).toList()
    val launchMode = store.getString("launch_mode", "standard")
    val launchIdx = launchValues.indexOf(launchMode).coerceAtLeast(0)
    val rememberMode = store.getBool("remember_launch_mode", true)
    val gamesFullscreen = store.getBool("launch_games_fullscreen", true)
    val newInstanceSecondary = store.getBool("launch_new_instance_secondary", true)

    val userName = store.getString("user_name", "")
    val userIconUri = store.getString("user_icon_uri", "default")

    val allowHiding = store.getBool("enable_app_hiding_grid", false)
    val hiddenApps = store.getStringSet("hidden_apps_grid")

    val menuIconLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            store.setString("menu_icon_uri", uri.toString())
        }
    }
    val userIconLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            store.setString("user_icon_uri", uri.toString())
        }
    }

    var textDialog by remember { mutableStateOf<String?>(null) }
    var showLaunchModeDialog by remember { mutableStateOf(false) }
    var showHiddenAppsDialog by remember { mutableStateOf(false) }

    DockScreenScaffold {
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.menu))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(i, 6) }
                    DockFileChooserRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_apps_menu,
                        title = stringResource(R.string.menu_icon_uri_title),
                        value = menuIconUri,
                        tone = BadgeTone.BLUE,
                        onPick = { menuIconLauncher.launch(arrayOf("image/*")) },
                        onReset = { store.setString("menu_icon_uri", "default") },
                    )
                    DockSwitchRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_fullscreen,
                        title = stringResource(R.string.app_menu_fullscreen_title),
                        checked = fullscreen,
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { store.setBool("app_menu_fullscreen", it) },
                    )
                    DockActionRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_portrait,
                        title = stringResource(R.string.app_menu_height_title),
                        subtitle = "$height dp",
                        enabled = !fullscreen,
                        tone = BadgeTone.TEAL,
                        onClick = { textDialog = "app_menu_height" },
                    )
                    DockActionRow(
                        position = pos(3),
                        iconRes = R.drawable.ic_maximized,
                        title = stringResource(R.string.app_menu_width_title),
                        subtitle = "$width dp",
                        enabled = !fullscreen,
                        tone = BadgeTone.TEAL,
                        onClick = { textDialog = "app_menu_width" },
                    )
                    DockSwitchRow(
                        position = pos(4),
                        iconRes = R.drawable.ic_standard,
                        title = stringResource(R.string.center_app_menu),
                        checked = centerMenu,
                        enabled = !fullscreen,
                        tone = BadgeTone.GRAY,
                        onCheckedChange = { store.setBool("center_app_menu", it) },
                    )
                    DockActionRow(
                        position = pos(5),
                        iconRes = R.drawable.ic_layouts,
                        title = stringResource(R.string.num_columns_title),
                        subtitle = numColumns,
                        tone = BadgeTone.AMBER,
                        onClick = { textDialog = "num_columns" },
                    )
                }
            }
        }
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.app_launch))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(i, 4) }
                    DockActionRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_launch_mode,
                        title = stringResource(R.string.launch_mode_title),
                        subtitle = launchLabels.getOrElse(launchIdx) { launchMode },
                        tone = BadgeTone.BLUE,
                        onClick = { showLaunchModeDialog = true },
                    )
                    DockSwitchRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_pin,
                        title = stringResource(R.string.remember_launch_mode_title),
                        subtitle = stringResource(R.string.remember_launch_mode_summary),
                        checked = rememberMode,
                        tone = BadgeTone.TEAL,
                        onCheckedChange = { store.setBool("remember_launch_mode", it) },
                    )
                    DockSwitchRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_fullscreen,
                        title = stringResource(R.string.launch_games_fullscreen_title),
                        subtitle = stringResource(R.string.launch_games_fullscreen_summary),
                        checked = gamesFullscreen,
                        tone = BadgeTone.ORANGE,
                        onCheckedChange = { store.setBool("launch_games_fullscreen", it) },
                    )
                    DockSwitchRow(
                        position = pos(3),
                        iconRes = R.drawable.ic_screen,
                        title = stringResource(R.string.launch_new_instance_secondary_title),
                        subtitle = stringResource(R.string.launch_new_instance_secondary_summary),
                        checked = newInstanceSecondary,
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { store.setBool("launch_new_instance_secondary", it) },
                    )
                }
            }
        }
        if (!isSystemApp) {
            item {
                Column {
                    ExpressiveSectionHeader(stringResource(R.string.user_info))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val pos = { i: Int -> com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(i, 2) }
                        DockActionRow(
                            position = pos(0),
                            iconRes = R.drawable.ic_user,
                            title = stringResource(R.string.user_name),
                            subtitle = userName.ifBlank { stringResource(R.string.tap_to_set) },
                            tone = BadgeTone.BLUE,
                            onClick = { textDialog = "user_name" },
                        )
                        DockFileChooserRow(
                            position = pos(1),
                            iconRes = R.drawable.ic_wallpaper,
                            title = stringResource(R.string.user_avatar),
                            value = userIconUri,
                            tone = BadgeTone.PURPLE,
                            onPick = { userIconLauncher.launch(arrayOf("image/*")) },
                            onReset = { store.setString("user_icon_uri", "default") },
                        )
                    }
                }
            }
        }
        item {
            Column {
                ExpressiveSectionHeader("App hiding")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(i, 2) }
                    DockSwitchRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_hide,
                        title = stringResource(R.string.allow_app_hiding),
                        checked = allowHiding,
                        tone = BadgeTone.ORANGE,
                        onCheckedChange = { store.setBool("enable_app_hiding_grid", it) },
                    )
                    DockActionRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_apps_menu,
                        title = stringResource(R.string.hidden_apps),
                        subtitle = if (hiddenApps.isEmpty()) stringResource(R.string.tap_to_set) else "${hiddenApps.size} hidden",
                        tone = BadgeTone.GRAY,
                        trailing = if (hiddenApps.isNotEmpty()) {
                            {
                                ExpressiveStatusPill(
                                    text = hiddenApps.size.toString(),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        } else null,
                        onClick = { showHiddenAppsDialog = true },
                    )
                }
            }
        }
    }

    when (textDialog) {
        "app_menu_height" -> DockTextInputDialog(
            title = stringResource(R.string.app_menu_height_title),
            initialValue = height,
            hint = "540",
            keyboardType = KeyboardType.Number,
            validator = { it.toIntOrNull()?.let { n -> n > 100 } == true },
            onConfirm = { store.setString("app_menu_height", it) },
            onDismiss = { textDialog = null },
        )
        "app_menu_width" -> DockTextInputDialog(
            title = stringResource(R.string.app_menu_width_title),
            initialValue = width,
            hint = "650",
            keyboardType = KeyboardType.Number,
            validator = { it.toIntOrNull()?.let { n -> n > 100 } == true },
            onConfirm = { store.setString("app_menu_width", it) },
            onDismiss = { textDialog = null },
        )
        "num_columns" -> DockTextInputDialog(
            title = stringResource(R.string.num_columns_title),
            initialValue = numColumns,
            hint = "5",
            keyboardType = KeyboardType.Number,
            validator = { it.toIntOrNull()?.let { n -> n > 1 } == true },
            onConfirm = { store.setString("num_columns", it) },
            onDismiss = { textDialog = null },
        )
        "user_name" -> DockTextInputDialog(
            title = stringResource(R.string.user_name),
            initialValue = userName,
            capitalization = KeyboardCapitalization.Words,
            onConfirm = { store.setString("user_name", it) },
            onDismiss = { textDialog = null },
        )
    }
    if (showLaunchModeDialog) {
        DockSingleChoiceDialog(
            title = stringResource(R.string.launch_mode_title),
            options = launchLabels,
            selectedIndex = launchIdx,
            onSelect = { idx ->
                store.setString("launch_mode", launchValues[idx])
                showLaunchModeDialog = false
            },
            onDismiss = { showLaunchModeDialog = false },
        )
    }
    if (showHiddenAppsDialog) {
        DockMultiAppPickerDialog(
            title = stringResource(R.string.hidden_apps),
            includeAllPackages = false,
            initialSelected = hiddenApps,
            onConfirm = { store.setStringSet("hidden_apps_grid", it) },
            onDismiss = { showHiddenAppsDialog = false },
        )
    }
}

/** Migrated `preferences_dock.xml` + `DockPreferences.kt`. */
@Composable
fun DockBehaviourScreen(
    store: DockPrefsStore,
    onNavigate: (DockRoute) -> Unit,
) {
    val methodLabels = stringArrayResource(R.array.activation_methods).toList()
    val methodValues = stringArrayResource(R.array.activation_method_values).toList()
    val posLabels = stringArrayResource(R.array.handle_positions).toList()
    val posValues = stringArrayResource(R.array.handle_positions_values).toList()

    val method = store.getString("activation_method", "swipe")
    val methodIdx = methodValues.indexOf(method).coerceAtLeast(0)
    val isHandle = method == "handle"

    val handleOpacity = store.getString("handle_opacity", "0.5").toFloatOrNull() ?: 0.5f
    val handlePosition = store.getString("handle_position", "start")
    val handlePosIdx = posValues.indexOf(handlePosition).coerceAtLeast(0)
    val activationArea = store.getString("dock_activation_area", "10").toFloatOrNull() ?: 10f
    val centerRunning = store.getBool("center_running_apps", true)

    var showMethodDialog by remember { mutableStateOf(false) }
    var showHandlePosDialog by remember { mutableStateOf(false) }
    var showAutoPinDialog by remember { mutableStateOf(false) }

    DockScreenScaffold {
        item {
            ExpressiveGroup(title = "Dock elements", itemCount = 2) { i, pos ->
                if (i == 0) {
                    DockActionRow(
                        position = pos,
                        iconRes = R.drawable.ic_portrait,
                        title = stringResource(R.string.dock_elements_portrait),
                        tone = BadgeTone.BLUE,
                        onClick = { onNavigate(DockRoute.DOCK_ELEMENTS_PORTRAIT) },
                    )
                } else {
                    DockActionRow(
                        position = pos,
                        iconRes = R.drawable.ic_maximized,
                        title = stringResource(R.string.dock_elements_landscape),
                        tone = BadgeTone.TEAL,
                        onClick = { onNavigate(DockRoute.DOCK_ELEMENTS_LANDSCAPE) },
                    )
                }
            }
        }
        item {
            val count = if (isHandle) 5 else 4
            Column {
                ExpressiveSectionHeader(stringResource(R.string.behaviour))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    var idx = 0
                    fun nextPos() = com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(idx++, count)

                    DockActionRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_touch_mode,
                        title = stringResource(R.string.activation_method),
                        subtitle = methodLabels.getOrElse(methodIdx) { method },
                        tone = BadgeTone.BLUE,
                        onClick = { showMethodDialog = true },
                    )
                    if (isHandle) {
                        DockSliderRow(
                            position = nextPos(),
                            iconRes = R.drawable.ic_brightness,
                            title = stringResource(R.string.handle_opacity),
                            valueLabel = String.format(Locale.US, "%.1f", handleOpacity),
                            value = handleOpacity.coerceIn(0.2f, 1.0f),
                            valueRange = 0.2f..1.0f,
                            steps = 7,
                            tone = BadgeTone.TEAL,
                            onValueChange = { v ->
                                val stepped = (v * 10f).roundToInt() / 10f
                                store.setString("handle_opacity", stepped.toString())
                            },
                        )
                        DockActionRow(
                            position = nextPos(),
                            iconRes = R.drawable.ic_expand_right,
                            title = stringResource(R.string.handle_position),
                            subtitle = posLabels.getOrElse(handlePosIdx) { handlePosition },
                            tone = BadgeTone.PURPLE,
                            onClick = { showHandlePosDialog = true },
                        )
                    } else {
                        DockSliderRow(
                            position = nextPos(),
                            iconRes = R.drawable.ic_expand_up_circle,
                            title = stringResource(R.string.dock_activation_area_title),
                            subtitle = stringResource(R.string.dock_activation_area_summary),
                            valueLabel = "${activationArea.roundToInt()} dp",
                            value = activationArea.coerceIn(1f, 50f),
                            valueRange = 1f..50f,
                            tone = BadgeTone.TEAL,
                            onValueChange = { v ->
                                store.setString("dock_activation_area", v.roundToInt().toString())
                            },
                        )
                    }
                    DockActionRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_pin,
                        title = stringResource(R.string.auto_pin_title),
                        subtitle = stringResource(R.string.auto_pin_summary),
                        tone = BadgeTone.AMBER,
                        onClick = { showAutoPinDialog = true },
                    )
                    DockSwitchRow(
                        position = nextPos(),
                        iconRes = R.drawable.ic_dock,
                        title = stringResource(R.string.center_running_apps_title),
                        checked = centerRunning,
                        tone = BadgeTone.GRAY,
                        onCheckedChange = { store.setBool("center_running_apps", it) },
                    )
                }
            }
        }
    }

    if (showMethodDialog) {
        DockSingleChoiceDialog(
            title = stringResource(R.string.activation_method),
            options = methodLabels,
            selectedIndex = methodIdx,
            onSelect = { idx ->
                store.setString("activation_method", methodValues[idx])
                showMethodDialog = false
            },
            onDismiss = { showMethodDialog = false },
        )
    }
    if (showHandlePosDialog) {
        DockSingleChoiceDialog(
            title = stringResource(R.string.handle_position),
            options = posLabels,
            selectedIndex = handlePosIdx,
            onSelect = { idx ->
                store.setString("handle_position", posValues[idx])
                showHandlePosDialog = false
            },
            onDismiss = { showHandlePosDialog = false },
        )
    }
    if (showAutoPinDialog) {
        DockAutoPinDialog(store = store, onDismiss = { showAutoPinDialog = false })
    }
}

/** Shared screen migrating both `preferences_dock_elements.xml` and `preferences_dock_elements_landscape.xml`. */
@Composable
fun DockElementsScreen(
    isLandscape: Boolean,
    store: DockPrefsStore,
) {
    val sfx = if (isLandscape) "_landscape" else ""
    val batteryKey = "enable_qs_battery$sfx"
    val batteryEnabled = store.getBool(batteryKey, false)
    val maxAppsKey = "max_running_apps$sfx"
    val maxApps = store.getString(maxAppsKey, "10")
    var showMaxAppsDialog by remember { mutableStateOf(false) }

    DockScreenScaffold {
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.navigation))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(i, 5) }
                    DockSwitchRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_apps_menu,
                        title = stringResource(R.string.enable_apps_btn),
                        checked = store.getBool("enable_nav_apps$sfx", true),
                        tone = BadgeTone.BLUE,
                        onCheckedChange = { store.setBool("enable_nav_apps$sfx", it) },
                    )
                    DockNavActionRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_back,
                        title = stringResource(R.string.enable_nav_back_title),
                        prefKey = "enable_nav_back$sfx",
                        defaultEnabled = true,
                        tone = BadgeTone.TEAL,
                        store = store,
                    )
                    DockNavActionRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_home,
                        title = stringResource(R.string.enable_nav_home_title),
                        prefKey = "enable_nav_home$sfx",
                        defaultEnabled = true,
                        tone = BadgeTone.PURPLE,
                        store = store,
                    )
                    DockNavActionRow(
                        position = pos(3),
                        iconRes = R.drawable.ic_recents,
                        title = stringResource(R.string.enable_nav_recents_title),
                        prefKey = "enable_nav_recents$sfx",
                        defaultEnabled = true,
                        tone = BadgeTone.ORANGE,
                        store = store,
                    )
                    DockSwitchRow(
                        position = pos(4),
                        iconRes = R.drawable.ic_assistant,
                        title = stringResource(R.string.enable_nav_assist_title),
                        checked = store.getBool("enable_nav_assist$sfx", false),
                        tone = BadgeTone.AMBER,
                        onCheckedChange = { store.setBool("enable_nav_assist$sfx", it) },
                    )
                }
            }
        }
        item {
            Column {
                ExpressiveSectionHeader(stringResource(R.string.quick_settings))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val pos = { i: Int -> com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition.of(i, 9) }
                    DockSwitchRow(
                        position = pos(0),
                        iconRes = R.drawable.ic_notifications,
                        title = stringResource(R.string.enable_notif_btn),
                        checked = store.getBool("enable_qs_notif$sfx", false),
                        tone = BadgeTone.TEAL,
                        onCheckedChange = { store.setBool("enable_qs_notif$sfx", it) },
                    )
                    DockSwitchRow(
                        position = pos(1),
                        iconRes = R.drawable.ic_bluetooth,
                        title = stringResource(R.string.enable_qs_bluetooth_title),
                        checked = store.getBool("enable_qs_bluetooth$sfx", false),
                        tone = BadgeTone.BLUE,
                        onCheckedChange = { store.setBool("enable_qs_bluetooth$sfx", it) },
                    )
                    DockSwitchRow(
                        position = pos(2),
                        iconRes = R.drawable.ic_info,
                        title = stringResource(R.string.enable_qs_battery_title),
                        checked = batteryEnabled,
                        tone = BadgeTone.AMBER,
                        onCheckedChange = { store.setBool(batteryKey, it) },
                    )
                    DockSwitchRow(
                        position = pos(3),
                        iconRes = R.drawable.ic_info,
                        title = "Display battery level",
                        checked = store.getBool("show_battery_level$sfx", false),
                        enabled = batteryEnabled,
                        tone = BadgeTone.AMBER,
                        onCheckedChange = { store.setBool("show_battery_level$sfx", it) },
                    )
                    DockSwitchRow(
                        position = pos(4),
                        iconRes = R.drawable.ic_wifi_on,
                        title = stringResource(R.string.enable_qs_wifi_title),
                        checked = store.getBool("enable_qs_wifi$sfx", true),
                        tone = BadgeTone.BLUE,
                        onCheckedChange = { store.setBool("enable_qs_wifi$sfx", it) },
                    )
                    DockSwitchRow(
                        position = pos(5),
                        iconRes = R.drawable.ic_volume,
                        title = stringResource(R.string.enable_qs_vol_title),
                        checked = store.getBool("enable_qs_vol$sfx", true),
                        tone = BadgeTone.PURPLE,
                        onCheckedChange = { store.setBool("enable_qs_vol$sfx", it) },
                    )
                    DockSwitchRow(
                        position = pos(6),
                        iconRes = R.drawable.ic_info,
                        title = stringResource(R.string.enable_qs_date_title),
                        checked = store.getBool("enable_qs_date$sfx", true),
                        tone = BadgeTone.GRAY,
                        onCheckedChange = { store.setBool("enable_qs_date$sfx", it) },
                    )
                    DockSwitchRow(
                        position = pos(7),
                        iconRes = R.drawable.ic_pin,
                        title = stringResource(R.string.enable_qs_pin_title),
                        subtitle = stringResource(R.string.enable_qs_pin_summary),
                        checked = store.getBool("enable_qs_pin$sfx", true),
                        tone = BadgeTone.ORANGE,
                        onCheckedChange = { store.setBool("enable_qs_pin$sfx", it) },
                    )
                    DockActionRow(
                        position = pos(8),
                        iconRes = R.drawable.ic_recents,
                        title = stringResource(R.string.max_running_apps),
                        subtitle = stringResource(R.string.running_apps_number_title),
                        tone = BadgeTone.TEAL,
                        trailing = {
                            ExpressiveStatusPill(
                                text = maxApps,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        },
                        onClick = { showMaxAppsDialog = true },
                    )
                }
            }
        }
    }

    if (showMaxAppsDialog) {
        DockTextInputDialog(
            title = stringResource(R.string.max_running_apps),
            initialValue = maxApps,
            hint = "10",
            keyboardType = KeyboardType.Number,
            validator = { it.toIntOrNull()?.let { n -> n in 0..49 } == true },
            onConfirm = { store.setString(maxAppsKey, it) },
            onDismiss = { showMaxAppsDialog = false },
        )
    }
}
