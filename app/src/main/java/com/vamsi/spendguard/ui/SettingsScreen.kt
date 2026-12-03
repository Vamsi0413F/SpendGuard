package com.vamsi.spendguard.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vamsi.spendguard.data.GuardMode
import com.vamsi.spendguard.data.PayeeRule
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.data.Txn
import com.vamsi.spendguard.logic.Parser
import com.vamsi.spendguard.logic.money

@Composable
fun SettingsScreen() {
    val s by Store.settings.collectAsState()
    var dialog by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("Settings", style = T.title) }

        item {
            Panel {
                Label("Budget")
                Spacer(Modifier.height(8.dp))
                ValueRow("Current balance", money(s.balance)) { dialog = "balance" }
                ValueRow("Minimum balance", money(s.minBalance)) { dialog = "min" }
                ValueRow("Money arrives on day", s.incomeDay.toString()) { dialog = "day" }
                ToggleRow(
                    "Auto weekly allowance",
                    "Balance above minimum, spread over the weeks until money arrives",
                    s.autoAllowance,
                ) { v -> Store.update { it.copy(autoAllowance = v) }; Store.recalcBudget() }
                if (!s.autoAllowance) {
                    ValueRow("Weekly allowance", money(s.manualAllowance)) { dialog = "manual" }
                    ToggleRow("Roll over unspent money", "Leftover is added to next week", s.rollover) { v ->
                        Store.update { it.copy(rollover = v) }
                    }
                }
                ValueRow("This week's budget", money(s.weekBudget) + "  ·  recalculate") {
                    Store.recalcBudget()
                }
            }
        }

        item {
            Panel {
                Label("Guard")
                Spacer(Modifier.height(8.dp))
                ToggleRow("Show overlay in payment apps", "A short pause with your numbers", s.guardEnabled) { v ->
                    Store.update { it.copy(guardEnabled = v) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegPill("Gentle", s.mode == GuardMode.GENTLE, Modifier.weight(1f)) {
                        Store.update { it.copy(mode = GuardMode.GENTLE) }
                    }
                    SegPill("Strict", s.mode == GuardMode.STRICT, Modifier.weight(1f)) {
                        Store.update { it.copy(mode = GuardMode.STRICT) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (s.mode == GuardMode.GENTLE) "Gentle: 5 second pause, then you can continue."
                    else "Strict: once the week is spent, only a 15 second emergency unlock gets through.",
                    style = T.cap,
                )
                Spacer(Modifier.height(8.dp))
                ValueRow("Guarded apps", "${s.guardApps.size} selected") { dialog = "apps" }
            }
        }

        item {
            Panel {
                Label("Payee limits")
                Spacer(Modifier.height(8.dp))
                if (s.rules.isEmpty()) {
                    Text("Cap a habit, e.g. “Go Grab” at ₹100 a week.", style = T.cap)
                }
                s.rules.forEach { r ->
                    ValueRow(r.keyword, money(r.weeklyCap) + " / week  ·  remove") {
                        Store.update { st -> st.copy(rules = st.rules - r) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GhostButton("Add limit", Modifier.fillMaxWidth()) { dialog = "rule" }
            }
        }

        item {
            Panel {
                Label("Permissions")
                Spacer(Modifier.height(10.dp))
                PermissionRows()
            }
        }

        item {
            Panel {
                Label("Tools")
                Spacer(Modifier.height(8.dp))
                ValueRow("Test the parser", "Paste a payment alert") { dialog = "parser" }
            }
        }
    }

    when (dialog) {
        "balance" -> NumberDialog("Current balance", s.balance.toString(), { dialog = null }) { v ->
            Store.update { it.copy(balance = v) }; Store.recalcBudget()
        }
        "min" -> NumberDialog("Minimum balance", s.minBalance.toString(), { dialog = null }) { v ->
            Store.update { it.copy(minBalance = v) }; Store.recalcBudget()
        }
        "day" -> NumberDialog("Money arrives on day (1 to 31)", s.incomeDay.toString(), { dialog = null }) { v ->
            Store.update { it.copy(incomeDay = v.toInt().coerceIn(1, 31)) }; Store.recalcBudget()
        }
        "manual" -> NumberDialog("Weekly allowance", s.manualAllowance.toString(), { dialog = null }) { v ->
            Store.update { it.copy(manualAllowance = v) }; Store.recalcBudget()
        }
        "rule" -> RuleDialog { dialog = null }
        "apps" -> AppsDialog { dialog = null }
        "parser" -> ParserDialog { dialog = null }
    }
}

@Composable
private fun ValueRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = T.body, modifier = Modifier.weight(1f))
        Text(value, style = T.cap.copy(color = Pal.Muted))
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = T.body)
            Text(sub, style = T.cap)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Pal.Good, checkedThumbColor = Pal.Bg,
                uncheckedTrackColor = Pal.Track, uncheckedThumbColor = Pal.Muted,
                uncheckedBorderColor = Pal.Stroke,
            ),
        )
    }
}

@Composable
private fun NumberDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    val start = initial.removeSuffix(".0")
    var text by remember { mutableStateOf(start) }
    val v = text.toDoubleOrNull()
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Field(text, { text = it }, title)
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Save", Modifier.fillMaxWidth(), enabled = v != null) { onSave(v!!); onDismiss() }
        }
    }
}

@Composable
private fun RuleDialog(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var cap by remember { mutableStateOf("") }
    val c = cap.toDoubleOrNull()
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text("Payee limit", style = T.h2)
            Spacer(Modifier.height(16.dp))
            Field(name, { name = it }, "Payee name contains", numeric = false)
            Spacer(Modifier.height(14.dp))
            Field(cap, { cap = it }, "Weekly cap (₹)")
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Add", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && c != null && c > 0) {
                Store.update { it.copy(rules = it.rules + PayeeRule(name.trim(), c!!)) }
                onDismiss()
            }
        }
    }
}

@Composable
private fun AppsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val s by Store.settings.collectAsState()
    val apps = remember {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first != ctx.packageName }
            .sortedBy { it.second.lowercase() }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.82f)) {
            Panel(Modifier.weight(1f)) {
                Text("Guarded apps", style = T.h2)
                Text("The overlay appears when you open these.", style = T.cap)
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(apps, key = { it.first }) { (pkg, label) ->
                        ToggleRow(label, pkg, pkg in s.guardApps) { on ->
                            Store.update { it.copy(guardApps = if (on) it.guardApps + pkg else it.guardApps - pkg) }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Done", Modifier.fillMaxWidth(), onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun ParserDialog(onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val parsed = remember(text) { Parser.parse(text, System.currentTimeMillis()) }
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text("Test the parser", style = T.h2)
            Text("Paste a payment notification or bank SMS exactly as it appears.", style = T.cap)
            Spacer(Modifier.height(14.dp))
            Field(text, { text = it }, "Notification text", numeric = false, singleLine = false)
            Spacer(Modifier.height(14.dp))
            if (text.isNotBlank()) {
                if (parsed == null) {
                    Text("Couldn't read this one.", style = T.body.copy(color = Pal.Warn))
                } else {
                    Text(
                        (if (parsed.isDebit) "Spent " else "Received ") + money(parsed.amount) +
                            (if (parsed.isDebit) " at " else " from ") + parsed.payee +
                            (parsed.balanceAfter?.let { "  ·  balance ${money(it)}" } ?: ""),
                        style = T.body.copy(color = Pal.Good, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton("Add to activity", Modifier.fillMaxWidth(), enabled = parsed != null) {
                Store.addTxn(parsed!!.copy(source = "manual"))
                onDismiss()
            }
        }
    }
}
