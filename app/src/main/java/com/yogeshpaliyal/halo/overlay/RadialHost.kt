package com.yogeshpaliyal.halo.overlay

import android.animation.ValueAnimator
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.AppRepository
import com.yogeshpaliyal.halo.data.Folders
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.data.QuickAction
import com.yogeshpaliyal.halo.data.Rings
import com.yogeshpaliyal.halo.data.SidebarSlideAction
import com.yogeshpaliyal.halo.data.TapAction
import com.yogeshpaliyal.halo.data.Workspaces
import cu.axel.smartdock.R
import cu.axel.smartdock.services.DockService
import cu.axel.smartdock.utils.DeviceUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Date
import kotlin.math.abs

/**
 * Hosts both the draggable floating Bubble(s) and the fixed Side Bar edge handle(s)
 * independently inside Smart Dock's AccessibilityService, sharing the same radial dial.
 */
class RadialHost(private val context: Context) {

    private val wm = context.getSystemService(WindowManager::class.java)
    private val repo = AppRepository(context)
    private val docks = mutableListOf<Dock>()
    private val sidebars = mutableListOf<SidebarDock>()
    private var menu: RadialMenuView? = null
    private var menuOwnerDock: Dock? = null
    private var menuOwnerBar: SidebarDock? = null
    private var allAppsOverlay: AllAppsOverlay? = null
    private var allAppsOwnerDock: Dock? = null
    private var allAppsOwnerBar: SidebarDock? = null
    private var sliderHud: EdgeSliderHud? = null
    private var sliderHudOwner: SidebarDock? = null
    private var sliderHudOnRight = true
    private var sliderHudVisible = false
    private var sliderHudDrawn = false
    private var sliderHudOffsetPx = 0
    private var sliderHudClampedY = 0
    private val hideSliderHudRunnable = Runnable { fadeOutSliderHud() }
    private val markHudDrawnRunnable = Runnable {
        if (sliderHudVisible) sliderHudDrawn = true
    }
    private var slideAction = SidebarSlideAction.OFF
    private var slideStartValue = 0f
    private var slideLastStep = -1
    private var slideMediaSession: MediaScrub.SessionSnapshot? = null
    private var slideTargetMs = 0L
    private var slideDragRangePx = 1f
    private var slideWaitingAnchor = false
    private var slideAnchorRawY = 0f
    private var previewView: RadialMenuView? = null
    private var previewFullHalf = 0f
    private var previewExtentRings = 0
    private var previewSoloCount = 0
    private var previewHasSliders = true
    private var previewRequestedY = 0f
    private val endPreviewRunnable = Runnable { removePreview() }
    private var bubbleSize = 0
    private var started = false

    private val main = Handler(Looper.getMainLooper())
    private var detector: View? = null
    private var fullscreen = false
    private var bubbleHiddenNow = false
    private var sidebarHiddenNow = false
    private val applyRunnable = Runnable { applyVisibility() }

    private fun sizePx() =
        (Prefs.bubbleSize(context).dp / BubbleView.ART_SCALE * context.resources.displayMetrics.density).toInt()

    fun attach() {
        instance = this
        if (Prefs.enabled(context) && Prefs.serviceActive(context) && DeviceUtils.canDrawOverOtherApps(context)) {
            startInternal()
        }
    }

    fun detach() {
        stopInternal()
        if (instance === this) instance = null
    }

    /** Pauses or resumes Radial overlays without altering the user's bubble/side bar toggles. */
    fun setSuspended(suspended: Boolean) {
        if (suspended) {
            stopInternal()
        } else if (Prefs.enabled(context) && (Prefs.bubbleEnabled(context) || Prefs.sidebarEnabled(context))) {
            startInternal()
            syncTriggers()
        }
    }

    fun onConfigurationChanged() {
        if (!started) return
        docks.forEach { it.view?.refreshStyle() }
        removeMenu(animate = false)
        removeAllApps()
        removeSliderHud()
        removePreview(animate = false)
        if (docks.isNotEmpty()) {
            docks.forEach { it.restY = null }
            docks.forEach { it.redock() }
            updateSecondBubble()
        }
        if (sidebars.isNotEmpty()) {
            rebuildSidebars()
            main.removeCallbacks(settleSidebarsRunnable)
            main.postDelayed(settleSidebarsRunnable, 250L)
        }
    }

    private val settleSidebarsRunnable = Runnable {
        if (started && sidebars.isNotEmpty()) {
            sidebars.forEach { it.updateLayout() }
        }
    }

    private fun startInternal() {
        if (started) return
        if (!DeviceUtils.canDrawOverOtherApps(context) || !Prefs.serviceActive(context)) return
        started = true
        Prefs.registerListener(context, prefListener)
        NotificationBadges.addListener(badgeListener)
        ContextCompat.registerReceiver(
            context,
            screenOnReceiver,
            IntentFilter(Intent.ACTION_SCREEN_ON),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        applySnooze()
        updateAppWatch()
        updateBubbleBadge()
        _running.value = true
        HaloTileService.requestUpdate(context)
    }

    private fun stopInternal() {
        if (!started) return
        started = false
        main.removeCallbacksAndMessages(null)
        Prefs.unregisterListener(context, prefListener)
        NotificationBadges.removeListener(badgeListener)
        runCatching { context.unregisterReceiver(screenOnReceiver) }
        removeWindows()
        _running.value = false
        HaloTileService.requestUpdate(context)
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Prefs.KEY_BUBBLE_ENABLED -> syncTriggers()
            Prefs.KEY_SIDEBAR_ENABLED -> syncTriggers()
            Prefs.KEY_HIDE_FULLSCREEN, Prefs.KEY_SIDEBAR_HIDE_FULLSCREEN -> applyVisibility()
            Prefs.KEY_SNOOZED_UNTIL -> applySnooze()
            Prefs.KEY_BUBBLE_OPACITY -> docks.forEach { it.view?.refreshOpacity() }
            Prefs.KEY_BUBBLE_SIZE -> resizeBubble()
            Prefs.KEY_TUCK_BUBBLE -> applyTuckSetting()
            Prefs.KEY_BUBBLE_RIGHT -> applySideSetting()
            Prefs.KEY_BUBBLE_PALETTE -> {
                docks.forEach { it.view?.refreshStyle() }
                sidebars.forEach { it.view?.refreshStyle() }
            }
            Prefs.KEY_BUBBLE_CHARACTER, Prefs.KEY_BUBBLE_ANIMATIONS,
            Prefs.KEY_BUBBLE_REACTIONS, Prefs.KEY_BUBBLE_ACCESSORY ->
                docks.forEach { it.view?.refreshStyle() }
            Prefs.KEY_DUAL_BUBBLE, Prefs.KEY_DUAL_BUBBLE_WIDE_ONLY -> updateSecondBubble()
            Prefs.KEY_HIDE_IN_APPS, Prefs.KEY_SIDEBAR_HIDE_IN_APPS -> updateAppWatch()
            Prefs.KEY_NOTIFICATION_DOTS, Prefs.KEY_FAVORITES, Prefs.KEY_RINGS, Prefs.KEY_FOLDERS -> updateBubbleBadge()
            Prefs.KEY_SIDEBAR_RIGHT, Prefs.KEY_SIDEBAR_BOTH_EDGES -> rebuildSidebars()
            Prefs.KEY_SIDEBAR_OFFSET_PCT, Prefs.KEY_SIDEBAR_OFFSET_PCT_PORTRAIT,
            Prefs.KEY_SIDEBAR_OFFSET_PCT_LANDSCAPE, Prefs.KEY_SIDEBAR_THICKNESS_DP,
            Prefs.KEY_SIDEBAR_HEIGHT_DP, Prefs.KEY_SIDEBAR_GRAB_PADDING_DP -> {
                sidebars.forEach { it.updateLayout() }
            }
            Prefs.KEY_SIDEBAR_OPACITY, Prefs.KEY_SIDEBAR_CORNER_STYLE,
            Prefs.KEY_SIDEBAR_COLOR_MODE -> {
                sidebars.forEach { it.view?.refreshStyle() }
            }
        }
    }

    private val badgeListener: () -> Unit = { main.post { updateBubbleBadge() } }

    private fun updateBubbleBadge() {
        val on = Prefs.notificationDots(context) &&
            Folders.expand(context, Rings.allPinnedKeys(context)).any { it in NotificationBadges.keys }
        docks.forEach { it.view?.badge = on }
    }

    private fun addFullscreenDetector() {
        if (detector != null) return
        val view = View(context)
        val params = WindowManager.LayoutParams(
            1,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSPARENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
        }
        view.setOnApplyWindowInsetsListener { _, insets ->
            onFullscreenChanged(!insets.isVisible(WindowInsets.Type.statusBars()))
            insets
        }
        runCatching { wm.addView(view, params) }.onSuccess { detector = view }
    }

    private fun onFullscreenChanged(isFullscreen: Boolean) {
        fullscreen = isFullscreen
        main.removeCallbacks(applyRunnable)
        if (isFullscreen) applyVisibility() else main.postDelayed(applyRunnable, 600)
    }

    private var foregroundPkg: String? = null
    private var lastEventCheck = 0L
    private val appWatch = object : Runnable {
        override fun run() {
            checkForegroundApp()
            main.postDelayed(this, APP_WATCH_MS)
        }
    }

    private fun updateAppWatch() {
        main.removeCallbacks(appWatch)
        val anyHiddenApps = Prefs.hideInApps(context).isNotEmpty() || Prefs.sidebarHideInApps(context).isNotEmpty()
        val active = anyHiddenApps && DeviceUtils.hasUsageAccess(context)
        if (active) {
            lastEventCheck = System.currentTimeMillis() - 60_000
            main.post(appWatch)
        } else {
            foregroundPkg = null
        }
        applyVisibility()
    }

    private fun checkForegroundApp() {
        if (context.getSystemService(PowerManager::class.java)?.isInteractive == false) return
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(lastEventCheck, now) }.getOrNull() ?: return
        lastEventCheck = now
        val e = UsageEvents.Event()
        var latest: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            @Suppress("DEPRECATION")
            if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) latest = e.packageName
        }
        if (latest != null && latest != foregroundPkg) {
            foregroundPkg = latest
            applyVisibility()
        }
    }

    private val snoozeEnd = Runnable { applySnooze() }

    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = applySnooze()
    }

    private fun snooze(choice: SnoozeChoice) {
        if (choice == SnoozeChoice.OFF) {
            Toast.makeText(context, R.string.snooze_off_toast, Toast.LENGTH_LONG).show()
            stop(context)
            return
        }
        val until = System.currentTimeMillis() + choice.minutes * 60_000L
        Prefs.setSnoozedUntil(context, until)
        Toast.makeText(context, context.getString(R.string.snooze_toast, formatTime(until)), Toast.LENGTH_SHORT).show()
    }

    private fun applySnooze() {
        main.removeCallbacks(snoozeEnd)
        val until = Prefs.snoozedUntil(context)
        val left = until - System.currentTimeMillis()
        when {
            left > 0 -> main.postDelayed(snoozeEnd, left)
            until != 0L -> {
                Prefs.clearSnooze(context)
                return
            }
        }
        if (left > 0) removeWindows() else syncTriggers()
        applyVisibility()
    }

    /** Ensures the live Bubble and Side Bar windows match their independent toggles. */
    private fun syncTriggers() {
        if (!started || Prefs.snoozedUntil(context) > System.currentTimeMillis()) return
        val wantBubble = Prefs.bubbleEnabled(context)
        val wantSidebar = Prefs.sidebarEnabled(context)

        if (wantBubble) {
            if (docks.isEmpty()) {
                bubbleHiddenNow = false
                bubbleSize = sizePx()
                docks += Dock(second = false).also { it.add() }
                updateSecondBubble()
                updateBubbleBadge()
            }
        } else if (docks.isNotEmpty()) {
            if (menuOwnerDock != null) removeMenu(animate = false)
            docks.forEach { it.remove() }
            docks.clear()
            bubbleHiddenNow = false
        }

        if (wantSidebar) {
            if (sidebars.isEmpty()) rebuildSidebars()
        } else if (sidebars.isNotEmpty()) {
            if (menuOwnerBar != null) removeMenu(animate = false)
            sidebars.forEach { it.remove() }
            sidebars.clear()
            sidebarHiddenNow = false
        }

        if (wantBubble || wantSidebar) {
            addFullscreenDetector()
        } else {
            detector?.let { runCatching { wm.removeView(it) } }
            detector = null
            fullscreen = false
        }
        applyVisibility()
    }

    private fun rebuildSidebars() {
        if (!started || !Prefs.sidebarEnabled(context) || Prefs.snoozedUntil(context) > System.currentTimeMillis()) {
            return
        }
        if (menuOwnerBar != null) removeMenu(animate = false)
        sidebars.forEach { it.remove() }
        sidebars.clear()
        val primaryRight = Prefs.sidebarOnRight(context)
        sidebars += SidebarDock(onRight = primaryRight).also { it.add() }
        if (Prefs.sidebarBothEdges(context)) {
            sidebars += SidebarDock(onRight = !primaryRight).also { it.add() }
        }
        applyVisibility()
    }

    private fun removeWindows() {
        if (docks.isEmpty() && sidebars.isEmpty() && detector == null && closingMenus.isEmpty() && allAppsOverlay == null && sliderHud == null && previewView == null) return
        if (menu != null) removeMenu(animate = false)
        removeAllApps()
        removeSliderHud()
        removePreview(animate = false)
        closingMenus.forEach { runCatching { wm.removeView(it) } }
        closingMenus.clear()
        main.removeCallbacks(applyRunnable)
        detector?.let { runCatching { wm.removeView(it) } }
        detector = null
        docks.forEach { it.remove() }
        docks.clear()
        sidebars.forEach { it.remove() }
        sidebars.clear()
        fullscreen = false
        bubbleHiddenNow = false
        sidebarHiddenNow = false
    }

    private fun formatTime(millis: Long): String = DateFormat.getTimeFormat(context).format(Date(millis))

    private fun applyVisibility() {
        val inBubbleHiddenApp = foregroundPkg?.let { it in Prefs.hideInApps(context) } == true
        val hideBubble = (fullscreen && Prefs.hideInFullscreen(context)) || inBubbleHiddenApp
        if (hideBubble != bubbleHiddenNow) {
            bubbleHiddenNow = hideBubble
            if (hideBubble && menuOwnerDock != null) removeMenu()
            docks.forEach { it.setHidden(hideBubble) }
        }

        val inBarHiddenApp = foregroundPkg?.let { it in Prefs.sidebarHideInApps(context) } == true
        val hideBar = (fullscreen && Prefs.sidebarHideInFullscreen(context)) || inBarHiddenApp
        if (hideBar != sidebarHiddenNow) {
            sidebarHiddenNow = hideBar
            if (hideBar && menuOwnerBar != null) removeMenu()
            sidebars.forEach { it.setHidden(hideBar) }
        }
    }

    private fun overlayParams(width: Int, height: Int, extraFlags: Int) = WindowManager.LayoutParams(
        width,
        height,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            extraFlags,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    private fun resizeBubble() {
        if (docks.isEmpty()) return
        if (menuOwnerDock != null) removeMenu(animate = false)
        val oldSize = bubbleSize
        bubbleSize = sizePx()
        docks.forEach { it.resize(oldSize) }
    }

    private fun wantSecondBubble(): Boolean =
        Prefs.dualBubble(context) &&
            (!Prefs.dualBubbleWideOnly(context) || context.resources.configuration.smallestScreenWidthDp >= WIDE_SCREEN_DP)

    private fun updateSecondBubble() {
        if (docks.isEmpty()) return
        val second = docks.getOrNull(1)
        val want = wantSecondBubble()
        if (want && second == null) {
            val dock = Dock(second = true)
            docks += dock
            dock.add()
            updateBubbleBadge()
        } else if (!want && second != null) {
            if (menuOwnerDock === second) removeMenu(animate = false)
            second.remove()
            docks.remove(second)
        }
    }

    private fun showMenuForDock(owner: Dock, tapMode: Boolean = false) {
        val anchorX = (dockedX(owner.onRight) + bubbleSize / 2).toFloat()
        val bubbleCenter = owner.params.y + bubbleSize / 2f
        showMenuAt(
            anchorScreenX = anchorX,
            requestedCenterY = bubbleCenter,
            onRightEdge = owner.onRight,
            tapMode = tapMode,
            ownerDock = owner,
            ownerBar = null,
        )
    }

    private fun showMenuForBar(owner: SidebarDock, tapMode: Boolean = false) {
        val screen = screenSize()
        val anchorX = if (owner.onRight) screen.x.toFloat() else 0f
        val barCenter = owner.params.y + owner.params.height / 2f
        showMenuAt(
            anchorScreenX = anchorX,
            requestedCenterY = barCenter,
            onRightEdge = owner.onRight,
            tapMode = tapMode,
            ownerDock = null,
            ownerBar = owner,
        )
    }

    private fun showMenuAt(
        anchorScreenX: Float,
        requestedCenterY: Float,
        onRightEdge: Boolean,
        tapMode: Boolean,
        ownerDock: Dock?,
        ownerBar: SidebarDock?,
    ) {
        removeMenu(animate = false)
        removeAllApps()
        removePreview(animate = false)
        val (ringItems, extentRings, soloCount) = buildRingData()

        val showBrightness = Prefs.brightnessSlider(context)
        val showVolume = Prefs.volumeSlider(context)
        val iconDp = Prefs.dialIconDp(context)
        val ringGapDp = Prefs.dialRingGapDp(context)
        val fullHalf = RadialMenuView.halfExtentPx(
            context = context,
            ringCount = extentRings,
            soloCount = soloCount,
            hasSliders = showBrightness || showVolume,
            iconDp = iconDp,
            ringGapDp = ringGapDp,
        )
        val screen = screenSize()
        val screenH = screen.y
        val (top, bottom) = safeInsets()
        val fit = if (fullHalf > 0f) {
            minOf((screenH - top - bottom) / (2f * fullHalf), (screen.x - bubbleSize / 2f) / fullHalf)
        } else {
            1f
        }
        val scale = minOf(Prefs.dialScale(context), fit).coerceIn(MIN_DIAL_SCALE, Prefs.MAX_DIAL_SCALE)
        val half = fullHalf * scale
        val lo = top + half
        val hi = screenH - bottom - half
        val centerY = if (lo <= hi) requestedCenterY.coerceIn(lo, hi) else (top + screenH - bottom) / 2f

        if (ownerDock != null) {
            if (abs(centerY - requestedCenterY) > 1f) {
                ownerDock.restY = ownerDock.params.y
            }
            if (abs(centerY - requestedCenterY) > 1f || ownerDock.params.x != dockedX(ownerDock.onRight)) {
                ownerDock.moveBubble(dockedX(ownerDock.onRight), (centerY - bubbleSize / 2f).toInt(), animate = true)
            }
        }

        val view = RadialMenuView(
            context = context,
            anchorScreenX = anchorScreenX,
            anchorScreenY = centerY,
            onRightEdge = onRightEdge,
            ringItems = ringItems,
            badged = if (Prefs.notificationDots(context)) NotificationBadges.keys else emptySet(),
            showBrightness = showBrightness,
            showVolume = showVolume,
            volumeOnTop = Prefs.volumeOnTop(context),
            bottomInset = bottom,
            scale = scale,
            iconDp = iconDp,
            ringGapDp = ringGapDp,
        )
        val menuParams = overlayParams(
            screen.x,
            screen.y,
            if (tapMode) {
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            } else {
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            },
        )
        menuParams.x = 0
        menuParams.y = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            DialColors.of(Prefs.dialTheme(context), Prefs.bubblePalette(context)).blur &&
            wm.isCrossWindowBlurEnabled
        ) {
            menuParams.flags = menuParams.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            menuParams.blurBehindRadius = (24 * context.resources.displayMetrics.density).toInt()
        }
        menuParams.setFitInsetsTypes(0)
        menuParams.setFitInsetsSides(0)
        menuParams.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        view.onBrightnessLocked = {
            removeMenu()
            runCatching { context.startActivity(SystemControls.writeSettingsIntent(context)) }
        }
        view.onVolumeBlocked = { index -> AudioAccessActivity.hold(context, index) }
        view.onAllAppsOpen = {
            val dockOwner = menuOwnerDock
            val barOwner = menuOwnerBar
            removeMenu(animate = false)
            showAllApps(onRightEdge, centerY, dockOwner, barOwner)
        }
        if (tapMode) armTapMode(view)
        wm.addView(view, menuParams)
        menu = view
        menuOwnerDock = ownerDock
        menuOwnerBar = ownerBar
        view.show()
    }

    private fun buildRingData(): Triple<List<List<AppEntry>>, Int, Int> {
        val configs = Rings.all(context)
        val showRecentsGlobal = Prefs.showRecents(context)
        val maxRecentsSetting = Prefs.recentCount(context)

        val anySplitRing = configs.any { it.showActiveSplit } && DeviceUtils.hasShizukuPermission()
        val splitPanes = if (anySplitRing) DockService.captureSplitWindows() else emptyList()
        if (splitPanes.size >= 2) {
            Workspaces.recordRecentSplit(context, splitPanes)
        }
        val currentComboId = if (splitPanes.size >= 2) Workspaces.comboId(splitPanes) else null
        val recentSplits = if (anySplitRing) {
            Workspaces.recentSplits(context, excludeComboId = currentComboId)
        } else {
            emptyList()
        }
        val splitExcludePkgs = HashSet<String>()
        if (splitPanes.size >= 2) {
            splitPanes.forEach { splitExcludePkgs += it.packageName }
        }
        recentSplits.forEach { split ->
            split.workspace.panes.forEach { splitExcludePkgs += it.packageName }
        }

        val usedKeys = configs.flatMap { it.pinned }.toMutableSet()
        var splitsPlaced = false
        val ringItems = configs.mapIndexed { i, cfg ->
            val maxSlots = Rings.maxSlots(i)
            val pinned = cfg.pinned.mapNotNull { repo.entryFor(it) }
                .filter { !it.isFolder || it.children.isNotEmpty() }
                .take(maxSlots)
            val items = pinned.toMutableList()
            if (cfg.showActiveSplit && recentSplits.isNotEmpty() && !splitsPlaced && items.size < maxSlots) {
                val space = (maxSlots - items.size).coerceAtMost(recentSplits.size)
                recentSplits.take(space).forEach { items += repo.recentSplitEntry(it) }
                splitsPlaced = true
            }
            if (cfg.fillRecents && showRecentsGlobal && items.size < maxSlots) {
                val room = (maxSlots - items.size).coerceAtMost(maxRecentsSetting)
                val fill = repo.recents(room, excludeKeys = usedKeys + splitExcludePkgs, forRing = true)
                fill.forEach { usedKeys += it.key }
                items += fill
            }
            items.toList()
        }
        val visibleRings = ringItems.filter { it.isNotEmpty() }
        val extentRings = run {
            var count = visibleRings.size
            visibleRings.forEachIndexed { idx, list ->
                if (list.any { it.isFolder && it.children.isNotEmpty() }) {
                    count = maxOf(count, idx + 2)
                }
            }
            count
        }
        val soloCount = visibleRings.firstOrNull()?.size ?: Prefs.MAX_RECENTS
        return Triple(ringItems, extentRings, soloCount)
    }

    private fun showAllApps(
        onRightEdge: Boolean,
        centerY: Float,
        ownerDock: Dock? = null,
        ownerBar: SidebarDock? = null,
    ) {
        removeAllApps()
        val screen = screenSize()
        val (top, bottom) = safeInsets()
        val lp = AllAppsOverlay.baseLayoutParams(screen.x, screen.y)
        runCatching {
            val overlay = AllAppsOverlay(
                context = context,
                allApps = repo.launchableApps(),
                onRightEdge = onRightEdge,
                anchorScreenY = centerY,
                topInset = top,
                bottomInset = bottom,
                onPick = { app ->
                    removeAllApps()
                    launch(app)
                },
                onDismiss = { removeAllApps() },
                onRequestFocus = { focusable ->
                    val view = allAppsOverlay ?: return@AllAppsOverlay
                    val p = view.layoutParams as? WindowManager.LayoutParams ?: return@AllAppsOverlay
                    p.flags = if (focusable) {
                        p.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                    } else {
                        p.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    }
                    runCatching { wm.updateViewLayout(view, p) }
                },
            )
            wm.addView(overlay, lp)
            overlay
        }.onSuccess { overlay ->
            allAppsOverlay = overlay
            allAppsOwnerDock = ownerDock
            allAppsOwnerBar = ownerBar
        }
    }

    private fun removeAllApps() {
        val view = allAppsOverlay
        allAppsOverlay = null
        allAppsOwnerDock = null
        allAppsOwnerBar = null
        if (view != null) {
            view.cancelFinger()
            runCatching { wm.removeView(view) }
        }
    }

    private fun updatePreviewScale(
        requestedScale: Float,
        requestedIconDp: Float = Prefs.dialIconDp(context),
        requestedRingGapDp: Float = Prefs.dialRingGapDp(context),
    ) {
        main.removeCallbacks(endPreviewRunnable)
        val screen = screenSize()
        val (top, bottom) = safeInsets()
        val existing = previewView
        if (existing != null && existing.isAttachedToWindow) {
            val fullHalf = RadialMenuView.halfExtentPx(
                context = context,
                ringCount = previewExtentRings,
                soloCount = previewSoloCount,
                hasSliders = previewHasSliders,
                iconDp = requestedIconDp,
                ringGapDp = requestedRingGapDp,
            )
            previewFullHalf = fullHalf
            val fit = if (fullHalf > 0f) {
                minOf((screen.y - top - bottom) / (2f * fullHalf), (screen.x - bubbleSize / 2f) / fullHalf)
            } else {
                1f
            }
            val scale = minOf(requestedScale, fit).coerceIn(MIN_DIAL_SCALE, Prefs.MAX_DIAL_SCALE)
            val half = fullHalf * scale
            val lo = top + half
            val hi = screen.y - bottom - half
            val centerY = if (lo <= hi) previewRequestedY.coerceIn(lo, hi) else (top + screen.y - bottom) / 2f
            existing.setGeometry(scale, requestedIconDp, requestedRingGapDp, centerY)
            return
        }
        removeMenu(animate = false)
        removeAllApps()
        val onRight = Prefs.bubbleOnRight(context)
        val anchorX = if (onRight) screen.x.toFloat() - (bubbleSize / 2f) else (bubbleSize / 2f)
        val requestedY = screen.y / 2f
        val (ringItems, extentRings, soloCount) = buildRingData()
        val showBrightness = Prefs.brightnessSlider(context)
        val showVolume = Prefs.volumeSlider(context)
        val hasSliders = showBrightness || showVolume
        val fullHalf = RadialMenuView.halfExtentPx(
            context = context,
            ringCount = extentRings,
            soloCount = soloCount,
            hasSliders = hasSliders,
            iconDp = requestedIconDp,
            ringGapDp = requestedRingGapDp,
        )
        val fit = if (fullHalf > 0f) {
            minOf((screen.y - top - bottom) / (2f * fullHalf), (screen.x - bubbleSize / 2f) / fullHalf)
        } else {
            1f
        }
        val scale = minOf(requestedScale, fit).coerceIn(MIN_DIAL_SCALE, Prefs.MAX_DIAL_SCALE)
        val half = fullHalf * scale
        val lo = top + half
        val hi = screen.y - bottom - half
        val centerY = if (lo <= hi) requestedY.coerceIn(lo, hi) else (top + screen.y - bottom) / 2f

        val view = RadialMenuView(
            context = context,
            anchorScreenX = anchorX,
            anchorScreenY = centerY,
            onRightEdge = onRight,
            ringItems = ringItems,
            badged = emptySet(),
            showBrightness = showBrightness,
            showVolume = showVolume,
            volumeOnTop = Prefs.volumeOnTop(context),
            bottomInset = bottom,
            scale = scale,
            iconDp = requestedIconDp,
            ringGapDp = requestedRingGapDp,
        )
        val params = overlayParams(
            screen.x,
            screen.y,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        ).apply {
            x = 0
            y = 0
            setFitInsetsTypes(0)
            setFitInsetsSides(0)
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        runCatching { wm.addView(view, params) }.onSuccess {
            previewView = view
            previewFullHalf = fullHalf
            previewExtentRings = extentRings
            previewSoloCount = soloCount
            previewHasSliders = hasSliders
            previewRequestedY = requestedY
            view.showInstant()
        }
    }

    private fun scheduleEndPreview() {
        main.removeCallbacks(endPreviewRunnable)
        main.postDelayed(endPreviewRunnable, 650L)
    }

    private fun removePreview(animate: Boolean = true) {
        main.removeCallbacks(endPreviewRunnable)
        val view = previewView ?: return
        previewView = null
        if (animate && view.isAttachedToWindow) {
            closingMenus += view
            view.dismiss {
                if (closingMenus.remove(view)) runCatching { wm.removeView(view) }
            }
        } else {
            runCatching { wm.removeView(view) }
        }
    }

    private val closingMenus = mutableSetOf<RadialMenuView>()

    private fun removeMenu(animate: Boolean = true) {
        val view = menu
        val owner = menuOwnerDock
        menu = null
        menuOwnerDock = null
        menuOwnerBar = null
        AudioAccessActivity.release()
        if (!animate) {
            closingMenus.forEach { runCatching { wm.removeView(it) } }
            closingMenus.clear()
        }
        if (view != null) {
            if (animate && view.isAttachedToWindow) {
                (view.layoutParams as? WindowManager.LayoutParams)?.let { lp ->
                    lp.flags = (lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) and
                        WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                    runCatching { wm.updateViewLayout(view, lp) }
                }
                closingMenus += view
                view.dismiss {
                    if (closingMenus.remove(view)) runCatching { wm.removeView(view) }
                }
            } else {
                runCatching { wm.removeView(view) }
            }
        }
        owner?.restY?.let { y ->
            owner.restY = null
            owner.moveBubble(owner.params.x, y, animate = true)
        }
        docks.forEach { it.scheduleTuck() }
    }

    private fun safeInsets(): Pair<Int, Int> {
        val insets = wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
        )
        return insets.top to insets.bottom
    }

    private fun dockedX(right: Boolean) = if (right) screenSize().x - bubbleSize else 0

    private fun restX(right: Boolean): Int {
        if (!Prefs.tuckBubble(context)) return dockedX(right)
        val hidden = (bubbleSize * TUCK_FRACTION).toInt()
        return if (right) dockedX(right) + hidden else -hidden
    }

    private fun applySideSetting() {
        if (menuOwnerDock != null) return
        docks.forEach { it.applySide() }
    }

    private fun applyTuckSetting() {
        docks.forEach { it.applyTuck() }
    }

    private fun screenSize(): Point {
        val b = wm.currentWindowMetrics.bounds
        return Point(b.width(), b.height())
    }

    private fun launch(app: AppEntry) {
        if (repo.launch(app)) {
            Prefs.addSwitch(context)
        }
    }

    private fun performAction(action: TapAction, appKey: String?, openDial: () -> Unit) {
        when (action) {
            TapAction.PREVIOUS_APP -> repo.recents(1).firstOrNull()?.let { launch(it) }
            TapAction.SECOND_APP -> repo.recents(2).getOrNull(1)?.let { launch(it) }
            TapAction.OPEN_MENU -> openDial()
            TapAction.OPEN_APP -> appKey?.let(repo::entryFor)?.let { launch(it) }
            TapAction.NOTHING -> Unit
        }
    }

    private fun keepOpenForTap(view: RadialMenuView) {
        armTapMode(view)
        (view.layoutParams as? WindowManager.LayoutParams)?.let { lp ->
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            runCatching { wm.updateViewLayout(view, lp) }
        }
    }

    private fun armTapMode(view: RadialMenuView) {
        view.onPick = { app ->
            removeMenu()
            app?.let { launch(it) }
        }
        view.onSnoozePick = { choice ->
            removeMenu()
            snooze(choice)
        }
    }

    private fun handleMenuRelease(menuView: RadialMenuView?, rawX: Float, rawY: Float) {
        menuView?.updateFinger(rawX, rawY)
        menuView?.snoozeChoice?.let { choice ->
            removeMenu()
            snooze(choice)
            return
        }
        if (menuView != null && menuView.onSnoozeButton) {
            keepOpenForTap(menuView)
            return
        }
        if (menuView?.endSlider() == true) {
            removeMenu()
            return
        }
        val target = menuView?.selected
        if (menuView != null && target != null && target.isFolder) {
            menuView.openSelectedFolder()
            keepOpenForTap(menuView)
            return
        }
        removeMenu()
        if (target?.action == QuickAction.ALL_APPS) return
        target?.let { launch(it) }
    }

    // --- Edge Slider HUD ------------------------------------------------------------------

    private fun computeSliderHudPosition(owner: SidebarDock): Pair<Int, Int> {
        val density = context.resources.displayMetrics.density
        val screen = screenSize()
        val (top, bottom) = safeInsets()
        val barOffsetPx = ((Prefs.sidebarThicknessDp(context) + 14) * density).toInt()
        val estHalfHeightPx = (20f * density).toInt()
        val rawCenterY = (owner.params.y + owner.params.height / 2) - estHalfHeightPx
        val minY = top + (12f * density).toInt()
        val maxY = (screen.y - bottom - (52f * density).toInt()).coerceAtLeast(minY)
        return barOffsetPx to rawCenterY.coerceIn(minY, maxY)
    }

    private fun prewarmSliderHud(owner: SidebarDock) {
        if (Prefs.sidebarSlideAction(context) == SidebarSlideAction.OFF) return
        if (sliderHud != null && sliderHudOnRight == owner.onRight) return
        if (sliderHud != null) removeSliderHud()
        val (offsetPx, clampedY) = computeSliderHudPosition(owner)
        val hud = runCatching { EdgeSliderHud(context) }.getOrNull() ?: return
        hud.visibility = View.INVISIBLE
        hud.alpha = 1f
        hud.translationX = 0f
        hud.scaleX = 1f
        hud.scaleY = 1f
        val lp = EdgeSliderHud.layoutParams(owner.onRight, clampedY, offsetPx)
        val added = runCatching { wm.addView(hud, lp) }.isSuccess
        if (!added) return
        sliderHud = hud
        sliderHudOwner = owner
        sliderHudOnRight = owner.onRight
        sliderHudVisible = false
        sliderHudDrawn = false
    }

    private fun scheduleMarkHudDrawn(hud: EdgeSliderHud) {
        main.removeCallbacks(markHudDrawnRunnable)
        hud.postOnAnimation {
            if (sliderHud === hud && sliderHudVisible) {
                hud.postOnAnimation {
                    if (sliderHud === hud && sliderHudVisible) {
                        sliderHudDrawn = true
                    }
                }
            }
        }
        // Fallback in case choreographer callback is delayed while overlay initializes.
        main.postDelayed(markHudDrawnRunnable, 80L)
    }

    private fun showOrUpdateSliderHud(
        owner: SidebarDock,
        iconRes: Int,
        fraction: Float?,
        text: String,
    ) {
        val barOffsetPx = sliderHudOffsetPx
        val clampedY = sliderHudClampedY

        main.removeCallbacks(hideSliderHudRunnable)
        sliderHudOwner = owner

        val existing = sliderHud
        if (existing != null && sliderHudOnRight == owner.onRight) {
            existing.update(iconRes, fraction, text)
            val lp = existing.layoutParams as? WindowManager.LayoutParams
            if (lp != null && (lp.x != barOffsetPx || lp.y != clampedY)) {
                lp.x = barOffsetPx
                lp.y = clampedY
                runCatching { wm.updateViewLayout(existing, lp) }
            }
            if (!sliderHudVisible) {
                sliderHudVisible = true
                sliderHudDrawn = false
                existing.animate().cancel()
                existing.refreshTheme()
                existing.alpha = 1f
                existing.translationX = 0f
                existing.scaleX = 1f
                existing.scaleY = 1f
                existing.visibility = View.VISIBLE
                existing.invalidate()
                scheduleMarkHudDrawn(existing)
            }
            return
        }

        if (existing != null) removeSliderHud()
        val hud = runCatching { EdgeSliderHud(context) }.getOrNull() ?: return
        hud.update(iconRes, fraction, text)
        hud.alpha = 1f
        hud.translationX = 0f
        hud.scaleX = 1f
        hud.scaleY = 1f
        hud.visibility = View.VISIBLE
        val lp = EdgeSliderHud.layoutParams(owner.onRight, clampedY, barOffsetPx)
        val added = runCatching { wm.addView(hud, lp) }.isSuccess
        if (!added) return
        sliderHud = hud
        sliderHudOwner = owner
        sliderHudOnRight = owner.onRight
        sliderHudVisible = true
        sliderHudDrawn = false
        scheduleMarkHudDrawn(hud)
    }

    private fun scheduleHideSliderHud() {
        main.removeCallbacks(hideSliderHudRunnable)
        main.removeCallbacks(markHudDrawnRunnable)
        if (sliderHud != null) {
            main.postDelayed(hideSliderHudRunnable, 600L)
        }
    }

    private fun fadeOutSliderHud() {
        val hud = sliderHud ?: return
        val density = context.resources.displayMetrics.density
        val slideOffsetPx = (if (sliderHudOnRight) 6f else -6f) * density
        sliderHudVisible = false
        sliderHudDrawn = false
        main.removeCallbacks(markHudDrawnRunnable)
        hud.animate().cancel()
        hud.animate()
            .alpha(0f)
            .translationX(slideOffsetPx)
            .scaleX(0.96f)
            .scaleY(0.96f)
            .setDuration(140L)
            .withEndAction {
                if (sliderHud === hud && !sliderHudVisible) {
                    hud.visibility = View.INVISIBLE
                    hud.alpha = 1f
                    hud.translationX = 0f
                    hud.scaleX = 1f
                    hud.scaleY = 1f
                }
            }
            .start()
    }

    private fun removeSliderHud() {
        main.removeCallbacks(hideSliderHudRunnable)
        main.removeCallbacks(markHudDrawnRunnable)
        val hud = sliderHud
        sliderHud = null
        sliderHudOwner = null
        sliderHudVisible = false
        sliderHudDrawn = false
        if (hud != null) {
            hud.animate().cancel()
            runCatching { wm.removeView(hud) }
        }
    }

    // --- Fixed Side Bar Handle ------------------------------------------------------------

    private inner class SidebarDock(val onRight: Boolean) : SidebarHandleView.Listener {
        private val ctx: Context get() = this@RadialHost.context
        var view: SidebarHandleView? = null
        lateinit var params: WindowManager.LayoutParams

        private fun computeParams(): WindowManager.LayoutParams {
            val density = ctx.resources.displayMetrics.density
            val thicknessDp = Prefs.sidebarThicknessDp(ctx)
            val grabDp = Prefs.sidebarGrabPaddingDp(ctx)
            val heightDp = Prefs.sidebarHeightDp(ctx)
            val widthPx = ((thicknessDp + grabDp) * density).toInt().coerceAtLeast(1)
            val heightPx = (heightDp * density).toInt().coerceAtLeast(1)
            val screen = screenSize()
            val (top, bottom) = safeInsets()
            val available = (screen.y - top - bottom - heightPx).coerceAtLeast(0)
            val pct = Prefs.sidebarOffsetPct(ctx, isLandscape = screen.x > screen.y) / 100f
            val y = top + (available * pct).toInt()
            return overlayParams(widthPx, heightPx, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL).apply {
                // Anchor to END/START with x=0 so WindowManager keeps the bar flush to the edge across rotations.
                gravity = Gravity.TOP or if (onRight) Gravity.END else Gravity.START
                this.x = 0
                this.y = y
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    fitInsetsTypes = 0
                    fitInsetsSides = 0
                }
                if (sidebarHiddenNow) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
        }

        fun add() {
            params = computeParams()
            val v = SidebarHandleView(ctx, onRight, this)
            view = v
            runCatching { wm.addView(v, params) }
            if (sidebarHiddenNow) v.setHidden(true)
            prewarmSliderHud(this)
        }

        fun updateLayout() {
            val v = view ?: return
            params = computeParams()
            runCatching { wm.updateViewLayout(v, params) }
            v.refreshStyle()
        }

        fun remove() {
            if (sliderHudOwner === this) removeSliderHud()
            view?.let { runCatching { wm.removeView(it) } }
            view = null
        }

        fun setHidden(hide: Boolean) {
            val v = view ?: return
            if (hide && sliderHudOwner === this) removeSliderHud()
            params.flags = if (hide) {
                params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            } else {
                params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            }
            runCatching { wm.updateViewLayout(v, params) }
            v.setHidden(hide)
        }

        override fun onTap() =
            performAction(Prefs.sidebarTapAction(ctx), Prefs.sidebarTapApp(ctx)) { showMenuForBar(this, tapMode = true) }

        override fun onDoubleTap() =
            performAction(Prefs.sidebarDoubleTapAction(ctx), Prefs.sidebarDoubleTapApp(ctx)) { showMenuForBar(this, tapMode = true) }

        override fun onMenuOpen(rawX: Float, rawY: Float) = showMenuForBar(this)

        override fun onMenuMove(rawX: Float, rawY: Float) {
            if (allAppsOwnerBar === this) {
                if (allAppsOverlay?.updateFinger(rawX, rawY) == true) view?.tick()
                return
            }
            if (menuOwnerBar !== this) return
            if (menu?.updateFinger(rawX, rawY) == true) view?.tick()
        }

        override fun onMenuRelease(rawX: Float, rawY: Float) {
            if (allAppsOwnerBar === this) {
                val overlay = allAppsOverlay
                allAppsOwnerBar = null
                val picked = overlay?.finishFinger(rawX, rawY)
                if (picked != null) {
                    removeAllApps()
                    launch(picked)
                }
                return
            }
            if (menuOwnerBar !== this) return
            handleMenuRelease(menu, rawX, rawY)
        }

        override fun onMenuCancel() {
            if (allAppsOwnerBar === this) {
                removeAllApps()
                return
            }
            if (menuOwnerBar === this) removeMenu()
        }

        override fun onSlideStart(rawY: Float): Boolean {
            val action = Prefs.sidebarSlideAction(ctx)
            if (action == SidebarSlideAction.OFF) return false
            slideAction = action
            val (offsetPx, clampedY) = computeSliderHudPosition(this)
            sliderHudOffsetPx = offsetPx
            sliderHudClampedY = clampedY
            val density = ctx.resources.displayMetrics.density
            slideDragRangePx = if (action == SidebarSlideAction.MUSIC_SCRUB) {
                (params.height * 1.15f).coerceAtLeast(160f * density)
            } else {
                (params.height * 1.55f).coerceAtLeast(220f * density)
            }
            slideMediaSession = null
            when (action) {
                SidebarSlideAction.OFF -> return false
                SidebarSlideAction.VOLUME -> {
                    slideStartValue = SystemControls.volume(ctx)
                    slideLastStep = SystemControls.volumeIndex(ctx, slideStartValue)
                    val icon = if (slideStartValue <= 0f) R.drawable.ic_slider_volume_off else R.drawable.ic_slider_volume
                    showOrUpdateSliderHud(this, icon, slideStartValue, "${(slideStartValue * 100f).toInt()}%")
                }
                SidebarSlideAction.BRIGHTNESS -> {
                    if (!SystemControls.canWriteBrightness(ctx)) {
                        slideStartValue = 0f
                        slideLastStep = 0
                        showOrUpdateSliderHud(
                            this,
                            R.drawable.ic_slider_brightness,
                            null,
                            ctx.getString(R.string.sidebar_slide_need_brightness),
                        )
                    } else {
                        slideStartValue = SystemControls.brightness(ctx)
                        slideLastStep = (slideStartValue * 20f).toInt()
                        showOrUpdateSliderHud(
                            this,
                            R.drawable.ic_slider_brightness,
                            slideStartValue,
                            "${(slideStartValue * 100f).toInt()}%",
                        )
                    }
                }
                SidebarSlideAction.MUSIC_SCRUB -> {
                    if (!NotificationBadges.hasAccess(ctx)) {
                        slideMediaSession = null
                        showOrUpdateSliderHud(
                            this,
                            R.drawable.ic_action_play_pause,
                            null,
                            ctx.getString(R.string.sidebar_slide_need_notifications),
                        )
                    } else {
                        val snap = MediaScrub.activeSession(ctx)
                        slideMediaSession = snap
                        slideTargetMs = snap?.positionMs ?: 0L
                        slideLastStep = ((snap?.positionMs ?: 0L) / 1000L).toInt()
                        if (snap == null) {
                            showOrUpdateSliderHud(
                                this,
                                R.drawable.ic_action_play_pause,
                                null,
                                ctx.getString(R.string.sidebar_slide_no_media),
                            )
                        } else {
                            val frac = snap.positionMs.toFloat() / snap.durationMs.toFloat()
                            val text = "${MediaScrub.formatTime(snap.positionMs)} / ${MediaScrub.formatTime(snap.durationMs)} (+0s)"
                            showOrUpdateSliderHud(this, R.drawable.ic_action_play_pause, frac, text)
                        }
                    }
                }
            }
            slideWaitingAnchor = true
            return true
        }

        override fun onSlideMove(rawY: Float, deltaY: Float) {
            if (!sliderHudDrawn) return
            if (slideWaitingAnchor) {
                slideWaitingAnchor = false
                slideAnchorRawY = rawY
                return
            }
            val rel = -(rawY - slideAnchorRawY) / slideDragRangePx
            when (slideAction) {
                SidebarSlideAction.OFF -> Unit
                SidebarSlideAction.VOLUME -> {
                    val v = (slideStartValue + rel).coerceIn(0f, 1f)
                    val idx = SystemControls.volumeIndex(ctx, v)
                    val icon = if (v <= 0f) R.drawable.ic_slider_volume_off else R.drawable.ic_slider_volume
                    showOrUpdateSliderHud(this, icon, v, "${(v * 100f).toInt()}%")
                    if (idx != slideLastStep) {
                        slideLastStep = idx
                        if (!SystemControls.setVolumeIndex(ctx, idx)) {
                            AudioAccessActivity.hold(ctx, idx)
                        }
                        view?.tick()
                    }
                }
                SidebarSlideAction.BRIGHTNESS -> {
                    if (!SystemControls.canWriteBrightness(ctx)) {
                        showOrUpdateSliderHud(
                            this,
                            R.drawable.ic_slider_brightness,
                            null,
                            ctx.getString(R.string.sidebar_slide_need_brightness),
                        )
                        return
                    }
                    val v = (slideStartValue + rel).coerceIn(0f, 1f)
                    val lvl = SystemControls.brightnessLevel(v)
                    showOrUpdateSliderHud(this, R.drawable.ic_slider_brightness, v, "${(v * 100f).toInt()}%")
                    SystemControls.setBrightnessLevel(ctx, lvl)
                    val step = (v * 20f).toInt()
                    if (step != slideLastStep) {
                        slideLastStep = step
                        view?.tick()
                    }
                }
                SidebarSlideAction.MUSIC_SCRUB -> {
                    if (!NotificationBadges.hasAccess(ctx)) {
                        showOrUpdateSliderHud(
                            this,
                            R.drawable.ic_action_play_pause,
                            null,
                            ctx.getString(R.string.sidebar_slide_need_notifications),
                        )
                        return
                    }
                    val snap = slideMediaSession
                    if (snap == null) {
                        showOrUpdateSliderHud(
                            this,
                            R.drawable.ic_action_play_pause,
                            null,
                            ctx.getString(R.string.sidebar_slide_no_media),
                        )
                        return
                    }
                    val rangeMs = Prefs.sidebarSeekSeconds(ctx) * 1000L
                    val deltaMs = (rel * rangeMs).toLong()
                    val target = (snap.positionMs + deltaMs).coerceIn(0L, snap.durationMs)
                    slideTargetMs = target
                    val sec = (target / 1000L).toInt()
                    if (sec != slideLastStep) {
                        slideLastStep = sec
                        view?.tick()
                    }
                    val diffSec = ((target - snap.positionMs) / 1000L).toInt()
                    val sign = if (diffSec >= 0) "+" else ""
                    val frac = target.toFloat() / snap.durationMs.toFloat()
                    val text = "${MediaScrub.formatTime(target)} / ${MediaScrub.formatTime(snap.durationMs)} ($sign${diffSec}s)"
                    showOrUpdateSliderHud(this, R.drawable.ic_action_play_pause, frac, text)
                }
            }
        }

        override fun onSlideEnd() {
            when (slideAction) {
                SidebarSlideAction.MUSIC_SCRUB -> {
                    val snap = slideMediaSession
                    if (snap != null && ((slideTargetMs - snap.positionMs) / 1000L).toInt() != 0) {
                        snap.controller.transportControls.seekTo(slideTargetMs)
                    }
                }
                SidebarSlideAction.VOLUME -> {
                    AudioAccessActivity.release()
                }
                else -> Unit
            }
            slideMediaSession = null
            slideAction = SidebarSlideAction.OFF
            slideWaitingAnchor = false
            scheduleHideSliderHud()
        }
    }

    // --- Draggable Floating Bubble --------------------------------------------------------

    private inner class Dock(val second: Boolean) : BubbleView.Listener {
        private val ctx: Context get() = this@RadialHost.context
        var view: BubbleView? = null
        lateinit var params: WindowManager.LayoutParams
        var onRight = true
        private var snapAnimator: ValueAnimator? = null
        var restY: Int? = null
        var touching = false
        private val tuckRunnable = Runnable { tuckNow() }

        private fun savedRight(): Boolean = Prefs.bubbleOnRight(ctx) != second

        private fun savedY(): Int {
            val defaultY = (screenSize().y * 0.4f).toInt()
            return if (second) Prefs.secondBubbleY(ctx, defaultY) else Prefs.bubbleY(ctx, defaultY)
        }

        private fun saveY(y: Int) {
            if (second) Prefs.saveSecondBubbleY(ctx, y) else Prefs.saveBubble(ctx, onRight, y)
        }

        fun add() {
            onRight = savedRight()
            params = overlayParams(bubbleSize, bubbleSize, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
            setNoLimits(Prefs.tuckBubble(ctx))
            if (bubbleHiddenNow) params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            snapTo(onRight, savedY(), animate = false)
            val v = BubbleView(ctx, this)
            view = v
            wm.addView(v, params)
            if (bubbleHiddenNow) v.setHidden(true)
        }

        fun remove() {
            snapAnimator?.cancel()
            main.removeCallbacks(tuckRunnable)
            restY = null
            touching = false
            view?.let { runCatching { wm.removeView(it) } }
            view = null
        }

        fun resize(oldSize: Int) {
            val v = view ?: return
            params.width = bubbleSize
            params.height = bubbleSize
            runCatching { wm.updateViewLayout(v, params) }
            saveY(savedY() + (oldSize - bubbleSize) / 2)
            snapTo(onRight, savedY(), animate = false)
        }

        fun setHidden(hide: Boolean) {
            val v = view ?: return
            params.flags = if (hide) {
                params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            } else {
                params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            }
            runCatching { wm.updateViewLayout(v, params) }
            v.setHidden(hide)
        }

        fun redock() = snapTo(onRight, savedY(), animate = false)

        fun moveBubble(targetX: Int, targetY: Int, animate: Boolean) {
            snapAnimator?.cancel()
            if (!animate) {
                params.x = targetX
                params.y = targetY
                view?.let { runCatching { wm.updateViewLayout(it, params) } }
                return
            }
            val startX = params.x
            val startY = params.y
            snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 200
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    val f = it.animatedValue as Float
                    params.x = (startX + (targetX - startX) * f).toInt()
                    params.y = (startY + (targetY - startY) * f).toInt()
                    view?.let { b -> if (b.isAttachedToWindow) wm.updateViewLayout(b, params) }
                }
                start()
            }
        }

        fun snapTo(right: Boolean, y: Int, animate: Boolean, save: Boolean = false) {
            val screen = screenSize()
            val (top, bottom) = safeInsets()
            onRight = right
            val maxY = (screen.y - bottom - bubbleSize).coerceAtLeast(top)
            val targetY = y.coerceIn(top, maxY)
            if (save) saveY(targetY)
            if (animate) {
                moveBubble(dockedX(right), targetY, animate = true)
                scheduleTuck()
            } else {
                main.removeCallbacks(tuckRunnable)
                moveBubble(restX(right), targetY, animate = false)
            }
        }

        private fun setNoLimits(on: Boolean) {
            val flag = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            params.flags = if (on) params.flags or flag else params.flags and flag.inv()
        }

        fun scheduleTuck() {
            main.removeCallbacks(tuckRunnable)
            if (Prefs.tuckBubble(ctx)) main.postDelayed(tuckRunnable, TUCK_DELAY_MS)
        }

        private fun tuckNow() {
            if (touching || menu != null || restY != null || view == null) return
            val target = restX(onRight)
            if (params.x != target) moveBubble(target, params.y, animate = true)
        }

        fun applySide() {
            if (view == null || touching) return
            val right = savedRight()
            if (right != onRight) snapTo(right, params.y, animate = true)
        }

        fun applyTuck() {
            val v = view ?: return
            val on = Prefs.tuckBubble(ctx)
            main.removeCallbacks(tuckRunnable)
            if (on) {
                setNoLimits(true)
                runCatching { wm.updateViewLayout(v, params) }
                scheduleTuck()
            } else if (menu == null && !touching) {
                moveBubble(dockedX(onRight), params.y, animate = false)
                setNoLimits(false)
                runCatching { wm.updateViewLayout(v, params) }
            } else {
                setNoLimits(false)
            }
        }

        override fun onTap() =
            performAction(Prefs.tapAction(ctx), Prefs.tapApp(ctx)) { showMenuForDock(this, tapMode = true) }

        override fun onDoubleTap() =
            performAction(Prefs.doubleTapAction(ctx), Prefs.doubleTapApp(ctx)) { showMenuForDock(this, tapMode = true) }

        override fun onTouchStart() {
            touching = true
            main.removeCallbacks(tuckRunnable)
            val out = dockedX(onRight)
            if (Prefs.tuckBubble(ctx) && menu == null && params.x != out) {
                moveBubble(out, params.y, animate = true)
            }
        }

        override fun onTouchEnd() {
            touching = false
            scheduleTuck()
        }

        override fun onDragMove(rawX: Float, rawY: Float) {
            snapAnimator?.cancel()
            params.x = (rawX - bubbleSize / 2f).toInt()
            params.y = (rawY - bubbleSize / 2f).toInt()
            view?.let { wm.updateViewLayout(it, params) }
        }

        override fun onDragEnd(rawX: Float, rawY: Float) {
            val right = rawX > screenSize().x / 2f
            snapTo(right = right, y = params.y, animate = true, save = true)
            if (second && Prefs.bubbleOnRight(ctx) == right) Prefs.setBubbleOnRight(ctx, !right)
        }

        override fun onMenuOpen(rawX: Float, rawY: Float) = showMenuForDock(this)

        override fun onMenuMove(rawX: Float, rawY: Float) {
            if (allAppsOwnerDock === this) {
                if (allAppsOverlay?.updateFinger(rawX, rawY) == true) view?.tick()
                return
            }
            if (menuOwnerDock !== this) return
            if (menu?.updateFinger(rawX, rawY) == true) view?.tick()
        }

        override fun onMenuRelease(rawX: Float, rawY: Float) {
            if (allAppsOwnerDock === this) {
                val overlay = allAppsOverlay
                allAppsOwnerDock = null
                val picked = overlay?.finishFinger(rawX, rawY)
                if (picked != null) {
                    removeAllApps()
                    launch(picked)
                }
                return
            }
            if (menuOwnerDock !== this) return
            handleMenuRelease(menu, rawX, rawY)
        }

        override fun onMenuCancel() {
            if (allAppsOwnerDock === this) {
                removeAllApps()
                return
            }
            if (menuOwnerDock === this) removeMenu()
        }
    }

    companion object {
        private const val APP_WATCH_MS = 1000L
        private const val TUCK_FRACTION = 0.5f
        private const val MIN_DIAL_SCALE = 0.38f
        private const val TUCK_DELAY_MS = 1500L
        private const val WIDE_SCREEN_DP = 600

        @Volatile
        private var instance: RadialHost? = null

        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running

        fun isHostReady(): Boolean = instance != null

        fun start(context: Context, wake: Boolean = false): Boolean {
            if (wake) Prefs.clearSnooze(context)
            Prefs.setEnabled(context, true)
            val host = instance ?: return false
            host.startInternal()
            host.syncTriggers()
            return true
        }

        fun stop(context: Context) {
            Prefs.setEnabled(context, false)
            Prefs.clearSnooze(context)
            instance?.stopInternal()
        }

        fun previewScale(scale: Float) {
            val host = instance ?: return
            host.main.post { host.updatePreviewScale(scale) }
        }

        fun previewOpacity(opacity: Float) {
            val host = instance ?: return
            host.main.post {
                host.updatePreviewScale(Prefs.dialScale(host.context))
                host.previewView?.setOpacity(opacity)
            }
        }

        fun previewIconSize(iconDp: Float) {
            val host = instance ?: return
            host.main.post {
                host.updatePreviewScale(
                    requestedScale = Prefs.dialScale(host.context),
                    requestedIconDp = iconDp,
                    requestedRingGapDp = Prefs.dialRingGapDp(host.context),
                )
            }
        }

        fun previewRingGap(ringGapDp: Float) {
            val host = instance ?: return
            host.main.post {
                host.updatePreviewScale(
                    requestedScale = Prefs.dialScale(host.context),
                    requestedIconDp = Prefs.dialIconDp(host.context),
                    requestedRingGapDp = ringGapDp,
                )
            }
        }

        fun endPreview(immediate: Boolean = false) {
            val host = instance ?: return
            host.main.post {
                if (immediate) host.removePreview(animate = false) else host.scheduleEndPreview()
            }
        }

        fun reloadAfterRestore() {
            val host = instance ?: return
            host.main.post {
                host.stopInternal()
                if (Prefs.enabled(host.context) && Prefs.serviceActive(host.context)) {
                    host.startInternal()
                    host.syncTriggers()
                }
            }
        }
    }
}
