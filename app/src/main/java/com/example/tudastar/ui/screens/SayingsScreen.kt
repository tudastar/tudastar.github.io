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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.games.SayingQuestion
import com.example.tudastar.logic.games.SayingsQuizGenerator
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

private const val SAYINGS_QUESTIONS = 10

/** Szóláskiegészítő: a szólás végének kiegészítése, néha a jelentés kiválasztása, a végén a magyarázattal. */
@Composable
fun SayingsScreen(
    onFinished: suspend (score: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableIntStateOf(0) }
    val questions = remember(game) { SayingsQuizGenerator.round(SAYINGS_QUESTIONS) }
    var index by remember(game) { mutableIntStateOf(0) }
    var score by remember(game) { mutableIntStateOf(0) }
    var chosen by remember(game) { mutableStateOf<String?>(null) }
    var reward by remember(game) { mutableStateOf<Reward?>(null) }

    val current: SayingQuestion? = questions.getOrNull(index)
    val finished = index >= questions.size

    Scaffold(topBar = { GameTopBar("💬 Szóláskiegészítő", if (!finished) "$score pont" else null, onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (finished || current == null) {
                Spacer(modifier = Modifier.height(40.dp))
                Text(if (score == questions.size) "🏆" else "💬", fontSize = 64.sp)
                Text("$score / ${questions.size} helyes válasz", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                reward?.message()?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    RewardBadge(it)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Új játék") }
                return@Column
            }

            LinearProgressIndicator(
                progress = { (index + 1f) / questions.size },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        current.saying.kind.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(current.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(16.dp))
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
                        onClick = {
                            chosen = opt
                            if (opt == current.answer) {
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
                            Text("„${current.saying.full}”", fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
                            Text("Jelentése: ${current.saying.meaning}", fontSize = 14.sp)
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
                            scope.launch { reward = onFinished(score) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (index < questions.size - 1) "Következő ▶" else "Eredmény 🏁", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
