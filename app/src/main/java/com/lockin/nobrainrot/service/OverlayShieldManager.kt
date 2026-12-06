package com.lockin.nobrainrot.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.lockin.nobrainrot.data.model.SupportedApp
import com.lockin.nobrainrot.detector.RectBounds

/**
 * Renders TYPE_ACCESSIBILITY_OVERLAY views directly from AccessibilityService:
 * 1. Lightweight inline shield cards over Shorts/Reels shelves in feeds.
 * 2. Full-screen blocking shield over active Shorts/Reels viewers & tabs, which works
 *    reliably across Android 9-17 and OEM ROMs (e.g. ColorOS/OnePlus) without BAL blocks.
 */
class OverlayShieldManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val inlineOverlays = mutableListOf<View>()
    private var fullScreenOverlay: View? = null
    private var lastRegionsKey: String = ""

    val isFullScreenShowing: Boolean
        get() = fullScreenOverlay != null

    fun showInlineShields(app: SupportedApp, regions: List<RectBounds>) {
        if (isFullScreenShowing) return
        if (regions.isEmpty()) {
            clearInlineShields()
            return
        }

        val key = "${app.name}:${regions.joinToString("|") { "${it.left},${it.top},${it.right},${it.bottom}" }}"
        if (key == lastRegionsKey && inlineOverlays.isNotEmpty()) {
            return
        }

        clearInlineShields()
        lastRegionsKey = key

        for (bounds in regions.take(4)) {
            if (!bounds.isValid) continue
            val shieldView = createInlineShieldView(app)
            val params = WindowManager.LayoutParams(
                bounds.width,
                bounds.height,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = bounds.left
                y = bounds.top
            }

            runCatching {
                windowManager.addView(shieldView, params)
                inlineOverlays.add(shieldView)
            }
        }
    }

    fun clearInlineShields() {
        if (inlineOverlays.isEmpty()) {
            lastRegionsKey = ""
            return
        }
        for (view in inlineOverlays) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        inlineOverlays.clear()
        lastRegionsKey = ""
    }

    fun showFullScreenBlocker(
        app: SupportedApp,
        blockedToday: Int,
        streakDays: Int,
        onGoBack: () -> Unit,
        onReturnToStudying: () -> Unit,
        onOpenSettings: () -> Unit
    ) {
        if (fullScreenOverlay != null) return
        clearInlineShields()

        val overlayView = createFullScreenBlockerView(
            app = app,
            blockedToday = blockedToday,
            streakDays = streakDays,
            onGoBack = onGoBack,
            onReturnToStudying = onReturnToStudying,
            onOpenSettings = onOpenSettings
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        val added = runCatching {
            windowManager.addView(overlayView, params)
            fullScreenOverlay = overlayView
        }.isSuccess

        if (!added) {
            fullScreenOverlay = null
        }
    }

    fun dismissFullScreenBlocker() {
        val current = fullScreenOverlay ?: return
        fullScreenOverlay = null
        runCatching { windowManager.removeViewImmediate(current) }
    }

    fun clearAll() {
        clearInlineShields()
        dismissFullScreenBlocker()
    }

    private fun createInlineShieldView(app: SupportedApp): View {
        val density = context.resources.displayMetrics.density
        val padH = (16 * density).toInt()
        val padV = (14 * density).toInt()
        val radius = 16 * density
        val strokeWidth = (1.5f * density).toInt().coerceAtLeast(1)

        val backgroundDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor("#F50C0E16"))
            setStroke(strokeWidth, Color.parseColor("#8B5CF6"))
        }

        val titleView = TextView(context).apply {
            text = "${app.displayName} ${app.shortFormLabel} Hidden"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val subtitleView = TextView(context).apply {
            text = "LOCK IN • Keep scrolling for lectures & normal posts"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(0, (4 * density).toInt(), 0, 0)
        }

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = backgroundDrawable
            setPadding(padH, padV, padH, padV)
            addView(titleView)
            addView(subtitleView)
        }
    }

    private fun createFullScreenBlockerView(
        app: SupportedApp,
        blockedToday: Int,
        streakDays: Int,
        onGoBack: () -> Unit,
        onReturnToStudying: () -> Unit,
        onOpenSettings: () -> Unit
    ): View {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val root = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
                if (event?.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onGoBack()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusableInTouchMode = true
            requestFocus()
            isClickable = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#FF090A0F"),
                    Color.parseColor("#FF101325"),
                    Color.parseColor("#FF090A0F")
                )
            )
            setPadding(dp(24), dp(52), dp(24), dp(36))
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Top badge
        val badgeView = TextView(context).apply {
            text = "${app.displayName} ${app.shortFormLabel} Blocked"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 50f * density
                setColor(Color.parseColor("#231942"))
                setStroke(dp(1), Color.parseColor("#8B5CF6"))
            }
        }

        // Center content
        val centerBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val emblem = TextView(context).apply {
            text = "LOCKED IN"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(10), dp(18), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f * density
                setColor(Color.parseColor("#0F2537"))
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
        }

        val headline = TextView(context).apply {
            text = "STOP SCROLLING.\nSTART BUILDING YOUR FUTURE."
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, dp(22), 0, dp(12))
        }

        val subtitle = TextView(context).apply {
            text = "Those 30 seconds won't get you closer to your dreams. Get back to work."
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), dp(22))
        }

        val quoteCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 16f * density
                setColor(Color.parseColor("#12141F"))
                setStroke(dp(1), Color.parseColor("#262A40"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val quoteText = TextView(context).apply {
            text = QUOTES.random()
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(typeface, Typeface.ITALIC)
            gravity = Gravity.CENTER
        }

        val statsText = TextView(context).apply {
            text = "Blocked today: $blockedToday   •   Streak: ${streakDays.coerceAtLeast(1)}d"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }

        quoteCard.addView(quoteText)
        quoteCard.addView(statsText)

        centerBox.addView(emblem)
        centerBox.addView(headline)
        centerBox.addView(subtitle)
        centerBox.addView(quoteCard)

        // Bottom buttons
        val buttonBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val returnButton = Button(context).apply {
            text = "Return to Studying"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f * density
                setColor(Color.parseColor("#8B5CF6"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
            setOnClickListener { onReturnToStudying() }
        }

        val goBackButton = Button(context).apply {
            text = "Go Back"
            isAllCaps = false
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f * density
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            ).apply {
                topMargin = dp(12)
            }
            setOnClickListener { onGoBack() }
        }

        val settingsButton = TextView(context).apply {
            text = "Disable Blocking (only through settings)"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(16), dp(12), dp(4))
            setOnClickListener { onOpenSettings() }
        }

        buttonBox.addView(returnButton)
        buttonBox.addView(goBackButton)
        buttonBox.addView(settingsButton)

        container.addView(badgeView)
        container.addView(centerBox)
        container.addView(buttonBox)
        root.addView(container)

        return root
    }

    companion object {
        private val QUOTES = listOf(
            "\"Discipline is choosing between what you want now and what you want most.\"",
            "\"Every problem you solve today compounds into confidence on exam day.\"",
            "\"Algorithms are engineered to steal your hours. Own your attention.\"",
            "\"Greatness is built in quiet, unglamorous study blocks — not 30-second loops.\"",
            "\"Your future self is watching what you do with the next 15 minutes.\"",
            "\"Do not trade long-term mastery for cheap dopamine.\"",
            "\"Less scrolling. More solving. More living.\""
        )
    }
}
