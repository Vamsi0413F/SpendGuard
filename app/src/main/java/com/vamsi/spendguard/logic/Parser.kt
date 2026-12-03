package com.vamsi.spendguard.logic

import com.vamsi.spendguard.data.Txn

/**
 * Turns a UPI notification or bank SMS into a transaction.
 * Handles texts like:
 *   "Paid ₹20 to Go Grab"
 *   "Rs.20.00 debited from A/c XX1234 on 02-12-26 to VPA gograb@upi. Avl Bal Rs 2076.00"
 *   "You received ₹40 from Adithyan"
 *   "Sent Rs.20.00 From HDFC Bank A/C *1234 To GO GRAB On 02/12/26"
 */
object Parser {
    private const val NUM = """([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    private val amount = Regex("""(?:₹|rs\.?|inr)\s*$NUM""", RegexOption.IGNORE_CASE)
    private val balance = Regex(
        """(?:avl\.?\s*bal(?:ance)?|available\s*bal(?:ance)?|bal(?:ance)?)\s*(?:is|:|-)?\s*(?:₹|rs\.?|inr)?\s*$NUM""",
        RegexOption.IGNORE_CASE,
    )
    private val payee = Regex(
        """\b(?:to|from|at)\s+(?:vpa\s+)?([A-Za-z0-9][A-Za-z0-9 .&'@_-]{1,38}?)(?=\s+(?:on|via|using|ref|upi|is|has|successful|successfully|for|avl)\b|[.,;(]|\s*$)""",
        RegexOption.IGNORE_CASE,
    )
    private val debitWords = listOf("paid", "debited", "sent", "spent", "payment of", "purchase", "withdrawn")
    private val creditWords = listOf("received", "credited", "deposited", "refund")
    private val ignoreWords = listOf("otp", "request", "requested", "reminder", "will be debited", "failed", "declined", "pending")

    fun parse(raw: String, ts: Long): Txn? {
        val text = raw.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()
        if (ignoreWords.any { lower.contains(it) }) return null

        val balMatch = balance.find(text)
        val balanceAfter = balMatch?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
        val withoutBal = if (balMatch != null) text.removeRange(balMatch.range) else text

        val amt = amount.find(withoutBal)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: return null
        if (amt <= 0.0) return null

        val dIdx = debitWords.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull()
        val cIdx = creditWords.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull()
        val isDebit = when {
            dIdx != null && cIdx != null -> dIdx < cIdx
            dIdx != null -> true
            cIdx != null -> false
            else -> return null
        }

        val who = payee.find(withoutBal)?.groupValues?.get(1)?.trim()?.trimEnd('.', '-', ' ')
            ?.takeIf { it.isNotBlank() && !it.equals("your account", true) && !it.matches(Regex("(?i)a/?c.*")) }
            ?: "Unknown"

        return Txn(
            id = System.nanoTime(),
            amount = amt,
            isDebit = isDebit,
            payee = tidy(who),
            ts = ts,
            balanceAfter = balanceAfter,
            source = "auto",
        )
    }

    private fun tidy(name: String): String {
        val n = name.trim()
        // Title-case SHOUTING names, leave UPI handles alone.
        return if (n.contains('@') || n != n.uppercase()) n
        else n.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }
}
