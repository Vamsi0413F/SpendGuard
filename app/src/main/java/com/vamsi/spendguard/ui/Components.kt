package com.vamsi.spendguard.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vamsi.spendguard.data.Txn
import com.vamsi.spendguard.logic.money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Pal.Card)
            .border(1.dp, Pal.Stroke, shape)
            .padding(20.dp),
    ) { content() }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) = Text(text.uppercase(), style = T.label, modifier = modifier)

@Composable
fun Chip(text: String, dot: Color? = null, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(Pal.Surface)
            .border(1.dp, Pal.Stroke, CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = T.cap.copy(color = Pal.Text))
    }
}

@Composable
fun SelectChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Pal.Text else Pal.Surface, label = "chipbg")
    Box(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) Pal.Text else Pal.Stroke, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) { Text(text, style = T.cap.copy(color = if (selected) Pal.Bg else Pal.Text, fontWeight = FontWeight.SemiBold)) }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .height(56.dp)
            .clip(CircleShape)
            .background(Pal.Good.copy(alpha = if (enabled) 1f else 0.3f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(56.dp)
            .clip(CircleShape)
            .border(1.dp, Pal.Stroke, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = Pal.Text)) }
}

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = true,
    singleLine: Boolean = true,
) {
    Column(modifier) {
        Label(label)
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            textStyle = TextStyle(color = Pal.Text, fontSize = 20.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(Pal.Good),
            keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Pal.Surface)
                .border(1.dp, Pal.Stroke, RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
        )
    }
}

/** 270° gauge that drains as you spend. */
@Composable
fun Ring(progress: Float, color: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(1000, easing = FastOutSlowInEasing), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 22.dp.toPx()
            val d = size.minDimension - stroke
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val arcSize = Size(d, d)
            drawArc(Pal.Track, 135f, 270f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (p > 0.001f) {
                drawArc(color.copy(alpha = 0.22f), 135f, 270f * p, false, tl, arcSize,
                    style = Stroke(stroke + 10.dp.toPx(), cap = StrokeCap.Round))
                drawArc(color, 135f, 270f * p, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

@Composable
fun WeekBars(values: List<Double>, todayIdx: Int, accent: Color, modifier: Modifier = Modifier) {
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(
        modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { i, v ->
            val target = if (i > todayIdx) 6.dp else (92 * (v / max)).dp.coerceAtLeast(6.dp)
            val h by animateDpAsState(target, tween(700, easing = FastOutSlowInEasing), label = "bar$i")
            val color = when {
                i == todayIdx -> accent
                i > todayIdx -> Pal.Track
                else -> Pal.Text.copy(alpha = 0.26f)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (v <= 0.0) "" else if (v >= 1000) "%.1fk".format(v / 1000) else v.roundToInt().toString(),
                    style = T.cap.copy(fontSize = 10.sp),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(10.dp)).background(color))
                Spacer(Modifier.height(8.dp))
                Text(labels[i], style = T.cap.copy(color = if (i == todayIdx) Pal.Text else Pal.Muted))
            }
        }
    }
}

@Composable
fun MiniBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "mini")
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Pal.Track)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(color))
    }
}

@Composable
fun Avatar(name: String, credit: Boolean) {
    val c = if (credit) Pal.Good else Pal.Text
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.copy(alpha = 0.10f)).border(1.dp, c.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.trim().firstOrNull()?.uppercase() ?: "?", style = T.h2.copy(color = c))
    }
}

private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val dayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM")

fun dayLabel(ts: Long): String {
    val d = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(dayFmt)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TxnRow(t: Txn, onLong: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = {}, onLongClick = onLong)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(t.payee, !t.isDebit)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(t.payee, style = T.body, maxLines = 1)
            Text(
                Instant.ofEpochMilli(t.ts).atZone(ZoneId.systemDefault()).format(timeFmt) +
                    if (t.source == "manual") " · added by you" else "",
                style = T.cap,
            )
        }
        Text(
            (if (t.isDebit) "-" else "+") + money(t.amount),
            style = T.body.copy(color = if (t.isDebit) Pal.Text else Pal.Good, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier = Modifier) {
    val items = listOf(
        "Home" to Icons.Rounded.Home,
        "Activity" to Icons.AutoMirrored.Rounded.List,
        "Settings" to Icons.Rounded.Settings,
    )
    Row(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
            .clip(CircleShape)
            .background(Pal.Card)
            .border(1.dp, Pal.Stroke, CircleShape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { i, (name, icon) ->
            val sel = tab == i
            val bg by animateColorAsState(if (sel) Pal.Good else Color.Transparent, tween(250), label = "navbg")
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onTab(i) }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, name, tint = if (sel) Pal.Bg else Pal.Muted, modifier = Modifier.size(22.dp))
                if (sel) {
                    Spacer(Modifier.width(8.dp))
                    Text(name, style = T.btn.copy(fontSize = 14.sp))
                }
            }
        }
    }
}
