package com.example.tudastar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.tudastar.ui.util.ReadingSettings

/**
 * Sötét szövegszín a fixen világos hátterű dobozokhoz (zöld/sárga/piros visszajelzések, "Tudtad-e?"),
 * hogy sötét témában is olvashatók maradjanak.
 */
val OnLightContainer = Color(0xFF1A202C)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val LightColors = lightColorScheme()
private val DarkColors = darkColorScheme()

@Composable
fun TudastarTheme(content: @Composable () -> Unit) {
    val dark = when (ReadingSettings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
