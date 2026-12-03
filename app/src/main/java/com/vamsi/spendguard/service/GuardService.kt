package com.vamsi.spendguard.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.vamsi.spendguard.data.GuardMode
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.logic.Budget
import com.vamsi.spendguard.logic.Level
import com.vamsi.spendguard.logic.money
import com.vamsi.spendguard.ui.Pal

/**
 * Watches which app is in front. When a guarded payment app opens, shows a bottom card with the
 * remaining weekly allowance. It never reads screen content (canRetrieveWindowContent = false).
 */
class GuardService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var overlay: View? = null
    private var shownFor: String? = null
    private var countdown: Runnable? = null

    private val wm get() = getSystemService(WINDOW_SERVICE) as WindowManager

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null || e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" ||
            pkg.contains("inputmethod") || pkg.contains("keyboard")
        ) return

        Store.init(this)
        val s = Store.settings.value
        if (pkg in s.guardApps) {
            Store.rollWeek()
            if (!s.guardEnabled || !s.onboarded) return
            if (System.currentTimeMillis() < s.passUntil) return
            if (shownFor == pkg && overlay != null) return
            show(pkg)
        } else {
            hide()
        }
    }

    override fun onInterrupt() = hide()

    override fun onDestroy() {
        hide()
        super.onDestroy()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun pill(fill: Int, stroke: Int? = null, radius: Int = 100) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun label(text: String, size: Float, color: Color, bold: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color.toArgb())
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    private fun show(pkg: String) {
        hide()
        val s = Store.settings.value
        val sn = Budget.snap(s, Store.txns.value, System.currentTimeMillis())
        val strict = s.mode == GuardMode.STRICT && sn.left <= 0.0
        val accent = when (sn.level) { Level.GOOD -> Pal.Good; Level.WARN -> Pal.Warn; Level.BAD -> Pal.Bad }

        val root = FrameLayout(this).apply {
            setBackgroundColor(0xCC03100B.toInt())
            isClickable = true
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pill(Pal.Card.toArgb(), Pal.Stroke.toArgb(), 28)
            setPadding(dp(24), dp(24), dp(24), dp(20))
        }

        card.addView(label("SPENDGUARD", 11f, Pal.Muted, true).apply { letterSpacing = 0.14f })
        card.addView(label(
            if (sn.left <= 0.0) "Limit reached" else "${money(sn.left)} left",
            38f, accent, true,
        ).apply { setPadding(0, dp(6), 0, 0) })
        card.addView(label(
            if (sn.left <= 0.0) "You've used ${money(sn.spent)} of this week's ${money(sn.budget)}."
            else "this week · ${money(sn.spent)} of ${money(sn.budget)} used",
            14f, Pal.Muted,
        ).apply { setPadding(0, dp(2), 0, dp(14)) })

        // progress bar
        val used = if (sn.budget > 0) (sn.spent / sn.budget).toFloat().coerceIn(0f, 1f) else 1f
        card.addView(LinearLayout(this).apply {
            weightSum = 1f
            background = pill(Pal.Track.toArgb(), null, 6)
            addView(View(context).apply { background = pill(accent.toArgb(), null, 6) },
                LinearLayout.LayoutParams(0, dp(8), used))
            addView(View(context), LinearLayout.LayoutParams(0, dp(8), 1f - used))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)))

        card.addView(label(
            "${money(maxOf(0.0, sn.spendable))} above your minimum balance",
            13f, Pal.Text,
        ).apply { setPadding(0, dp(14), 0, dp(20)) })

        // primary: walk away
        val primary = label(if (strict) "Go back" else "Not now", 16f, Pal.Bg, true).apply {
            gravity = Gravity.CENTER
            background = pill(Pal.Good.toArgb())
            setOnClickListener { performGlobalAction(GLOBAL_ACTION_HOME); hide() }
        }
        card.addView(primary, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(54)))

        // secondary: continue after a short wait
        var left = if (strict) 15 else 5
        val base = if (strict) "Emergency unlock" else "Pay anyway"
        val secondary = label("$base ($left)", 15f, Pal.Text, true).apply {
            gravity = Gravity.CENTER
            alpha = 0.45f
            isEnabled = false
            background = pill(Pal.Surface.toArgb(), Pal.Stroke.toArgb())
            setOnClickListener {
                val minutes = if (strict) 5 else 3
                Store.update { it.copy(passUntil = System.currentTimeMillis() + minutes * 60_000L) }
                hide()
            }
        }
        card.addView(secondary, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)).apply {
            topMargin = dp(10)
        })

        val tick = object : Runnable {
            override fun run() {
                left -= 1
                if (left > 0) {
                    secondary.text = "$base ($left)"
                    handler.postDelayed(this, 1000)
                } else {
                    secondary.text = base
                    secondary.alpha = 1f
                    secondary.isEnabled = true
                }
            }
        }
        countdown = tick
        handler.postDelayed(tick, 1000)

        root.addView(card, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM,
        ).apply { setMargins(dp(12), 0, dp(12), dp(16)) })

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        runCatching { wm.addView(root, lp) }.onFailure { return }
        overlay = root
        shownFor = pkg

        card.translationY = dp(420).toFloat()
        card.alpha = 0f
        card.animate().translationY(0f).alpha(1f).setDuration(320)
            .setInterpolator(DecelerateInterpolator(2f)).start()
        root.alpha = 0f
        root.animate().alpha(1f).setDuration(200).start()
    }

    private fun hide() {
        countdown?.let { handler.removeCallbacks(it) }
        countdown = null
        overlay?.let { v -> runCatching { wm.removeView(v) } }
        overlay = null
        shownFor = null
    }
}
