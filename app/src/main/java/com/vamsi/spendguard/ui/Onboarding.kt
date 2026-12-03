package com.vamsi.spendguard.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.logic.Budget
import com.vamsi.spendguard.logic.money

@Composable
fun Onboarding() {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var bal by rememberSaveable { mutableStateOf("") }
    var min by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf("1") }

    val balV = bal.toDoubleOrNull()
    val minV = min.toDoubleOrNull()
    val dayV = day.toIntOrNull()
    val canGo = when (step) {
        1 -> balV != null
        2 -> minV != null && dayV != null && dayV in 1..31
        else -> true
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Pal.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(24.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { i ->
                Box(
                    Modifier.height(4.dp).weight(1f).clip(CircleShape)
                        .background(if (i <= step) Pal.Good else Pal.Track),
                )
            }
        }
        Spacer(Modifier.height(36.dp))

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it / 4 * dir } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 4 * dir } + fadeOut())
            },
            label = "step",
        ) { st ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (st) {
                    0 -> {
                        Text("Spend less,\non purpose.", style = T.big.copy(lineHeight = 62.sp))
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "SpendGuard logs every payment, keeps your minimum balance safe, and gives you one number each week: what you can still spend.",
                            style = T.body.copy(color = Pal.Muted),
                        )
                        Spacer(Modifier.height(28.dp))
                        Bullet("1", "Tell it your balance and the minimum you must keep")
                        Bullet("2", "It works out a weekly allowance for you")
                        Bullet("3", "Open a payment app and it shows what's left first")
                    }
                    1 -> {
                        Text("What's your balance right now?", style = T.title)
                        Spacer(Modifier.height(8.dp))
                        Text("Check your bank or UPI app. It stays updated from your payments after this.", style = T.cap)
                        Spacer(Modifier.height(24.dp))
                        Field(bal, { bal = it }, "Current balance (₹)")
                    }
                    2 -> {
                        Text("What must you keep in the account?", style = T.title)
                        Spacer(Modifier.height(8.dp))
                        Text("The app will never let the allowance dip below this.", style = T.cap)
                        Spacer(Modifier.height(24.dp))
                        Field(min, { min = it }, "Minimum balance (₹)")
                        Spacer(Modifier.height(16.dp))
                        Field(day, { day = it }, "Money usually arrives on day of month")
                        if (balV != null && minV != null && dayV != null && dayV in 1..31) {
                            Spacer(Modifier.height(24.dp))
                            Panel {
                                Label("Preview")
                                Spacer(Modifier.height(8.dp))
                                Text(money(Budget.preview(balV, minV, dayV, System.currentTimeMillis())) + " / week", style = T.stat)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (balV - minV < 0) "You're already below your minimum, so the allowance is ₹0."
                                    else "${money(balV - minV)} above your minimum, spread over the weeks until day $dayV.",
                                    style = T.cap,
                                )
                            }
                        }
                    }
                    else -> {
                        Text("Turn on the helpers", style = T.title)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Everything stays on your phone. Skip any of these and add the rest later in Settings.",
                            style = T.cap,
                        )
                        Spacer(Modifier.height(20.dp))
                        Panel { PermissionRows() }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) GhostButton("Back", Modifier.weight(1f)) { step-- }
            PrimaryButton(
                if (step == 3) "Start" else "Continue",
                Modifier.weight(if (step > 0) 2f else 1f),
                enabled = canGo,
            ) {
                if (step < 3) step++ else {
                    Store.update {
                        it.copy(
                            onboarded = true,
                            balance = balV ?: 0.0,
                            minBalance = minV ?: 0.0,
                            incomeDay = (dayV ?: 1).coerceIn(1, 31),
                        )
                    }
                    Store.recalcBudget()
                }
            }
        }
    }
}

@Composable
private fun Bullet(n: String, text: String) {
    Row(Modifier.padding(bottom = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Box(
            Modifier.clip(CircleShape).background(Pal.Card).padding(horizontal = 12.dp, vertical = 6.dp),
        ) { Text(n, style = T.cap.copy(color = Pal.Good)) }
        Spacer(Modifier.width(12.dp))
        Text(text, style = T.body)
    }
}
