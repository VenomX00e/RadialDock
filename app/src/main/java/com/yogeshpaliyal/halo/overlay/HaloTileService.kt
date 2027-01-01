package com.yogeshpaliyal.halo.overlay

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.yogeshpaliyal.halo.data.Prefs
import cu.axel.smartdock.R
import cu.axel.smartdock.activities.MainActivity
import cu.axel.smartdock.utils.DeviceUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/** Quick Settings tile that pauses or resumes all RadialDock overlays (Dock, Bubble, and Side bar) together. */
class HaloTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watch: Job? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Prefs.KEY_SERVICE_ACTIVE,
            Prefs.KEY_DOCK_ENABLED,
            Prefs.KEY_BUBBLE_ENABLED,
            Prefs.KEY_SIDEBAR_ENABLED,
            -> updateTile()
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        Prefs.registerListener(this, prefListener)
        watch?.cancel()
        watch = RadialHost.running.onEach { updateTile() }.launchIn(scope)
        updateTile()
    }

    override fun onStopListening() {
        Prefs.unregisterListener(this, prefListener)
        watch?.cancel()
        watch = null
        super.onStopListening()
    }

    override fun onDestroy() {
        Prefs.unregisterListener(this, prefListener)
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        val ready = DeviceUtils.canDrawOverOtherApps(this) &&
            DeviceUtils.isAccessibilityServiceEnabled(this)
        if (!ready) {
            openApp()
            return
        }
        val anyEnabled = anyOverlayEnabled()
        if (Prefs.serviceActive(this) && anyEnabled) {
            Prefs.setServiceActive(this, false)
        } else {
            Prefs.clearSnooze(this)
            if (!anyEnabled) {
                Prefs.setDockEnabled(this, true)
            }
            Prefs.setServiceActive(this, true)
        }
        updateTile()
    }

    private fun anyOverlayEnabled(): Boolean =
        Prefs.dockEnabled(this) ||
            (Prefs.enabled(this) && (Prefs.bubbleEnabled(this) || Prefs.sidebarEnabled(this)))

    private fun updateTile() {
        val tile = qsTile ?: return
        val ready = DeviceUtils.canDrawOverOtherApps(this) &&
            DeviceUtils.isAccessibilityServiceEnabled(this)
        val active = ready && Prefs.serviceActive(this) && anyOverlayEnabled()
        tile.label = getString(R.string.app_name)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                when {
                    !ready -> R.string.qs_tile_setup
                    active -> R.string.qs_tile_active
                    else -> R.string.qs_tile_paused
                },
            )
        }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_DOCK)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(context, ComponentName(context, HaloTileService::class.java))
            }
        }
    }
}
