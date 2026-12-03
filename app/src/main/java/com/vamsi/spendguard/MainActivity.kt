package com.vamsi.spendguard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.vamsi.spendguard.service.GuardWatcher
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

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private var askedNotif = false

    override fun onResume() {
        super.onResume()
        Store.rollWeek()
        Store.resumeTick.value = Store.resumeTick.value + 1
        // Starts the background watcher once Usage Access has been granted.
        GuardWatcher.ensureRunning(this)
        if (Build.VERSION.SDK_INT >= 33 && !askedNotif && Store.settings.value.onboarded &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askedNotif = true
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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
