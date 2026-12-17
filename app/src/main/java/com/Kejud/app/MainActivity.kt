package com.kejud.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
                var startRoute by remember { mutableStateOf(Routes.MAIN) }
                LaunchedEffect(Unit) {
                    runCatching {
                        if (prefs.onboardingDone.first()) {
                            startRoute = Routes.DASHBOARD
                        }
                    }
                }
                key(startRoute) {
                    AppNavHost(startDestination = startRoute)
                }
            }
        }
    }
}
