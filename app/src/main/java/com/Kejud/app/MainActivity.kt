package com.kejud.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kejud.app.ui.navigation.AppNavHost
import com.kejud.app.ui.navigation.Routes
import com.kejud.app.ui.theme.KejudTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = (application as KejudApplication).container.userPreferences
        setContent {
            KejudTheme {
                // Tujuan awal dibaca sekali (jangan berubah saat onboarding selesai, atau grafik navigasi ter-reset).
                var start by rememberSaveable { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) {
                    if (start == null) {
                        val isDone = runCatching { prefs.onboardingDone.first() }.getOrDefault(false)
                        start = if (isDone) Routes.DASHBOARD else Routes.MAIN
                    }
                }
                val s = start
                if (s == null) Box(Modifier.fillMaxSize()) else AppNavHost(startDestination = s)
            }
        }
    }
}
