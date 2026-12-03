package com.vamsi.spendguard.data

import org.json.JSONArray
import org.json.JSONObject

data class Txn(
    val id: Long,
    val amount: Double,
    val isDebit: Boolean,
    val payee: String,
    val ts: Long,
    val balanceAfter: Double? = null,
    val source: String = "auto",
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("a", amount).put("d", isDebit)
        .put("p", payee).put("t", ts).put("s", source)
        .also { if (balanceAfter != null) it.put("b", balanceAfter) }

    companion object {
        fun fromJson(o: JSONObject) = Txn(
            id = o.getLong("id"),
            amount = o.getDouble("a"),
            isDebit = o.getBoolean("d"),
            payee = o.getString("p"),
            ts = o.getLong("t"),
            balanceAfter = if (o.has("b")) o.getDouble("b") else null,
            source = o.optString("s", "auto"),
        )
    }
}

enum class GuardMode { STRICT, GENTLE }

data class PayeeRule(val keyword: String, val weeklyCap: Double)

object Packages {
    /** Payment apps that trigger the overlay by default. Editable in Settings. */
    val defaultGuard = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                         // PhonePe
        "net.one97.paytm",                         // Paytm
        "in.org.npci.upiapp",                      // BHIM
    )

    private val hints = listOf("pay", "upi", "bank", "money", "wallet", "cred", "paisa", "bhim", "finance")

    /** Which apps' notifications we try to read transactions from. */
    fun listensTo(pkg: String, guard: Set<String>): Boolean =
        pkg in guard || hints.any { pkg.contains(it, ignoreCase = true) }
}

data class AppSettings(
    val onboarded: Boolean = false,
    val balance: Double = 0.0,
    val minBalance: Double = 0.0,
    val incomeDay: Int = 1,
    val autoAllowance: Boolean = true,
    val manualAllowance: Double = 300.0,
    val rollover: Boolean = true,
    val mode: GuardMode = GuardMode.GENTLE,
    val guardEnabled: Boolean = true,
    val weekStart: Long = 0L,
    val weekBudget: Double = 0.0,
    val passUntil: Long = 0L,
    val rules: List<PayeeRule> = emptyList(),
    val guardApps: Set<String> = Packages.defaultGuard,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("onboarded", onboarded).put("balance", balance).put("min", minBalance)
        .put("incomeDay", incomeDay).put("auto", autoAllowance).put("manual", manualAllowance)
        .put("rollover", rollover).put("mode", mode.name).put("guard", guardEnabled)
        .put("weekStart", weekStart).put("weekBudget", weekBudget).put("pass", passUntil)
        .put("rules", JSONArray().also { a ->
            rules.forEach { a.put(JSONObject().put("k", it.keyword).put("c", it.weeklyCap)) }
        })
        .put("apps", JSONArray().also { a -> guardApps.forEach { a.put(it) } })

    companion object {
        fun fromJson(o: JSONObject): AppSettings {
            val rules = o.optJSONArray("rules")?.let { a ->
                (0 until a.length()).map { PayeeRule(a.getJSONObject(it).getString("k"), a.getJSONObject(it).getDouble("c")) }
            } ?: emptyList()
            val apps = o.optJSONArray("apps")?.let { a ->
                (0 until a.length()).map { a.getString(it) }.toSet()
            } ?: Packages.defaultGuard
            return AppSettings(
                onboarded = o.optBoolean("onboarded", false),
                balance = o.optDouble("balance", 0.0),
                minBalance = o.optDouble("min", 0.0),
                incomeDay = o.optInt("incomeDay", 1),
                autoAllowance = o.optBoolean("auto", true),
                manualAllowance = o.optDouble("manual", 300.0),
                rollover = o.optBoolean("rollover", true),
                mode = runCatching { GuardMode.valueOf(o.optString("mode", "GENTLE")) }.getOrDefault(GuardMode.GENTLE),
                guardEnabled = o.optBoolean("guard", true),
                weekStart = o.optLong("weekStart", 0L),
                weekBudget = o.optDouble("weekBudget", 0.0),
                passUntil = o.optLong("pass", 0L),
                rules = rules,
                guardApps = apps,
            )
        }
    }
}
