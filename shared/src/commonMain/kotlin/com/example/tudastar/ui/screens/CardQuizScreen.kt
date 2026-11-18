package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.data.model.practiceQuestions
import com.example.tudastar.data.model.withShuffledOptions
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.progress.LearningRewards
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

/** Egy kártya saját tudáspróbája. */
@Composable
fun CardQuizScreen(
    card: Card,
    onFinished: suspend (correct: Int, total: Int, mistakeQuestionIds: List<String>) -> Reward,
    onBack: () -> Unit
) {
    val questions = remember(card.id) {
        card.practiceQuestions().shuffled().map { it.copy(question = it.question.withShuffledOptions()) }
    }
    PracticeQuizScreen(
        title = "🎯 Tudáspróba",
        questions = questions,
        onFinished = { correct, total, mistakes -> onFinished(correct, total, mistakes.map { it.question.id }) },
        summaryText = { correct, total ->
            if (correct == total) "Hibátlan! Ezt a témát már tudod: ${card.title}"
            else "Szép munka! Olvasd át még egyszer a kártyát, és próbáld újra! A hibás kérdések bekerültek az ismétlendők közé."
        },
        backLabel = "Vissza a kártyához",
        onBack = onBack
    )
}

/** Ismétlés: a korábban hibázott, most esedékes kérdések (Leitner-dobozok, lásd ReviewRules). */
@Composable
fun ReviewScreen(
    repository: TudastarRepository,
    rewards: LearningRewards,
    onBack: () -> Unit
) {
    var questions by remember { mutableStateOf<List<PracticeQuestion>?>(null) }
    var learned by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { questions = repository.getDueReviewQuestions(10) }

    val loaded = questions
    when {
        loaded == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        loaded.isEmpty() -> EmptyState(
            icon = "🎉",
            title = "Most nincs ismétlendő kérdés!",
            text = "A dolgozatokban és kvízekben elrontott kérdések ide kerülnek, és pár nap múlva újra előjönnek, amíg biztosan nem tudod őket.",
            onBack = onBack
        )
        else -> PracticeQuizScreen(
            title = "🔁 Ismétlés",
            questions = loaded,
            onAnswered = { q, correct ->
                if (repository.recordReviewAnswer(q.question.id, q.reviewBox ?: 1, correct)) learned++
            },
            onFinished = { correct, _, _ -> rewards.onReviewFinished(correct, learned) },
            summaryText = { correct, total ->
                "$learned kérdést már biztosan tudsz, ezek kikerültek az ismétlendők közül. " +
                    if (correct < total) "A többi néhány nap múlva újra előjön." else "Ügyes vagy!"
            },
            backLabel = "Kész",
            onBack = onBack
        )
    }
}

/**
 * Közös gyakorló kvíz: kérdésenként azonnali visszajelzés magyarázattal, a végén összesítés és jutalom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeQuizScreen(
    title: String,
    questions: List<PracticeQuestion>,
    onFinished: suspend (correct: Int, total: Int, mistakes: List<PracticeQuestion>) -> Reward,
    summaryText: (correct: Int, total: Int) -> String,
    backLabel: String,
    onBack: () -> Unit,
    onAnswered: suspend (PracticeQuestion, Boolean) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    var index by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }
    val mistakes = remember { mutableStateListOf<PracticeQuestion>() }
    var finished by rememberSaveable { mutableStateOf(false) }
    var reward by remember { mutableStateOf<Reward?>(null) }

    val current = questions.getOrNull(index)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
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
                    correct = correctCount,
                    total = questions.size,
                    text = summaryText(correctCount, questions.size),
                    reward = reward,
                    backLabel = backLabel,
                    onBack = onBack
                )
                return@Column
            }

            val q = current.question
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(
                    text = current.cardTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${index + 1} / ${questions.size}. kérdés",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    text = q.question,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                val answered = selected != null
                q.options.forEachIndexed { idx, opt ->
                    val color = when {
                        !answered -> null
                        idx == q.answer -> Color(0xFFD4EDDA)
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
                            val correct = idx == q.answer
                            if (correct) {
                                correctCount++
                                SoundManager.playSuccess()
                            } else {
                                mistakes += current
                                SoundManager.playError()
                            }
                            scope.launch { onAnswered(current, correct) }
                        }
                    )
                }

                if (answered) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected == q.answer) Color(0xFFD4EDDA) else Color(0xFFFFF3CD),
                        contentColor = OnLightContainer
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (selected == q.answer) "✅ Helyes!" else "💡 Majdnem! A helyes válasz: ${q.options[q.answer]}",
                                fontWeight = FontWeight.Bold
                            )
                            if (q.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(q.explanation, fontSize = 14.sp)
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
    correct: Int,
    total: Int,
    text: String,
    reward: Reward?,
    backLabel: String,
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
        Text(text = text, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
        reward?.message()?.let { RewardBadge(it) }
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
            Text(backLabel, fontWeight = FontWeight.Bold)
        }
    }
}

/** Arany jutalomcímke (csillag, XP, napi küldetés, szintlépés). */
@Composable
fun RewardBadge(message: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFE9A8), contentColor = Color(0xFF6B4E00)) {
        Text(
            text = message,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** Üres állapot egy ikonnal, címmel, szöveggel és vissza gombbal. */
@Composable
fun EmptyState(icon: String, title: String, text: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(icon, fontSize = 64.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) { Text("Vissza") }
    }
}
