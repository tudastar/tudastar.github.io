package com.example.tudastar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.repository.SearchRepository
import com.example.tudastar.logic.exam.*
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ExamPhase {
    CONFIG,
    RUNNING,
    RESULT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    repository: SearchRepository,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf(ExamPhase.CONFIG) }

    // Konfiguráció
    var selectedCategory by remember { mutableStateOf<Category?>(Category.NATURE_SCIENCE) }
    var questionCount by remember { mutableIntStateOf(10) }

    // Dolgozat állapota
    var questions by remember { mutableStateOf<List<ExamQuestionItem>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }

    // Eredmény
    var examResult by remember { mutableStateOf<ExamResult?>(null) }

    // Időmérő
    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000)
            elapsedSeconds += 1
        }
    }

    fun startExam() {
        scope.launch {
            val cards = if (selectedCategory != null) {
                repository.getCardsByCategory(selectedCategory!!)
            } else {
                val c1 = repository.getCardsByCategory(Category.NATURE_SCIENCE)
                val c2 = repository.getCardsByCategory(Category.MATH_LOGIC)
                val c3 = repository.getCardsByCategory(Category.HUNGARIAN)
                (c1 + c2 + c3).shuffled()
            }

            val items = mutableListOf<ExamQuestionItem>()
            for (card in cards.shuffled()) {
                for (q in card.quiz) {
                    items.add(
                        ExamQuestionItem(
                            cardId = card.id,
                            cardTitle = card.title,
                            category = card.category,
                            question = q
                        )
                    )
                }
            }

            questions = items.shuffled().take(questionCount)
            currentIndex = 0
            selectedOption = null
            elapsedSeconds = 0
            isTimerRunning = true
            phase = ExamPhase.RUNNING
            SoundManager.playClick()
        }
    }

    fun submitAnswer() {
        if (selectedOption == null) return
        questions[currentIndex].selectedAnswer = selectedOption

        if (currentIndex < questions.size - 1) {
            currentIndex += 1
            selectedOption = null
            SoundManager.playClick()
        } else {
            // Dolgozat vége, kiértékelés
            isTimerRunning = false
            examResult = ExamEvaluator.evaluate(questions)
            if (examResult?.schoolGrade ?: 1 >= 4) {
                SoundManager.playFanfare()
            } else {
                SoundManager.playSuccess()
            }
            phase = ExamPhase.RESULT
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📝 Dolgozat Próbateszt", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Vissza")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (phase) {
                ExamPhase.CONFIG -> {
                    // 1. DOLGOZAT BEÁLLÍTÁSA
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "🎯 Holnap dolgozatot írsz?",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Válaszd ki a tantárgyat, és az app összeállít egy valódi dolgozatot a 4. osztályos tanmenet kártyáiból!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Text("Válassz tantárgyat:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(8.dp))

                            val subjects = listOf(
                                Category.NATURE_SCIENCE to "🌿 Környezetismeret (4. o.)",
                                Category.MATH_LOGIC to "🔢 Matematika (4. o.)",
                                Category.HUNGARIAN to "📚 Magyar nyelvtan (4. o.)",
                                null to "🌟 Vegyes 4. osztályos témazáró"
                            )

                            subjects.forEach { (cat, label) ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { selectedCategory = cat },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedCategory == cat) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("Kérdések száma:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = questionCount == 10,
                                    onClick = { questionCount = 10 },
                                    label = { Text("10 kérdés (Gyors)") }
                                )
                                FilterChip(
                                    selected = questionCount == 15,
                                    onClick = { questionCount = 15 },
                                    label = { Text("15 kérdés (Témazáró)") }
                                )
                            }
                        }

                        Button(
                            onClick = { startExam() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Próbateszt Indítása!", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                ExamPhase.RUNNING -> {
                    // 2. DOLGOZAT KITÖLTÉSE
                    val currentQ = questions.getOrNull(currentIndex)
                    if (currentQ != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                // Fejléc: Idő és kérdésszám
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${currentIndex + 1} / ${questions.size}. kérdés",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "⏱️ ${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}",
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.Gray,
                                        fontSize = 14.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (currentIndex + 1).toFloat() / questions.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = "Téma: ${currentQ.cardTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = currentQ.question.question,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 28.sp
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                // 4 VÁLASZOPCIÓ
                                currentQ.question.options.forEachIndexed { idx, opt ->
                                    val isSelected = selectedOption == idx
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp)
                                            .clickable { selectedOption = idx },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = ('A' + idx).toString(),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = opt,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { submitAnswer() },
                                enabled = selectedOption != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = if (currentIndex < questions.size - 1) "Következõ kérdés ▶" else "Dolgozat leadása és Értékelés 🏁",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                ExamPhase.RESULT -> {
                    // 3. RÉSZLETES ÉRTÉKELÉS ÉS ÁTISMÉTLENDŐ TÉMÁK
                    val res = examResult
                    if (res != null) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                // ÉRDEMJEGY KÁRTYA
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = when (res.schoolGrade) {
                                            5 -> Color(0xFFD4EDDA)
                                            4 -> Color(0xFFD1ECF1)
                                            3 -> Color(0xFFFFF3CD)
                                            else -> Color(0xFFF8D7DA)
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = when (res.schoolGrade) {
                                                5 -> "🏆"
                                                4 -> "🌟"
                                                3 -> "👍"
                                                else -> "📖"
                                            },
                                            fontSize = 44.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = res.gradeTitle,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = when (res.schoolGrade) {
                                                5 -> Color(0xFF155724)
                                                4 -> Color(0xFF0C5460)
                                                3 -> Color(0xFF856404)
                                                else -> Color(0xFF721C24)
                                            }
                                        )
                                        Text(
                                            text = "${res.correctCount} / ${res.totalQuestions} helyes válasz (${res.percentage}%)",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.DarkGray
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = res.praiseMessage,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFFFD700).copy(alpha = 0.3f)
                                        ) {
                                            Text(
                                                text = "+${res.earnedStars} Csillag jutalom a kitöltésért!",
                                                color = Color(0xFF8B6508),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (res.mistakes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "🔍 Átismétlendõ témák a biztos ötöshöz (${res.mistakes.size}):",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Koppints a gombra a kapcsolódó kártya átolvasásához!",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }

                                items(res.mistakes) { m ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = m.questionText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row {
                                                Text("❌ Te válaszod: ", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(m.wrongAnswerText, fontSize = 13.sp)
                                            }
                                            Row {
                                                Text("✅ Helyes válasz: ", color = Color(0xFF28A745), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(m.correctAnswerText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Magyarázat: ${m.explanation}",
                                                fontSize = 12.sp,
                                                color = Color.DarkGray
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            OutlinedButton(
                                                onClick = { onOpenCard(m.cardId) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Kártya átolvasása: ${m.cardTitle}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFD4EDDA))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("💯 Hibátlan dolgozat!", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF155724))
                                            Text("Egyetlen hibát sem vétettél, készen állsz a valóságos iskolai felmérõre!", textAlign = TextAlign.Center, fontSize = 14.sp)
                                        }
                                    }
                                }
                            }

                            item {
                                Button(
                                    onClick = { phase = ExamPhase.CONFIG },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Újabb próbateszt kitöltése", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
