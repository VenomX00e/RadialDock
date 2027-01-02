package com.yogeshpaliyal.halo.data

import androidx.annotation.StringRes
import cu.axel.smartdock.R

/** What a tap or double tap on the bubble does. */
enum class TapAction(@StringRes val labelRes: Int, @StringRes val descriptionRes: Int) {
    PREVIOUS_APP(R.string.tap_previous, R.string.tap_previous_desc),
    SECOND_APP(R.string.tap_second, R.string.tap_second_desc),
    /** Opens one app (or quick action) the user picked for that gesture. */
    OPEN_APP(R.string.tap_open_app, R.string.tap_open_app_desc),
    OPEN_MENU(R.string.tap_menu, R.string.tap_menu_desc),
    NOTHING(R.string.tap_nothing, R.string.tap_nothing_desc),
}

/** How far back the outer ring looks for recently opened apps (issue #49). */
enum class RecentWindow(@StringRes val labelRes: Int, val hours: Long) {
    HOUR_1(R.string.recent_window_1h, 1),
    HOURS_6(R.string.recent_window_6h, 6),
    DAY_1(R.string.recent_window_1d, 24),
    DAYS_3(R.string.recent_window_3d, 72),
}

/** How long you hold the bubble before the menu opens. */
enum class HoldDelay(@StringRes val labelRes: Int, val millis: Long) {
    SHORT(R.string.delay_short, 200),
    MEDIUM(R.string.delay_medium, 280),
    LONG(R.string.delay_long, 400),
}

/** Size of the resting bubble. */
enum class BubbleSize(@StringRes val labelRes: Int, val dp: Int) {
    SMALL(R.string.size_small, 44),
    MEDIUM(R.string.size_medium, 52),
    LARGE(R.string.size_large, 62),
}

/** Size of the dial. Compact pulls the rings in for one-handed reach; the look stays the same. */
enum class DialSize(@StringRes val labelRes: Int, val scale: Float) {
    STANDARD(R.string.dial_size_standard, 1f),
    COMPACT(R.string.dial_size_compact, 0.8f),
}

enum class SidebarCornerStyle(@StringRes val labelRes: Int, @StringRes val descriptionRes: Int) {
    PILL(R.string.sidebar_corner_pill, R.string.sidebar_corner_pill_desc),
    FLAT(R.string.sidebar_corner_flat, R.string.sidebar_corner_flat_desc),
}

enum class SidebarColorMode(@StringRes val labelRes: Int, @StringRes val descriptionRes: Int) {
    ACCENT(R.string.sidebar_color_accent, R.string.sidebar_color_accent_desc),
    SUBTLE_GRAY(R.string.sidebar_color_gray, R.string.sidebar_color_gray_desc),
    BUBBLE_PALETTE(R.string.sidebar_color_palette, R.string.sidebar_color_palette_desc),
}

enum class SidebarSlideAction(@StringRes val labelRes: Int, @StringRes val descriptionRes: Int) {
    OFF(R.string.sidebar_slide_off, R.string.sidebar_slide_off_desc),
    VOLUME(R.string.sidebar_slide_volume, R.string.sidebar_slide_volume_desc),
    BRIGHTNESS(R.string.sidebar_slide_brightness, R.string.sidebar_slide_brightness_desc),
    MUSIC_SCRUB(R.string.sidebar_slide_music, R.string.sidebar_slide_music_desc),
}

/** Shared launch mode for apps opened from Bubble and Side Bar (separate from Dock). */
enum class RadialLaunchMode(@StringRes val labelRes: Int, @StringRes val descriptionRes: Int) {
    DEFAULT(R.string.launch_mode_default, R.string.launch_mode_default_desc),
    NORMAL(R.string.launch_mode_normal, R.string.launch_mode_normal_desc),
    FLOATING(R.string.launch_mode_floating, R.string.launch_mode_floating_desc),
}

/** Smart Dock freeform window preset used when a Radial app launches as [RadialLaunchMode.FLOATING]. */
enum class RadialFloatingStyle(
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    val dockMode: String,
) {
    STANDARD(R.string.launch_mode_style_standard, R.string.launch_mode_style_standard_desc, "standard"),
    PORTRAIT(R.string.launch_mode_style_portrait, R.string.launch_mode_style_portrait_desc, "portrait"),
    MAXIMIZED(R.string.launch_mode_style_maximized, R.string.launch_mode_style_maximized_desc, "maximized"),
}

/** In-app Settings UI theme mode (overlays keep their own independent themes). */
enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}
