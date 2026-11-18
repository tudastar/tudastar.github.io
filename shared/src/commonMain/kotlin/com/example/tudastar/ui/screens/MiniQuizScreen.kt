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
import com.example.tudastar.logic.games.MiniQuestion
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

/**
 * Közös feleletválasztós játékmenet (Helyesírás-detektív, Kakukktojás, Napi rejtvény, Tanítsd meg a pajtásodnak):
 * kérdésenként azonnali visszajelzés magyarázattal, a végén jutalom.
 */
@Composable
fun MiniQuizScreen(
    title: String,
    newRound: () -> List<MiniQuestion>,
    onFinished: suspend (correct: Int, total: Int) -> Reward?,
    onBack: () -> Unit,
    intro: String? = null,
    replayLabel: String? = "Új kör",
    resultText: (correct: Int, total: Int) -> String = { c, t -> "$c / $t helyes válasz" }
) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableIntStateOf(0) }
    val questions = remember(game) { newRound() }
    var index by remember(game) { mutableIntStateOf(0) }
    var score by remember(game) { mutableIntStateOf(0) }
    var chosen by remember(game) { mutableStateOf<Int?>(null) }
    var reward by remember(game) { mutableStateOf<Reward?>(null) }

    val current = questions.getOrNull(index)
    val finished = index >= questions.size

    Scaffold(topBar = { GameTopBar(title, if (!finished) "${index + 1}/${questions.size}" else null, onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (finished || current == null) {
                Spacer(modifier = Modifier.height(40.dp))
                Text(if (score == questions.size) "🏆" else "🌟", fontSize = 64.sp)
                Text(resultText(score, questions.size), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, textAlign = TextAlign.Center)
                reward?.message()?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    RewardBadge(it)
                }
                Spacer(modifier = Modifier.height(20.dp))
                if (replayLabel != null) {
                    Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text(replayLabel) }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(14.dp)) { Text("Vissza") }
                return@Column
            }

            LinearProgressIndicator(
                progress = { (index + 1f) / questions.size },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (index == 0 && intro != null && chosen == null) {
                    Text(intro, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (current.tag.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            current.tag,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(current.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(16.dp))
                current.options.forEachIndexed { i, opt ->
                    val color = when {
                        chosen == null -> null
                        i == current.answer -> Color(0xFFD4EDDA)
                        i == chosen -> Color(0xFFF8D7DA)
                        else -> null
                    }
                    AnswerOptionCard(
                        letter = ('A' + i).toString(),
                        text = opt,
                        isSelected = chosen == i,
                        enabled = chosen == null,
                        containerColor = color,
                        onClick = {
                            chosen = i
                            if (i == current.answer) {
                                score++
                                SoundManager.playSuccess()
                            } else {
                                SoundManager.playError()
                            }
                        }
                    )
                }

                if (chosen != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen == current.answer) Color(0xFFD4EDDA) else Color(0xFFFFF3CD),
                        contentColor = OnLightContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(if (chosen == current.answer) "✅ Helyes!" else "💡 Majdnem!", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(current.explanation, fontSize = 15.sp)
                        }
                    }
                }
            }

            if (chosen != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        chosen = null
                        index++
                        if (index >= questions.size) {
                            SoundManager.playFanfare()
                            scope.launch { reward = onFinished(score, questions.size) }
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
