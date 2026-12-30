package com.example.adoublee

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.adoublee.data.storage.ThemeMode
import com.example.adoublee.navigation.AdoubleeNavHost
import com.example.adoublee.ui.theme.AdoubleeTheme

class MainActivity : ComponentActivity() {
    private var guestTokenState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        guestTokenState = extractGuestTokenFromIntent(intent)
        val appContainer = (application as AdoubleeApplication).container

        setContent {
            val themeMode by appContainer.appPreferences.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM
            )
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            AdoubleeTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AdoubleeNavHost(
                        initialGuestToken = guestTokenState,
                        onGuestTokenConsumed = { guestTokenState = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractGuestTokenFromIntent(intent)?.let { token ->
            guestTokenState = token
        }
    }

    private fun extractGuestTokenFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "adoublee" || data.host != "share") return null
        return data.lastPathSegment?.takeIf { it.isNotBlank() }
    }
}
