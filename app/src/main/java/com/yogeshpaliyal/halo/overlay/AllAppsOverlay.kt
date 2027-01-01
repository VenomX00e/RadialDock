package com.yogeshpaliyal.halo.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.Prefs
import cu.axel.smartdock.R
import java.util.concurrent.Executors

/**
 * Floating alphabetical app drawer opened by holding the All apps quick action for 2 seconds.
 * No screen darkening; tapping outside or pressing Back dismisses it.
 */
@SuppressLint("ViewConstructor")
class AllAppsOverlay(
    context: Context,
    private val allApps: List<AppEntry>,
    private val onRightEdge: Boolean,
    private val anchorScreenY: Float,
    private val topInset: Int,
    private val bottomInset: Int,
    private val onPick: (AppEntry) -> Unit,
    private val onDismiss: () -> Unit,
    private val onRequestFocus: (Boolean) -> Unit,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = (v * density).toInt()

    private val theme = run {
        BubblePalette.refresh(context)
        DialColors.of(Prefs.dialTheme(context), Prefs.bubblePalette(context))
    }
    private val panelColor = withMinAlpha(theme.band, 232)
    private val textColor = if (Prefs.dialTheme(context) == DialTheme.DAYLIGHT) 0xFF14121F.toInt() else 0xFFF3F4F6.toInt()
    private val subTextColor = (textColor and 0x00FFFFFF) or (0x99 shl 24)
    private val accentColor = theme.pill
    private val strokeColor = if (theme.edgeOuter != 0) theme.edgeOuter else 0x40FFFFFF
    private val columns = if (resources.configuration.screenWidthDp >= 560) 4 else 3

    private val executor = Executors.newSingleThreadExecutor()
    private val scrollView: ScrollView
    private val listContainer: LinearLayout
    private val railContainer: LinearLayout
    private val searchInput: EditText
    private val emptyText: TextView
    private val letterViews = LinkedHashMap<String, View>()
    private var lastRailLetter: String? = null
    private var focusRequested = false

    private val sortedApps: List<AppEntry> = allApps
        .filter { it.isApp }
        .sortedWith(compareBy({ it.label.lowercase() }, { it.isWork }))

    init {
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener { dismiss() }

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val availableH = (screenH - topInset - bottomInset - dp(32f)).coerceAtLeast(dp(260f))
        val panelW = minOf(dp(360f), (screenW * 0.84f).toInt()).coerceAtLeast(dp(260f))
        val panelH = minOf(dp(520f), (availableH * 0.82f).toInt()).coerceAtLeast(dp(260f))

        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true // Swallow clicks inside panel so backdrop click doesn't dismiss.
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24f).toFloat()
                setColor(panelColor)
                setStroke(dp(1.2f).coerceAtLeast(1), strokeColor)
            }
            elevation = dp(12f).toFloat()
            setPadding(dp(12f), dp(12f), dp(6f), dp(12f))
        }

        // Top search bar + close button
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4f), 0, dp(6f), dp(10f))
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
                cornerRadius = dp(14f).toFloat()
                setColor((textColor and 0x00FFFFFF) or (0x18 shl 24))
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
            setPadding(dp(12f), dp(2f), dp(6f), dp(2f))
            setOnClickListener { dismiss() }
        }
        header.addView(closeBtn)
        panel.addView(header)

        // Body: scrollable alphabetical grid + A–Z quick-jump rail
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, dp(4f), dp(8f))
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
        }
        railContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            setOnTouchListener { v, event ->
                handleRailTouch(v, event)
            }
        }
        body.addView(
            scrollView,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f),
        )
        body.addView(
            railContainer,
            LinearLayout.LayoutParams(dp(22f), ViewGroup.LayoutParams.MATCH_PARENT),
        )
        panel.addView(
            body,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )

        val maxTop = (screenH - bottomInset - panelH - dp(16f)).coerceAtLeast(topInset + dp(16f))
        val topMargin = (anchorScreenY.toInt() - panelH / 2).coerceIn(topInset + dp(16f), maxTop)
        val lp = LayoutParams(panelW, panelH).apply {
            gravity = Gravity.TOP or if (onRightEdge) Gravity.END else Gravity.START
            this.topMargin = topMargin
            if (onRightEdge) marginEnd = dp(16f) else marginStart = dp(16f)
        }
        addView(panel, lp)

        alpha = 0f
        translationX = if (onRightEdge) dp(24f).toFloat() else -dp(24f).toFloat()
        renderApps("")
        animate().alpha(1f).translationX(0f).setDuration(180L).start()
    }

    private fun renderApps(query: String) {
        listContainer.removeAllViews()
        railContainer.removeAllViews()
        letterViews.clear()
        val q = query.lowercase()
        val filtered = if (q.isEmpty()) sortedApps else sortedApps.filter { it.label.lowercase().contains(q) }
        if (filtered.isEmpty()) {
            emptyText.visibility = View.VISIBLE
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
                setPadding(dp(8f), dp(8f), dp(8f), dp(4f))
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
                    row.addView(buildAppCell(app), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
                repeat(columns - rowApps.size) {
                    row.addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
                }
                listContainer.addView(row)
            }

            // Letter pill in A–Z rail
            val railItem = TextView(context).apply {
                text = letter
                textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(subTextColor)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f,
                )
            }
            railContainer.addView(railItem)
        }
        railContainer.visibility = if (q.isEmpty() && sortedKeys.size > 1) View.VISIBLE else View.GONE
        scrollView.scrollTo(0, 0)
    }

    private fun buildAppCell(app: AppEntry): View {
        val cell = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12f).toFloat()
                setColor(Color.TRANSPARENT)
            }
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
        return cell
    }

    private fun handleRailTouch(rail: View, event: MotionEvent): Boolean {
        val count = railContainer.childCount
        if (count == 0 || rail.height <= 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val idx = ((event.y / rail.height) * count).toInt().coerceIn(0, count - 1)
                val letter = (railContainer.getChildAt(idx) as? TextView)?.text?.toString() ?: return true
                if (letter != lastRailLetter) {
                    lastRailLetter = letter
                    letterViews[letter]?.let { header ->
                        scrollView.scrollTo(0, header.top)
                        if (Prefs.haptics(context)) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                lastRailLetter = null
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
        executor.shutdownNow()
        super.onDetachedFromWindow()
    }

    private fun withMinAlpha(color: Int, minAlpha: Int): Int {
        val a = maxOf(Color.alpha(color), minAlpha)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    companion object {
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
