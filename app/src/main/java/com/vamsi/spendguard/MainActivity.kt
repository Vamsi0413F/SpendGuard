package com.vamsi.spendguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.vamsi.spendguard.data.Store
import com.vamsi.spendguard.ui.BottomBar
import com.vamsi.spendguard.ui.HistoryScreen
import com.vamsi.spendguard.ui.HomeScreen
import com.vamsi.spendguard.ui.Onboarding
import com.vamsi.spendguard.ui.Pal
import com.vamsi.spendguard.ui.SettingsScreen
import com.vamsi.spendguard.ui.SpendGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        Store.init(this)
        setContent { SpendGuardTheme { Root() } }
    }

    override fun onResume() {
        super.onResume()
        Store.rollWeek()
        Store.resumeTick.value = Store.resumeTick.value + 1
    }
}

@Composable
private fun Root() {
    val s by Store.settings.collectAsState()
    Box(Modifier.fillMaxSize().background(Pal.Bg)) {
        if (!s.onboarded) Onboarding() else MainShell()
    }
}

@Composable
private fun MainShell() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        Crossfade(tab, label = "tab") { t ->
            when (t) {
                0 -> HomeScreen(onSeeAll = { tab = 1 })
                1 -> HistoryScreen()
                else -> SettingsScreen()
            }
        }
        BottomBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
    }
}
