package com.example.randomreminder

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.randomreminder.ui.theme.RandomReminderTheme
import com.feng.randomreminder.ui.navigation.NavigationShell

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureRefreshRatePreference()
        setContent {
            RandomReminderTheme {
                RandomReminderApp()
            }
        }
    }

    private fun configureRefreshRatePreference() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return

        window.decorView.post {
            val display = window.decorView.display ?: return@post
            val preferredRefreshRate = display.supportedModes
                .map { it.refreshRate }
                .filter { it >= 60f }
                .maxOrNull()
                ?: display.refreshRate

            window.attributes = window.attributes.apply {
                this.preferredRefreshRate = preferredRefreshRate
            }
        }
    }
}

@Composable
fun RandomReminderApp() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        NavigationShell()
    }
}

@Preview(showBackground = true)
@Composable
private fun RandomReminderAppPreview() {
    RandomReminderTheme {
        RandomReminderApp()
    }
}
