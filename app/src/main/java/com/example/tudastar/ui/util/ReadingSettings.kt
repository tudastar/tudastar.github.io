package com.example.tudastar.ui.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object ReadingSettings {
    var fontSizeMultiplier by mutableFloatStateOf(1.0f)
    var isDyslexiaMode by mutableStateOf(false)
    var isWarmPaperMode by mutableStateOf(false)
    var lineSpacingMultiplier by mutableFloatStateOf(1.2f)

    // Meleg szemkímélő háttérszín
    val warmPaperBackground = Color(0xFFFAF3E0)
    val warmPaperText = Color(0xFF2C2416)
}
