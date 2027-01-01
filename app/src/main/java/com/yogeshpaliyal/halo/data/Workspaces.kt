package com.yogeshpaliyal.halo.data

import android.app.ActivityOptions
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.view.Display
import android.widget.Toast
import cu.axel.smartdock.R
import cu.axel.smartdock.models.WINDOWING_MODE_FREEFORM
import cu.axel.smartdock.services.DockService
import cu.axel.smartdock.utils.DeviceUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** One app window saved inside a [Workspace], with bounds normalized to 0f..1f of display size. */
data class WorkspacePane(
    val packageName: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/**
 * A saved multi-app window layout (2–4+ apps with exact relative bounds).
 * Stored as JSON in [Prefs]; favourites refer to it as "workspace:<id>".
 */
data class Workspace(
    val id: String,
    val name: String,
    val panes: List<WorkspacePane>,
) {
    val key: String get() = Workspaces.PREFIX + id
}

data class RecentSplit(
    val id: String,
    val workspace: Workspace,
    val lastSeenMs: Long,
)

object Workspaces {
    const val PREFIX = "workspace:"
    const val ACTIVE_PREFIX = "active_split:"
    const val RECENT_SPLIT_TTL_MS = 60L * 60L * 1000L // 1 hour
    const val MAX_RECENT_SPLITS = 2
    private const val MAX = 20
    private const val MAX_LABEL = 36
    private const val LAUNCH_STAGGER_MS = 140L

    @Volatile
    var lastActiveSplit: Workspace? = null

    fun isWorkspaceKey(key: String) = key.startsWith(PREFIX)
    fun isActiveSplitKey(key: String) = key.startsWith(ACTIVE_PREFIX)

    fun comboId(panes: List<WorkspacePane>): String =
        panes.map { it.packageName }.distinct().sorted().joinToString("+")

    fun recordRecentSplit(context: Context, panes: List<WorkspacePane>) {
        if (panes.size < 2 || !DeviceUtils.hasShizukuPermission()) return
        val now = System.currentTimeMillis()
        val id = comboId(panes)
        val existing = loadRecentSplitsRaw(context)
            .filter { now - it.lastSeenMs <= RECENT_SPLIT_TTL_MS && it.id != id }
            .toMutableList()
        val ws = Workspace(
            id = id,
            name = defaultLabel(context, panes),
            panes = panes,
        )
        existing.add(0, RecentSplit(id = id, workspace = ws, lastSeenMs = now))
        writeRecentSplits(context, existing.take(MAX_RECENT_SPLITS))
    }

    fun recentSplits(context: Context, excludeComboId: String? = null): List<RecentSplit> {
        if (!DeviceUtils.hasShizukuPermission()) return emptyList()
        val now = System.currentTimeMillis()
        val raw = loadRecentSplitsRaw(context)
        val fresh = raw.filter { now - it.lastSeenMs <= RECENT_SPLIT_TTL_MS }
            .sortedByDescending { it.lastSeenMs }
            .take(MAX_RECENT_SPLITS)
        if (fresh.size != raw.size) writeRecentSplits(context, fresh)
        return if (excludeComboId == null) fresh else fresh.filterNot { it.id == excludeComboId }
    }

    /** Launches a 2-app combo in native split screen; falls back to freeform bounds for 3+ apps. */
    fun launchRecentSplit(context: Context, workspace: Workspace): Boolean {
        if (workspace.panes.size == 2) {
            if (DockService.launchSplitPair(workspace.panes[0].packageName, workspace.panes[1].packageName)) {
                return true
            }
        }
        return launch(context, workspace)
    }

    fun getRecentSplit(context: Context, key: String): RecentSplit? {
        if (!isActiveSplitKey(key)) return null
        val id = key.removePrefix(ACTIVE_PREFIX)
        return recentSplits(context).firstOrNull { it.id == id }
    }

    fun touchRecentSplit(context: Context, key: String) {
        if (!isActiveSplitKey(key)) return
        val id = key.removePrefix(ACTIVE_PREFIX)
        val now = System.currentTimeMillis()
        val raw = loadRecentSplitsRaw(context)
        if (raw.none { it.id == id }) return
        val updated = raw.map { if (it.id == id) it.copy(lastSeenMs = now) else it }
            .filter { now - it.lastSeenMs <= RECENT_SPLIT_TTL_MS }
            .sortedByDescending { it.lastSeenMs }
        writeRecentSplits(context, updated)
    }

    private fun loadRecentSplitsRaw(context: Context): List<RecentSplit> {
        val json = Prefs.recentSplitsJson(context) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val lastSeen = o.optLong("ts", 0L)
                val panesArr = o.optJSONArray("panes") ?: return@mapNotNull null
                val panes = (0 until panesArr.length()).mapNotNull { j ->
                    val p = panesArr.optJSONObject(j) ?: return@mapNotNull null
                    val pkg = p.optString("pkg").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    WorkspacePane(
                        packageName = pkg,
                        left = p.optDouble("l", 0.0).toFloat().coerceIn(0f, 1f),
                        top = p.optDouble("t", 0.0).toFloat().coerceIn(0f, 1f),
                        right = p.optDouble("r", 1.0).toFloat().coerceIn(0f, 1f),
                        bottom = p.optDouble("b", 1.0).toFloat().coerceIn(0f, 1f),
                    ).takeIf { it.right - it.left > 0.05f && it.bottom - it.top > 0.05f }
                }
                if (panes.size < 2) null
                else RecentSplit(
                    id = id,
                    workspace = Workspace(id = id, name = o.optString("name"), panes = panes),
                    lastSeenMs = lastSeen,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun writeRecentSplits(context: Context, list: List<RecentSplit>) {
        val arr = JSONArray()
        list.forEach { entry ->
            val panesArr = JSONArray()
            entry.workspace.panes.forEach { p ->
                panesArr.put(
                    JSONObject()
                        .put("pkg", p.packageName)
                        .put("l", p.left.toDouble())
                        .put("t", p.top.toDouble())
                        .put("r", p.right.toDouble())
                        .put("b", p.bottom.toDouble()),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("name", entry.workspace.name)
                    .put("ts", entry.lastSeenMs)
                    .put("panes", panesArr),
            )
        }
        Prefs.setRecentSplitsJson(context, arr.toString())
    }

    fun defaultLabel(context: Context, panes: List<WorkspacePane>, fallbackIndex: Int = 1): String {
        val pm = context.packageManager
        val names = panes.take(3).map { p ->
            runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(p.packageName, 0)).toString()
            }.getOrDefault(p.packageName.substringAfterLast('.'))
        }
        return buildString {
            append(names.joinToString(" / "))
            if (panes.size > 3) append(" +${panes.size - 3}")
        }.take(MAX_LABEL).ifEmpty {
            context.getString(R.string.workspace_default_name, fallbackIndex)
        }
    }

    fun all(context: Context): List<Workspace> {
        val json = Prefs.workspacesJson(context) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val panesArr = o.optJSONArray("panes") ?: return@mapNotNull null
                val panes = (0 until panesArr.length()).mapNotNull { j ->
                    val p = panesArr.getJSONObject(j)
                    val pkg = p.optString("pkg").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    WorkspacePane(
                        packageName = pkg,
                        left = p.optDouble("l", 0.0).toFloat().coerceIn(0f, 1f),
                        top = p.optDouble("t", 0.0).toFloat().coerceIn(0f, 1f),
                        right = p.optDouble("r", 1.0).toFloat().coerceIn(0f, 1f),
                        bottom = p.optDouble("b", 1.0).toFloat().coerceIn(0f, 1f),
                    ).takeIf { it.right - it.left > 0.05f && it.bottom - it.top > 0.05f }
                }
                if (panes.isEmpty()) null
                else Workspace(o.getString("id"), o.optString("name"), panes)
            }
        }.getOrDefault(emptyList())
    }

    fun get(context: Context, key: String): Workspace? =
        if (!isWorkspaceKey(key)) null else all(context).firstOrNull { it.key == key }

    private fun write(context: Context, list: List<Workspace>) {
        val arr = JSONArray()
        list.forEach { ws ->
            val panesArr = JSONArray()
            ws.panes.forEach { p ->
                panesArr.put(
                    JSONObject()
                        .put("pkg", p.packageName)
                        .put("l", p.left.toDouble())
                        .put("t", p.top.toDouble())
                        .put("r", p.right.toDouble())
                        .put("b", p.bottom.toDouble()),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", ws.id)
                    .put("name", ws.name)
                    .put("panes", panesArr),
            )
        }
        Prefs.setWorkspacesJson(context, arr.toString())
    }

    /**
     * Captures the currently visible app windows on screen from [DockService] and saves them
     * as a new [Workspace]. Adds it to favourites automatically if there's room.
     */
    fun captureCurrentLayout(context: Context, onDone: ((Workspace?, Boolean) -> Unit)? = null) {
        val panes = DockService.captureVisibleWindows()
        if (panes.size < 2) {
            Toast.makeText(context, R.string.workspace_capture_need_two, Toast.LENGTH_LONG).show()
            onDone?.invoke(null, false)
            return
        }
        val pm = context.packageManager
        val names = panes.take(3).map { p ->
            runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(p.packageName, 0)).toString()
            }.getOrDefault(p.packageName.substringAfterLast('.'))
        }
        val defaultName = buildString {
            append(names.joinToString(" + "))
            if (panes.size > 3) append(" +${panes.size - 3}")
        }.take(MAX_LABEL).ifEmpty {
            context.getString(R.string.workspace_default_name, all(context).size + 1)
        }
        val ws = Workspace(
            id = UUID.randomUUID().toString().take(8),
            name = defaultName,
            panes = panes,
        )
        val addedToFavs = save(context, ws)
        val msg = if (addedToFavs) {
            context.getString(R.string.workspace_saved_toast, panes.size)
        } else {
            context.getString(R.string.workspace_saved_full_toast, panes.size)
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        onDone?.invoke(ws, addedToFavs)
    }

    /**
     * Saves [workspace] (new or edited). Adds it to favourites when new and there is room.
     * Returns true if it is now in favourites.
     */
    fun save(context: Context, workspace: Workspace): Boolean {
        val existing = all(context).toMutableList()
        val clean = workspace.copy(
            name = workspace.name.trim()
                .ifEmpty { context.getString(R.string.workspace_default_name, existing.size + 1) }
                .take(MAX_LABEL),
        )
        val i = existing.indexOfFirst { it.id == clean.id }
        if (i >= 0) existing[i] = clean else existing += clean
        write(context, existing.takeLast(MAX))
        val favs = Prefs.favorites(context)
        if (clean.key in favs) {
            Prefs.setFavorites(context, favs)
            return true
        }
        if (favs.size >= Prefs.MAX_FAVORITES) return false
        Prefs.setFavorites(context, favs + clean.key)
        return true
    }

    fun rename(context: Context, key: String, newName: String) {
        val trimmed = newName.trim().take(MAX_LABEL)
        if (trimmed.isEmpty()) return
        val list = all(context)
        if (list.none { it.key == key }) return
        write(context, list.map { if (it.key == key) it.copy(name = trimmed) else it })
        Prefs.setFavorites(context, Prefs.favorites(context)) // nudge dial preview refresh
    }

    fun delete(context: Context, key: String) {
        write(context, all(context).filterNot { it.key == key })
        Rings.removeKeyEverywhere(context, key)
        Folders.removeItem(context, key)
    }

    /** Launches every pane of [workspace] into freeform mode at its exact saved screen bounds. */
    fun launch(context: Context, workspace: Workspace): Boolean {
        if (workspace.panes.isEmpty()) return false
        val appContext = context.applicationContext
        val displayBounds = DeviceUtils.getDisplayBounds(appContext, Display.DEFAULT_DISPLAY)
        val w = displayBounds.width().coerceAtLeast(1)
        val h = displayBounds.height().coerceAtLeast(1)
        val launcherApps = appContext.getSystemService(LauncherApps::class.java)
        val me = Process.myUserHandle()
        val handler = Handler(Looper.getMainLooper())
        val setMode = runCatching {
            ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
        }.getOrNull()

        workspace.panes.forEachIndexed { index, pane ->
            val runnable = Runnable {
                runCatching {
                    val left = (pane.left * w).toInt().coerceIn(0, w - 1)
                    val top = (pane.top * h).toInt().coerceIn(0, h - 1)
                    val right = (pane.right * w).toInt().coerceIn(left + 1, w)
                    val bottom = (pane.bottom * h).toInt().coerceIn(top + 1, h)
                    val options = ActivityOptions.makeBasic().apply {
                        launchBounds = Rect(left, top, right, bottom)
                        launchDisplayId = Display.DEFAULT_DISPLAY
                    }
                    setMode?.invoke(options, WINDOWING_MODE_FREEFORM)

                    val info = launcherApps.getActivityList(pane.packageName, me).firstOrNull()
                    if (info != null) {
                        launcherApps.startMainActivity(info.componentName, me, null, options.toBundle())
                    } else {
                        val intent = appContext.packageManager.getLaunchIntentForPackage(pane.packageName)
                        if (intent != null) {
                            appContext.startActivity(intent, options.toBundle())
                        }
                    }
                }
            }
            if (index == 0) handler.post(runnable) else handler.postDelayed(runnable, index * LAUNCH_STAGGER_MS)
        }
        return true
    }
}

/** Miniature proportional layout preview icon drawn inside a round tile for the Radial dial and settings. */
class WorkspaceIcon(
    private val panes: List<WorkspacePane>,
    private val icons: List<Drawable?>,
) : Drawable() {
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F2B38.toInt() }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x808AB4F8.toInt()
    }
    private val paneFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2D3E52.toInt() }
    private val paneStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x999CC2FF.toInt()
    }
    private val rectF = RectF()
    private var alpha = 255

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = b.width().coerceAtMost(b.height()).toFloat()
        if (size <= 0f) return
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()

        bgPaint.alpha = alpha * 0xFF / 255
        rimPaint.alpha = alpha * 0x80 / 255
        rimPaint.strokeWidth = size * 0.025f
        paneFill.alpha = alpha * 0xFF / 255
        paneStroke.alpha = alpha * 0x99 / 255
        paneStroke.strokeWidth = size * 0.018f

        canvas.drawCircle(cx, cy, size / 2f, bgPaint)
        canvas.drawCircle(cx, cy, size / 2f - rimPaint.strokeWidth, rimPaint)

        // Fit a tablet-proportioned frame inside the circle.
        val frameW = size * 0.70f
        val frameH = size * 0.48f
        val frameL = cx - frameW / 2f
        val frameT = cy - frameH / 2f
        val gap = size * 0.018f
        val corner = size * 0.045f

        panes.forEachIndexed { i, p ->
            val pl = (frameL + p.left * frameW + gap).coerceAtMost(frameL + frameW)
            val pt = (frameT + p.top * frameH + gap).coerceAtMost(frameT + frameH)
            val pr = (frameL + p.right * frameW - gap).coerceAtLeast(pl + 1f)
            val pb = (frameT + p.bottom * frameH - gap).coerceAtLeast(pt + 1f)
            rectF.set(pl, pt, pr, pb)
            canvas.drawRoundRect(rectF, corner, corner, paneFill)
            canvas.drawRoundRect(rectF, corner, corner, paneStroke)

            val icon = icons.getOrNull(i) ?: return@forEachIndexed
            val iconSize = (minOf(pr - pl, pb - pt) * 0.68f).toInt().coerceAtLeast(1)
            val ix = ((pl + pr) / 2f - iconSize / 2f).toInt()
            val iy = ((pt + pb) / 2f - iconSize / 2f).toInt()
            icon.setBounds(ix, iy, ix + iconSize, iy + iconSize)
            icon.alpha = alpha
            icon.draw(canvas)
        }
    }

    override fun setAlpha(alpha: Int) {
        this.alpha = alpha
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getIntrinsicWidth() = 192
    override fun getIntrinsicHeight() = 192
}
