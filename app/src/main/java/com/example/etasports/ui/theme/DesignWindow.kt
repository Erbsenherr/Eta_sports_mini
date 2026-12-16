package com.example.etasports.ui.theme

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.etasports.domain.settings.Brightness

/**
 * Makes the window agree with the design, as in Eta: edge to edge, system bar
 * icons that match a brightness the user fixed, and the window background
 * that shows until the first frame. Call it in `onCreate` and on every change.
 */
fun ComponentActivity.applyDesignToWindow(brightness: Brightness) {
    val systemDark = resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val colors = colorsOf(brightness, systemDark)

    when {
        brightness == Brightness.SYSTEM -> enableEdgeToEdge()
        colors.isDark -> enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(DARK_SCRIM),
        )
        else -> enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(LIGHT_SCRIM, DARK_SCRIM),
        )
    }
    window.setBackgroundDrawable(ColorDrawable(colors.background.toArgb()))
}

// The scrims `enableEdgeToEdge()` uses by default, which it does not expose.
private val LIGHT_SCRIM = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)
