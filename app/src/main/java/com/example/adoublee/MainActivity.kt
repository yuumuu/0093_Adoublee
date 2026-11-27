package com.example.adoublee

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.adoublee.navigation.AdoubleeNavHost
import com.example.adoublee.ui.theme.AdoubleeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val guestToken = extractGuestTokenFromIntent(intent)

        setContent {
            AdoubleeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AdoubleeNavHost(initialGuestToken = guestToken)
                }
            }
        }
    }

    private fun extractGuestTokenFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "adoublee" || data.host != "share") return null
        return data.lastPathSegment?.takeIf { it.isNotBlank() }
    }
}
