package com.example.etasports

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.etasports.ui.root.EtaSportsApp
import com.example.etasports.ui.root.LAUNCH_SCREEN_MILLIS
import com.example.etasports.ui.root.LaunchScreen
import com.example.etasports.ui.theme.EtaTheme
import com.example.etasports.ui.theme.applyDesignToWindow

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = (application as EtaSportsApplication).container
        applyDesignToWindow(container.settingsStore.settings.value.brightness)
        val showLaunch = savedInstanceState == null

        setContent {
            val settings by container.settingsStore.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.brightness) { applyDesignToWindow(settings.brightness) }

            var launching by remember { mutableStateOf(showLaunch) }
            LaunchedEffect(Unit) {
                if (launching) {
                    kotlinx.coroutines.delay(LAUNCH_SCREEN_MILLIS)
                    launching = false
                }
            }

            EtaTheme(settings.brightness) {
                EtaSportsApp(container = container)
            }
            AnimatedVisibility(
                visible = launching,
                enter = EnterTransition.None,
                exit = fadeOut(),
            ) {
                LaunchScreen()
            }
        }
    }
}
