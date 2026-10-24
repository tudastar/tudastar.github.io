package com.example.tudastar.ui.util

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.tudastar.ui.theme.ThemeMode

/** Olvasási beállítások. Az értékek az app újraindítása után is megmaradnak (init a TudastarApplication-ben). */
object ReadingSettings {
    private var prefs: SharedPreferences? = null

    var fontSizeMultiplier by mutableFloatStateOf(1.0f)
        private set
    var isDyslexiaMode by mutableStateOf(false)
        private set
    var isWarmPaperMode by mutableStateOf(false)
        private set
    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set
    var paletteId by mutableStateOf("lavender")
        private set
    var backgroundId by mutableStateOf("plain")
        private set
    var soundEnabled by mutableStateOf(true)
        private set

    val lineSpacingMultiplier: Float get() = if (isDyslexiaMode) 1.5f else 1.2f
    val letterSpacingSp: Float get() = if (isDyslexiaMode) 0.6f else 0f

    // Meleg szemkímélő háttérszín
    val warmPaperBackground = Color(0xFFFAF3E0)
    val warmPaperText = Color(0xFF2C2416)

    /** Profilváltáskor újra meghívódik a profil saját beállításfájljával. */
    fun init(context: Context, prefsName: String = "tudastar_reading") {
        val p = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs = p
        fontSizeMultiplier = p.getFloat("font_size", 1.0f)
        isDyslexiaMode = p.getBoolean("dyslexia", false)
        isWarmPaperMode = p.getBoolean("warm_paper", false)
        themeMode = runCatching { ThemeMode.valueOf(p.getString("theme", null) ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM)
        paletteId = p.getString("palette", "lavender") ?: "lavender"
        backgroundId = p.getString("background", "plain") ?: "plain"
        soundEnabled = p.getBoolean("sound", true)
    }

    fun updateFontSize(multiplier: Float) {
        fontSizeMultiplier = multiplier
        prefs?.edit()?.putFloat("font_size", multiplier)?.apply()
    }

    fun updateDyslexiaMode(enabled: Boolean) {
        isDyslexiaMode = enabled
        prefs?.edit()?.putBoolean("dyslexia", enabled)?.apply()
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString("theme", mode.name)?.apply()
    }

    fun updatePalette(id: String) {
        paletteId = id
        prefs?.edit()?.putString("palette", id)?.apply()
    }

    fun updateBackground(id: String) {
        backgroundId = id
        prefs?.edit()?.putString("background", id)?.apply()
    }

    fun updateSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        prefs?.edit()?.putBoolean("sound", enabled)?.apply()
    }

    fun updateWarmPaperMode(enabled: Boolean) {
        isWarmPaperMode = enabled
        prefs?.edit()?.putBoolean("warm_paper", enabled)?.apply()
    }
}
