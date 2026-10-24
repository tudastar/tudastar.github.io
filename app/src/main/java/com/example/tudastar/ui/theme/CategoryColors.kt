package com.example.tudastar.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.tudastar.data.model.Category

/** Minden témának saját színe van (kártyák ikonlapkája, címkéje), a jobb áttekinthetőségért. */
val Category.color: Color
    get() = when (this) {
        Category.MATH_LOGIC -> Color(0xFF4C7DF0)
        Category.HUNGARIAN -> Color(0xFFE8873A)
        Category.NATURE_SCIENCE -> Color(0xFF3BAA6E)
        Category.ENGLISH -> Color(0xFF8E6BE8)
        Category.ANIMALS -> Color(0xFFC9963A)
        Category.HUMAN_BODY -> Color(0xFFE06666)
        Category.EARTH -> Color(0xFF2E9E8F)
        Category.SPACE -> Color(0xFF4B4FB8)
        Category.HISTORY -> Color(0xFF9C6B3F)
        Category.INVENTIONS -> Color(0xFFCC9A06)
        Category.CULTURES -> Color(0xFF9E5FB0)
        Category.ARTS_EMOTIONS -> Color(0xFFD9706B)
        Category.SPORT -> Color(0xFF4FA34F)
    }
