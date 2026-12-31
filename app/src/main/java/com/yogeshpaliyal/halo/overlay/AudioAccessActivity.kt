package com.yogeshpaliyal.halo.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import java.lang.ref.WeakReference

/**
 * Invisible activity that lets the radial dial change media volume over other apps on builds
 * (e.g., OxygenOS on Android 16) that ignore volume changes from background services.
 */
class AudioAccessActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val closeLater = Runnable { close() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        noAnimation()
    }

    override fun onResume() {
        super.onResume()
        instance = WeakReference(this)
        launchedAt = 0L
        applyPending()
        if (released) {
            close()
        } else {
            handler.removeCallbacks(closeLater)
            handler.postDelayed(closeLater, MAX_HOLD_MS)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(closeLater)
        if (instance?.get() === this) instance = null
        super.onDestroy()
    }

    private fun applyPending() {
        val index = pendingIndex
        pendingIndex = -1
        if (index >= 0 && !SystemControls.setVolumeIndex(this, index)) {
            Log.w(TAG, "Volume still ignored with an activity on screen")
        }
    }

    private fun close() {
        handler.removeCallbacks(closeLater)
        if (instance?.get() === this) instance = null
        if (!isFinishing) finish()
        noAnimation()
    }

    @Suppress("DEPRECATION")
    private fun noAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        private const val TAG = "RadialVolume"
        private const val MAX_HOLD_MS = 20_000L
        private const val LAUNCH_TIMEOUT_MS = 2_000L

        private var instance: WeakReference<AudioAccessActivity>? = null
        private var pendingIndex = -1
        private var launchedAt = 0L
        private var released = true

        fun hold(context: Context, index: Int) {
            pendingIndex = index
            released = false
            val current = instance?.get()
            if (current != null) {
                current.applyPending()
                return
            }
            val now = SystemClock.elapsedRealtime()
            if (launchedAt != 0L && now - launchedAt < LAUNCH_TIMEOUT_MS) return
            launchedAt = now
            runCatching {
                context.startActivity(
                    Intent(context, AudioAccessActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
                )
            }.onFailure {
                launchedAt = 0L
                Log.w(TAG, "Couldn't open volume helper activity", it)
            }
        }

        fun release() {
            released = true
            pendingIndex = -1
            launchedAt = 0L
            instance?.get()?.close()
        }
    }
}
