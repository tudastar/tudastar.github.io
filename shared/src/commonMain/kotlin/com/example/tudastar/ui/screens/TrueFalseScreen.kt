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
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.logic.games.TrueFalseGenerator
import com.example.tudastar.logic.games.TrueFalseStatement
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

private const val TRUE_FALSE_ROUNDS = 12

/** Igaz vagy hamis? Egy kérdés és egy válasz: igaz-e, hogy ez a helyes válasz? */
@Composable
fun TrueFalseScreen(
    loadQuestions: suspend () -> List<PracticeQuestion>,
    onFinished: suspend (score: Int, mistakes: List<PracticeQuestion>) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableIntStateOf(0) }
    var statements by remember { mutableStateOf<List<TrueFalseStatement>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf<Boolean?>(null) }
    val mistakes = remember { mutableStateListOf<PracticeQuestion>() }
    var reward by remember { mutableStateOf<Reward?>(null) }

    LaunchedEffect(game) {
        statements = TrueFalseGenerator.round(loadQuestions().take(TRUE_FALSE_ROUNDS))
        index = 0
        score = 0
        answer = null
        mistakes.clear()
        reward = null
    }

    val current = statements.getOrNull(index)
    val finished = statements.isNotEmpty() && index >= statements.size

    Scaffold(topBar = { GameTopBar("✅ Igaz vagy hamis?", "$score pont", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                finished -> {
                    Spacer(modifier = Modifier.height(40.dp))
                    Text(if (score == statements.size) "🏆" else "✨", fontSize = 64.sp)
                    Text("$score / ${statements.size} helyes döntés", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                    reward?.message()?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        RewardBadge(it)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Új játék") }
                }
                current == null -> CircularProgressIndicator()
                else -> {
                    LinearProgressIndicator(
                        progress = { (index + 1f) / statements.size },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        Text(current.source.cardTitle, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(current.source.question.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("A válasz:", fontSize = 13.sp)
                                Text(current.shownAnswer, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            }
                        }
                        answer?.let { said ->
                            val right = said == current.isTrue
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (right) Color(0xFFD4EDDA) else Color(0xFFFFF3CD),
                                contentColor = OnLightContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = (if (right) "✅ Így van! " else "💡 Nem egészen. ") +
                                        "A helyes válasz: ${current.correctAnswer}",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (answer == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(true to "✔ Igaz", false to "✘ Hamis").forEach { (value, label) ->
                                Button(
                                    onClick = {
                                        answer = value
                                        if (value == current.isTrue) {
                                            score++
                                            SoundManager.playSuccess()
                                        } else {
                                            mistakes += current.source
                                            SoundManager.playError()
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(64.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = if (value) ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ) else ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                                ) {
                                    Text(label, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                answer = null
                                index++
                                if (index >= statements.size) {
                                    SoundManager.playFanfare()
                                    scope.launch { reward = onFinished(score, mistakes.toList()) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(if (index < statements.size - 1) "Következő ▶" else "Eredmény 🏁", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
