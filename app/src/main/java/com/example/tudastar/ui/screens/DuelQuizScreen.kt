package com.example.tudastar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.ui.util.SoundManager

@Composable
fun DuelQuizScreen(
    questions: List<QuizQuestion>,
    onFinish: (score1: Int, score2: Int) -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var scoreP1 by remember { mutableIntStateOf(0) }
    var scoreP2 by remember { mutableIntStateOf(0) }
    var roundWinner by remember { mutableStateOf<String?>(null) }

    val currentQ = questions.getOrNull(currentIndex)

    fun onAnswer(player: Int, optionIndex: Int) {
        if (roundWinner != null || currentQ == null) return

        if (optionIndex == currentQ.answer) {
            SoundManager.playSuccess()
            if (player == 1) {
                scoreP1 += 1
                roundWinner = "1. Játékos szerzett pontot!"
            } else {
                scoreP2 += 1
                roundWinner = "2. Játékos szerzett pontot!"
            }
        } else {
            SoundManager.playError()
            if (player == 1) {
                scoreP2 += 1
                roundWinner = "1. Játékos tévedett, 2. Játékos kap pontot!"
            } else {
                scoreP1 += 1
                roundWinner = "2. Játékos tévedett, 1. Játékos kap pontot!"
            }
        }
    }

    fun nextQuestion() {
        if (currentIndex < questions.size - 1) {
            currentIndex += 1
            roundWinner = null
        } else {
            onFinish(scoreP1, scoreP2)
        }
    }

    if (currentQ == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Nincs elérhető kérdés a párbajhoz.")
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // FELSŐ FÉL: 1. Játékos (180 fokkal elforgatva a szemben ülő játékosnak)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFFFF3CD))
                .rotate(180f)
                .padding(16.dp)
        ) {
            PlayerQuizPanel(
                playerName = "1. Játékos",
                score = scoreP1,
                question = currentQ,
                onSelectOption = { onAnswer(1, it) },
                enabled = roundWinner == null
            )
        }

        // KÖZÉPSŐ VÁLASZTÓSÁV: Eredmény és következő kérdés gomb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF343A40))
                .padding(vertical = 8.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (roundWinner == null) {
                Text(
                    text = "Állás: 1. Játékos ($scoreP1) — 2. Játékos ($scoreP2)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = roundWinner ?: "",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = { nextQuestion() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28A745)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Tovább ▶", fontSize = 12.sp)
                    }
                }
            }
        }

        // ALSÓ FÉL: 2. Játékos (normál nézet)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFD1ECF1))
                .padding(16.dp)
        ) {
            PlayerQuizPanel(
                playerName = "2. Játékos",
                score = scoreP2,
                question = currentQ,
                onSelectOption = { onAnswer(2, it) },
                enabled = roundWinner == null
            )
        }
    }
}

@Composable
fun PlayerQuizPanel(
    playerName: String,
    score: Int,
    question: QuizQuestion,
    onSelectOption: (Int) -> Unit,
    enabled: Boolean
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(playerName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("⭐ $score pont", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Text(
            text = question.question,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            question.options.forEachIndexed { idx, opt ->
                Button(
                    onClick = { onSelectOption(idx) },
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(opt, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}
