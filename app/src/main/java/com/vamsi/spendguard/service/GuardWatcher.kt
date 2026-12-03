package com.vamsi.spendguard.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.vamsi.spendguard.MainActivity
import com.vamsi.spendguard.R
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.logic.Budget
import com.vamsi.spendguard.logic.money
import com.vamsi.spendguard.ui.Perms

/**
 * Replaces the old accessibility service. It only asks Android "which app is in front?" using
 * Usage Access, so Google Pay and other banking apps keep working normally.
 * When a guarded app comes to the front it opens GuardActivity (the pause card).
 * Its notification doubles as a live "₹X left this week" readout.
 */
class GuardWatcher : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastQuery = 0L
    private var current: String? = null
    private var lastNotify = 0L

    private val tick = object : Runnable {
        override fun run() {
            runCatching { poll() }
            handler.postDelayed(this, interval())
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Store.init(this)
        val n = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun interval(): Long {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        return if (pm.isInteractive) 600L else 4000L
    }

    @Suppress("DEPRECATION")
    private fun poll() {
        val now = System.currentTimeMillis()
        val usm = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        val from = if (lastQuery == 0L) now - 10_000 else lastQuery - 500
        val events = usm.queryEvents(from, now)
        val e = UsageEvents.Event()
        var newest: String? = null
        var newestTs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND && e.timeStamp >= newestTs) {
                newest = e.packageName
                newestTs = e.timeStamp
            }
        }
        lastQuery = now

        if (newest != null && newest != current) {
            current = newest
            onForeground(newest, now)
        }
        if (now - lastNotify > 60_000) refreshNotification()
    }

    private fun onForeground(pkg: String, now: Long) {
        Store.rollWeek()
        val s = Store.settings.value
        if (!s.guardEnabled || !s.onboarded || pkg !in s.guardApps) return
        if (now < s.passUntil) return
        // "Display over other apps" is what allows starting an activity from the background.
        if (!Settings.canDrawOverlays(this)) return
        startActivity(
            Intent(this, GuardActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra("pkg", pkg),
        )
        refreshNotification()
    }

    private fun refreshNotification() {
        lastNotify = System.currentTimeMillis()
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "SpendGuard status", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
                description = "Shows how much you can still spend this week"
            },
        )
        val now = System.currentTimeMillis()
        val s = Budget.roll(Store.settings.value, Store.txns.value, now)
        val sn = Budget.snap(s, Store.txns.value, now)
        val title = if (!s.onboarded) "SpendGuard" else if (sn.left <= 0.0) "Weekly limit reached" else "${money(sn.left)} left this week"
        val text = if (!s.onboarded) "Open the app to finish setup"
        else "${money(maxOf(0.0, sn.spendable))} above your minimum balance"
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "spendguard_status"
        private const val NOTIF_ID = 7

        /** Safe to call often. Starts the watcher only if Usage Access has been granted. */
        fun ensureRunning(ctx: Context) {
            if (!Perms.usage(ctx)) return
            runCatching {
                ContextCompat.startForegroundService(ctx, Intent(ctx, GuardWatcher::class.java))
            }
        }
    }
}

/** Restarts the watcher after the phone reboots. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) GuardWatcher.ensureRunning(context)
    }
}
