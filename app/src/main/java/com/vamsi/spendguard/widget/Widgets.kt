package com.vamsi.spendguard.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.vamsi.spendguard.MainActivity
import com.vamsi.spendguard.R
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.logic.Budget

abstract class BaseWidget(private val kind: Int) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetUpdater.update(context, appWidgetManager, it, kind) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?,
    ) {
        WidgetUpdater.update(context, appWidgetManager, appWidgetId, kind)
    }
}

class LeftWidget : BaseWidget(WidgetUpdater.RING)
class WeekWidget : BaseWidget(WidgetUpdater.WEEK)
class BarWidget : BaseWidget(WidgetUpdater.BAR)

object WidgetUpdater {
    const val RING = 0
    const val WEEK = 1
    const val BAR = 2

    /** Called by Store whenever settings or transactions change. Does nothing if no widget is placed. */
    fun refreshAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val providers = listOf(
            LeftWidget::class.java to RING,
            WeekWidget::class.java to WEEK,
            BarWidget::class.java to BAR,
        )
        for ((cls, kind) in providers) {
            mgr.getAppWidgetIds(ComponentName(ctx, cls)).forEach { update(ctx, mgr, it, kind) }
        }
    }

    fun update(ctx: Context, mgr: AppWidgetManager, id: Int, kind: Int) {
        Store.init(ctx)
        val o = mgr.getAppWidgetOptions(id)
        val density = ctx.resources.displayMetrics.density
        val wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, if (kind == RING) 110 else 250)
        val hDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, when (kind) { WEEK -> 110; BAR -> 70; else -> 110 })
        var w = (wDp * density).toInt().coerceIn(140, 1000)
        var h = (hDp * density).toInt().coerceIn(100, 800)
        while (w * h * 4 > 1_800_000) { w = (w * 0.9f).toInt(); h = (h * 0.9f).toInt() }

        val now = System.currentTimeMillis()
        val txns = Store.txns.value
        val s = Budget.roll(Store.settings.value, txns, now)
        val sn = Budget.snap(s, txns, now)
        val bmp = when (kind) {
            RING -> WidgetRender.ring(w, h, sn)
            WEEK -> WidgetRender.week(w, h, sn)
            else -> WidgetRender.bar(w, h, sn)
        }

        val rv = RemoteViews(ctx.packageName, R.layout.widget_image)
        rv.setImageViewBitmap(R.id.img, bmp)
        rv.setOnClickPendingIntent(
            R.id.root,
            PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        mgr.updateAppWidget(id, rv)
    }
}
