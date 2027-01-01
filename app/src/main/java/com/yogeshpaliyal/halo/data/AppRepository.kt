package com.yogeshpaliyal.halo.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.ActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * One item that can sit in the menu: a launchable app in one profile, a [QuickAction], a
 * folder, or a user-made [Shortcut] (a link or another app's shortcut).
 * The same package can exist twice (personal + work), so items are identified by [key].
 */
data class AppEntry(
    val key: String,
    val packageName: String,
    val label: String,
    /** Loads the icon on first use; app lists fetch hundreds of labels but only show a few icons. */
    val iconLoader: () -> Drawable,
    /** Null for quick actions. */
    val component: ComponentName?,
    val user: UserHandle?,
    /** True for work-profile apps. */
    val isWork: Boolean,
    /** False while the work profile is paused. Opening it then shows the system "Unpause?" prompt. */
    val available: Boolean,
    /** Set for quick actions (flashlight, volume, play/pause) instead of an app. */
    val action: QuickAction? = null,
    /** The apps inside, when this is a folder. */
    val children: List<AppEntry> = emptyList(),
) {
    val isFolder: Boolean get() = Folders.isFolderKey(key)
    val isShortcut: Boolean get() = Shortcuts.isShortcutKey(key)
    val isWorkspace: Boolean get() = Workspaces.isWorkspaceKey(key)
    val isActiveSplit: Boolean get() = Workspaces.isActiveSplitKey(key)

    /** A real app: not a quick action, folder, shortcut, workspace, or active split tile. */
    val isApp: Boolean get() = action == null && !isFolder && !isShortcut && !isWorkspace && !isActiveSplit

    val icon: Drawable by lazy { iconLoader() }
}

/**
 * Lists and opens apps across the user's profiles (personal + work) through [LauncherApps].
 *
 * Private space is a hidden profile: Android only reveals it to the default home app, so it
 * never shows up here.
 */
class AppRepository(context: Context) {

    private val context = context.applicationContext
    private val launcherApps = this.context.getSystemService(LauncherApps::class.java)
    private val userManager = this.context.getSystemService(UserManager::class.java)
    private val me = Process.myUserHandle()
    // Shared by background loaders, so it must be thread-safe.
    private val iconCache = ConcurrentHashMap<String, Drawable>()

    /**
     * Favourites key format: a bare package name for the personal profile (the format older
     * versions stored, so existing favourites keep working) and "package@serial" for others.
     */
    fun keyFor(pkg: String, user: UserHandle): String =
        if (user == me) pkg else "$pkg@${userManager.getSerialNumberForUser(user)}"

    /** Every app in the app drawer of every visible profile, Halo included, sorted by name. */
    fun launchableApps(): List<AppEntry> =
        launcherApps.profiles.flatMap { user ->
            runCatching { launcherApps.getActivityList(null, user) }.getOrDefault(emptyList())
                .distinctBy { it.componentName.packageName }
                .map { toEntry(it, user) }
        }.sortedWith(compareBy({ it.label.lowercase() }, { it.isWork }))

    /** Quick actions offered in the favourites picker, before the apps. */
    fun quickActions(): List<AppEntry> = QuickAction.entries.mapNotNull { actionEntry(it) }

    /** Links and app shortcuts the user added, oldest first. */
    fun shortcuts(): List<AppEntry> = Shortcuts.all(context).map(::shortcutEntry)

    /** Saved multi-app window layouts, oldest first. */
    fun workspaces(): List<AppEntry> = Workspaces.all(context).map(::workspaceEntry)

    /** Builds a combined preview tile for a remembered recent split-screen / multi-window combo. */
    fun recentSplitEntry(split: RecentSplit): AppEntry {
        val ws = split.workspace
        return AppEntry(
            key = Workspaces.ACTIVE_PREFIX + split.id,
            packageName = "",
            label = ws.name,
            iconLoader = {
                val icons = ws.panes.map { pane ->
                    runCatching { entryFor(pane.packageName)?.iconLoader?.invoke() }.getOrNull()
                        ?: runCatching { context.packageManager.getApplicationIcon(pane.packageName) }.getOrNull()
                }
                WorkspaceIcon(ws.panes, icons)
            },
            component = null,
            user = null,
            isWork = false,
            available = true,
        )
    }

    private fun workspaceEntry(workspace: Workspace): AppEntry = AppEntry(
        key = workspace.key,
        packageName = "",
        label = workspace.name,
        iconLoader = {
            val icons = workspace.panes.map { pane ->
                runCatching { entryFor(pane.packageName)?.iconLoader?.invoke() }.getOrNull()
                    ?: runCatching { context.packageManager.getApplicationIcon(pane.packageName) }.getOrNull()
            }
            WorkspaceIcon(workspace.panes, icons)
        },
        component = null,
        user = null,
        isWork = false,
        available = true,
    )

    private fun shortcutEntry(shortcut: Shortcut): AppEntry = AppEntry(
        key = shortcut.key,
        packageName = "",
        label = shortcut.label,
        iconLoader = {
            val style = IconShapes.style(context)
            iconCache.getOrPut("${shortcut.key}|${shortcut.intentUri.hashCode()}#${style.cacheKey}") {
                val raw = Shortcuts.icon(context, shortcut)
                // Only app icons (a link's app) follow the shape; a shortcut's own picture and
                // the link icon are already round, like quick actions.
                if (raw is AdaptiveIconDrawable) IconShapes.apply(context, raw, style) else raw
            }
        },
        component = null,
        user = null,
        isWork = false,
        available = true,
    )

    private fun actionEntry(action: QuickAction): AppEntry? {
        if (!QuickActions.isAvailable(context, action)) return null
        val resId = QuickActions.iconRes(action)
        if (ContextCompat.getDrawable(context, resId) == null) return null
        return AppEntry(
            key = action.key,
            packageName = "",
            label = context.getString(action.labelRes),
            iconLoader = {
                requireNotNull(ContextCompat.getDrawable(context, resId)).mutate().apply { alpha = 255 }
            },
            component = null,
            user = null,
            isWork = false,
            available = true,
            action = action,
        )
    }

    fun entryFor(key: String): AppEntry? {
        if (key.startsWith(QuickAction.PREFIX)) return QuickAction.fromKey(key)?.let(::actionEntry)
        if (Folders.isFolderKey(key)) return folderEntry(key)
        if (Shortcuts.isShortcutKey(key)) return Shortcuts.get(context, key)?.let(::shortcutEntry)
        if (Workspaces.isWorkspaceKey(key)) return Workspaces.get(context, key)?.let(::workspaceEntry)
        val pkg = key.substringBefore('@')
        val user = if ('@' in key) {
            key.substringAfter('@').toLongOrNull()?.let { userManager.getUserForSerialNumber(it) }
        } else {
            me
        } ?: return null
        val info = runCatching { launcherApps.getActivityList(pkg, user) }.getOrNull()?.firstOrNull()
            ?: return null
        return toEntry(info, user)
    }

    fun favorites(): List<AppEntry> =
        Prefs.favorites(context).mapNotNull(::entryFor).take(Prefs.MAX_FAVORITES)

    /** A folder with whichever of its apps are still installed. */
    private fun folderEntry(key: String): AppEntry? {
        val folder = Folders.get(context, key) ?: return null
        val children = folder.apps.filterNot(Folders::isFolderKey).mapNotNull(::entryFor)
        return AppEntry(
            key = key,
            packageName = "",
            label = folder.name,
            // Each load asks the children again, so a folder follows the icon shape too.
            iconLoader = { FolderIcon(children.map { it.iconLoader() }) },
            component = null,
            user = null,
            isWork = false,
            available = true,
            children = children,
        )
    }

    /**
     * Most recently opened personal-profile apps, newest first. Android's usage data only
     * covers this profile, so work apps can be favourites but never recents. The app on
     * screen right now, home screens and Halo itself are left out.
     *
     * With [forRing], the outer ring's own settings apply too: how far back to look, and
     * (opt-in, Android 10+) leaving out apps whose screens have all been closed. Android
     * doesn't let apps read the real Recents list, so that last part is only a best guess
     * (issue #49).
     */
    @Suppress("DEPRECATION")
    fun recents(limit: Int, excludeKeys: Set<String> = emptySet(), forRing: Boolean = false): List<AppEntry> {
        if (!cu.axel.smartdock.utils.DeviceUtils.hasUsageAccess(context)) return emptyList()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()

        val end = System.currentTimeMillis()
        val window = if (forRing) TimeUnit.HOURS.toMillis(Prefs.recentWindow(context).hours) else TimeUnit.DAYS.toMillis(3)
        val hideClosed = forRing && Prefs.hideClosedRecents(context) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val events = usm.queryEvents(end - window, end)
        val lastResumed = HashMap<String, Long>()
        // For "hide closed apps": per package, which of its screens are still alive.
        val liveScreens = HashMap<String, HashMap<String, Boolean>>()
        var foreground: String? = null
        var foregroundTime = 0L
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            // MOVE_TO_FOREGROUND / BACKGROUND are the same values as ACTIVITY_RESUMED / PAUSED (API 29+).
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                // Track what's on screen even for excluded screens, so it's never offered.
                if (event.timeStamp >= foregroundTime) {
                    foregroundTime = event.timeStamp
                    foreground = event.packageName
                }
                // Screens Android itself keeps out of Recents (call UI, assistant pop-ups,
                // permission dialogs and so on) shouldn't count as recently used here either.
                if (!excludedFromRecents(event.packageName, event.className)) {
                    lastResumed[event.packageName] = event.timeStamp
                }
            }
            if (hideClosed) {
                val screen = event.className ?: continue
                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND,
                    UsageEvents.Event.MOVE_TO_BACKGROUND,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                    -> liveScreens.getOrPut(event.packageName, ::HashMap)[screen] = true
                    ACTIVITY_DESTROYED -> liveScreens.getOrPut(event.packageName, ::HashMap)[screen] = false
                }
            }
        }

        val home = homePackages()
        val hidden = Prefs.hiddenRecents(context)
        return lastResumed.entries
            .asSequence()
            .sortedByDescending { it.value }
            .map { it.key }
            .filter { pkg ->
                pkg != context.packageName && pkg != foreground && pkg !in home && pkg !in hidden && pkg !in excludeKeys
            }
            // Every screen it showed was destroyed: most likely swiped away from Recents.
            .filter { pkg -> !hideClosed || liveScreens[pkg]?.containsValue(true) != false }
            .mapNotNull(::entryFor) // Also drops packages with no launcher activity.
            .take(limit)
            .toList()
    }

    /** Opens [app] in its own profile, resuming its task if it is already running. */
    fun launch(app: AppEntry): Boolean = try {
        val action = app.action
        if (app.isFolder) {
            false // folders open in the menu, never launch
        } else if (action != null) {
            QuickActions.perform(context, action)
        } else if (app.isShortcut) {
            Shortcuts.get(context, app.key)?.let { Shortcuts.open(context, it) } ?: false
        } else if (app.isWorkspace) {
            Workspaces.get(context, app.key)?.let { Workspaces.launch(context, it) } ?: false
        } else if (app.isActiveSplit) {
            val split = Workspaces.getRecentSplit(context, app.key)
            if (split != null) {
                Workspaces.touchRecentSplit(context, app.key)
                Workspaces.launchRecentSplit(context, split.workspace)
            } else {
                Workspaces.lastActiveSplit?.let { Workspaces.launchRecentSplit(context, it) } ?: false
            }
        } else {
            val mode = Prefs.effectiveLaunchMode(context, app.packageName)
            val options = if (mode == RadialLaunchMode.DEFAULT) {
                null
            } else {
                val dockDp = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                    .getString("dock_height", "56")?.toIntOrNull() ?: 56
                val dockPx = cu.axel.smartdock.utils.Utils.dpToPx(context, dockDp)
                val dockMode = if (mode == RadialLaunchMode.FLOATING) {
                    Prefs.floatingStyle(context).dockMode
                } else {
                    "fullscreen"
                }
                runCatching {
                    cu.axel.smartdock.utils.AppUtils.makeActivityOptions(
                        context,
                        dockMode,
                        dockPx,
                        android.view.Display.DEFAULT_DISPLAY,
                    ).toBundle()
                }.getOrNull()
            }
            launcherApps.startMainActivity(app.component, app.user, null, options)
            true
        }
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalStateException) {
        // Profile locked or being removed.
        false
    }

    private fun toEntry(info: LauncherActivityInfo, user: UserHandle): AppEntry {
        val pkg = info.componentName.packageName
        val key = keyFor(pkg, user)
        val iconPack = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .getString("icon_pack", "").orEmpty()
        return AppEntry(
            key = key,
            packageName = pkg,
            label = info.label.toString(),
            iconLoader = {
                // The style and icon pack are part of the cache key so changes apply immediately.
                val style = IconShapes.style(context)
                iconCache.getOrPut("$key#${style.cacheKey}|$iconPack") { loadIcon(info, user, style, iconPack) }
            },
            component = info.componentName,
            user = user,
            isWork = user != me,
            available = user == me || !userManager.isQuietModeEnabled(user),
        )
    }

    /** Loads through Smart Dock's configured icon pack (if any), then applies shape/badge. */
    private fun loadIcon(info: LauncherActivityInfo, user: UserHandle, style: IconStyle, iconPack: String): Drawable {
        val packIcon = if (iconPack.isNotEmpty() && user == me) {
            runCatching { cu.axel.smartdock.utils.IconPackUtils(context).getAppThemedIcon(info.componentName.packageName) }.getOrNull()
        } else {
            null
        }
        val base = packIcon ?: info.getIcon(0)
        return if (style.isDefault) {
            if (packIcon != null) context.packageManager.getUserBadgedIcon(packIcon, user) else info.getBadgedIcon(0)
        } else {
            context.packageManager.getUserBadgedIcon(IconShapes.apply(context, base, style), user)
        }
    }

    private val excludedCache = HashMap<String, Boolean>()

    private companion object {
        /**
         * UsageEvents.Event.ACTIVITY_DESTROYED (Android 10+). It's a system API constant, so
         * the SDK doesn't expose the name, but usage data does include these events.
         */
        const val ACTIVITY_DESTROYED = 24
    }

    /** True if this activity is declared with excludeFromRecents. */
    private fun excludedFromRecents(pkg: String, className: String?): Boolean {
        if (className.isNullOrEmpty()) return false
        return excludedCache.getOrPut("$pkg/$className") {
            try {
                val info = context.packageManager.getActivityInfo(ComponentName(pkg, className), 0)
                info.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS != 0
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }

    private fun homePackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.queryIntentActivities(intent, 0)
            .mapTo(HashSet()) { it.activityInfo.packageName }
    }
}
