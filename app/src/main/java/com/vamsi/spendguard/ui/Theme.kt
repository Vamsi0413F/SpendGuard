package com.vamsi.spendguard.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vamsi.spendguard.logic.Level

/**
 * "Midnight Emerald". Every colour in the app lives here: change these and the whole UI
 * (including the pay-app overlay) follows.
 */
object Pal {
    // Midnight Emerald (palette 01): 071D16 · 0E3B2E · 174D38 · 2E7D5B · 5EBE97 · D6F7E8
    val Bg = Color(0xFF071D16)
    val Surface = Color(0xFF0A2A20)
    val Card = Color(0xFF0E3B2E)
    val Stroke = Color(0xFF174D38)
    val Track = Color(0xFF123A2C)
    val Text = Color(0xFFD6F7E8)
    val Muted = Color(0xFF7FB39B)
    val Good = Color(0xFF5EBE97)
    // Borrowed from palette 05 (Champagne Gold) and palette 02 (Sunset Coral)
    val Warn = Color(0xFFD1A450)
    val Bad = Color(0xFFE25454)
}

fun levelColor(l: Level): Color = when (l) {
    Level.GOOD -> Pal.Good
    Level.WARN -> Pal.Warn
    Level.BAD -> Pal.Bad
}

object T {
    val big = TextStyle(fontSize = 58.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, color = Pal.Text)
    val title = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = Pal.Text)
    val h2 = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
    val body = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Pal.Text)
    val cap = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Pal.Muted, letterSpacing = 0.3.sp)
    val label = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Pal.Muted, letterSpacing = 1.4.sp)
    val btn = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Pal.Bg)
    val stat = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, color = Pal.Text)
}

@Composable
fun SpendGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.Good, onPrimary = Pal.Bg,
            background = Pal.Bg, onBackground = Pal.Text,
            surface = Pal.Surface, onSurface = Pal.Text,
        ),
        content = content,
    )
}
