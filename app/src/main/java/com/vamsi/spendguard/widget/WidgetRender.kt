package com.vamsi.spendguard.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.vamsi.spendguard.logic.Level
import com.vamsi.spendguard.logic.Snap
import com.vamsi.spendguard.logic.money
import com.vamsi.spendguard.ui.Pal
import com.vamsi.spendguard.ui.levelColor
import kotlin.math.max
import kotlin.math.min

/** Draws each widget as one crisp bitmap, using the same palette as the app. */
object WidgetRender {
    private fun fill(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; style = Paint.Style.FILL }

    private fun stroke(c: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c; style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND
    }

    private fun txt(c: Int, size: Float, align: Paint.Align = Paint.Align.LEFT, bold: Boolean = true) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = c; textSize = size; textAlign = align
            typeface = Typeface.create("sans-serif-medium", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun fit(p: Paint, s: String, maxW: Float) {
        while (p.measureText(s) > maxW && p.textSize > 4f) p.textSize *= 0.93f
    }

    private fun card(c: Canvas, w: Int, h: Int, r: Float) {
        val rect = RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f)
        c.drawRoundRect(rect, r, r, fill(Pal.Card.toArgb()))
        c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = Pal.Stroke.toArgb()
        })
    }

    private fun status(sn: Snap) = when {
        sn.left <= 0.0 -> "Limit reached"
        sn.level == Level.BAD -> "Almost out"
        sn.level == Level.WARN -> "Slow down"
        else -> "On track"
    }

    private fun leftFraction(sn: Snap) =
        if (sn.budget > 0) (sn.left / sn.budget).toFloat().coerceIn(0f, 1f) else 0f

    /** 2x2: ring gauge with the amount in the middle. */
    fun ring(w: Int, h: Int, sn: Snap): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val u = min(w, h) / 100f
        card(c, w, h, u * 18f)
        val accent = levelColor(sn.level).toArgb()
        val cx = w / 2f
        val cy = h / 2f
        val d = min(w, h) - u * 30f
        val sw = u * 8.5f
        val rect = RectF(cx - d / 2, cy - d / 2 + u, cx + d / 2, cy + d / 2 + u)
        c.drawArc(rect, 135f, 270f, false, stroke(Pal.Track.toArgb(), sw))
        val f = leftFraction(sn)
        if (f > 0.002f) c.drawArc(rect, 135f, 270f * f, false, stroke(accent, sw))

        val amt = money(sn.left)
        val ap = txt(Pal.Text.toArgb(), u * 19f, Paint.Align.CENTER)
        fit(ap, amt, d * 0.78f)
        c.drawText(amt, cx, cy + u * 5f, ap)
        c.drawText("left this week", cx, cy + u * 17f, txt(Pal.Muted.toArgb(), u * 7.5f, Paint.Align.CENTER, false))
        return bmp
    }

    /** 4x2: amount and status on the left, Monday to Sunday bars on the right. */
    fun week(w: Int, h: Int, sn: Snap): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val u = h / 100f
        card(c, w, h, u * 20f)
        val pad = u * 9f
        val accent = levelColor(sn.level).toArgb()

        c.drawText("LEFT THIS WEEK", pad, pad + u * 8f,
            txt(Pal.Muted.toArgb(), u * 8f).apply { letterSpacing = 0.12f })

        val amt = money(sn.left)
        val ap = txt(Pal.Text.toArgb(), u * 30f)
        fit(ap, amt, w * 0.40f)
        c.drawText(amt, pad, pad + u * 42f, ap)

        val sub = "of ${money(sn.budget)} · ${sn.daysLeft}d to reset"
        val sp = txt(Pal.Muted.toArgb(), u * 8.5f, Paint.Align.LEFT, false)
        fit(sp, sub, w * 0.40f)
        c.drawText(sub, pad, pad + u * 57f, sp)

        c.drawCircle(pad + u * 3f, h - pad - u * 4.2f, u * 3f, fill(accent))
        c.drawText(status(sn), pad + u * 10f, h - pad - u * 1.2f, txt(Pal.Text.toArgb(), u * 9f))

        val x0 = w * 0.50f
        val x1 = w - pad
        val top = pad + u * 6f
        val bottom = h - pad - u * 15f
        val n = 7
        val gap = u * 3.5f
        val bw = (x1 - x0 - gap * (n - 1)) / n
        val mx = max(1.0, sn.daily.maxOrNull() ?: 0.0)
        val letters = listOf("M", "T", "W", "T", "F", "S", "S")
        for (i in 0 until n) {
            val x = x0 + i * (bw + gap)
            val bh = if (i > sn.todayIdx) u * 4f else max(u * 4f, ((bottom - top) * (sn.daily[i] / mx)).toFloat())
            val color = when {
                i == sn.todayIdx -> accent
                i > sn.todayIdx -> Pal.Track.toArgb()
                else -> (Pal.Text.toArgb() and 0x00FFFFFF) or (0x42 shl 24)
            }
            c.drawRoundRect(RectF(x, bottom - bh, x + bw, bottom), bw / 2.6f, bw / 2.6f, fill(color))
            c.drawText(
                letters[i], x + bw / 2f, h - pad - u * 2f,
                txt(if (i == sn.todayIdx) Pal.Text.toArgb() else Pal.Muted.toArgb(), u * 8f, Paint.Align.CENTER),
            )
        }
        return bmp
    }

    /** 4x1: one slim line with a draining progress bar. */
    fun bar(w: Int, h: Int, sn: Snap): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val u = h / 100f
        card(c, w, h, u * 30f)
        val pad = u * 16f
        val accent = levelColor(sn.level).toArgb()

        val amt = money(sn.left)
        val ap = txt(Pal.Text.toArgb(), u * 34f)
        fit(ap, amt, w * 0.30f)
        val baseline = u * 56f
        c.drawText(amt, pad, baseline, ap)
        val lp = txt(Pal.Muted.toArgb(), u * 15f, Paint.Align.LEFT, false)
        c.drawText("left this week", pad + ap.measureText(amt) + u * 8f, baseline, lp)

        val right = "${money(max(0.0, sn.spendable))} above min"
        val rp = txt(Pal.Muted.toArgb(), u * 14f, Paint.Align.RIGHT, false)
        fit(rp, right, w * 0.30f)
        c.drawText(right, w - pad, baseline, rp)

        val bh = u * 9f
        val by = h - pad - bh * 0.5f
        val track = RectF(pad, by - bh / 2, w - pad, by + bh / 2)
        c.drawRoundRect(track, bh / 2, bh / 2, fill(Pal.Track.toArgb()))
        val f = leftFraction(sn)
        if (f > 0.002f) {
            c.drawRoundRect(RectF(pad, track.top, pad + (w - 2 * pad) * f, track.bottom), bh / 2, bh / 2, fill(accent))
        }
        return bmp
    }
}
