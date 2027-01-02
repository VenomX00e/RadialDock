package com.yogeshpaliyal.halo.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.AppRepository
import com.yogeshpaliyal.halo.data.Folder
import com.yogeshpaliyal.halo.data.Folders
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.data.Rings
import com.yogeshpaliyal.halo.data.Shortcut
import com.yogeshpaliyal.halo.data.ShortcutResult
import com.yogeshpaliyal.halo.data.Shortcuts
import com.yogeshpaliyal.halo.data.SidebarSlideAction
import com.yogeshpaliyal.halo.data.TapAction
import com.yogeshpaliyal.halo.data.Workspace
import com.yogeshpaliyal.halo.data.Workspaces
import com.yogeshpaliyal.halo.overlay.BubblePalette
import com.yogeshpaliyal.halo.overlay.NotificationBadges
import com.yogeshpaliyal.halo.overlay.RadialHost
import com.yogeshpaliyal.halo.overlay.SystemControls
import cu.axel.smartdock.R
import cu.axel.smartdock.utils.DeviceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val res = context.resources
    val repo = remember { AppRepository(context) }
    val running by RadialHost.running.collectAsStateWithLifecycle()

    // Re-check permissions every time the user returns from Settings.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        onPauseOrDispose { }
    }
    val canOverlay = remember(resumeTick) { DeviceUtils.canDrawOverOtherApps(context) }
    val hasAccessibility = remember(resumeTick) { DeviceUtils.isAccessibilityServiceEnabled(context) }
    val hasUsage = remember(resumeTick) { DeviceUtils.hasUsageAccess(context) }

    LaunchedEffect(canOverlay, hasAccessibility) {
        if (canOverlay && hasAccessibility && Prefs.enabled(context) && !running) {
            RadialHost.start(context)
        }
    }

    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var appsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(resumeTick) {
        apps = withContext(Dispatchers.IO) { repo.quickActions() + repo.launchableApps() }
        appsLoaded = true
    }
    var rings by remember { mutableStateOf(Rings.all(context)) }
    var selectedRingIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeRingIndex = selectedRingIndex.coerceIn(0, rings.lastIndex.coerceAtLeast(0))
    val activeRing = rings.getOrNull(safeRingIndex)
    var foldersVersion by remember { mutableIntStateOf(0) }
    var entryCache by remember { mutableStateOf<Map<String, AppEntry>>(emptyMap()) }
    LaunchedEffect(rings, foldersVersion, resumeTick) {
        val keys = rings.flatMap { it.pinned }.distinct()
        val loaded = withContext(Dispatchers.IO) { keys.mapNotNull { repo.entryFor(it) } }
        entryCache = entryCache + loaded.associateBy { it.key }
    }
    val ringEntries = remember(rings, entryCache) {
        rings.map { cfg -> cfg.pinned.mapNotNull { entryCache[it] } }
    }
    val selectedRingEntries = ringEntries.getOrNull(safeRingIndex).orEmpty()
    val favorites = rings.firstOrNull()?.pinned.orEmpty()
    fun syncRingsFromPrefs() {
        rings = Rings.all(context)
        if (selectedRingIndex > rings.lastIndex) selectedRingIndex = rings.lastIndex.coerceAtLeast(0)
    }
    var editingFolder by remember { mutableStateOf<Folder?>(null) }
    var folderEntries by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(foldersVersion, resumeTick) {
        folderEntries = withContext(Dispatchers.IO) { Folders.all(context).mapNotNull { repo.entryFor(it.key) } }
    }
    var shortcutsVersion by remember { mutableIntStateOf(0) }
    var shortcutEntries by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(shortcutsVersion, resumeTick) {
        shortcutEntries = withContext(Dispatchers.IO) { repo.shortcuts() }
    }
    var workspacesVersion by remember { mutableIntStateOf(0) }
    var workspacePairs by remember { mutableStateOf<List<Pair<Workspace, AppEntry>>>(emptyList()) }
    LaunchedEffect(workspacesVersion, resumeTick) {
        workspacePairs = withContext(Dispatchers.IO) {
            Workspaces.all(context).mapNotNull { ws ->
                repo.entryFor(ws.key)?.let { ws to it }
            }
        }
    }
    val workspaceEntries = remember(workspacePairs) { workspacePairs.map { it.second } }
    val dialItems = remember(shortcutEntries, apps) { shortcutEntries + apps }
    var editingShortcut by remember { mutableStateOf<ShortcutEdit?>(null) }
    var showShortcutSources by remember { mutableStateOf(false) }
    var pendingSourceLabel by rememberSaveable { mutableStateOf("") }
    val backToPickerAfterShortcut = remember { mutableStateOf(false) }
    var backToPicker by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    fun shortcutsChanged() {
        syncRingsFromPrefs()
        shortcutsVersion++
        foldersVersion++
        if (backToPickerAfterShortcut.value) {
            backToPickerAfterShortcut.value = false
            showPicker = true
        }
    }
    val shortcutLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val outcome = if (result.resultCode == android.app.Activity.RESULT_OK) {
            Shortcuts.saveFromApp(context, result.data, pendingSourceLabel)
        } else {
            ShortcutResult.CANCELLED
        }
        when (outcome) {
            ShortcutResult.ADDED_FAVORITES_FULL -> R.string.shortcut_added_full
            ShortcutResult.HOME_ONLY -> R.string.app_shortcut_home_only
            ShortcutResult.UNSUPPORTED -> R.string.app_shortcut_unsupported
            ShortcutResult.ADDED, ShortcutResult.CANCELLED -> null
        }?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
        shortcutsChanged()
    }
    var showRecents by remember { mutableStateOf(Prefs.showRecents(context)) }
    var hiddenRecents by remember { mutableStateOf(Prefs.hiddenRecents(context)) }
    var recentCount by remember { mutableIntStateOf(Prefs.recentCount(context)) }
    var recentWindow by remember { mutableStateOf(Prefs.recentWindow(context)) }
    var hideClosedRecents by remember { mutableStateOf(Prefs.hideClosedRecents(context)) }
    var showHiddenPicker by remember { mutableStateOf(false) }
    var tapAppKey by remember { mutableStateOf(Prefs.tapApp(context)) }
    var doubleTapAppKey by remember { mutableStateOf(Prefs.doubleTapApp(context)) }
    var tapAppEntry by remember { mutableStateOf<AppEntry?>(null) }
    var doubleTapAppEntry by remember { mutableStateOf<AppEntry?>(null) }
    LaunchedEffect(tapAppKey, resumeTick) {
        tapAppEntry = withContext(Dispatchers.IO) { tapAppKey?.let(repo::entryFor) }
    }
    LaunchedEffect(doubleTapAppKey, resumeTick) {
        doubleTapAppEntry = withContext(Dispatchers.IO) { doubleTapAppKey?.let(repo::entryFor) }
    }
    var appPickerFor by remember { mutableStateOf<Int?>(null) }
    var tapAction by remember { mutableStateOf(Prefs.tapAction(context)) }
    var bubbleCharacter by remember { mutableStateOf(Prefs.bubbleCharacter(context)) }
    remember(resumeTick) {
        BubblePalette.refresh(context)
        com.yogeshpaliyal.halo.overlay.DialColors.refresh(context)
    }
    var bubblePalette by remember { mutableStateOf(Prefs.bubblePalette(context)) }
    var bubbleAnimations by remember { mutableStateOf(Prefs.bubbleAnimations(context)) }
    var bubbleReactions by remember { mutableStateOf(Prefs.bubbleReactions(context)) }
    var dialTheme by remember { mutableStateOf(Prefs.dialTheme(context)) }
    var iconShape by remember { mutableStateOf(Prefs.iconShape(context)) }
    var dialScale by remember { mutableFloatStateOf(Prefs.dialScale(context)) }
    var dialOpacity by remember { mutableFloatStateOf(Prefs.dialOpacity(context)) }
    var dialIconDp by remember { mutableFloatStateOf(Prefs.dialIconDp(context)) }
    var dialRingGapDp by remember { mutableFloatStateOf(Prefs.dialRingGapDp(context)) }
    var themedIcons by remember { mutableStateOf(Prefs.themedIcons(context)) }
    var accessory by remember { mutableStateOf(Prefs.bubbleAccessory(context)) }
    val switches = remember(resumeTick) { Prefs.switchCount(context) }
    var doubleTapAction by remember { mutableStateOf(Prefs.doubleTapAction(context)) }
    var holdDelay by remember { mutableStateOf(Prefs.holdDelay(context)) }
    var haptics by remember { mutableStateOf(Prefs.haptics(context)) }
    var brightnessSlider by remember { mutableStateOf(Prefs.brightnessSlider(context)) }
    var volumeSlider by remember { mutableStateOf(Prefs.volumeSlider(context)) }
    var volumeOnTop by remember { mutableStateOf(Prefs.volumeOnTop(context)) }
    var bubbleEnabled by remember { mutableStateOf(Prefs.bubbleEnabled(context)) }
    var hideFullscreen by remember { mutableStateOf(Prefs.hideInFullscreen(context)) }
    var opacity by remember { mutableFloatStateOf(Prefs.bubbleOpacity(context)) }
    var tuckBubble by remember { mutableStateOf(Prefs.tuckBubble(context)) }
    var dualBubble by remember { mutableStateOf(Prefs.dualBubble(context)) }
    var dualWideOnly by remember { mutableStateOf(Prefs.dualBubbleWideOnly(context)) }
    var bubbleSize by remember { mutableStateOf(Prefs.bubbleSize(context)) }
    var hideInApps by remember { mutableStateOf(Prefs.hideInApps(context)) }
    var showHideAppsPicker by remember { mutableStateOf(false) }
    var dots by remember { mutableStateOf(Prefs.notificationDots(context)) }
    val dotsAccess = remember(resumeTick) { NotificationBadges.hasAccess(context) }

    // Independent Side Bar state
    var sidebarEnabled by remember { mutableStateOf(Prefs.sidebarEnabled(context)) }
    var sidebarOnRight by remember { mutableStateOf(Prefs.sidebarOnRight(context)) }
    var sidebarBothEdges by remember { mutableStateOf(Prefs.sidebarBothEdges(context)) }
    var sidebarOffsetPctPortrait by remember { mutableIntStateOf(Prefs.sidebarOffsetPctPortrait(context)) }
    var sidebarOffsetPctLandscape by remember { mutableIntStateOf(Prefs.sidebarOffsetPctLandscape(context)) }
    var sidebarThicknessDp by remember { mutableIntStateOf(Prefs.sidebarThicknessDp(context)) }
    var sidebarHeightDp by remember { mutableIntStateOf(Prefs.sidebarHeightDp(context)) }
    var sidebarGrabPaddingDp by remember { mutableIntStateOf(Prefs.sidebarGrabPaddingDp(context)) }
    var sidebarOpacity by remember { mutableFloatStateOf(Prefs.sidebarOpacity(context)) }
    var sidebarCornerStyle by remember { mutableStateOf(Prefs.sidebarCornerStyle(context)) }
    var sidebarColorMode by remember { mutableStateOf(Prefs.sidebarColorMode(context)) }
    var sidebarTapAction by remember { mutableStateOf(Prefs.sidebarTapAction(context)) }
    var sidebarDoubleTapAction by remember { mutableStateOf(Prefs.sidebarDoubleTapAction(context)) }
    var sidebarTapAppKey by remember { mutableStateOf(Prefs.sidebarTapApp(context)) }
    var sidebarDoubleTapAppKey by remember { mutableStateOf(Prefs.sidebarDoubleTapApp(context)) }
    var sidebarTapAppEntry by remember { mutableStateOf<AppEntry?>(null) }
    var sidebarDoubleTapAppEntry by remember { mutableStateOf<AppEntry?>(null) }
    LaunchedEffect(sidebarTapAppKey, resumeTick) {
        sidebarTapAppEntry = withContext(Dispatchers.IO) { sidebarTapAppKey?.let(repo::entryFor) }
    }
    LaunchedEffect(sidebarDoubleTapAppKey, resumeTick) {
        sidebarDoubleTapAppEntry = withContext(Dispatchers.IO) { sidebarDoubleTapAppKey?.let(repo::entryFor) }
    }
    var sidebarHoldDelay by remember { mutableStateOf(Prefs.sidebarHoldDelay(context)) }
    var sidebarHaptics by remember { mutableStateOf(Prefs.sidebarHaptics(context)) }
    var sidebarSlideAction by remember { mutableStateOf(Prefs.sidebarSlideAction(context)) }
    var sidebarSeekSeconds by remember { mutableIntStateOf(Prefs.sidebarSeekSeconds(context)) }
    val canWriteBrightness = remember(resumeTick) { SystemControls.canWriteBrightness(context) }
    var sidebarHideFullscreen by remember { mutableStateOf(Prefs.sidebarHideInFullscreen(context)) }
    var sidebarHideInApps by remember { mutableStateOf(Prefs.sidebarHideInApps(context)) }
    var showSidebarHideAppsPicker by remember { mutableStateOf(false) }

    var triggerTab by rememberSaveable { mutableStateOf(TriggerTab.BUBBLE) }

    // Shared Radial launch mode (Bubble + Side bar, separate from Dock)
    var defaultLaunchMode by remember { mutableStateOf(Prefs.defaultLaunchMode(context)) }
    var floatingStyle by remember { mutableStateOf(Prefs.floatingStyle(context)) }
    var launchAppFloating by remember { mutableStateOf(Prefs.launchAppFloating(context)) }
    var launchAppNormal by remember { mutableStateOf(Prefs.launchAppNormal(context)) }
    var launchAppDefault by remember { mutableStateOf(Prefs.launchAppDefault(context)) }
    var showLaunchModeSheet by remember { mutableStateOf(false) }

    fun syncHostAfterToggle(bubbleOn: Boolean, sidebarOn: Boolean) {
        if (bubbleOn || sidebarOn) {
            if (canOverlay && hasAccessibility) {
                if (!Prefs.serviceActive(context)) Prefs.setServiceActive(context, true)
                if (!running) RadialHost.start(context, wake = true)
            }
        } else if (running) {
            RadialHost.stop(context)
        }
    }

    val steps = buildList {
        val restrictedHelp: (() -> Unit)? = if (DeviceUtils.mayBeRestricted) {
            { context.startActivity(DeviceUtils.appInfoIntent(context)) }
        } else {
            null
        }
        add(SetupStep(stringResource(R.string.setup_overlay_title), stringResource(R.string.setup_overlay_body), canOverlay, restrictedHelp) {
            context.startActivity(DeviceUtils.overlaySettingsIntent(context))
        })
        add(SetupStep(stringResource(R.string.accessibility_service), stringResource(R.string.radial_setup_accessibility_body), hasAccessibility, restrictedHelp) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        add(SetupStep(stringResource(R.string.setup_usage_title), stringResource(R.string.setup_usage_body), hasUsage, restrictedHelp) {
            context.startActivity(DeviceUtils.usageSettingsIntent())
        })
    }

    val bubbleCard: @Composable (BubbleSection) -> Unit = { section ->
        BubbleCard(
            section = section,
            character = bubbleCharacter,
            onCharacter = { bubbleCharacter = it; Prefs.setBubbleCharacter(context, it) },
            palette = bubblePalette,
            onPalette = { bubblePalette = it; Prefs.setBubblePalette(context, it) },
            animations = bubbleAnimations,
            onAnimations = { bubbleAnimations = it; Prefs.setBubbleAnimations(context, it) },
            reactions = bubbleReactions,
            onReactions = { bubbleReactions = it; Prefs.setBubbleReactions(context, it) },
            accessory = accessory,
            switches = switches,
            onAccessory = { accessory = it; Prefs.setBubbleAccessory(context, it) },
            size = bubbleSize,
            onSize = { bubbleSize = it; Prefs.setBubbleSize(context, it) },
            opacity = opacity,
            onOpacity = { opacity = it; Prefs.setBubbleOpacity(context, it) },
            tuck = tuckBubble,
            onTuck = { tuckBubble = it; Prefs.setTuckBubble(context, it) },
            dual = dualBubble,
            onDual = { dualBubble = it; Prefs.setDualBubble(context, it) },
            dualWideOnly = dualWideOnly,
            onDualWideOnly = { dualWideOnly = it; Prefs.setDualBubbleWideOnly(context, it) },
            hideFullscreen = hideFullscreen,
            onHideFullscreen = { hideFullscreen = it; Prefs.setHideInFullscreen(context, it) },
            hiddenAppsCount = hideInApps.size,
            hasUsage = hasUsage,
            onChooseHiddenApps = { showHideAppsPicker = true },
            dots = dots,
            dotsAccess = dotsAccess,
            onDots = { on ->
                dots = on
                Prefs.setNotificationDots(context, on)
                if (on && !dotsAccess) {
                    runCatching { context.startActivity(NotificationBadges.settingsIntent(context)) }
                }
            },
            enabled = bubbleEnabled,
            onEnabled = { on ->
                bubbleEnabled = on
                Prefs.setBubbleEnabled(context, on)
                syncHostAfterToggle(bubbleOn = on, sidebarOn = sidebarEnabled)
            },
        )
    }

    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    BackHandler(enabled = page != Page.HOME) { page = Page.HOME }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            // Compact sub-page header only when browsing Appearance (no double header under Dock | Radial tabs).
            AnimatedVisibility(visible = page == Page.APPEARANCE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { page = Page.HOME }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                    Text(
                        stringResource(R.string.page_appearance),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            AnimatedContent(
                targetState = page,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState != Page.HOME
                    val duration = 200
                    val enterOffset = if (forward) { w: Int -> (w * 0.25f).toInt() } else { w: Int -> -(w * 0.20f).toInt() }
                    val exitOffset = if (forward) { w: Int -> -(w * 0.15f).toInt() } else { w: Int -> (w * 0.20f).toInt() }
                    (slideInHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = duration,
                            easing = androidx.compose.animation.core.LinearOutSlowInEasing,
                        ),
                        initialOffsetX = enterOffset,
                    ) + fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = duration,
                            easing = androidx.compose.animation.core.LinearOutSlowInEasing,
                        ),
                    )) togetherWith (slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = duration,
                            easing = androidx.compose.animation.core.FastOutLinearInEasing,
                        ),
                        targetOffsetX = exitOffset,
                    ) + fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = duration,
                            easing = androidx.compose.animation.core.FastOutLinearInEasing,
                        ),
                    ))
                },
                label = "page",
            ) { current ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.TopCenter,
                ) {
                LazyColumn(
                    modifier = Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(start = DockStyle.CardMarginHorizontal, end = DockStyle.CardMarginHorizontal, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (current) {
                        Page.HOME -> {
                            item {
                                HeroCard(
                                    bubbleEnabled = running && bubbleEnabled,
                                    sidebarEnabled = running && sidebarEnabled,
                                    canOverlay = canOverlay && hasAccessibility,
                                    ringEntries = ringEntries,
                                    ringFillRecents = rings.map { it.fillRecents && showRecents },
                                    selectedRing = safeRingIndex,
                                    onToggleBubble = { on ->
                                        when {
                                            !canOverlay -> context.startActivity(DeviceUtils.overlaySettingsIntent(context))
                                            !hasAccessibility -> context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                            else -> {
                                                bubbleEnabled = on
                                                Prefs.setBubbleEnabled(context, on)
                                                syncHostAfterToggle(bubbleOn = on, sidebarOn = sidebarEnabled)
                                            }
                                        }
                                    },
                                    onToggleSidebar = { on ->
                                        when {
                                            !canOverlay -> context.startActivity(DeviceUtils.overlaySettingsIntent(context))
                                            !hasAccessibility -> context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                            else -> {
                                                sidebarEnabled = on
                                                Prefs.setSidebarEnabled(context, on)
                                                syncHostAfterToggle(bubbleOn = bubbleEnabled, sidebarOn = on)
                                            }
                                        }
                                    },
                                )
                            }
                            item {
                                androidx.compose.animation.AnimatedVisibility(visible = steps.any { !it.done }) {
                                    SetupCard(steps)
                                }
                            }
                            item {
                                RingsCard(
                                    rings = rings,
                                    selectedIndex = safeRingIndex,
                                    pinnedEntries = selectedRingEntries,
                                    onSelectRing = { selectedRingIndex = it },
                                    onAddRing = {
                                        rings = Rings.addRing(context)
                                        selectedRingIndex = rings.lastIndex
                                    },
                                    onRemoveRing = { idx ->
                                        rings = Rings.removeRing(context, idx)
                                        if (selectedRingIndex > rings.lastIndex) {
                                            selectedRingIndex = rings.lastIndex.coerceAtLeast(0)
                                        }
                                    },
                                    onEditApps = { showPicker = true },
                                    onRemoveApp = { rings = Rings.togglePinned(context, safeRingIndex, it.key) },
                                    onMoveApp = { index, delta -> rings = Rings.movePinned(context, safeRingIndex, index, delta) },
                                    onSwapApps = { from, to -> rings = Rings.swapPinned(context, safeRingIndex, from, to) },
                                    onEditSpecial = { entry ->
                                        if (entry.isShortcut) {
                                            Shortcuts.get(context, entry.key)?.let { editingShortcut = ShortcutEdit(it) }
                                        } else {
                                            editingFolder = Folders.get(context, entry.key)
                                        }
                                    },
                                    onFillRecents = { on -> rings = Rings.setFillRecents(context, safeRingIndex, on) },
                                    onShowActiveSplit = { on -> rings = Rings.setShowActiveSplit(context, safeRingIndex, on) },
                                )
                            }
                            item {
                                Section(stringResource(R.string.workspaces_title)) {
                                    WorkspacesCard(
                                        workspaces = workspacePairs,
                                        favorites = activeRing?.pinned.orEmpty(),
                                        onLaunch = { Workspaces.launch(context, it) },
                                        onTogglePin = { ws ->
                                            val current = activeRing?.pinned.orEmpty()
                                            val maxSlots = Rings.maxSlots(safeRingIndex)
                                            if (ws.key !in current && current.size >= maxSlots) {
                                                Toast.makeText(
                                                    context,
                                                    res.getString(R.string.ring_full_toast, safeRingIndex + 1),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            } else {
                                                rings = Rings.togglePinned(context, safeRingIndex, ws.key)
                                            }
                                        },
                                        onRename = { ws, name ->
                                            Workspaces.rename(context, ws.key, name)
                                            workspacesVersion++
                                        },
                                        onDelete = { ws ->
                                            Workspaces.delete(context, ws.key)
                                            syncRingsFromPrefs()
                                            workspacesVersion++
                                        },
                                    )
                                }
                            }
                            item {
                                StyleTeaserCard(bubbleCharacter, bubblePalette, accessory) { page = Page.APPEARANCE }
                            }
                            item {
                                TriggerTabBar(
                                    selected = triggerTab,
                                    bubbleEnabled = bubbleEnabled,
                                    sidebarEnabled = sidebarEnabled,
                                    onSelect = { triggerTab = it },
                                )
                            }
                            if (triggerTab == TriggerTab.BUBBLE) {
                                item {
                                    DockCard {
                                        SwitchRow(
                                            icon = SettingIcons.DotMedium,
                                            title = stringResource(R.string.bubble_enabled_title),
                                            body = stringResource(R.string.bubble_enabled_body),
                                            checked = bubbleEnabled,
                                            onChange = { on ->
                                                when {
                                                    !canOverlay -> context.startActivity(DeviceUtils.overlaySettingsIntent(context))
                                                    !hasAccessibility -> context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                                    else -> {
                                                        bubbleEnabled = on
                                                        Prefs.setBubbleEnabled(context, on)
                                                        syncHostAfterToggle(bubbleOn = on, sidebarOn = sidebarEnabled)
                                                    }
                                                }
                                            },
                                            tone = BadgeTone.PURPLE,
                                        )
                                    }
                                }
                                item {
                                    MutedWhenDisabled(enabled = bubbleEnabled) {
                                        Section(stringResource(R.string.gestures)) {
                                            GesturesCard(
                                                tapAction = tapAction,
                                                holdDelay = holdDelay,
                                                haptics = haptics,
                                                onTapAction = {
                                                    tapAction = it
                                                    Prefs.setTapAction(context, it)
                                                    if (it == TapAction.OPEN_APP && tapAppKey == null) appPickerFor = TAP
                                                },
                                                doubleTapAction = doubleTapAction,
                                                onDoubleTapAction = {
                                                    doubleTapAction = it
                                                    Prefs.setDoubleTapAction(context, it)
                                                    if (it == TapAction.OPEN_APP && doubleTapAppKey == null) appPickerFor = DOUBLE_TAP
                                                },
                                                tapApp = tapAppEntry,
                                                doubleTapApp = doubleTapAppEntry,
                                                onChooseTapApp = { appPickerFor = TAP },
                                                onChooseDoubleTapApp = { appPickerFor = DOUBLE_TAP },
                                                onHoldDelay = { holdDelay = it; Prefs.setHoldDelay(context, it) },
                                                onHaptics = { haptics = it; Prefs.setHaptics(context, it) },
                                            )
                                        }
                                    }
                                }
                                item {
                                    MutedWhenDisabled(enabled = bubbleEnabled) {
                                        Section(stringResource(R.string.bubble)) { bubbleCard(BubbleSection.BASICS) }
                                    }
                                }
                            } else {
                                item {
                                    SidebarSettings(
                                        enabled = sidebarEnabled,
                                        onEnabled = { on ->
                                            when {
                                                !canOverlay -> context.startActivity(DeviceUtils.overlaySettingsIntent(context))
                                                !hasAccessibility -> context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                                else -> {
                                                    sidebarEnabled = on
                                                    Prefs.setSidebarEnabled(context, on)
                                                    syncHostAfterToggle(bubbleOn = bubbleEnabled, sidebarOn = on)
                                                }
                                            }
                                        },
                                        onRight = sidebarOnRight,
                                        onEdge = { sidebarOnRight = it; Prefs.setSidebarOnRight(context, it) },
                                        bothEdges = sidebarBothEdges,
                                        onBothEdges = { sidebarBothEdges = it; Prefs.setSidebarBothEdges(context, it) },
                                        offsetPctPortrait = sidebarOffsetPctPortrait,
                                        onOffsetPctPortrait = { sidebarOffsetPctPortrait = it; Prefs.setSidebarOffsetPctPortrait(context, it) },
                                        offsetPctLandscape = sidebarOffsetPctLandscape,
                                        onOffsetPctLandscape = { sidebarOffsetPctLandscape = it; Prefs.setSidebarOffsetPctLandscape(context, it) },
                                        thicknessDp = sidebarThicknessDp,
                                        onThicknessDp = { sidebarThicknessDp = it; Prefs.setSidebarThicknessDp(context, it) },
                                        heightDp = sidebarHeightDp,
                                        onHeightDp = { sidebarHeightDp = it; Prefs.setSidebarHeightDp(context, it) },
                                        grabPaddingDp = sidebarGrabPaddingDp,
                                        onGrabPaddingDp = { sidebarGrabPaddingDp = it; Prefs.setSidebarGrabPaddingDp(context, it) },
                                        opacity = sidebarOpacity,
                                        onOpacity = { sidebarOpacity = it; Prefs.setSidebarOpacity(context, it) },
                                        cornerStyle = sidebarCornerStyle,
                                        onCornerStyle = { sidebarCornerStyle = it; Prefs.setSidebarCornerStyle(context, it) },
                                        colorMode = sidebarColorMode,
                                        onColorMode = { sidebarColorMode = it; Prefs.setSidebarColorMode(context, it) },
                                        bubblePalette = bubblePalette,
                                        tapAction = sidebarTapAction,
                                        onTapAction = {
                                            sidebarTapAction = it
                                            Prefs.setSidebarTapAction(context, it)
                                            if (it == TapAction.OPEN_APP && sidebarTapAppKey == null) appPickerFor = SIDEBAR_TAP
                                        },
                                        doubleTapAction = sidebarDoubleTapAction,
                                        onDoubleTapAction = {
                                            sidebarDoubleTapAction = it
                                            Prefs.setSidebarDoubleTapAction(context, it)
                                            if (it == TapAction.OPEN_APP && sidebarDoubleTapAppKey == null) appPickerFor = SIDEBAR_DOUBLE_TAP
                                        },
                                        tapApp = sidebarTapAppEntry,
                                        doubleTapApp = sidebarDoubleTapAppEntry,
                                        onChooseTapApp = { appPickerFor = SIDEBAR_TAP },
                                        onChooseDoubleTapApp = { appPickerFor = SIDEBAR_DOUBLE_TAP },
                                        holdDelay = sidebarHoldDelay,
                                        onHoldDelay = { sidebarHoldDelay = it; Prefs.setSidebarHoldDelay(context, it) },
                                        haptics = sidebarHaptics,
                                        onHaptics = { sidebarHaptics = it; Prefs.setSidebarHaptics(context, it) },
                                        slideAction = sidebarSlideAction,
                                        onSlideAction = { sidebarSlideAction = it; Prefs.setSidebarSlideAction(context, it) },
                                        seekSeconds = sidebarSeekSeconds,
                                        onSeekSeconds = { sidebarSeekSeconds = it; Prefs.setSidebarSeekSeconds(context, it) },
                                        canWriteBrightness = canWriteBrightness,
                                        hasNotificationAccess = dotsAccess,
                                        onOpenWriteSettings = { context.startActivity(SystemControls.writeSettingsIntent(context)) },
                                        onOpenNotificationAccess = { context.startActivity(NotificationBadges.settingsIntent(context)) },
                                        hideFullscreen = sidebarHideFullscreen,
                                        onHideFullscreen = { sidebarHideFullscreen = it; Prefs.setSidebarHideInFullscreen(context, it) },
                                        hiddenAppsCount = sidebarHideInApps.size,
                                        hasUsage = hasUsage,
                                        onChooseHiddenApps = { showSidebarHideAppsPicker = true },
                                    )
                                }
                            }
                            item {
                                Section(stringResource(R.string.group_dial_sliders)) {
                                    DialSlidersCard(
                                        brightnessSlider = brightnessSlider,
                                        onBrightnessSlider = { brightnessSlider = it; Prefs.setBrightnessSlider(context, it) },
                                        volumeSlider = volumeSlider,
                                        onVolumeSlider = { volumeSlider = it; Prefs.setVolumeSlider(context, it) },
                                        volumeOnTop = volumeOnTop,
                                        onVolumeOnTop = { volumeOnTop = it; Prefs.setVolumeOnTop(context, it) },
                                    )
                                }
                            }
                            item {
                                Section(stringResource(R.string.radial_launch_mode_title)) {
                                    LaunchModeCard(
                                        defaultMode = defaultLaunchMode,
                                        onDefaultMode = { defaultLaunchMode = it; Prefs.setDefaultLaunchMode(context, it) },
                                        floatingStyle = floatingStyle,
                                        onFloatingStyle = { floatingStyle = it; Prefs.setFloatingStyle(context, it) },
                                        floatingOverridesCount = launchAppFloating.size,
                                        normalOverridesCount = launchAppNormal.size,
                                        defaultOverridesCount = launchAppDefault.size,
                                        onOpenAppList = { showLaunchModeSheet = true },
                                    )
                                }
                            }
                            item {
                                Section(stringResource(R.string.recents_title)) {
                                    RecentsCard(
                                        showRecents = showRecents,
                                        onShowRecents = { showRecents = it; Prefs.setShowRecents(context, it) },
                                        hiddenCount = hiddenRecents.size,
                                        hasUsage = hasUsage,
                                        onChooseHidden = { showHiddenPicker = true },
                                        recentCount = recentCount,
                                        onRecentCount = { recentCount = it; Prefs.setRecentCount(context, it) },
                                        recentWindow = recentWindow,
                                        onRecentWindow = { recentWindow = it; Prefs.setRecentWindow(context, it) },
                                        hideClosed = hideClosedRecents,
                                        onHideClosed = { hideClosedRecents = it; Prefs.setHideClosedRecents(context, it) },
                                    )
                                }
                            }
                            item { PrivateSpaceNote() }
                        }

                        Page.APPEARANCE -> {
                            item {
                                MutedWhenDisabled(enabled = bubbleEnabled) {
                                    Section(stringResource(R.string.bubble)) { bubbleCard(BubbleSection.APPEARANCE) }
                                }
                            }
                            item {
                                androidx.compose.runtime.DisposableEffect(Unit) {
                                    onDispose { RadialHost.endPreview(immediate = true) }
                                }
                                Section(stringResource(R.string.dial_title)) {
                                    DialThemeCard(
                                        theme = dialTheme,
                                        palette = bubblePalette,
                                        onTheme = { dialTheme = it; Prefs.setDialTheme(context, it) },
                                        iconShape = iconShape,
                                        onIconShape = { iconShape = it; Prefs.setIconShape(context, it) },
                                        themedIcons = themedIcons,
                                        onThemedIcons = { themedIcons = it; Prefs.setThemedIcons(context, it) },
                                        dialScale = dialScale,
                                        onDialScale = {
                                            dialScale = it
                                            Prefs.setDialScale(context, it)
                                            RadialHost.previewScale(it)
                                        },
                                        onDialScaleFinished = { RadialHost.endPreview() },
                                        dialOpacity = dialOpacity,
                                        onDialOpacity = {
                                            dialOpacity = it
                                            Prefs.setDialOpacity(context, it)
                                            RadialHost.previewOpacity(it)
                                        },
                                        onDialOpacityFinished = { RadialHost.endPreview() },
                                        dialIconDp = dialIconDp,
                                        onDialIconDp = {
                                            dialIconDp = it
                                            Prefs.setDialIconDp(context, it)
                                            RadialHost.previewIconSize(it)
                                        },
                                        onDialIconDpFinished = { RadialHost.endPreview() },
                                        dialRingGapDp = dialRingGapDp,
                                        onDialRingGapDp = {
                                            dialRingGapDp = it
                                            Prefs.setDialRingGapDp(context, it)
                                            RadialHost.previewRingGap(it)
                                        },
                                        onDialRingGapDpFinished = { RadialHost.endPreview() },
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showHideAppsPicker) {
        AppPickerSheet(
            loading = !appsLoaded,
            apps = apps.filter { it.isApp && !it.isWork },
            selected = hideInApps.toList(),
            onToggle = { hideInApps = Prefs.toggleHideInApp(context, it.packageName) },
            onDismiss = { showHideAppsPicker = false },
            title = stringResource(R.string.hide_in_title),
            limit = null,
            showOrder = false,
            countLabel = { if (it == 0) res.getString(R.string.hide_in_picker_none) else res.getQuantityString(R.plurals.hidden_in_apps, it, it) },
        )
    }

    if (showSidebarHideAppsPicker) {
        AppPickerSheet(
            loading = !appsLoaded,
            apps = apps.filter { it.isApp && !it.isWork },
            selected = sidebarHideInApps.toList(),
            onToggle = { sidebarHideInApps = Prefs.toggleSidebarHideInApp(context, it.packageName) },
            onDismiss = { showSidebarHideAppsPicker = false },
            title = stringResource(R.string.sidebar_hide_in_title),
            limit = null,
            showOrder = false,
            countLabel = { if (it == 0) res.getString(R.string.hide_in_picker_none) else res.getQuantityString(R.plurals.hidden_in_apps, it, it) },
        )
    }

    if (showLaunchModeSheet) {
        LaunchModeSheet(
            loading = !appsLoaded,
            apps = apps.filter { it.isApp },
            defaultMode = defaultLaunchMode,
            floatingApps = launchAppFloating,
            normalApps = launchAppNormal,
            defaultApps = launchAppDefault,
            onSetOverride = { pkg, mode ->
                val (floating, normal, defaults) = Prefs.setLaunchAppOverride(context, pkg, mode)
                launchAppFloating = floating
                launchAppNormal = normal
                launchAppDefault = defaults
            },
            onDismiss = { showLaunchModeSheet = false },
        )
    }

    appPickerFor?.let { which ->
        val selectedKey = when (which) {
            TAP -> tapAppKey
            DOUBLE_TAP -> doubleTapAppKey
            SIDEBAR_TAP -> sidebarTapAppKey
            else -> sidebarDoubleTapAppKey
        }
        val titleRes = when (which) {
            TAP -> R.string.pick_tap_app_title
            DOUBLE_TAP -> R.string.pick_double_app_title
            SIDEBAR_TAP -> R.string.sidebar_pick_tap_app_title
            else -> R.string.sidebar_pick_double_app_title
        }
        AppPickerSheet(
            loading = !appsLoaded,
            apps = dialItems,
            selected = listOfNotNull(selectedKey),
            onToggle = { app ->
                when (which) {
                    TAP -> {
                        tapAppKey = app.key
                        Prefs.setTapApp(context, app.key)
                    }
                    DOUBLE_TAP -> {
                        doubleTapAppKey = app.key
                        Prefs.setDoubleTapApp(context, app.key)
                    }
                    SIDEBAR_TAP -> {
                        sidebarTapAppKey = app.key
                        Prefs.setSidebarTapApp(context, app.key)
                    }
                    else -> {
                        sidebarDoubleTapAppKey = app.key
                        Prefs.setSidebarDoubleTapApp(context, app.key)
                    }
                }
                appPickerFor = null
            },
            onDismiss = { appPickerFor = null },
            title = stringResource(titleRes),
            limit = null,
            showOrder = false,
            countLabel = { res.getString(R.string.pick_one_app) },
        )
    }

    if (showHiddenPicker) {
        AppPickerSheet(
            loading = !appsLoaded,
            apps = apps.filter { it.isApp && !it.isWork },
            selected = hiddenRecents.toList(),
            onToggle = { hiddenRecents = Prefs.toggleHiddenRecent(context, it.packageName) },
            onDismiss = { showHiddenPicker = false },
            title = stringResource(R.string.hide_recents_title),
            limit = null,
            showOrder = false,
            countLabel = { if (it == 0) res.getString(R.string.hide_recents_pick) else res.getString(R.string.hide_recents_picked, it) },
        )
    }

    editingFolder?.let { folder ->
        val isNew = Folders.get(context, folder.key) == null
        AppPickerSheet(
            loading = !appsLoaded,
            apps = dialItems,
            selected = folder.apps,
            onToggle = { app ->
                val list = folder.apps.toMutableList()
                if (!list.remove(app.key) && list.size < Folders.MAX_APPS) list += app.key
                editingFolder = folder.copy(apps = list)
            },
            onDismiss = {
                if (folder.apps.isEmpty()) {
                    if (!isNew) Folders.delete(context, folder.key)
                } else if (!Folders.save(context, folder)) {
                    Toast.makeText(context, R.string.folder_full_toast, Toast.LENGTH_LONG).show()
                }
                syncRingsFromPrefs()
                foldersVersion++
                editingFolder = null
                if (backToPicker) {
                    backToPicker = false
                    showPicker = true
                }
            },
            title = stringResource(if (isNew) R.string.folder_new else R.string.folder_edit),
            limit = Folders.MAX_APPS,
            countLabel = { res.getString(R.string.folder_count, it, Folders.MAX_APPS) },
            header = {
                OutlinedTextField(
                    value = folder.name,
                    onValueChange = { editingFolder = folder.copy(name = it.take(24)) },
                    label = { Text(stringResource(R.string.folder_name)) },
                    placeholder = { Text(stringResource(R.string.folder_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isNew) {
                    TextButton(
                        onClick = {
                            Folders.delete(context, folder.key)
                            editingFolder = folder.copy(apps = emptyList())
                            syncRingsFromPrefs()
                            foldersVersion++
                            editingFolder = null
                            if (backToPicker) {
                                backToPicker = false
                                showPicker = true
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Text(stringResource(R.string.folder_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
        )
    }

    if (showPicker) {
        val currentPinned = activeRing?.pinned.orEmpty()
        val ringLimit = Rings.maxSlots(safeRingIndex)
        AppPickerSheet(
            loading = !appsLoaded,
            apps = folderEntries + workspaceEntries + shortcutEntries + apps,
            selected = currentPinned,
            onToggle = { rings = Rings.togglePinned(context, safeRingIndex, it.key) },
            onDismiss = { showPicker = false },
            title = stringResource(R.string.ring_picker_title, safeRingIndex + 1),
            limit = ringLimit,
            countLabel = { res.getString(R.string.picker_count, it, ringLimit) },
            leadingRow = {
                val room = currentPinned.size < ringLimit
                Column {
                    NewFolderRow(enabled = room) {
                        showPicker = false
                        backToPicker = true
                        editingFolder = Folders.newFolder()
                    }
                    AddLinkRow(enabled = room) {
                        showPicker = false
                        backToPickerAfterShortcut.value = true
                        editingShortcut = ShortcutEdit(null)
                    }
                    AddAppShortcutRow(enabled = room) {
                        showPicker = false
                        backToPickerAfterShortcut.value = true
                        showShortcutSources = true
                    }
                }
            },
            onEditFolder = { entry ->
                if (entry.isWorkspace) return@AppPickerSheet
                showPicker = false
                if (entry.isShortcut) {
                    backToPickerAfterShortcut.value = true
                    Shortcuts.get(context, entry.key)?.let { editingShortcut = ShortcutEdit(it) }
                } else {
                    backToPicker = true
                    editingFolder = Folders.get(context, entry.key)
                }
            },
        )
    }

    editingShortcut?.let { edit ->
        val shortcut = edit.shortcut
        ShortcutDialog(
            shortcut = shortcut,
            onSaveLink = { label, url ->
                if (!Shortcuts.saveLink(context, shortcut?.id, label, url)) {
                    Toast.makeText(context, R.string.shortcut_added_full, Toast.LENGTH_LONG).show()
                }
                editingShortcut = null
                shortcutsChanged()
            },
            onRename = { label ->
                shortcut?.let { Shortcuts.rename(context, it.key, label) }
                editingShortcut = null
                shortcutsChanged()
            },
            onDelete = {
                shortcut?.let { Shortcuts.delete(context, it.key) }
                editingShortcut = null
                shortcutsChanged()
            },
            onDismiss = {
                editingShortcut = null
                shortcutsChanged()
            },
        )
    }

    if (showShortcutSources) {
        ShortcutSourceSheet(
            onPick = { source ->
                showShortcutSources = false
                pendingSourceLabel = source.label
                try {
                    shortcutLauncher.launch(Intent(Intent.ACTION_CREATE_SHORTCUT).setComponent(source.component))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.app_shortcut_unsupported, Toast.LENGTH_SHORT).show()
                    shortcutsChanged()
                } catch (_: SecurityException) {
                    Toast.makeText(context, R.string.app_shortcut_unsupported, Toast.LENGTH_SHORT).show()
                    shortcutsChanged()
                }
            },
            onDismiss = {
                showShortcutSources = false
                shortcutsChanged()
            },
        )
    }
}

private class ShortcutEdit(val shortcut: Shortcut?)

private const val TAP = 0
private const val DOUBLE_TAP = 1
private const val SIDEBAR_TAP = 2
private const val SIDEBAR_DOUBLE_TAP = 3
