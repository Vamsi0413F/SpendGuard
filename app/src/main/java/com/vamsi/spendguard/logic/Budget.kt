package com.vamsi.spendguard.logic

import com.vamsi.spendguard.data.AppSettings
import com.vamsi.spendguard.data.Txn
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

enum class Level { GOOD, WARN, BAD }

data class Snap(
    val budget: Double,      // this week's allowance
    val spent: Double,       // debits since Monday
    val left: Double,        // what you can still spend (never below 0, capped by min balance)
    val spendable: Double,   // balance - minimum balance
    val balance: Double,
    val level: Level,
    val daysLeft: Int,       // days left in the week including today
    val perDay: Double,
    val daily: List<Double>, // Mon..Sun spend
    val todayIdx: Int,
    val capped: Boolean,     // true when the minimum balance, not the weekly budget, is the limit
)

object Budget {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    private fun dateOf(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()

    fun weekStart(now: Long): Long =
        dateOf(now).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay(zone).toInstant().toEpochMilli()

    fun spentSince(txns: List<Txn>, from: Long, to: Long = Long.MAX_VALUE): Double =
        txns.filter { it.isDebit && it.ts >= from && it.ts < to }.sumOf { it.amount }

    fun daysToIncome(incomeDay: Int, now: Long): Int {
        val today = dateOf(now)
        fun at(ym: YearMonth) = ym.atDay(min(incomeDay.coerceIn(1, 31), ym.lengthOfMonth()))
        var next = at(YearMonth.from(today))
        if (!next.isAfter(today)) next = at(YearMonth.from(today).plusMonths(1))
        return ChronoUnit.DAYS.between(today, next).toInt()
    }

    private fun round5(v: Double) = (v / 5.0).roundToLong() * 5.0

    fun weeklyBase(s: AppSettings, spentThisWeek: Double, now: Long): Double {
        if (!s.autoAllowance) return s.manualAllowance
        val weeks = max(1, ceil(daysToIncome(s.incomeDay, now) / 7.0).toInt())
        val pool = max(0.0, s.balance - s.minBalance + spentThisWeek)
        return round5(pool / weeks)
    }

    /** Used by onboarding to preview the number before saving. */
    fun preview(balance: Double, minBalance: Double, incomeDay: Int, now: Long): Double =
        weeklyBase(AppSettings(balance = balance, minBalance = minBalance, incomeDay = incomeDay), 0.0, now)

    /** Hard reset of this week's budget after settings change. */
    fun reset(s: AppSettings, txns: List<Txn>, now: Long): AppSettings {
        val ws = weekStart(now)
        return s.copy(weekStart = ws, weekBudget = weeklyBase(s, spentSince(txns, ws), now))
    }

    /** Starts a new week when Monday passes. In manual mode unspent money can roll over. */
    fun roll(s: AppSettings, txns: List<Txn>, now: Long): AppSettings {
        if (!s.onboarded) return s
        val ws = weekStart(now)
        if (s.weekStart == ws) return s
        val leftover = if (s.weekStart > 0 && !s.autoAllowance && s.rollover)
            max(0.0, s.weekBudget - spentSince(txns, s.weekStart, ws)) else 0.0
        return s.copy(weekStart = ws, weekBudget = weeklyBase(s, spentSince(txns, ws), now) + leftover)
    }

    fun snap(s: AppSettings, txns: List<Txn>, now: Long): Snap {
        val ws = weekStart(now)
        val wsDate = dateOf(ws)
        val spent = spentSince(txns, ws)
        val remaining = s.weekBudget - spent
        val spendable = s.balance - s.minBalance
        val left = max(0.0, min(remaining, spendable))
        val used = if (s.weekBudget > 0) spent / s.weekBudget else 1.0
        val level = when {
            left <= 0.0 || used >= 0.9 -> Level.BAD
            used >= 0.7 -> Level.WARN
            else -> Level.GOOD
        }
        val todayIdx = ChronoUnit.DAYS.between(wsDate, dateOf(now)).toInt().coerceIn(0, 6)
        val daily = MutableList(7) { 0.0 }
        txns.filter { it.isDebit && it.ts >= ws }.forEach {
            val i = ChronoUnit.DAYS.between(wsDate, dateOf(it.ts)).toInt()
            if (i in 0..6) daily[i] += it.amount
        }
        val daysLeft = 7 - todayIdx
        return Snap(
            budget = s.weekBudget, spent = spent, left = left, spendable = spendable,
            balance = s.balance, level = level, daysLeft = daysLeft,
            perDay = left / daysLeft, daily = daily, todayIdx = todayIdx,
            capped = spendable < remaining,
        )
    }
}

fun money(v: Double): String {
    val a = abs(v)
    val whole = abs(a - a.roundToLong()) < 0.005
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
    nf.minimumFractionDigits = if (whole) 0 else 2
    nf.maximumFractionDigits = if (whole) 0 else 2
    return (if (v < 0) "-" else "") + "₹" + nf.format(a)
}
