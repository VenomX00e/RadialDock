package com.yogeshpaliyal.halo.data

import android.content.Context
import com.yogeshpaliyal.halo.overlay.Accessory
import com.yogeshpaliyal.halo.overlay.BubbleCharacter
import com.yogeshpaliyal.halo.overlay.BubblePalette
import com.yogeshpaliyal.halo.overlay.DialTheme
import android.content.SharedPreferences
import androidx.core.content.edit

/** Small settings store. Favourites are kept as an ordered, comma-separated package list. */
object Prefs {
    const val MAX_FAVORITES = 6
    const val MAX_RECENTS = 8

    const val KEY_FAVORITES = "radial_favorites"
    const val KEY_BUBBLE_RIGHT = "radial_bubble_right"
    private const val KEY_BUBBLE_Y = "radial_bubble_y"
    private const val KEY_SECOND_BUBBLE_Y = "radial_second_bubble_y"
    const val KEY_DUAL_BUBBLE = "radial_dual_bubble"
    const val KEY_DUAL_BUBBLE_WIDE_ONLY = "radial_dual_bubble_wide_only"
    private const val KEY_ENABLED = "radial_enabled"
    private const val KEY_TAP_ACTION = "radial_tap_action"
    private const val KEY_DOUBLE_TAP_ACTION = "radial_double_tap_action"
    private const val KEY_TAP_APP = "radial_tap_app"
    private const val KEY_DOUBLE_TAP_APP = "radial_double_tap_app"
    private const val KEY_HOLD_DELAY = "radial_hold_delay"
    private const val KEY_HAPTICS = "radial_haptics"
    private const val KEY_BRIGHTNESS_SLIDER = "radial_brightness_slider"
    private const val KEY_VOLUME_SLIDER = "radial_volume_slider"
    private const val KEY_VOLUME_ON_TOP = "radial_volume_on_top"
    private const val KEY_HIDDEN_RECENTS = "radial_hidden_recents"
    private const val KEY_SHOW_RECENTS = "radial_show_recents"
    private const val KEY_RECENT_COUNT = "radial_recent_count"
    private const val KEY_RECENT_WINDOW = "radial_recent_window"
    private const val KEY_HIDE_CLOSED_RECENTS = "radial_hide_closed_recents"
    const val KEY_HIDE_FULLSCREEN = "radial_hide_fullscreen"
    const val KEY_BUBBLE_OPACITY = "radial_bubble_opacity"
    const val KEY_BUBBLE_SIZE = "radial_bubble_size"
    private const val KEY_DIAL_SIZE = "radial_dial_size"
    const val KEY_TUCK_BUBBLE = "radial_tuck_bubble"
    const val KEY_HIDE_IN_APPS = "radial_hide_in_apps"
    const val KEY_NOTIFICATION_DOTS = "radial_notification_dots"
    const val KEY_FOLDERS = "radial_folders"
    const val KEY_SHORTCUTS = "radial_shortcuts"
    const val KEY_WORKSPACES = "radial_workspaces"
    const val KEY_RECENT_SPLITS = "radial_recent_splits"
    const val KEY_RINGS = "radial_rings"
    private const val KEY_DIAL_SCALE = "radial_dial_scale"
    private const val KEY_DIAL_OPACITY = "radial_dial_opacity"
    private const val KEY_DIAL_ICON_DP = "radial_dial_icon_dp"
    private const val KEY_DIAL_RING_GAP_DP = "radial_dial_ring_gap_dp"
    const val MIN_DIAL_SCALE = 0.5f
    const val MAX_DIAL_SCALE = 1.35f
    const val MIN_DIAL_OPACITY = 0.25f
    const val MAX_DIAL_OPACITY = 1.0f
    const val MIN_DIAL_ICON_DP = 32f
    const val MAX_DIAL_ICON_DP = 64f
    const val DEFAULT_DIAL_ICON_DP = 46f
    const val MIN_DIAL_RING_GAP_DP = 4f
    const val MAX_DIAL_RING_GAP_DP = 48f
    const val DEFAULT_DIAL_RING_GAP_DP = 22f
    const val KEY_BUBBLE_PALETTE = "radial_bubble_palette"
    const val KEY_BUBBLE_CHARACTER = "radial_bubble_character"
    const val KEY_BUBBLE_ANIMATIONS = "radial_bubble_animations"
    const val KEY_BUBBLE_REACTIONS = "radial_bubble_reactions"
    const val KEY_DIAL_THEME = "radial_dial_theme"
    const val KEY_ICON_SHAPE = "radial_icon_shape"
    const val KEY_THEMED_ICONS = "radial_themed_icons"
    const val KEY_BUBBLE_ACCESSORY = "radial_bubble_accessory"
    const val KEY_SWITCH_COUNT = "radial_switch_count"
    const val KEY_SNOOZED_UNTIL = "radial_snoozed_until"

    // Independent trigger toggles
    const val KEY_DOCK_ENABLED = "dock_enabled"
    const val KEY_SERVICE_ACTIVE = "radialdock_service_active"
    const val KEY_BUBBLE_ENABLED = "radial_bubble_enabled"
    const val KEY_SIDEBAR_ENABLED = "radial_sidebar_enabled"

    // In-app Material 3 Expressive theme (does not override overlay themes)
    const val KEY_APP_THEME_MODE = "app_theme_mode"
    const val KEY_APP_DYNAMIC_COLOR = "app_dynamic_color"

    // Side Bar position & shape
    const val KEY_SIDEBAR_RIGHT = "radial_sidebar_right"
    const val KEY_SIDEBAR_BOTH_EDGES = "radial_sidebar_both_edges"
    const val KEY_SIDEBAR_OFFSET_PCT = "radial_sidebar_offset_pct"
    const val KEY_SIDEBAR_OFFSET_PCT_PORTRAIT = "radial_sidebar_offset_pct_portrait"
    const val KEY_SIDEBAR_OFFSET_PCT_LANDSCAPE = "radial_sidebar_offset_pct_landscape"
    const val KEY_SIDEBAR_THICKNESS_DP = "radial_sidebar_thickness_dp"
    const val KEY_SIDEBAR_HEIGHT_DP = "radial_sidebar_height_dp"
    const val KEY_SIDEBAR_GRAB_PADDING_DP = "radial_sidebar_grab_padding_dp"

    // Side Bar look
    const val KEY_SIDEBAR_OPACITY = "radial_sidebar_opacity"
    const val KEY_SIDEBAR_CORNER_STYLE = "radial_sidebar_corner_style"
    const val KEY_SIDEBAR_COLOR_MODE = "radial_sidebar_color_mode"

    // Side Bar independent gestures & auto-hide
    const val KEY_SIDEBAR_TAP_ACTION = "radial_sidebar_tap_action"
    const val KEY_SIDEBAR_DOUBLE_TAP_ACTION = "radial_sidebar_double_tap_action"
    const val KEY_SIDEBAR_TAP_APP = "radial_sidebar_tap_app"
    const val KEY_SIDEBAR_DOUBLE_TAP_APP = "radial_sidebar_double_tap_app"
    const val KEY_SIDEBAR_HOLD_DELAY = "radial_sidebar_hold_delay"
    const val KEY_SIDEBAR_HAPTICS = "radial_sidebar_haptics"
    const val KEY_SIDEBAR_HIDE_FULLSCREEN = "radial_sidebar_hide_fullscreen"
    const val KEY_SIDEBAR_HIDE_IN_APPS = "radial_sidebar_hide_in_apps"
    const val KEY_SIDEBAR_SLIDE_ACTION = "radial_sidebar_slide_action"
    const val KEY_SIDEBAR_SEEK_SECONDS = "radial_sidebar_seek_seconds"
    const val SIDEBAR_MIN_SEEK_SEC = 10
    const val SIDEBAR_MAX_SEEK_SEC = 180
    const val SIDEBAR_DEFAULT_SEEK_SEC = 60

    // Shared Radial launch mode (Bubble + Side Bar, separate from Dock)
    const val KEY_LAUNCH_DEFAULT_MODE = "radial_launch_default_mode"
    const val KEY_LAUNCH_FLOATING_STYLE = "radial_launch_floating_style"
    const val KEY_LAUNCH_APP_FLOATING = "radial_launch_app_floating"
    const val KEY_LAUNCH_APP_NORMAL = "radial_launch_app_normal"
    const val KEY_LAUNCH_APP_DEFAULT = "radial_launch_app_default"

    const val SIDEBAR_SAFE_HEIGHT_DP = 200
    const val SIDEBAR_MIN_HEIGHT_DP = 48
    const val SIDEBAR_MAX_HEIGHT_DP = 320
    const val SIDEBAR_MIN_THICKNESS_DP = 4
    const val SIDEBAR_MAX_THICKNESS_DP = 36
    const val SIDEBAR_MAX_GRAB_PADDING_DP = 24

    private fun sp(context: Context): SharedPreferences =
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)

    internal fun favoritesRaw(context: Context): List<String> =
        sp(context).getString(KEY_FAVORITES, "").orEmpty()
            .split(',')
            .filter { it.isNotBlank() }

    internal fun setFavoritesRaw(context: Context, packages: List<String>) = sp(context).edit {
        putString(KEY_FAVORITES, packages.take(MAX_FAVORITES).joinToString(","))
    }

    fun favorites(context: Context): List<String> = Rings.all(context).firstOrNull()?.pinned.orEmpty()

    fun setFavorites(context: Context, packages: List<String>) {
        val clean = packages.take(MAX_FAVORITES)
        val rings = Rings.all(context).toMutableList()
        if (rings.isNotEmpty()) {
            rings[0] = rings[0].copy(pinned = clean)
            Rings.write(context, rings)
        } else {
            setFavoritesRaw(context, clean)
        }
    }

    /** [key] is [AppEntry.key]: the package name, plus "@profile" for work apps, or "action:…" for quick actions. */
    fun toggleFavorite(context: Context, key: String): List<String> {
        val current = favorites(context).toMutableList()
        if (!current.remove(key) && current.size < MAX_FAVORITES) current += key
        setFavorites(context, current)
        return current
    }

    /** Moves the favourite at [from] by [delta] slots (negative = earlier / higher on the ring). */
    fun moveFavorite(context: Context, from: Int, delta: Int): List<String> {
        val current = favorites(context).toMutableList()
        val to = (from + delta).coerceIn(0, current.lastIndex)
        if (from in current.indices && to != from) current.add(to, current.removeAt(from))
        setFavorites(context, current)
        return current
    }

    /** Trades the favourites at [from] and [to], so a drag dropped on a slot swaps the two. */
    fun swapFavorites(context: Context, from: Int, to: Int): List<String> {
        val current = favorites(context).toMutableList()
        if (from in current.indices && to in current.indices && from != to) {
            current[from] = current[to].also { current[to] = current[from] }
        }
        setFavorites(context, current)
        return current
    }

    fun foldersJson(context: Context): String? = sp(context).getString(KEY_FOLDERS, null)
    fun setFoldersJson(context: Context, json: String) = sp(context).edit { putString(KEY_FOLDERS, json) }

    /** Links and app shortcuts, see [Shortcuts]. */
    fun shortcutsJson(context: Context): String? = sp(context).getString(KEY_SHORTCUTS, null)
    fun setShortcutsJson(context: Context, json: String) = sp(context).edit { putString(KEY_SHORTCUTS, json) }

    /** Saved multi-app window layouts, see [Workspaces]. */
    fun workspacesJson(context: Context): String? = sp(context).getString(KEY_WORKSPACES, null)
    fun setWorkspacesJson(context: Context, json: String) = sp(context).edit { putString(KEY_WORKSPACES, json) }

    /** Auto-remembered recent split-screen combos (1-hour expiry), see [Workspaces]. */
    fun recentSplitsJson(context: Context): String? = sp(context).getString(KEY_RECENT_SPLITS, null)
    fun setRecentSplitsJson(context: Context, json: String) = sp(context).edit { putString(KEY_RECENT_SPLITS, json) }

    /** Configurable Radial rings (up to 4), see [Rings]. */
    fun ringsJson(context: Context): String? = sp(context).getString(KEY_RINGS, null)
    fun setRingsJson(context: Context, json: String) = sp(context).edit { putString(KEY_RINGS, json) }

    /** Recent apps fill the dial's outer ring. On by default; off leaves favourites and sliders only. */
    fun showRecents(context: Context): Boolean = sp(context).getBoolean(KEY_SHOW_RECENTS, true)
    fun setShowRecents(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_SHOW_RECENTS, on) }

    /** How many recent apps the outer ring shows, 1 to [MAX_RECENTS]. */
    fun recentCount(context: Context): Int =
        sp(context).getInt(KEY_RECENT_COUNT, MAX_RECENTS).coerceIn(1, MAX_RECENTS)
    fun setRecentCount(context: Context, count: Int) =
        sp(context).edit { putInt(KEY_RECENT_COUNT, count.coerceIn(1, MAX_RECENTS)) }

    /** How far back the outer ring looks for recently opened apps. Three days by default. */
    fun recentWindow(context: Context): RecentWindow =
        sp(context).getString(KEY_RECENT_WINDOW, null)
            ?.let { runCatching { RecentWindow.valueOf(it) }.getOrNull() }
            ?: RecentWindow.DAYS_3
    fun setRecentWindow(context: Context, window: RecentWindow) =
        sp(context).edit { putString(KEY_RECENT_WINDOW, window.name) }

    /**
     * Best guess at leaving out apps closed from Recents (issue #49): drops an app once every
     * screen it opened has been destroyed. Off by default.
     */
    fun hideClosedRecents(context: Context): Boolean = sp(context).getBoolean(KEY_HIDE_CLOSED_RECENTS, false)
    fun setHideClosedRecents(context: Context, on: Boolean) =
        sp(context).edit { putBoolean(KEY_HIDE_CLOSED_RECENTS, on) }

    /** Packages the user never wants in the recent-apps ring. */
    fun hiddenRecents(context: Context): Set<String> =
        sp(context).getStringSet(KEY_HIDDEN_RECENTS, emptySet()).orEmpty()

    fun toggleHiddenRecent(context: Context, pkg: String): Set<String> {
        val next = hiddenRecents(context).toMutableSet().apply { if (!remove(pkg)) add(pkg) }
        sp(context).edit { putStringSet(KEY_HIDDEN_RECENTS, next) }
        return next
    }

    /** Hide the bubble while another app is full screen (games, video, OTT). On by default. */
    fun hideInFullscreen(context: Context): Boolean = sp(context).getBoolean(KEY_HIDE_FULLSCREEN, true)
    fun setHideInFullscreen(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_HIDE_FULLSCREEN, on) }

    /** Resting opacity of the bubble, 0.3 to 1.0. The menu and the held bubble stay fully opaque. */
    fun bubbleOpacity(context: Context): Float =
        sp(context).getFloat(KEY_BUBBLE_OPACITY, 0.8f).coerceIn(0.3f, 1f)

    fun setBubbleOpacity(context: Context, value: Float) =
        sp(context).edit { putFloat(KEY_BUBBLE_OPACITY, value.coerceIn(0.3f, 1f)) }

    /** Resting bubble tucks half into the screen edge and slides out when touched. Off by default. */
    fun tuckBubble(context: Context): Boolean = sp(context).getBoolean(KEY_TUCK_BUBBLE, false)
    fun setTuckBubble(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_TUCK_BUBBLE, on) }

    fun bubbleSize(context: Context): BubbleSize =
        sp(context).getString(KEY_BUBBLE_SIZE, null)
            ?.let { runCatching { BubbleSize.valueOf(it) }.getOrNull() }
            ?: BubbleSize.MEDIUM

    fun setBubbleSize(context: Context, size: BubbleSize) =
        sp(context).edit { putString(KEY_BUBBLE_SIZE, size.name) }

    /** Size of the dial: standard, or compact for one-handed use. */
    fun dialSize(context: Context): DialSize =
        sp(context).getString(KEY_DIAL_SIZE, null)
            ?.let { runCatching { DialSize.valueOf(it) }.getOrNull() }
            ?: DialSize.STANDARD

    fun setDialSize(context: Context, size: DialSize) =
        sp(context).edit { putString(KEY_DIAL_SIZE, size.name) }

    /** Continuous dial scale factor (0.5..1.35). Defaults from the legacy [dialSize] preset. */
    fun dialScale(context: Context): Float {
        val prefs = sp(context)
        return if (prefs.contains(KEY_DIAL_SCALE)) {
            prefs.getFloat(KEY_DIAL_SCALE, 1f).coerceIn(MIN_DIAL_SCALE, MAX_DIAL_SCALE)
        } else {
            dialSize(context).scale.coerceIn(MIN_DIAL_SCALE, MAX_DIAL_SCALE)
        }
    }

    fun setDialScale(context: Context, scale: Float) =
        sp(context).edit { putFloat(KEY_DIAL_SCALE, scale.coerceIn(MIN_DIAL_SCALE, MAX_DIAL_SCALE)) }

    /** Shared opacity (0.25..1.0) for the dial rings/sliders and the All apps list panel. */
    fun dialOpacity(context: Context): Float =
        sp(context).getFloat(KEY_DIAL_OPACITY, 0.8f).coerceIn(MIN_DIAL_OPACITY, MAX_DIAL_OPACITY)

    fun setDialOpacity(context: Context, opacity: Float) =
        sp(context).edit { putFloat(KEY_DIAL_OPACITY, opacity.coerceIn(MIN_DIAL_OPACITY, MAX_DIAL_OPACITY)) }

    /** App icon size on the dial rings, in dp (32..64, default 46). */
    fun dialIconDp(context: Context): Float =
        sp(context).getFloat(KEY_DIAL_ICON_DP, DEFAULT_DIAL_ICON_DP).coerceIn(MIN_DIAL_ICON_DP, MAX_DIAL_ICON_DP)

    fun setDialIconDp(context: Context, dp: Float) =
        sp(context).edit { putFloat(KEY_DIAL_ICON_DP, dp.coerceIn(MIN_DIAL_ICON_DP, MAX_DIAL_ICON_DP)) }

    /** Empty visual gap between two neighbouring ring bands, in dp (4..48, default 22). */
    fun dialRingGapDp(context: Context): Float =
        sp(context).getFloat(KEY_DIAL_RING_GAP_DP, DEFAULT_DIAL_RING_GAP_DP).coerceIn(MIN_DIAL_RING_GAP_DP, MAX_DIAL_RING_GAP_DP)

    fun setDialRingGapDp(context: Context, dp: Float) =
        sp(context).edit { putFloat(KEY_DIAL_RING_GAP_DP, dp.coerceIn(MIN_DIAL_RING_GAP_DP, MAX_DIAL_RING_GAP_DP)) }

    fun bubblePalette(context: Context): BubblePalette =
        sp(context).getString(KEY_BUBBLE_PALETTE, null)
            ?.let { runCatching { BubblePalette.valueOf(it) }.getOrNull() }
            ?.takeIf { it in BubblePalette.available() }
            ?: BubblePalette.MIDNIGHT

    fun setBubblePalette(context: Context, palette: BubblePalette) =
        sp(context).edit { putString(KEY_BUBBLE_PALETTE, palette.name) }

    fun bubbleCharacter(context: Context): BubbleCharacter =
        sp(context).getString(KEY_BUBBLE_CHARACTER, null)
            ?.let { runCatching { BubbleCharacter.valueOf(it) }.getOrNull() }
            ?: BubbleCharacter.CLASSIC

    fun setBubbleCharacter(context: Context, character: BubbleCharacter) =
        sp(context).edit { putString(KEY_BUBBLE_CHARACTER, character.name) }

    /** Blinks and idle moves for characters. Touch reactions always play. */
    fun bubbleAnimations(context: Context): Boolean = sp(context).getBoolean(KEY_BUBBLE_ANIMATIONS, true)
    fun setBubbleAnimations(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_BUBBLE_ANIMATIONS, on) }

    /** What the character wears; falls back to nothing if not unlocked (yet). */
    fun bubbleAccessory(context: Context): Accessory =
        sp(context).getString(KEY_BUBBLE_ACCESSORY, null)
            ?.let { runCatching { Accessory.valueOf(it) }.getOrNull() }
            ?.takeIf { switchCount(context) >= it.unlockAt }
            ?: Accessory.NONE

    fun setBubbleAccessory(context: Context, accessory: Accessory) =
        sp(context).edit { putString(KEY_BUBBLE_ACCESSORY, accessory.name) }

    /** App switches made with Radial. Only a number, kept on the phone, for unlocking accessories. */
    fun switchCount(context: Context): Int = sp(context).getInt(KEY_SWITCH_COUNT, 0)
    fun addSwitch(context: Context) = sp(context).edit { putInt(KEY_SWITCH_COUNT, switchCount(context) + 1) }

    fun dialTheme(context: Context): DialTheme =
        sp(context).getString(KEY_DIAL_THEME, null)
            ?.let { runCatching { DialTheme.valueOf(it) }.getOrNull() }
            ?: DialTheme.CLASSIC

    fun setDialTheme(context: Context, theme: DialTheme) = sp(context).edit { putString(KEY_DIAL_THEME, theme.name) }

    fun iconShape(context: Context): IconShape =
        sp(context).getString(KEY_ICON_SHAPE, null)
            ?.let { runCatching { IconShape.valueOf(it) }.getOrNull() }
            ?: IconShape.SYSTEM

    fun setIconShape(context: Context, shape: IconShape) {
        sp(context).edit { putString(KEY_ICON_SHAPE, shape.name) }
        IconShapes.changed()
    }

    /** Single-colour icons in wallpaper colours, like the launcher's themed icons (Android 13+). */
    fun themedIcons(context: Context): Boolean = sp(context).getBoolean(KEY_THEMED_ICONS, false)
    fun setThemedIcons(context: Context, on: Boolean) {
        sp(context).edit { putBoolean(KEY_THEMED_ICONS, on) }
        IconShapes.changed()
    }

    /** Characters sleep at night, sweat on low battery, show a bolt while charging, hop for notifications. */
    fun bubbleReactions(context: Context): Boolean = sp(context).getBoolean(KEY_BUBBLE_REACTIONS, true)
    fun setBubbleReactions(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_BUBBLE_REACTIONS, on) }

    /** Packages where the bubble hides itself while they're on screen. */
    fun hideInApps(context: Context): Set<String> =
        sp(context).getStringSet(KEY_HIDE_IN_APPS, emptySet()).orEmpty()

    fun toggleHideInApp(context: Context, pkg: String): Set<String> {
        val next = hideInApps(context).toMutableSet().apply { if (!remove(pkg)) add(pkg) }
        sp(context).edit { putStringSet(KEY_HIDE_IN_APPS, next) }
        return next
    }

    /** Show dots for apps with notifications. Off by default: it needs Notification access. */
    fun notificationDots(context: Context): Boolean = sp(context).getBoolean(KEY_NOTIFICATION_DOTS, false)
    fun setNotificationDots(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_NOTIFICATION_DOTS, on) }

    fun registerListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        sp(context).registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        sp(context).unregisterOnSharedPreferenceChangeListener(listener)

    fun bubbleOnRight(context: Context): Boolean = sp(context).getBoolean(KEY_BUBBLE_RIGHT, true)
    /** Moves the resting bubble to the other edge; a running bubble slides across. */
    fun setBubbleOnRight(context: Context, onRight: Boolean) = sp(context).edit { putBoolean(KEY_BUBBLE_RIGHT, onRight) }
    fun bubbleY(context: Context, default: Int): Int = sp(context).getInt(KEY_BUBBLE_Y, default)

    fun saveBubble(context: Context, onRight: Boolean, y: Int) = sp(context).edit {
        putBoolean(KEY_BUBBLE_RIGHT, onRight)
        putInt(KEY_BUBBLE_Y, y)
    }

    /** A second bubble on the opposite edge, for tablets and big screens. Off by default. */
    fun dualBubble(context: Context): Boolean = sp(context).getBoolean(KEY_DUAL_BUBBLE, false)
    fun setDualBubble(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_DUAL_BUBBLE, on) }

    /** Show the second bubble only on wide screens (tablets, unfolded foldables). Off by default. */
    fun dualBubbleWideOnly(context: Context): Boolean = sp(context).getBoolean(KEY_DUAL_BUBBLE_WIDE_ONLY, false)
    fun setDualBubbleWideOnly(context: Context, on: Boolean) =
        sp(context).edit { putBoolean(KEY_DUAL_BUBBLE_WIDE_ONLY, on) }

    /** Height of the second bubble; its side is always opposite the first bubble's. */
    fun secondBubbleY(context: Context, default: Int): Int = sp(context).getInt(KEY_SECOND_BUBBLE_Y, default)
    fun saveSecondBubbleY(context: Context, y: Int) = sp(context).edit { putInt(KEY_SECOND_BUBBLE_Y, y) }

    fun tapAction(context: Context): TapAction =
        sp(context).getString(KEY_TAP_ACTION, null)
            ?.let { runCatching { TapAction.valueOf(it) }.getOrNull() }
            ?: TapAction.PREVIOUS_APP

    fun setTapAction(context: Context, action: TapAction) =
        sp(context).edit { putString(KEY_TAP_ACTION, action.name) }

    /** Defaults to the app before last, so tap and double tap reach your two latest apps. */
    fun doubleTapAction(context: Context): TapAction =
        sp(context).getString(KEY_DOUBLE_TAP_ACTION, null)
            ?.let { runCatching { TapAction.valueOf(it) }.getOrNull() }
            ?: TapAction.SECOND_APP

    fun setDoubleTapAction(context: Context, action: TapAction) =
        sp(context).edit { putString(KEY_DOUBLE_TAP_ACTION, action.name) }

    /** The app (or quick action) key opened by tap / double tap when set to "Open an app". */
    fun tapApp(context: Context): String? = sp(context).getString(KEY_TAP_APP, null)
    fun setTapApp(context: Context, key: String) = sp(context).edit { putString(KEY_TAP_APP, key) }
    fun doubleTapApp(context: Context): String? = sp(context).getString(KEY_DOUBLE_TAP_APP, null)
    fun setDoubleTapApp(context: Context, key: String) = sp(context).edit { putString(KEY_DOUBLE_TAP_APP, key) }

    fun holdDelay(context: Context): HoldDelay =
        sp(context).getString(KEY_HOLD_DELAY, null)
            ?.let { runCatching { HoldDelay.valueOf(it) }.getOrNull() }
            ?: HoldDelay.MEDIUM

    fun setHoldDelay(context: Context, delay: HoldDelay) =
        sp(context).edit { putString(KEY_HOLD_DELAY, delay.name) }

    fun haptics(context: Context): Boolean = sp(context).getBoolean(KEY_HAPTICS, true)

    /** Brightness and volume sliders around the dial; both on by default. */
    fun brightnessSlider(context: Context): Boolean = sp(context).getBoolean(KEY_BRIGHTNESS_SLIDER, true)
    fun setBrightnessSlider(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_BRIGHTNESS_SLIDER, on) }
    fun volumeSlider(context: Context): Boolean = sp(context).getBoolean(KEY_VOLUME_SLIDER, true)
    fun setVolumeSlider(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_VOLUME_SLIDER, on) }
    /** Volume on the dial's upper half and brightness on the lower; off by default. */
    fun volumeOnTop(context: Context): Boolean = sp(context).getBoolean(KEY_VOLUME_ON_TOP, false)
    fun setVolumeOnTop(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_VOLUME_ON_TOP, on) }
    fun setHaptics(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_HAPTICS, on) }

    fun enabled(context: Context): Boolean = sp(context).getBoolean(KEY_ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) = sp(context).edit { putBoolean(KEY_ENABLED, enabled) }

    /** Wall-clock time (ms) the triggers stay hidden until, after a snooze from the dial; 0 when not snoozed. */
    fun snoozedUntil(context: Context): Long = sp(context).getLong(KEY_SNOOZED_UNTIL, 0L)
    fun setSnoozedUntil(context: Context, until: Long) = sp(context).edit { putLong(KEY_SNOOZED_UNTIL, until) }
    fun clearSnooze(context: Context) = sp(context).edit { remove(KEY_SNOOZED_UNTIL) }

    // --- Independent trigger toggles ---
    fun dockEnabled(context: Context): Boolean = sp(context).getBoolean(KEY_DOCK_ENABLED, true)
    fun setDockEnabled(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_DOCK_ENABLED, on) }

    fun serviceActive(context: Context): Boolean = sp(context).getBoolean(KEY_SERVICE_ACTIVE, true)
    fun setServiceActive(context: Context, active: Boolean) = sp(context).edit { putBoolean(KEY_SERVICE_ACTIVE, active) }

    fun bubbleEnabled(context: Context): Boolean = sp(context).getBoolean(KEY_BUBBLE_ENABLED, true)
    fun setBubbleEnabled(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_BUBBLE_ENABLED, on) }

    fun sidebarEnabled(context: Context): Boolean = sp(context).getBoolean(KEY_SIDEBAR_ENABLED, false)
    fun setSidebarEnabled(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_SIDEBAR_ENABLED, on) }

    // --- Side Bar edge & position ---
    fun sidebarOnRight(context: Context): Boolean = sp(context).getBoolean(KEY_SIDEBAR_RIGHT, true)
    fun setSidebarOnRight(context: Context, onRight: Boolean) = sp(context).edit { putBoolean(KEY_SIDEBAR_RIGHT, onRight) }

    fun sidebarBothEdges(context: Context): Boolean = sp(context).getBoolean(KEY_SIDEBAR_BOTH_EDGES, false)
    fun setSidebarBothEdges(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_SIDEBAR_BOTH_EDGES, on) }

    fun sidebarOffsetPctPortrait(context: Context): Int {
        val prefs = sp(context)
        val fallback = prefs.getInt(KEY_SIDEBAR_OFFSET_PCT, 50)
        return prefs.getInt(KEY_SIDEBAR_OFFSET_PCT_PORTRAIT, fallback).coerceIn(0, 100)
    }
    fun setSidebarOffsetPctPortrait(context: Context, pct: Int) =
        sp(context).edit { putInt(KEY_SIDEBAR_OFFSET_PCT_PORTRAIT, pct.coerceIn(0, 100)) }

    fun sidebarOffsetPctLandscape(context: Context): Int {
        val prefs = sp(context)
        val fallback = prefs.getInt(KEY_SIDEBAR_OFFSET_PCT, 50)
        return prefs.getInt(KEY_SIDEBAR_OFFSET_PCT_LANDSCAPE, fallback).coerceIn(0, 100)
    }
    fun setSidebarOffsetPctLandscape(context: Context, pct: Int) =
        sp(context).edit { putInt(KEY_SIDEBAR_OFFSET_PCT_LANDSCAPE, pct.coerceIn(0, 100)) }

    fun sidebarOffsetPct(context: Context, isLandscape: Boolean): Int =
        if (isLandscape) sidebarOffsetPctLandscape(context) else sidebarOffsetPctPortrait(context)

    fun sidebarOffsetPct(context: Context): Int =
        sidebarOffsetPct(
            context,
            isLandscape = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE,
        )
    fun setSidebarOffsetPct(context: Context, pct: Int) {
        if (context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            setSidebarOffsetPctLandscape(context, pct)
        } else {
            setSidebarOffsetPctPortrait(context, pct)
        }
    }

    fun sidebarThicknessDp(context: Context): Int =
        sp(context).getInt(KEY_SIDEBAR_THICKNESS_DP, 12).coerceIn(SIDEBAR_MIN_THICKNESS_DP, SIDEBAR_MAX_THICKNESS_DP)
    fun setSidebarThicknessDp(context: Context, dp: Int) =
        sp(context).edit { putInt(KEY_SIDEBAR_THICKNESS_DP, dp.coerceIn(SIDEBAR_MIN_THICKNESS_DP, SIDEBAR_MAX_THICKNESS_DP)) }

    fun sidebarHeightDp(context: Context): Int =
        sp(context).getInt(KEY_SIDEBAR_HEIGHT_DP, 150).coerceIn(SIDEBAR_MIN_HEIGHT_DP, SIDEBAR_MAX_HEIGHT_DP)
    fun setSidebarHeightDp(context: Context, dp: Int) =
        sp(context).edit { putInt(KEY_SIDEBAR_HEIGHT_DP, dp.coerceIn(SIDEBAR_MIN_HEIGHT_DP, SIDEBAR_MAX_HEIGHT_DP)) }

    fun sidebarGrabPaddingDp(context: Context): Int =
        sp(context).getInt(KEY_SIDEBAR_GRAB_PADDING_DP, 12).coerceIn(0, SIDEBAR_MAX_GRAB_PADDING_DP)
    fun setSidebarGrabPaddingDp(context: Context, dp: Int) =
        sp(context).edit { putInt(KEY_SIDEBAR_GRAB_PADDING_DP, dp.coerceIn(0, SIDEBAR_MAX_GRAB_PADDING_DP)) }

    // --- Side Bar look ---
    fun sidebarOpacity(context: Context): Float = sp(context).getFloat(KEY_SIDEBAR_OPACITY, 0.7f).coerceIn(0.2f, 1f)
    fun setSidebarOpacity(context: Context, value: Float) =
        sp(context).edit { putFloat(KEY_SIDEBAR_OPACITY, value.coerceIn(0.2f, 1f)) }

    fun sidebarCornerStyle(context: Context): SidebarCornerStyle =
        sp(context).getString(KEY_SIDEBAR_CORNER_STYLE, null)
            ?.let { runCatching { SidebarCornerStyle.valueOf(it) }.getOrNull() }
            ?: SidebarCornerStyle.PILL
    fun setSidebarCornerStyle(context: Context, style: SidebarCornerStyle) =
        sp(context).edit { putString(KEY_SIDEBAR_CORNER_STYLE, style.name) }

    fun sidebarColorMode(context: Context): SidebarColorMode =
        sp(context).getString(KEY_SIDEBAR_COLOR_MODE, null)
            ?.let { runCatching { SidebarColorMode.valueOf(it) }.getOrNull() }
            ?: SidebarColorMode.ACCENT
    fun setSidebarColorMode(context: Context, mode: SidebarColorMode) =
        sp(context).edit { putString(KEY_SIDEBAR_COLOR_MODE, mode.name) }

    // --- Side Bar independent gestures & auto-hide ---
    fun sidebarTapAction(context: Context): TapAction =
        sp(context).getString(KEY_SIDEBAR_TAP_ACTION, null)
            ?.let { runCatching { TapAction.valueOf(it) }.getOrNull() }
            ?: TapAction.PREVIOUS_APP
    fun setSidebarTapAction(context: Context, action: TapAction) =
        sp(context).edit { putString(KEY_SIDEBAR_TAP_ACTION, action.name) }

    fun sidebarDoubleTapAction(context: Context): TapAction =
        sp(context).getString(KEY_SIDEBAR_DOUBLE_TAP_ACTION, null)
            ?.let { runCatching { TapAction.valueOf(it) }.getOrNull() }
            ?: TapAction.SECOND_APP
    fun setSidebarDoubleTapAction(context: Context, action: TapAction) =
        sp(context).edit { putString(KEY_SIDEBAR_DOUBLE_TAP_ACTION, action.name) }

    fun sidebarTapApp(context: Context): String? = sp(context).getString(KEY_SIDEBAR_TAP_APP, null)
    fun setSidebarTapApp(context: Context, key: String) = sp(context).edit { putString(KEY_SIDEBAR_TAP_APP, key) }

    fun sidebarDoubleTapApp(context: Context): String? = sp(context).getString(KEY_SIDEBAR_DOUBLE_TAP_APP, null)
    fun setSidebarDoubleTapApp(context: Context, key: String) = sp(context).edit { putString(KEY_SIDEBAR_DOUBLE_TAP_APP, key) }

    fun sidebarHoldDelay(context: Context): HoldDelay =
        sp(context).getString(KEY_SIDEBAR_HOLD_DELAY, null)
            ?.let { runCatching { HoldDelay.valueOf(it) }.getOrNull() }
            ?: HoldDelay.MEDIUM
    fun setSidebarHoldDelay(context: Context, delay: HoldDelay) =
        sp(context).edit { putString(KEY_SIDEBAR_HOLD_DELAY, delay.name) }

    fun sidebarHaptics(context: Context): Boolean = sp(context).getBoolean(KEY_SIDEBAR_HAPTICS, true)
    fun setSidebarHaptics(context: Context, on: Boolean) = sp(context).edit { putBoolean(KEY_SIDEBAR_HAPTICS, on) }

    fun sidebarHideInFullscreen(context: Context): Boolean = sp(context).getBoolean(KEY_SIDEBAR_HIDE_FULLSCREEN, true)
    fun setSidebarHideInFullscreen(context: Context, on: Boolean) =
        sp(context).edit { putBoolean(KEY_SIDEBAR_HIDE_FULLSCREEN, on) }

    fun sidebarHideInApps(context: Context): Set<String> =
        sp(context).getStringSet(KEY_SIDEBAR_HIDE_IN_APPS, emptySet()).orEmpty()
    fun toggleSidebarHideInApp(context: Context, pkg: String): Set<String> {
        val next = sidebarHideInApps(context).toMutableSet().apply { if (!remove(pkg)) add(pkg) }
        sp(context).edit { putStringSet(KEY_SIDEBAR_HIDE_IN_APPS, next) }
        return next
    }

    fun sidebarSlideAction(context: Context): SidebarSlideAction =
        sp(context).getString(KEY_SIDEBAR_SLIDE_ACTION, null)
            ?.let { runCatching { SidebarSlideAction.valueOf(it) }.getOrNull() }
            ?: SidebarSlideAction.OFF
    fun setSidebarSlideAction(context: Context, action: SidebarSlideAction) =
        sp(context).edit { putString(KEY_SIDEBAR_SLIDE_ACTION, action.name) }

    fun sidebarSeekSeconds(context: Context): Int =
        sp(context).getInt(KEY_SIDEBAR_SEEK_SECONDS, SIDEBAR_DEFAULT_SEEK_SEC)
            .coerceIn(SIDEBAR_MIN_SEEK_SEC, SIDEBAR_MAX_SEEK_SEC)
    fun setSidebarSeekSeconds(context: Context, seconds: Int) =
        sp(context).edit {
            putInt(KEY_SIDEBAR_SEEK_SECONDS, seconds.coerceIn(SIDEBAR_MIN_SEEK_SEC, SIDEBAR_MAX_SEEK_SEC))
        }

    // --- Shared Radial launch mode (Bubble + Side Bar, separate from Dock) ---
    fun defaultLaunchMode(context: Context): RadialLaunchMode =
        sp(context).getString(KEY_LAUNCH_DEFAULT_MODE, null)
            ?.let { runCatching { RadialLaunchMode.valueOf(it) }.getOrNull() }
            ?: RadialLaunchMode.DEFAULT
    fun setDefaultLaunchMode(context: Context, mode: RadialLaunchMode) =
        sp(context).edit { putString(KEY_LAUNCH_DEFAULT_MODE, mode.name) }

    fun floatingStyle(context: Context): RadialFloatingStyle =
        sp(context).getString(KEY_LAUNCH_FLOATING_STYLE, null)
            ?.let { runCatching { RadialFloatingStyle.valueOf(it) }.getOrNull() }
            ?: RadialFloatingStyle.STANDARD
    fun setFloatingStyle(context: Context, style: RadialFloatingStyle) =
        sp(context).edit { putString(KEY_LAUNCH_FLOATING_STYLE, style.name) }

    fun launchAppFloating(context: Context): Set<String> =
        sp(context).getStringSet(KEY_LAUNCH_APP_FLOATING, emptySet()).orEmpty()

    fun launchAppNormal(context: Context): Set<String> =
        sp(context).getStringSet(KEY_LAUNCH_APP_NORMAL, emptySet()).orEmpty()

    fun launchAppDefault(context: Context): Set<String> =
        sp(context).getStringSet(KEY_LAUNCH_APP_DEFAULT, emptySet()).orEmpty()

    /** Returns the effective launch mode for [pkg] when opened from Bubble or Side Bar. */
    fun effectiveLaunchMode(context: Context, pkg: String): RadialLaunchMode = when (pkg) {
        in launchAppFloating(context) -> RadialLaunchMode.FLOATING
        in launchAppNormal(context) -> RadialLaunchMode.NORMAL
        in launchAppDefault(context) -> RadialLaunchMode.DEFAULT
        else -> defaultLaunchMode(context)
    }

    /** Sets or clears ([mode] == null) a per-app launch-mode override for Radial only. */
    fun setLaunchAppOverride(
        context: Context,
        pkg: String,
        mode: RadialLaunchMode?,
    ): Triple<Set<String>, Set<String>, Set<String>> {
        val floating = launchAppFloating(context).toMutableSet().apply { remove(pkg) }
        val normal = launchAppNormal(context).toMutableSet().apply { remove(pkg) }
        val defaults = launchAppDefault(context).toMutableSet().apply { remove(pkg) }
        when (mode) {
            RadialLaunchMode.FLOATING -> floating.add(pkg)
            RadialLaunchMode.NORMAL -> normal.add(pkg)
            RadialLaunchMode.DEFAULT -> defaults.add(pkg)
            null -> Unit
        }
        sp(context).edit {
            putStringSet(KEY_LAUNCH_APP_FLOATING, floating)
            putStringSet(KEY_LAUNCH_APP_NORMAL, normal)
            putStringSet(KEY_LAUNCH_APP_DEFAULT, defaults)
        }
        return Triple(floating, normal, defaults)
    }

    // --- In-app Material 3 Expressive theme ---
    fun appThemeMode(context: Context): AppThemeMode =
        sp(context).getString(KEY_APP_THEME_MODE, null)
            ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.DARK
    fun setAppThemeMode(context: Context, mode: AppThemeMode) =
        sp(context).edit { putString(KEY_APP_THEME_MODE, mode.name) }

    fun appDynamicColor(context: Context): Boolean =
        sp(context).getBoolean(KEY_APP_DYNAMIC_COLOR, true)
    fun setAppDynamicColor(context: Context, enabled: Boolean) =
        sp(context).edit { putBoolean(KEY_APP_DYNAMIC_COLOR, enabled) }
}
