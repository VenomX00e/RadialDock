package com.yogeshpaliyal.halo.ui.dock

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import cu.axel.smartdock.R

/** Routes inside the Compose Dock tab, matching all 14 legacy XML preference screens. */
enum class DockRoute(val titleRes: Int) {
    MAIN(R.string.app_name),
    APPEARANCE(R.string.appearance),
    APP_MENU(R.string.app_menu),
    DOCK(R.string.dock),
    DOCK_ELEMENTS_PORTRAIT(R.string.dock_elements_portrait),
    DOCK_ELEMENTS_LANDSCAPE(R.string.dock_elements_landscape),
    DESKTOP(R.string.desktop),
    DEFAULT_APPS(R.string.default_apps),
    KEYBOARD(R.string.keyboard),
    HOT_CORNERS(R.string.hot_corners),
    NOTIFICATIONS(R.string.notifications),
    SOUNDS(R.string.sounds),
    ADVANCED(R.string.advanced),
    HELP_ABOUT(R.string.help_and_about),
}

/**
 * Reactive wrapper over the default [SharedPreferences] so Dock Compose screens read and write
 * the exact same keys and value types as Smart Dock services and [cu.axel.smartdock.utils.BackupManager].
 */
@Stable
class DockPrefsStore(val prefs: SharedPreferences) {
    var version by mutableIntStateOf(0)
        internal set

    fun getBool(key: String, default: Boolean = false): Boolean {
        @Suppress("UNUSED_EXPRESSION") version
        return prefs.getBoolean(key, default)
    }

    fun setBool(key: String, value: Boolean, commit: Boolean = false) {
        prefs.edit(commit = commit) { putBoolean(key, value) }
    }

    fun getString(key: String, default: String = ""): String {
        @Suppress("UNUSED_EXPRESSION") version
        return prefs.getString(key, default) ?: default
    }

    fun setString(key: String, value: String) {
        prefs.edit { putString(key, value) }
    }

    fun getInt(key: String, default: Int = 0): Int {
        @Suppress("UNUSED_EXPRESSION") version
        return prefs.getInt(key, default)
    }

    fun setInt(key: String, value: Int) {
        prefs.edit { putInt(key, value) }
    }

    fun getStringSet(key: String): Set<String> {
        @Suppress("UNUSED_EXPRESSION") version
        return prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    }

    fun setStringSet(key: String, value: Set<String>) {
        prefs.edit { putStringSet(key, value) }
    }

    /** Applies the exact same layout preset keys as legacy `DockLayoutDialog`. */
    fun applyDockLayout(which: Int) {
        prefs.edit {
            putBoolean("enable_nav_back", which != 0)
            putBoolean("enable_nav_home", which != 0)
            putBoolean("enable_nav_recents", which != 0)
            putBoolean("enable_qs_wifi", which != 0)
            putBoolean("enable_qs_vol", which != 0)
            putBoolean("enable_qs_date", which != 0)
            putBoolean("app_menu_fullscreen", which != 2)
            putString("launch_mode", if (which != 2) "fullscreen" else "standard")
            putString(
                "max_running_apps",
                when (which) {
                    0 -> "4"
                    1 -> "10"
                    else -> "15"
                },
            )
            putString(
                "max_running_apps_landscape",
                when (which) {
                    0 -> "8"
                    1 -> "10"
                    else -> "15"
                },
            )
            putString("dock_activation_area", if (which == 2) "5" else "25")
            putInt("dock_layout", which)
            putString("activation_method", if (which != 2) "handle" else "swipe")
            putBoolean("show_notifications", which != 0)
            putBoolean("enable_qs_pin", which != 2)
        }
    }
}

/** Remembers a live [DockPrefsStore] that recomposes whenever any default preference changes. */
@Composable
fun rememberDockPrefsStore(): DockPrefsStore {
    val context = LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val store = remember(sp) { DockPrefsStore(sp) }
    DisposableEffect(sp) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            store.version++
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return store
}
