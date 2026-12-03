package com.vamsi.spendguard.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.vamsi.spendguard.service.GuardService

object Perms {
    fun listener(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun accessibility(ctx: Context): Boolean {
        val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val cn = ComponentName(ctx, GuardService::class.java)
        return enabled.split(':').any {
            it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true)
        }
    }

    fun sms(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
}

/** Three permission rows, shared by onboarding and Settings. */
@Composable
fun PermissionRows() {
    val ctx = LocalContext.current
    val tick by Store.resumeTick.collectAsState()
    val listener = remember(tick) { Perms.listener(ctx) }
    val access = remember(tick) { Perms.accessibility(ctx) }
    val sms = remember(tick) { Perms.sms(ctx) }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        Store.resumeTick.value = Store.resumeTick.value + 1
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PermRow("Notification access", "Reads \"Paid ₹20 to…\" alerts to log spending", listener) {
            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        PermRow("Accessibility", "Shows your allowance when a payment app opens", access) {
            ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        PermRow("Bank SMS (optional)", "Adds exact balances from bank texts", sms) {
            smsLauncher.launch(Manifest.permission.RECEIVE_SMS)
        }
        Spacer(Modifier.height(2.dp))
        Text(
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
