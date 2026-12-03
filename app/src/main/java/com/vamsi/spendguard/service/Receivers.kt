package com.vamsi.spendguard.service

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.vamsi.spendguard.data.Packages
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.logic.Parser

/** Reads "Paid ₹20 to ..." style notifications from payment and bank apps. */
class TxnListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (n.packageName == packageName) return
        Store.init(this)
        if (!Packages.listensTo(n.packageName, Store.settings.value.guardApps)) return
        val e = n.notification.extras
        val text = listOfNotNull(
            e.getCharSequence(Notification.EXTRA_TITLE),
            e.getCharSequence(Notification.EXTRA_TEXT),
            e.getCharSequence(Notification.EXTRA_BIG_TEXT),
        ).joinToString(" ")
        Parser.parse(text, n.postTime)?.let { Store.addTxn(it) }
    }
}

/** Reads bank SMS (they often include the available balance). */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        Store.init(context)
        val body = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            .joinToString("") { it.messageBody ?: "" }
        Parser.parse(body, System.currentTimeMillis())?.let { Store.addTxn(it) }
    }
}
