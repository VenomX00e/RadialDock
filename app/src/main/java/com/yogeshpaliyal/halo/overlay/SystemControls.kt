package com.yogeshpaliyal.halo.overlay

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Screen brightness and media volume for the sliders around the dial. Values are 0..1.
 *
 * Brightness needs "Modify system settings" (WRITE_SETTINGS), which the user grants in
 * Settings. Volume needs no permission, but newer Android versions (and some OEM builds, such
 * as OxygenOS on Android 16) silently ignore volume changes from an app that has no visible
 * activity and whose foreground service doesn't qualify (on stock Android, one without "while in
 * use" access, as after Halo's task is swiped away; on some OEM builds, Halo's service never
 * qualifies). [setVolumeIndex] reads the volume back so the caller can tell, and
 * [AudioAccessActivity] keeps an invisible activity up while the dial is open.
 */
object SystemControls {

    private const val MAX_BRIGHTNESS = 255

    /** Media volume (0..1) from before the dial's mute button was used, to bring it back. */
    var volumeBeforeMute = 0f

    fun canWriteBrightness(context: Context): Boolean = Settings.System.canWrite(context)

    fun writeSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Slider position for the current brightness. Squared curve, so low light gets more travel. */
    fun brightness(context: Context): Float {
        val level = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(MAX_BRIGHTNESS / 2)
        return sqrt(((level - 1).coerceAtLeast(0)) / (MAX_BRIGHTNESS - 1f)).coerceIn(0f, 1f)
    }

    /** Brightness setting (1..255) for a slider position. */
    fun brightnessLevel(value: Float): Int {
        val v = value.coerceIn(0f, 1f)
        return (1 + (MAX_BRIGHTNESS - 1) * v * v).roundToInt()
    }

    /**
     * Sets the brightness and switches adaptive brightness off, as it would otherwise undo the
     * change straight away. Returns false without access.
     */
    fun setBrightnessLevel(context: Context, level: Int): Boolean {
        if (!canWriteBrightness(context)) return false
        return runCatching {
            val cr = context.contentResolver
            val mode = Settings.System.getInt(
                cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            if (mode != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) {
                Settings.System.putInt(
                    cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
            }
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, level.coerceIn(1, MAX_BRIGHTNESS))
        }.getOrDefault(false)
    }

    private fun audio(context: Context) = context.getSystemService(AudioManager::class.java)

    private fun minVolume(am: AudioManager) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) am.getStreamMinVolume(AudioManager.STREAM_MUSIC) else 0

    /** Media volume as 0..1. */
    fun volume(context: Context): Float {
        val am = audio(context) ?: return 0f
        val min = minVolume(am)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= min) return 0f
        return ((am.getStreamVolume(AudioManager.STREAM_MUSIC) - min).toFloat() / (max - min)).coerceIn(0f, 1f)
    }

    /** Media volume step for a slider position. */
    fun volumeIndex(context: Context, value: Float): Int {
        val am = audio(context) ?: return 0
        val min = minVolume(am)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return (min + (max - min) * value.coerceIn(0f, 1f)).roundToInt()
    }

    /**
     * Sets media volume quietly (no system volume panel on top of the dial). Returns false when
     * the system ignored the change (see the class comment), so the caller can win access back.
     */
    fun setVolumeIndex(context: Context, index: Int): Boolean {
        val am = audio(context) ?: return false
        // Fixed-volume devices (some TVs, HDMI out) never take a change; nothing to fix there.
        if (am.isVolumeFixed) return true
        val result = runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, index, 0) }
        result.exceptionOrNull()?.let {
            Log.w(TAG, "setStreamVolume($index) failed", it)
            return false
        }
        val now = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull() ?: return true
        if (now != index) {
            Log.w(TAG, "setStreamVolume($index) was ignored by the system, volume is still $now")
            return false
        }
        return true
    }

    private const val TAG = "HaloVolume"

}

/** Active media session scrubbing helper (requires Notification access). */
object MediaScrub {
    data class SessionSnapshot(
        val controller: android.media.session.MediaController,
        val positionMs: Long,
        val durationMs: Long,
    )

    fun activeSession(context: Context): SessionSnapshot? {
        if (!NotificationBadges.hasAccess(context)) return null
        val msm = context.getSystemService(android.media.session.MediaSessionManager::class.java) ?: return null
        val listener = android.content.ComponentName(context, cu.axel.smartdock.services.NotificationService::class.java)
        val controllers = runCatching { msm.getActiveSessions(listener) }.getOrNull().orEmpty()
        if (controllers.isEmpty()) return null
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            val dur = it.metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            dur > 0L
        } ?: return null

        val duration = preferred.metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        if (duration <= 0L) return null
        val state = preferred.playbackState ?: return null
        val pos = if (state.state == android.media.session.PlaybackState.STATE_PLAYING) {
            val elapsed = (android.os.SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
            (state.position + (elapsed * state.playbackSpeed).toLong()).coerceIn(0L, duration)
        } else {
            state.position.coerceIn(0L, duration)
        }
        return SessionSnapshot(preferred, pos, duration)
    }

    fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
    }
}
