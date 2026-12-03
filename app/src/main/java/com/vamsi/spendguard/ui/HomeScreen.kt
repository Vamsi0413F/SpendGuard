package com.vamsi.spendguard.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.logic.Budget
import com.vamsi.spendguard.logic.Level
import com.vamsi.spendguard.logic.money
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

@Composable
fun HomeScreen(onSeeAll: () -> Unit) {
    val s by Store.settings.collectAsState()
    val tx by Store.txns.collectAsState()
    val sn = remember(s, tx) { Budget.snap(s, tx, System.currentTimeMillis()) }
    val accent by animateColorAsState(levelColor(sn.level), tween(600), label = "accent")
    val frac = if (sn.budget > 0) (sn.left / sn.budget).toFloat() else 0f
    val shown by animateFloatAsState(sn.left.toFloat(), tween(900), label = "left")

    val ws = remember(s.weekStart) { Budget.weekStart(System.currentTimeMillis()) }
    val weekDebits = remember(tx, ws) { tx.filter { it.isDebit && it.ts >= ws } }
    val byPayee = remember(weekDebits) {
        weekDebits.groupBy { it.payee }
            .map { it.key to it.value.sumOf { x -> x.amount } }
            .sortedByDescending { it.second }
            .take(4)
    }
    val rangeFmt = DateTimeFormatter.ofPattern("d MMM")
    val range = remember(ws) {
        val a = Instant.ofEpochMilli(ws).atZone(ZoneId.systemDefault()).toLocalDate()
        "${a.format(rangeFmt)} – ${a.plusDays(6).format(rangeFmt)}"
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("This week", style = T.title)
                Text(range, style = T.cap)
            }
        }

        item {
            Panel {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Ring(frac, accent, Modifier.size(260.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Label("Left this week")
                            Spacer(Modifier.height(4.dp))
                            Text(money(shown.toDouble()), style = T.big)
                            Spacer(Modifier.height(2.dp))
                            Text("of ${money(sn.budget)}", style = T.cap)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(
                            when {
                                sn.left <= 0.0 -> "Limit reached"
                                sn.level == Level.BAD -> "Almost out"
                                sn.level == Level.WARN -> "Slow down"
                                else -> "On track"
                            },
                            dot = accent,
                        )
                        Chip("${sn.daysLeft}d to reset")
                    }
                    if (sn.capped) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Your minimum balance is the limit this week.",
                            style = T.cap.copy(color = Pal.Warn),
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatTile("Above minimum", money(max(0.0, sn.spendable)), Modifier.weight(1f))
                StatTile("Per day", money(sn.perDay), Modifier.weight(1f))
            }
        }

        item {
            Panel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Label("Spent this week")
                        Spacer(Modifier.height(4.dp))
                        Text(money(sn.spent), style = T.stat)
                    }
                }
                Spacer(Modifier.height(18.dp))
                WeekBars(sn.daily, sn.todayIdx, accent)
            }
        }

        if (byPayee.isNotEmpty()) {
            item {
                Panel {
                    Label("Top payees")
                    Spacer(Modifier.height(14.dp))
                    val top = byPayee.first().second.coerceAtLeast(1.0)
                    byPayee.forEachIndexed { i, (name, amt) ->
                        val rule = s.rules.firstOrNull { name.contains(it.keyword, ignoreCase = true) }
                        val over = rule != null && amt > rule.weeklyCap
                        val barColor = if (over) Pal.Bad else if (i == 0) accent else Pal.Text.copy(alpha = 0.3f)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = T.body, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(
                                money(amt) + if (rule != null) " / ${money(rule.weeklyCap)}" else "",
                                style = T.body.copy(fontWeight = FontWeight.Bold, color = if (over) Pal.Bad else Pal.Text),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        MiniBar(
                            if (rule != null) (amt / rule.weeklyCap).toFloat() else (amt / top).toFloat(),
                            barColor,
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

        item {
            Panel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Label("Recent", Modifier.weight(1f))
                    Text("See all", style = T.cap.copy(color = Pal.Good, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.clickableNoRipple(onSeeAll))
                }
                Spacer(Modifier.height(6.dp))
                if (tx.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Nothing yet. Payments show up here automatically once notification access is on, or add one from Activity.",
                        style = T.cap,
                    )
                } else {
                    tx.take(5).forEach { TxnRow(it) }
                }
            }
        }
    }
}

@Composable
private fun StatTile(title: String, value: String, modifier: Modifier = Modifier) {
    Panel(modifier) {
        Label(title)
        Spacer(Modifier.height(8.dp))
        Text(value, style = T.stat, maxLines = 1)
    }
}
