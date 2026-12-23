package com.furry.pawbrowser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import com.furry.pawbrowser.model.FurTheme
import com.furry.pawbrowser.ui.BrowserScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTheme = FurTheme.load(this)

        setContent {
            var furTheme by remember { mutableStateOf(initialTheme) }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = furTheme.primary(),
                    secondary = furTheme.secondary(),
                    tertiary = furTheme.accent()
                )
            ) {
                BrowserScreen(
                    theme = furTheme,
                    onThemeChange = { updated ->
                        furTheme = updated
                        FurTheme.save(this@MainActivity, updated)
                    }
                )
            }
        }
    }
}
