package com.example.tudastar.ui.screens

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LIGHTNING_SECONDS = 60

/** Villámkvíz: 60 másodperc alatt minél több helyes válasz. A hibák az ismétlendők közé kerülnek. */
@Composable
fun LightningQuizScreen(
    loadQuestions: suspend () -> List<PracticeQuestion>,
    onFinished: suspend (score: Int, mistakes: List<PracticeQuestion>) -> Reward,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { (context.applicationContext as com.example.tudastar.TudastarApplication).container.gamesPrefs }
    val scope = rememberCoroutineScope()

    var game by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var questions by remember { mutableStateOf<List<PracticeQuestion>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(LIGHTNING_SECONDS) }
    var flash by remember { mutableStateOf<Boolean?>(null) }
    val mistakes = remember { mutableStateListOf<PracticeQuestion>() }
    var reward by remember { mutableStateOf<Reward?>(null) }
    var bestScore by remember { mutableIntStateOf(prefs.getInt("lightning_best", 0)) }
    var isNewRecord by remember { mutableStateOf(false) }

    val finished = started && secondsLeft <= 0

    LaunchedEffect(game, started) {
        if (!started) return@LaunchedEffect
        questions = loadQuestions()
        index = 0
        score = 0
        mistakes.clear()
        reward = null
        isNewRecord = false
        secondsLeft = LIGHTNING_SECONDS
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        SoundManager.playFanfare()
        if (score > bestScore) {
            bestScore = score
            isNewRecord = true
            prefs.edit().putInt("lightning_best", score).apply()
        }
        reward = onFinished(score, mistakes.toList())
    }

    Scaffold(topBar = { GameTopBar("⚡ Villámkvíz", if (started && !finished) "⏱️ $secondsLeft mp" else null, onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                !started -> {
                    Spacer(modifier = Modifier.height(40.dp))
                    Text("⚡", fontSize = 72.sp)
                    Text("60 másodperc, minél több helyes válasz!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Eddigi legjobb: $bestScore pont", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = { started = true }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Text("Indulás!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
                finished -> {
                    Spacer(modifier = Modifier.height(40.dp))
                    Text(if (isNewRecord) "🏆" else "⚡", fontSize = 72.sp)
                    Text("$score pont", fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
                    Text(if (isNewRecord) "Új egyéni csúcs!" else "Eddigi legjobb: $bestScore pont")
                    reward?.message()?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        RewardBadge(it)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Még egyszer!") }
                }
                else -> {
                    val current = questions.getOrNull(index)
                    if (current == null) {
                        CircularProgressIndicator()
                    } else {
                        LinearProgressIndicator(
                            progress = { secondsLeft.toFloat() / LIGHTNING_SECONDS },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (secondsLeft <= 10) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Pont: $score", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Text(current.question.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.height(12.dp))
                            current.question.options.forEachIndexed { idx, opt ->
                                AnswerOptionCard(
                                    letter = ('A' + idx).toString(),
                                    text = opt,
                                    isSelected = false,
                                    enabled = flash == null,
                                    containerColor = when {
                                        flash == null -> null
                                        idx == current.question.answer -> Color(0xFFD4EDDA)
                                        else -> null
                                    },
                                    onClick = {
                                        val correct = idx == current.question.answer
                                        flash = correct
                                        if (correct) {
                                            score++
                                            SoundManager.playSuccess()
                                        } else {
                                            mistakes += current
                                            SoundManager.playError()
                                        }
                                        scope.launch {
                                            delay(if (correct) 300 else 900)
                                            flash = null
                                            index = (index + 1) % questions.size
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
