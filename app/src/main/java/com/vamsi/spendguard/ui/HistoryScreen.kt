package com.vamsi.spendguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.data.Txn
import com.vamsi.spendguard.logic.money

fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)

@Composable
fun HistoryScreen() {
    val tx by Store.txns.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Txn?>(null) }

    val shown = remember(tx, query, filter) {
        tx.filter {
            (filter == 0 || (filter == 1 && it.isDebit) || (filter == 2 && !it.isDebit)) &&
                it.payee.contains(query.trim(), ignoreCase = true)
        }
    }
    val grouped = remember(shown) { shown.groupBy { dayLabel(it.ts) } }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 130.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Activity", style = T.title)
                    Text("${tx.size} transactions", style = T.cap)
                }
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(Pal.Good).clickable { adding = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Add, "Add", tint = Pal.Bg) }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Pal.Card)
                    .border(1.dp, Pal.Stroke, CircleShape)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search payee", style = T.body.copy(color = Pal.Muted))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Pal.Text, fontSize = 15.sp),
                        cursorBrush = SolidColor(Pal.Good),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("All", filter == 0) { filter = 0 }
                SelectChip("Spent", filter == 1) { filter = 1 }
                SelectChip("Received", filter == 2) { filter = 2 }
            }
            Spacer(Modifier.height(8.dp))
        }

        grouped.forEach { (day, list) ->
            item(key = "h$day") {
                val total = list.filter { it.isDebit }.sumOf { it.amount }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp)) {
                    Label(day, Modifier.weight(1f))
                    if (total > 0) Text(money(total) + " spent", style = T.cap)
                }
            }
            items(list, key = { it.id }) { t -> TxnRow(t, onLong = { deleting = t }) }
        }

        if (shown.isEmpty()) {
            item {
                Spacer(Modifier.height(40.dp))
                Text(
                    if (tx.isEmpty()) "No transactions yet.\nTap + to add one, or turn on notification access in Settings."
                    else "Nothing matches.",
                    style = T.cap,
                )
            }
        }
    }

    if (adding) AddTxnDialog { adding = false }

    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = Pal.Card,
            title = { Text("Delete transaction?", style = T.h2) },
            text = { Text("${t.payee} · ${money(t.amount)}. Your balance will be adjusted.", style = T.cap) },
            confirmButton = {
                TextButton(onClick = { Store.deleteTxn(t.id); deleting = null }) {
                    Text("Delete", color = Pal.Bad)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel", color = Pal.Muted) } },
        )
    }
}

@Composable
fun SegPill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .background(if (selected) Pal.Text else Pal.Surface)
            .border(1.dp, if (selected) Pal.Text else Pal.Stroke, CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.cap.copy(color = if (selected) Pal.Bg else Pal.Text)) }
}

@Composable
fun AddTxnDialog(onDismiss: () -> Unit) {
    var amt by remember { mutableStateOf("") }
    var who by remember { mutableStateOf("") }
    var debit by remember { mutableStateOf(true) }
    val value = amt.toDoubleOrNull()

    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text("Add transaction", style = T.h2)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegPill("Spent", debit, Modifier.weight(1f)) { debit = true }
                SegPill("Received", !debit, Modifier.weight(1f)) { debit = false }
            }
            Spacer(Modifier.height(16.dp))
            Field(amt, { amt = it }, "Amount (₹)")
            Spacer(Modifier.height(14.dp))
            Field(who, { who = it }, "Payee or note", numeric = false)
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Save", Modifier.fillMaxWidth(), enabled = value != null && value > 0) {
                Store.addTxn(
                    Txn(
                        id = System.nanoTime(), amount = value!!, isDebit = debit,
                        payee = who.trim().ifBlank { "Cash" }, ts = System.currentTimeMillis(),
                        balanceAfter = null, source = "manual",
                    ),
                )
                onDismiss()
            }
        }
    }
}
