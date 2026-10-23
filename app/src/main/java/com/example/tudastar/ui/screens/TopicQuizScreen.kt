package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.components.TopicChipFlow
import kotlinx.coroutines.launch

/**
 * Témakvíz: sima feleletválasztós kvíz időkorlát nélkül. A gyerek témát és kérdésszámot választ,
 * utána kérdésenként azonnali visszajelzést kap (a PracticeQuizScreen-nel).
 */
@Composable
fun TopicQuizScreen(
    isUnlocked: (Category) -> Boolean,
    loadQuestions: suspend (List<Category>, Int) -> List<PracticeQuestion>,
    onFinished: suspend (correct: Int, mistakes: List<PracticeQuestion>) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf<Category?>(null) }
    var count by remember { mutableIntStateOf(10) }
    var questions by remember { mutableStateOf<List<PracticeQuestion>?>(null) }
    var round by remember { mutableIntStateOf(0) }

    val loaded = questions
    if (loaded != null && loaded.isNotEmpty()) {
        key(round) {
            PracticeQuizScreen(
                title = "❓ Témakvíz",
                questions = loaded,
                onFinished = { correct, _, mistakes -> onFinished(correct, mistakes) },
                summaryText = { correct, total ->
                    if (correct == total) "Hibátlan! Igazi tudásbajnok vagy!"
                    else "Ügyes! Az elrontott kérdések bekerültek az ismétlendők közé, pár nap múlva újra előjönnek."
                },
                backLabel = "Új kvíz",
                onBack = { questions = null }
            )
        }
        return
    }

    Scaffold(topBar = { GameTopBar("❓ Témakvíz", null, onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Válassz témát, és válaszolj a kérdésekre a magad tempójában! Minden helyes válasz 1 ⭐.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Téma:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            TopicChipFlow(
                selected = category,
                onSelect = { category = it },
                isUnlocked = isUnlocked,
                onLockedClick = {},
                allLabel = "🌟 Vegyes"
            )
            Text("Kérdések száma:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15).forEach { n ->
                    FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n kérdés") })
                }
            }
            if (loaded != null && loaded.isEmpty()) {
                Text("Ebben a témában még nincs kérdés.", color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        val topics = category?.let { listOf(it) } ?: Category.displayOrder.filter(isUnlocked)
                        questions = loadQuestions(topics, count)
                        round++
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Kvíz indítása!", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
