package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.games.HungaryMap
import com.example.tudastar.logic.games.MapPoint
import com.example.tudastar.logic.games.MapQuestion
import com.example.tudastar.logic.games.MapQuizGenerator
import com.example.tudastar.logic.games.MapQuizMode
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.components.HungaryMapCanvas
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

private const val MAP_QUESTIONS = 10

/**
 * Térképes kvíz: vármegyék (kiemelve vagy "koppints rá"), székhelyek, folyók és tavak, nagytájak.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapQuizScreen(
    loadMap: suspend () -> HungaryMap,
    onFinished: suspend (score: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val map by produceState<HungaryMap?>(initialValue = null) { value = loadMap() }
    var mode by remember { mutableStateOf<MapQuizMode?>(null) }
    var questions by remember { mutableStateOf<List<MapQuestion>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<String?>(null) } // kiválasztott válasz vagy megérintett vármegye
    var tapped by remember { mutableStateOf<MapPoint?>(null) } // a "Hol van?" koppintás helye
    var tapKm by remember { mutableStateOf(0f) }
    var reward by remember { mutableStateOf<Reward?>(null) }

    fun start(m: MapQuizMode, hungary: HungaryMap) {
        mode = m
        questions = MapQuizGenerator.generate(hungary, m, MAP_QUESTIONS)
        index = 0
        score = 0
        chosen = null
        reward = null
    }

    fun answer(value: String, correct: Boolean) {
        if (chosen != null) return
        chosen = value
        if (correct) {
            score++
            SoundManager.playSuccess()
        } else {
            SoundManager.playError()
        }
    }

    val hungary = map
    val current = questions.getOrNull(index)
    val finished = questions.isNotEmpty() && index >= questions.size

    Scaffold(topBar = { GameTopBar("🗺️ Térképes kvíz", if (mode != null && !finished) "$score pont" else null, onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                hungary == null -> CircularProgressIndicator()

                mode == null -> {
                    // MÓDVÁLASZTÁS
                    HungaryMapCanvas(map = hungary, modifier = Modifier.clip(RoundedCornerShape(16.dp)))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Mit gyakorolsz?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        MapQuizMode.entries.forEach { m ->
                            ElevatedButton(onClick = { start(m, hungary) }, modifier = Modifier.padding(vertical = 4.dp)) {
                                Text(m.label, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Vármegyék és székhelyeik, folyók és tavak, nagytájak, hegységek és szomszédos országaink – és a „Hol van?” játék, ahol neked kell megtalálnod a helyet!",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                finished -> {
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(if (score == questions.size) "🏆" else "🗺️", fontSize = 64.sp)
                    Text("$score / ${questions.size} helyes válasz", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                    reward?.message()?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        RewardBadge(it)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = { start(mode!!, hungary) }, shape = RoundedCornerShape(14.dp)) { Text("Még egy kör") }
                    TextButton(onClick = { mode = null; questions = emptyList() }) { Text("Másik téma") }
                }

                current != null -> {
                    LinearProgressIndicator(
                        progress = { (index + 1f) / questions.size },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(current.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))

                    when (current) {
                        is MapQuestion.Choice -> {
                            HungaryMapCanvas(
                                map = hungary,
                                highlightArea = current.highlightArea,
                                highlightRiver = current.highlightRiver,
                                highlightPlace = current.highlightPlace,
                                highlightBorder = current.highlightBorder,
                                modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            current.options.forEachIndexed { i, opt ->
                                val color = when {
                                    chosen == null -> null
                                    opt == current.answer -> Color(0xFFD4EDDA)
                                    opt == chosen -> Color(0xFFF8D7DA)
                                    else -> null
                                }
                                AnswerOptionCard(
                                    letter = ('A' + i).toString(),
                                    text = opt,
                                    isSelected = chosen == opt,
                                    enabled = chosen == null,
                                    containerColor = color,
                                    onClick = { answer(opt, opt == current.answer) }
                                )
                            }
                        }
                        is MapQuestion.Tap -> {
                            HungaryMapCanvas(
                                map = hungary,
                                correctArea = if (chosen != null) current.answer else null,
                                wrongArea = chosen?.takeIf { it != current.answer },
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
                                onTap = { point ->
                                    hungary.countyAt(point)?.let { county -> answer(county.name, county.name == current.answer) }
                                }
                            )
                            if (chosen == null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("👆 Koppints a vármegyére a térképen!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        is MapQuestion.TapPoint -> {
                            val tap = tapped
                            HungaryMapCanvas(
                                map = hungary,
                                markers = if (tap == null) emptyList() else listOf(tap to MaterialTheme.colorScheme.error, current.target to Color(0xFF34A853)),
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
                                onTap = { point ->
                                    if (chosen == null) {
                                        tapped = point
                                        tapKm = hungary.distanceKm(point, current.target)
                                        val ok = tapKm <= MapQuestion.TapPoint.GOOD_KM
                                        answer(if (ok) current.answer else "-", ok)
                                    }
                                }
                            )
                            if (chosen == null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("👆 Koppints a térképen oda, ahol szerinted van!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    chosen?.let { picked ->
                        val right = picked == current.answer
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (right) Color(0xFFD4EDDA) else Color(0xFFFFF3CD),
                            contentColor = OnLightContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = when {
                                        current is MapQuestion.TapPoint ->
                                            (if (right) "✅ Szuper! " else "💡 Majdnem! ") + "${tapKm.toInt()} km-re koppintottál ${current.answer} helyétől (zöld jelölő)."
                                        right -> "✅ Helyes!"
                                        else -> "💡 A helyes válasz: ${current.answer}" + if (current is MapQuestion.Tap) " (zölddel jelölve)" else ""
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                (current as? MapQuestion.Choice)?.explanation?.let { Text(it, fontSize = 14.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                chosen = null
                                tapped = null
                                index++
                                if (index >= questions.size) {
                                    SoundManager.playFanfare()
                                    scope.launch { reward = onFinished(score) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(if (index < questions.size - 1) "Következő ▶" else "Eredmény 🏁", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
