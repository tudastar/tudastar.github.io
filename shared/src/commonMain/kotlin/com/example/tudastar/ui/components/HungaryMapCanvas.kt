package com.example.tudastar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.tudastar.logic.games.HungaryMap
import com.example.tudastar.logic.games.MapPoint

private val LakeColor = Color(0xFF7FB8E8)
private val RiverColor = Color(0xFF4A90D9)
private val CorrectColor = Color(0xFF34A853)

/**
 * Magyarország térképe: vármegyék, tavak, folyók és egy kiemelt terület, folyó vagy hely.
 * Ha [onTap] meg van adva, a koppintás helyét térképkoordinátában adja vissza.
 * [correctArea] zöld, [wrongArea] piros kiemelést kap (a "koppints a térképen" kérdések kiértékelésekor).
 */
@Composable
fun HungaryMapCanvas(
    map: HungaryMap,
    modifier: Modifier = Modifier,
    highlightArea: String? = null,
    highlightRiver: String? = null,
    highlightPlace: String? = null,
    correctArea: String? = null,
    wrongArea: String? = null,
    highlightBorder: String? = null,
    markers: List<Pair<MapPoint, Color>> = emptyList(),
    onTap: ((MapPoint) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val countyFill = colors.surfaceContainerHighest
    val border = colors.outline
    val highlight = colors.primary.copy(alpha = 0.8f)
    val accent = colors.tertiary
    val error = colors.error

    // A gesztusfigyelő egyszer indul el; a mindig friss kezelőt hívja (különben az első kérdés állapotát látná)
    val currentOnTap by rememberUpdatedState(onTap)
    val tapModifier = if (onTap != null) {
        Modifier.pointerInput(map) {
            detectTapGestures { offset ->
                val scale = size.width / map.width
                currentOnTap?.invoke(MapPoint(offset.x / scale, offset.y / scale))
            }
        }
    } else Modifier

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(map.width / map.height)
            .semantics { contentDescription = "Magyarország térképe" }
            .then(tapModifier)
    ) {
        val scale = size.width / map.width
        fun toOffset(p: MapPoint) = Offset(p.x * scale, p.y * scale)
        fun polygonPath(polygons: List<List<MapPoint>>) = Path().apply {
            polygons.forEach { ring ->
                ring.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * scale, p.y * scale) else lineTo(p.x * scale, p.y * scale) }
                close()
            }
        }

        // Vármegyék
        map.counties.forEach { county ->
            val path = polygonPath(county.polygons)
            val fill = when (county.name) {
                correctArea -> CorrectColor.copy(alpha = 0.8f)
                wrongArea -> error.copy(alpha = 0.7f)
                highlightArea -> highlight
                else -> countyFill
            }
            drawPath(path, fill)
            drawPath(path, border, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
        }

        // Tavak
        map.lakes.forEach { lake ->
            val path = polygonPath(lake.polygons)
            drawPath(path, if (lake.name == highlightArea) accent else LakeColor)
        }

        // Folyók (a kiemelt vastagabb, más színnel)
        map.rivers.forEach { river ->
            val highlighted = river.name == highlightRiver
            river.lines.forEach { line ->
                val path = Path().apply {
                    line.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * scale, p.y * scale) else lineTo(p.x * scale, p.y * scale) }
                }
                drawPath(
                    path,
                    if (highlighted) accent else RiverColor,
                    style = Stroke(
                        width = (if (highlighted) 5.dp else 1.6.dp).toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // Kiemelt határszakasz (szomszédos ország)
        map.borders.firstOrNull { it.name == highlightBorder }?.let { b ->
            b.lines.forEach { line ->
                val path = Path().apply {
                    line.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * scale, p.y * scale) else lineTo(p.x * scale, p.y * scale) }
                }
                drawPath(path, accent, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        markers.forEach { (p, c) -> drawMarker(toOffset(p), c) }

        // Kiemelt hely: jelölő karika
        map.places.firstOrNull { it.name == highlightPlace }?.let { place ->
            drawMarker(toOffset(place.point), accent)
        }
    }
}

private fun DrawScope.drawMarker(center: Offset, color: Color) {
    drawCircle(Color.White, radius = 10.dp.toPx(), center = center)
    drawCircle(color, radius = 8.dp.toPx(), center = center)
    drawCircle(Color.White, radius = 3.dp.toPx(), center = center)
}
