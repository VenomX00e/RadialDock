package com.yogeshpaliyal.halo.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.Prefs
import cu.axel.smartdock.R
import java.util.concurrent.Executors

/**
 * Floating alphabetical app drawer opened by holding the All apps quick action for 1 second.
 * Supports seamless no-lift dragging from the dial:
 * - Slide along the right A–Z rail to jump straight to that letter's apps.
 * - Drift into the top or bottom ~14% of the list for smooth proportional auto-scroll.
 * - Slide onto an app icon and release to launch it immediately (or tap normally).
 */
@SuppressLint("ViewConstructor")
class AllAppsOverlay(
    context: Context,
    allApps: List<AppEntry>,
    private val onRightEdge: Boolean,
    anchorScreenY: Float,
    topInset: Int,
    bottomInset: Int,
    private val onPick: (AppEntry) -> Unit,
    private val onDismiss: () -> Unit,
    private val onRequestFocus: (Boolean) -> Unit,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = (v * density).toInt()
    private fun dpf(v: Float) = v * density

    private val dialTheme = Prefs.dialTheme(context)
    private val theme = run {
        BubblePalette.refresh(context)
        DialColors.refresh(context)
        DialColors.of(dialTheme, Prefs.bubblePalette(context))
    }

    private val dialOpacity = Prefs.dialOpacity(context)
    private val panelAlphaInt = (dialOpacity * 255).toInt().coerceIn(64, 255)

    // Shared opacity with the Radial rings so the entire overlay feels cohesive.
    private val panelColor: Int = when (dialTheme) {
        DialTheme.GLASS -> withAlpha(0xF4F6FA, panelAlphaInt)
        DialTheme.DAYLIGHT -> withAlpha(0xFFFFFF, panelAlphaInt)
        DialTheme.CLASSIC -> withAlpha(0x181C24, panelAlphaInt)
        DialTheme.NEON -> withAlpha(0x0D0D16, panelAlphaInt)
        DialTheme.MATCH, DialTheme.EXPRESSIVE -> withAlpha(theme.band, panelAlphaInt)
    }
    private val opaquePanelColor = withAlpha(panelColor, 255)
    private val isLightPanel = ColorUtils.calculateLuminance(opaquePanelColor) > 0.55
    private val textColor = if (isLightPanel) 0xFF141820.toInt() else 0xFFF3F4F6.toInt()
    private val subTextColor = if (isLightPanel) 0x99141820.toInt() else 0xA8F3F4F6.toInt()
    private val surfaceTint = if (isLightPanel) 0x12000000 else 0x1AFFFFFF
    private val hoverBgColor = if (isLightPanel) 0x242563EB else 0x338AB4F8
    private val accentColor: Int = run {
        val candidate = withAlpha(theme.pill, 255)
        if (ColorUtils.calculateContrast(candidate, opaquePanelColor) >= 2.8) candidate
        else if (isLightPanel) 0xFF2563EB.toInt() else 0xFF8AB4F8.toInt()
    }
    private val accentTextColor = if (ColorUtils.calculateLuminance(accentColor) > 0.5) 0xFF111318.toInt() else 0xFFFFFFFF.toInt()
    private val strokeColor = if (isLightPanel) 0x28000000 else 0x38FFFFFF
    private val columns = if (resources.configuration.screenWidthDp >= 560) 4 else 3

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val panel: LinearLayout
    private val scrollView: ScrollView
    private val listContainer: LinearLayout
    private val railContainer: LinearLayout
    private val searchInput: EditText
    private val emptyText: TextView
    private val topFade: View
    private val bottomFade: View
    private val letterBadge: TextView

    private val letterViews = LinkedHashMap<String, View>()
    private val railViews = LinkedHashMap<String, TextView>()
    private val appCells = mutableListOf<AppCellRef>()
    private val screenLoc = IntArray(2)
    private val tempLoc = IntArray(2)

    private var lastRailLetter: String? = null
    private var hoveredCell: AppCellRef? = null
    private var focusRequested = false
    private var autoScrollVelocityPx = 0f // negative = up, positive = down
    private var lastFingerX = 0f
    private var lastFingerY = 0f
    private var panelTopPx = 0

    private val autoScrollRunnable = object : Runnable {
        override fun run() {
            val dy = autoScrollVelocityPx.toInt()
            if (dy == 0 || !isAttachedToWindow) return
            val canMove = (dy < 0 && scrollView.canScrollVertically(-1)) ||
                (dy > 0 && scrollView.canScrollVertically(1))
            if (!canMove) {
                autoScrollVelocityPx = 0f
                updateFadeVisuals()
                return
            }
            scrollView.scrollBy(0, dy)
            updateFadeVisuals()
            // Keep hover in sync if drifting slowly near the edge.
            if (kotlin.math.abs(autoScrollVelocityPx) <= dpf(6f)) {
                val hit = findAppAt(lastFingerX, lastFingerY)
                if (hit?.app?.key != hoveredCell?.app?.key) setHovered(hit)
            }
            mainHandler.postDelayed(this, AUTO_SCROLL_TICK_MS)
        }
    }

    private data class AppCellRef(val app: AppEntry, val view: View, val bg: GradientDrawable)

    private val sortedApps: List<AppEntry> = allApps
        .filter { it.isApp }
        .sortedWith(compareBy({ it.label.lowercase() }, { it.isWork }))

    init {
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener { dismiss() }

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val availableH = (screenH - topInset - bottomInset - dp(32f)).coerceAtLeast(dp(260f))
        val panelW = minOf(dp(360f), (screenW * 0.86f).toInt()).coerceAtLeast(dp(270f))
        val panelH = minOf(dp(540f), (availableH * 0.82f).toInt()).coerceAtLeast(dp(280f))

        panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpf(24f)
                setColor(panelColor)
                setStroke(dp(1.2f).coerceAtLeast(1), strokeColor)
            }
            elevation = dpf(14f)
            setPadding(dp(12f), dp(12f), dp(6f), dp(12f))
        }

        // Top search bar + close button
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2f), 0, dp(4f), dp(8f))
        }
        searchInput = EditText(context).apply {
            hint = context.getString(R.string.all_apps_search_hint)
            setHintTextColor(subTextColor)
            setTextColor(textColor)
            textSize = 14f
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpf(14f)
                setColor(surfaceTint)
            }
            setPadding(dp(14f), dp(8f), dp(14f), dp(8f))
            setOnTouchListener { v, event ->
                if (event.actionMasked == MotionEvent.ACTION_UP && !focusRequested) {
                    focusRequested = true
                    onRequestFocus(true)
                    v.post {
                        v.requestFocus()
                        val imm = context.getSystemService(InputMethodManager::class.java)
                        imm?.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
                    }
                }
                false
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    renderApps(s?.toString().orEmpty().trim())
                }
            })
        }
        header.addView(
            searchInput,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        val closeBtn = TextView(context).apply {
            text = "×"
            textSize = 22f
            setTextColor(subTextColor)
            gravity = Gravity.CENTER
            setPadding(dp(12f), dp(2f), dp(8f), dp(2f))
            setOnClickListener { dismiss() }
        }
        header.addView(closeBtn)
        panel.addView(header)

        // Body: full-height scrollable list with soft edge fades + right-side A–Z rail
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val listFrame = FrameLayout(context)

        listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4f), dp(4f), dp(8f))
        }
        emptyText = TextView(context).apply {
            text = context.getString(R.string.all_apps_empty)
            setTextColor(subTextColor)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(40f), 0, dp(40f))
            visibility = View.GONE
        }
        scrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(listContainer)
                    addView(emptyText)
                },
            )
            setOnScrollChangeListener { _, _, _, _, _ -> updateFadeVisuals() }
        }

        val opaqueFadeColor = withAlpha(panelColor, Color.alpha(panelColor))
        val clearFadeColor = withAlpha(panelColor, 0)
        topFade = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(opaqueFadeColor, clearFadeColor),
            )
            isClickable = false
            isFocusable = false
            alpha = 0f
        }
        bottomFade = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(opaqueFadeColor, clearFadeColor),
            )
            isClickable = false
            isFocusable = false
            alpha = 0f
        }

        listFrame.addView(scrollView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        listFrame.addView(topFade, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(FADE_HEIGHT_DP), Gravity.TOP))
        listFrame.addView(bottomFade, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(FADE_HEIGHT_DP), Gravity.BOTTOM))

        railContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpf(12f)
                setColor(surfaceTint)
            }
            setOnTouchListener { _, event -> handleRailTouch(event) }
        }
        body.addView(
            listFrame,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f),
        )
        val railLp = LinearLayout.LayoutParams(dp(RAIL_WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT).apply {
            marginStart = dp(4f)
            topMargin = dp(2f)
            bottomMargin = dp(2f)
        }
        body.addView(railContainer, railLp)
        panel.addView(
            body,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )

        val maxTop = (screenH - bottomInset - panelH - dp(16f)).coerceAtLeast(topInset + dp(16f))
        panelTopPx = (anchorScreenY.toInt() - panelH / 2).coerceIn(topInset + dp(16f), maxTop)
        val lp = LayoutParams(panelW, panelH).apply {
            gravity = Gravity.TOP or if (onRightEdge) Gravity.END else Gravity.START
            topMargin = panelTopPx
            if (onRightEdge) marginEnd = dp(12f) else marginStart = dp(12f)
        }
        addView(panel, lp)

        // Floating letter preview bubble shown beside the rail while scrubbing A–Z.
        letterBadge = TextView(context).apply {
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentTextColor)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentColor)
            }
            elevation = dpf(16f)
            visibility = View.GONE
        }
        val badgeSize = dp(52f)
        val badgeLp = LayoutParams(badgeSize, badgeSize).apply {
            gravity = Gravity.TOP or if (onRightEdge) Gravity.END else Gravity.START
            topMargin = panelTopPx + panelH / 2 - badgeSize / 2
            if (onRightEdge) marginEnd = panelW + dp(24f) else marginStart = panelW + dp(24f)
        }
        addView(letterBadge, badgeLp)

        alpha = 0f
        translationX = if (onRightEdge) dpf(24f) else -dpf(24f)
        renderApps("")
        animate().alpha(1f).translationX(0f).setDuration(160L).start()
    }

    private fun renderApps(query: String) {
        clearHover()
        listContainer.removeAllViews()
        railContainer.removeAllViews()
        letterViews.clear()
        railViews.clear()
        appCells.clear()

        val q = query.lowercase()
        val filtered = if (q.isEmpty()) sortedApps else sortedApps.filter { it.label.lowercase().contains(q) }
        if (filtered.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            railContainer.visibility = View.GONE
            updateFadeVisuals()
            return
        }
        emptyText.visibility = View.GONE

        val grouped = LinkedHashMap<String, MutableList<AppEntry>>()
        filtered.forEach { app ->
            val first = app.label.trim().firstOrNull()?.uppercaseChar()
            val letter = if (first != null && first in 'A'..'Z') first.toString() else "#"
            grouped.getOrPut(letter) { mutableListOf() }.add(app)
        }
        val sortedKeys = grouped.keys.sortedWith(compareBy({ if (it == "#") 0 else 1 }, { it }))

        sortedKeys.forEach { letter ->
            val sectionHeader = TextView(context).apply {
                text = letter
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(accentColor)
                setPadding(dp(8f), dp(8f), dp(8f), dp(3f))
            }
            letterViews[letter] = sectionHeader
            listContainer.addView(sectionHeader)

            val apps = grouped[letter].orEmpty()
            apps.chunked(columns).forEach { rowApps ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                }
                rowApps.forEach { app ->
                    val cellRef = buildAppCell(app)
                    appCells += cellRef
                    row.addView(cellRef.view, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
                repeat(columns - rowApps.size) {
                    row.addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
                }
                listContainer.addView(row)
            }

            val railItem = TextView(context).apply {
                text = letter
                textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(textColor)
                alpha = 0.72f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f,
                )
            }
            railViews[letter] = railItem
            railContainer.addView(railItem)
        }
        railContainer.visibility = if (q.isEmpty() && sortedKeys.size > 1) View.VISIBLE else View.GONE
        scrollView.scrollTo(0, 0)
        post { updateFadeVisuals() }
    }

    private fun buildAppCell(app: AppEntry): AppCellRef {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpf(14f)
            setColor(Color.TRANSPARENT)
        }
        val cell = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
            background = bg
            setOnClickListener {
                hideKeyboard()
                onPick(app)
            }
        }
        val iconView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            alpha = if (app.available) 1f else 0.45f
        }
        cell.addView(iconView, LinearLayout.LayoutParams(dp(42f), dp(42f)))
        executor.execute {
            val drawable = runCatching { app.iconLoader().mutate().apply { this.alpha = 255 } }.getOrNull()
            post {
                if (drawable != null && isAttachedToWindow) iconView.setImageDrawable(drawable)
            }
        }

        val label = TextView(context).apply {
            text = app.label
            textSize = 11f
            setTextColor(textColor)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(2f), dp(4f), dp(2f), 0)
        }
        cell.addView(label, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return AppCellRef(app, cell, bg)
    }

    /**
     * Seamless drag input forwarded from the bubble / side bar while the finger stays down.
     * Returns true when a haptic tick should play.
     */
    fun updateFinger(rawX: Float, rawY: Float): Boolean {
        if (!isAttachedToWindow || panel.width == 0) return false
        lastFingerX = rawX
        lastFingerY = rawY

        // 1. Check right-side A–Z rail first (forgiving horizontal grab margin).
        if (railContainer.visibility == View.VISIBLE && railContainer.height > 0) {
            railContainer.getLocationOnScreen(tempLoc)
            val railLeft = tempLoc[0] - dp(10f)
            val railRight = tempLoc[0] + railContainer.width + dp(18f)
            val railTop = tempLoc[1] - dp(8f)
            val railBottom = tempLoc[1] + railContainer.height + dp(8f)
            if (rawX in railLeft.toFloat()..railRight.toFloat() && rawY in railTop.toFloat()..railBottom.toFloat()) {
                clearHover()
                stopAutoScroll()
                return jumpToRailY(rawY - tempLoc[1])
            }
        }
        hideLetterBadge()

        // 2. Check proportional top/bottom edge auto-scroll zone directly over the list.
        scrollView.getLocationOnScreen(screenLoc)
        val inScrollX = rawX >= screenLoc[0] - dp(8f) && rawX <= screenLoc[0] + scrollView.width + dp(4f)
        val localY = rawY - screenLoc[1]
        val listH = scrollView.height.toFloat()
        val inScrollY = localY >= -dp(12f) && localY <= listH + dp(12f)
        if (inScrollX && inScrollY && listH > 0f) {
            val edgeZone = (listH * EDGE_ZONE_FRACTION).coerceIn(dpf(36f), dpf(68f))
            val speed = when {
                localY < edgeZone && scrollView.canScrollVertically(-1) -> {
                    val ratio = ((edgeZone - localY) / edgeZone).coerceIn(0.15f, 1.25f)
                    -dpf(MAX_SCROLL_SPEED_DP) * ratio * ratio
                }
                localY > listH - edgeZone && scrollView.canScrollVertically(1) -> {
                    val ratio = ((localY - (listH - edgeZone)) / edgeZone).coerceIn(0.15f, 1.25f)
                    dpf(MAX_SCROLL_SPEED_DP) * ratio * ratio
                }
                else -> 0f
            }
            if (speed != 0f) {
                val starting = autoScrollVelocityPx == 0f
                autoScrollVelocityPx = speed
                if (starting) {
                    mainHandler.removeCallbacks(autoScrollRunnable)
                    mainHandler.post(autoScrollRunnable)
                }
                // Fast scrolling clears selection to avoid accidental selection mid-scroll.
                if (kotlin.math.abs(speed) > dpf(6f)) {
                    clearHover()
                    return false
                }
            } else {
                stopAutoScroll()
            }
        } else {
            stopAutoScroll()
        }

        // 3. Highlight whichever visible app icon sits under the finger.
        val insideListY = rawY >= screenLoc[1] && rawY <= screenLoc[1] + scrollView.height
        val hit = if (insideListY) findAppAt(rawX, rawY) else null
        if (hit?.app?.key != hoveredCell?.app?.key) {
            setHovered(hit)
            return hit != null
        }
        return false
    }

    /**
     * Called when the seamless hold gesture lifts.
     * - If over an app icon: returns that [AppEntry] (caller closes overlay and launches).
     * - If outside the panel: calls [onDismiss] and returns null.
     * - If inside the panel (e.g. on the rail or search area): leaves the panel open for tapping.
     */
    fun finishFinger(rawX: Float, rawY: Float): AppEntry? {
        stopAutoScroll()
        hideLetterBadge()
        updateFinger(rawX, rawY)
        val picked = hoveredCell?.app
        clearHover()
        if (picked != null) return picked
        if (!isInsideView(panel, rawX, rawY, padX = dp(12f), padY = dp(12f))) {
            dismiss()
        }
        return null
    }

    fun cancelFinger() {
        stopAutoScroll()
        hideLetterBadge()
        clearHover()
    }

    private fun jumpToRailY(localY: Float): Boolean {
        val count = railContainer.childCount
        if (count == 0 || railContainer.height <= 0) return false
        val idx = ((localY / railContainer.height) * count).toInt().coerceIn(0, count - 1)
        val letter = (railContainer.getChildAt(idx) as? TextView)?.text?.toString() ?: return false
        showLetterBadge(letter, localY)
        if (letter != lastRailLetter) {
            lastRailLetter = letter
            updateRailHighlight(letter)
            letterViews[letter]?.let { header ->
                scrollView.scrollTo(0, header.top)
                updateFadeVisuals()
            }
            return true
        }
        return false
    }

    private fun showLetterBadge(letter: String, railLocalY: Float) {
        letterBadge.text = letter
        val lp = letterBadge.layoutParams as LayoutParams
        railContainer.getLocationOnScreen(tempLoc)
        val badgeH = lp.height
        val targetY = (tempLoc[1] + railLocalY - badgeH / 2f).toInt()
            .coerceIn(panelTopPx + dp(8f), panelTopPx + panel.height - badgeH - dp(8f))
        lp.topMargin = targetY
        letterBadge.layoutParams = lp
        letterBadge.visibility = View.VISIBLE
    }

    private fun hideLetterBadge() {
        if (letterBadge.visibility != View.GONE) letterBadge.visibility = View.GONE
        if (lastRailLetter != null) {
            lastRailLetter = null
            updateRailHighlight(null)
        }
    }

    private fun updateRailHighlight(active: String?) {
        railViews.forEach { (letter, tv) ->
            if (letter == active) {
                tv.setTextColor(accentColor)
                tv.alpha = 1f
            } else {
                tv.setTextColor(textColor)
                tv.alpha = 0.72f
            }
        }
    }

    private fun updateFadeVisuals() {
        val canUp = scrollView.canScrollVertically(-1)
        val canDown = scrollView.canScrollVertically(1)
        topFade.alpha = when {
            !canUp -> 0f
            autoScrollVelocityPx < 0f -> 1f
            else -> 0.75f
        }
        bottomFade.alpha = when {
            !canDown -> 0f
            autoScrollVelocityPx > 0f -> 1f
            else -> 0.75f
        }
    }

    private fun stopAutoScroll() {
        if (autoScrollVelocityPx != 0f) {
            autoScrollVelocityPx = 0f
            mainHandler.removeCallbacks(autoScrollRunnable)
            updateFadeVisuals()
        }
    }

    private fun findAppAt(rawX: Float, rawY: Float): AppCellRef? {
        for (cell in appCells) {
            if (isInsideView(cell.view, rawX, rawY)) return cell
        }
        return null
    }

    private fun setHovered(cell: AppCellRef?) {
        hoveredCell?.let { prev ->
            prev.bg.setColor(Color.TRANSPARENT)
            prev.bg.setStroke(0, Color.TRANSPARENT)
            prev.view.animate().scaleX(1f).scaleY(1f).setDuration(80L).start()
        }
        hoveredCell = cell
        cell?.let { next ->
            next.bg.setColor(hoverBgColor)
            next.bg.setStroke(dp(1.2f).coerceAtLeast(1), accentColor)
            next.view.animate().scaleX(1.07f).scaleY(1.07f).setDuration(90L).start()
        }
    }

    private fun clearHover() = setHovered(null)

    private fun isInsideView(view: View, rawX: Float, rawY: Float, padX: Int = 0, padY: Int = 0): Boolean {
        if (view.width == 0 || view.height == 0 || view.visibility != View.VISIBLE) return false
        view.getLocationOnScreen(tempLoc)
        val l = tempLoc[0] - padX
        val t = tempLoc[1] - padY
        val r = tempLoc[0] + view.width + padX
        val b = tempLoc[1] + view.height + padY
        return rawX >= l && rawX <= r && rawY >= t && rawY <= b
    }

    private fun handleRailTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (jumpToRailY(event.y) && Prefs.haptics(context)) {
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                hideLetterBadge()
                return true
            }
        }
        return false
    }

    private fun hideKeyboard() {
        val imm = context.getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(searchInput.windowToken, 0)
    }

    private fun dismiss() {
        stopAutoScroll()
        hideKeyboard()
        onDismiss()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            dismiss()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDetachedFromWindow() {
        stopAutoScroll()
        executor.shutdownNow()
        super.onDetachedFromWindow()
    }

    private fun withAlpha(color: Int, alpha: Int) = (color and 0x00FFFFFF) or (alpha shl 24)

    companion object {
        private const val FADE_HEIGHT_DP = 28f
        private const val RAIL_WIDTH_DP = 24f
        private const val EDGE_ZONE_FRACTION = 0.14f
        private const val MAX_SCROLL_SPEED_DP = 10f
        private const val AUTO_SCROLL_TICK_MS = 16L

        fun baseLayoutParams(screenW: Int, screenH: Int): WindowManager.LayoutParams =
            WindowManager.LayoutParams(
                screenW,
                screenH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                setFitInsetsTypes(0)
                setFitInsetsSides(0)
            }
    }
}
