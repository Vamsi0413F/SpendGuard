package com.vamsi.spendguard.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.vamsi.spendguard.data.Store

object Perms {
    fun listener(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    /** Usage Access: lets the app see which app is in front. Not an accessibility service. */
    @Suppress("DEPRECATION")
    fun usage(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29)
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        else
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun overlay(ctx: Context): Boolean = Settings.canDrawOverlays(ctx)

    fun sms(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
}

/** Permission rows, shared by onboarding and Settings. */
@Composable
fun PermissionRows() {
    val ctx = LocalContext.current
    val tick by Store.resumeTick.collectAsState()
    val listener = remember(tick) { Perms.listener(ctx) }
    val usage = remember(tick) { Perms.usage(ctx) }
    val overlay = remember(tick) { Perms.overlay(ctx) }
    val sms = remember(tick) { Perms.sms(ctx) }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        Store.resumeTick.value = Store.resumeTick.value + 1
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PermRow("Notification access", "Reads \"Paid ₹20 to…\" alerts to log spending", listener) {
            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        PermRow("Usage access", "Notices when a payment app opens. Never reads your screen", usage) {
            ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        PermRow("Display over other apps", "Lets the pause card open on top of Google Pay", overlay) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        PermRow("Bank SMS (optional)", "Adds exact balances from bank texts", sms) {
            smsLauncher.launch(Manifest.permission.RECEIVE_SMS)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "No accessibility service is used, so Google Pay and other banking apps keep working. " +
                "If a switch is greyed out: Settings → Apps → SpendGuard → ⋮ → Allow restricted settings, then try again.",
            style = T.cap,
        )
    }
}

@Composable
private fun PermRow(title: String, sub: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = T.body)
            Text(sub, style = T.cap)
        }
        Chip(if (on) "On" else "Set up", dot = if (on) Pal.Good else Pal.Warn)
    }
}
