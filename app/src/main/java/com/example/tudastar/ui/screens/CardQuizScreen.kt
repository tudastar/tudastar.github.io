package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.withShuffledOptions
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

/**
 * Egy kártya saját tudáspróbája: kérdésenként azonnali visszajelzés magyarázattal,
 * a végén összesítés és jutalom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardQuizScreen(
    card: Card,
    onFinished: suspend (correct: Int, total: Int, mistakeQuestionIds: List<String>) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val questions = remember(card.id) { card.quiz.shuffled().map { it.withShuffledOptions() } }
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    val mistakes = remember { mutableStateListOf<String>() }
    var finished by remember { mutableStateOf(false) }
    var reward by remember { mutableStateOf<Reward?>(null) }

    val current = questions.getOrNull(index)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🎯 Tudáspróba", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (finished || current == null) {
                QuizSummary(
                    cardTitle = card.title,
                    correct = correctCount,
                    total = questions.size,
                    reward = reward,
                    onBack = onBack
                )
                return@Column
            }

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${index + 1} / ${questions.size}. kérdés",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (index + 1).toFloat() / questions.size },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = current.question,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                val answered = selected != null
                current.options.forEachIndexed { idx, opt ->
                    val color = when {
                        !answered -> null
                        idx == current.answer -> Color(0xFFD4EDDA)
                        idx == selected -> Color(0xFFF8D7DA)
                        else -> null
                    }
                    AnswerOptionCard(
                        letter = ('A' + idx).toString(),
                        text = opt,
                        isSelected = selected == idx,
                        enabled = !answered,
                        containerColor = color,
                        onClick = {
                            selected = idx
                            if (idx == current.answer) {
                                correctCount++
                                SoundManager.playSuccess()
                            } else {
                                mistakes += current.id
                                SoundManager.playError()
                            }
                        }
                    )
                }

                if (answered) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected == current.answer) Color(0xFFD4EDDA) else Color(0xFFFFF3CD)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (selected == current.answer) "✅ Helyes!" else "💡 Majdnem! A helyes válasz: ${current.options[current.answer]}",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A202C)
                            )
                            if (current.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(current.explanation, fontSize = 14.sp, color = Color(0xFF333333))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (index < questions.size - 1) {
                        index++
                        selected = null
                    } else {
                        finished = true
                        SoundManager.playFanfare()
                        scope.launch {
                            reward = onFinished(correctCount, questions.size, mistakes.toList())
                        }
                    }
                },
                enabled = selected != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (index < questions.size - 1) "Következő kérdés ▶" else "Kész! Eredmény 🏁",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun QuizSummary(
    cardTitle: String,
    correct: Int,
    total: Int,
    reward: Reward?,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(if (correct == total) "🏆" else "🌟", fontSize = 64.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "$correct / $total helyes válasz",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = if (correct == total) "Hibátlan! Ezt a témát már tudod: $cardTitle" else "Szép munka! Olvasd át még egyszer a kártyát, és próbáld újra!",
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(16.dp)
        )
        reward?.message()?.let {
            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFD700).copy(alpha = 0.3f)) {
                Text(
                    text = it,
                    color = Color(0xFF8B6508),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
            Text("Vissza a kártyához", fontWeight = FontWeight.Bold)
        }
    }
}
