package com.example.tudastar.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Az app tényleges háttérszíne (a színsémában a háttér átlátszó, hogy a választott minta látsszon). */
val LocalAppBackgroundColor = staticCompositionLocalOf { Color.White }

/** Választható háttér. Az ingyeneseké 0, a többi csillagért oldható fel a Profilban. */
data class AppBackgroundStyle(val id: String, val name: String, val emoji: String, val price: Int)

object AppBackgrounds {
    val all = listOf(
        AppBackgroundStyle("plain", "Egyszínű", "⬜", 0),
        AppBackgroundStyle("gradient", "Színátmenet", "🌈", 0),
        AppBackgroundStyle("dots", "Pöttyök", "🔵", 80),
        AppBackgroundStyle("stars", "Csillagos ég", "✨", 120),
        AppBackgroundStyle("bubbles", "Buborékok", "🫧", 120)
    )

    fun byId(id: String?): AppBackgroundStyle = all.firstOrNull { it.id == id } ?: all.first()
}

/** A választott háttér kirajzolása a kinézet színeiből (a teljes képernyő mögé). */
@Composable
fun AppBackgroundLayer(styleId: String, modifier: Modifier = Modifier) {
    val base = LocalAppBackgroundColor.current
    val colors = MaterialTheme.colorScheme
    val primary = colors.primary
    val secondary = colors.secondary
    val tertiary = colors.tertiary

    Box(modifier = modifier.fillMaxSize().background(base)) {
        when (styleId) {
            "gradient" -> Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(secondary.copy(alpha = 0.16f), base, primary.copy(alpha = 0.18f))
                    )
                )
            )
            "dots" -> Canvas(modifier = Modifier.fillMaxSize()) { drawDots(primary, secondary) }
            "stars" -> Canvas(modifier = Modifier.fillMaxSize()) { drawStars(primary, tertiary, secondary) }
            "bubbles" -> Canvas(modifier = Modifier.fillMaxSize()) { drawBubbles(primary, secondary, tertiary) }
        }
    }
}

private fun DrawScope.drawDots(primary: Color, secondary: Color) {
    val step = 28f * density
    var row = 0
    var y = step / 2
    while (y < size.height) {
        var x = if (row % 2 == 0) step / 2 else step
        while (x < size.width) {
            drawCircle((if ((row + (x / step).toInt()) % 3 == 0) secondary else primary).copy(alpha = 0.10f), radius = 3.5f * density, center = Offset(x, y))
            x += step
        }
        y += step
        row++
    }
}

private fun DrawScope.drawStars(primary: Color, tertiary: Color, secondary: Color) {
    drawRect(Brush.verticalGradient(listOf(primary.copy(alpha = 0.10f), Color.Transparent)))
    val random = Random(42) // mindig ugyanaz a mintázat
    val count = (size.width * size.height / (90f * density * 90f * density)).toInt().coerceIn(20, 120)
    repeat(count) { i ->
        val center = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        val r = (3f + random.nextFloat() * 6f) * density
        val color = when (i % 3) { 0 -> tertiary; 1 -> primary; else -> secondary }.copy(alpha = 0.18f + random.nextFloat() * 0.12f)
        drawPath(starPath(center, r), color)
    }
}

private fun DrawScope.drawBubbles(primary: Color, secondary: Color, tertiary: Color) {
    val random = Random(7)
    repeat(26) { i ->
        val center = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        val r = (14f + random.nextFloat() * 46f) * density
        val color = when (i % 3) { 0 -> primary; 1 -> secondary; else -> tertiary }
        drawCircle(color.copy(alpha = 0.06f), radius = r, center = center)
        drawCircle(color.copy(alpha = 0.14f), radius = r, center = center, style = Stroke(width = 1.5f * density))
        drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.18f, center = Offset(center.x - r * 0.35f, center.y - r * 0.35f))
    }
}

private fun starPath(center: Offset, radius: Float): Path = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val angle = kotlin.math.PI / 5 * i - kotlin.math.PI / 2
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
