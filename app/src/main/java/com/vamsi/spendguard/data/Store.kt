package com.vamsi.spendguard.data

import android.content.Context
import com.vamsi.spendguard.logic.Budget
import com.vamsi.spendguard.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

/** Tiny local store: settings in SharedPreferences, transactions in a JSON file. */
object Store {
    private var app: Context? = null

    val txns = MutableStateFlow<List<Txn>>(emptyList())
    val settings = MutableStateFlow(AppSettings())

    /** Bumped from MainActivity.onResume so permission rows refresh after returning from system settings. */
    val resumeTick = MutableStateFlow(0)

    private fun prefs() = app!!.getSharedPreferences("spendguard", Context.MODE_PRIVATE)
    private fun file() = File(app!!.filesDir, "txns.json")

    @Synchronized
    fun init(ctx: Context) {
        if (app != null) return
        app = ctx.applicationContext
        settings.value = runCatching {
            AppSettings.fromJson(JSONObject(prefs().getString("settings", "{}") ?: "{}"))
        }.getOrDefault(AppSettings())
        txns.value = runCatching {
            val f = file()
            if (!f.exists()) emptyList() else {
                val a = JSONArray(f.readText())
                (0 until a.length()).map { Txn.fromJson(a.getJSONObject(it)) }
            }
        }.getOrDefault(emptyList())
        rollWeek()
    }

    private fun persistSettings() {
        prefs().edit().putString("settings", settings.value.toJson().toString()).apply()
        app?.let { runCatching { WidgetUpdater.refreshAll(it) } }
    }

    private fun persistTxns() {
        val a = JSONArray()
        txns.value.forEach { a.put(it.toJson()) }
        file().writeText(a.toString())
        app?.let { runCatching { WidgetUpdater.refreshAll(it) } }
    }

    @Synchronized
    fun update(f: (AppSettings) -> AppSettings) {
        settings.value = f(settings.value)
        persistSettings()
    }

    @Synchronized
    fun rollWeek() {
        val s = settings.value
        val n = Budget.roll(s, txns.value, System.currentTimeMillis())
        if (n != s) {
            settings.value = n
            persistSettings()
        }
    }

    /** Call after changing balance, minimum, income day or allowance. */
    @Synchronized
    fun recalcBudget() {
        update { Budget.reset(it, txns.value, System.currentTimeMillis()) }
    }

    /** Returns false if it looked like a duplicate (same payment seen via notification and SMS). */
    @Synchronized
    fun addTxn(t: Txn): Boolean {
        val list = txns.value
        val dup = t.source != "manual" && list.any {
            it.source != "manual" && it.isDebit == t.isDebit &&
                abs(it.amount - t.amount) < 0.005 && abs(it.ts - t.ts) < 120_000
        }
        if (dup) {
            t.balanceAfter?.let { b -> update { it.copy(balance = b) } }
            return false
        }
        txns.value = (list + t).sortedByDescending { it.ts }
        persistTxns()
        update { s ->
            s.copy(balance = t.balanceAfter ?: if (t.isDebit) s.balance - t.amount else s.balance + t.amount)
        }
        return true
    }

    @Synchronized
    fun deleteTxn(id: Long) {
        val t = txns.value.firstOrNull { it.id == id } ?: return
        txns.value = txns.value.filter { it.id != id }
        persistTxns()
        update { s -> s.copy(balance = if (t.isDebit) s.balance + t.amount else s.balance - t.amount) }
    }
}
