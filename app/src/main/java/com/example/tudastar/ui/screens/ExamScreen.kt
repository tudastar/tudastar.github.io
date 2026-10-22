package com.example.tudastar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.withShuffledOptions
import com.example.tudastar.data.repository.SearchRepository
import com.example.tudastar.logic.exam.*
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ExamPhase {
    CONFIG,
    RUNNING,
    RESULT
}

/**
 * A próbadolgozat állapota. A TudastarApp szintjén él, így nem vész el,
 * amikor a gyerek az eredménylapról megnyit egy kártyát, majd visszalép.
 */
class ExamSession {
    var phase by mutableStateOf(ExamPhase.CONFIG)
    var selectedCategory by mutableStateOf<Category?>(Category.NATURE_SCIENCE)
    var questionCount by mutableIntStateOf(10)

    var questions by mutableStateOf<List<ExamQuestionItem>>(emptyList())
    var currentIndex by mutableIntStateOf(0)
    var selectedOption by mutableStateOf<Int?>(null)
    var elapsedSeconds by mutableIntStateOf(0)

    var result by mutableStateOf<ExamResult?>(null)
    var reward by mutableStateOf<Reward?>(null)
    var examCategory by mutableStateOf<Category?>(null)

    fun reset() {
        phase = ExamPhase.CONFIG
        questions = emptyList()
        currentIndex = 0
        selectedOption = null
        elapsedSeconds = 0
        result = null
        reward = null
    }
}

/** A 4. osztályos próbadolgozat tantárgyai (null = vegyes). */
private val EXAM_SUBJECTS = listOf(Category.NATURE_SCIENCE, Category.MATH_LOGIC, Category.HUNGARIAN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    session: ExamSession,
    repository: SearchRepository,
    onExamFinished: suspend (category: Category?, items: List<ExamQuestionItem>, result: ExamResult, durationSec: Int) -> Reward,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showQuitDialog by remember { mutableStateOf(false) }
    var configMessage by remember { mutableStateOf<String?>(null) }

    // Időmérő (csak kitöltés közben fut)
    LaunchedEffect(session.phase) {
        while (session.phase == ExamPhase.RUNNING) {
            delay(1000)
            session.elapsedSeconds += 1
        }
    }

    // Kitöltés közben a vissza gomb nem dobja el véletlenül a dolgozatot
    BackHandler(enabled = session.phase == ExamPhase.RUNNING) {
        showQuitDialog = true
    }

    fun startExam() {
        scope.launch {
            val category = session.selectedCategory
            val subjects = if (category != null) listOf(category) else EXAM_SUBJECTS
            val cards = subjects.flatMap { repository.getCards(it, curriculumOnly = true) }

            val items = cards.flatMap { card ->
                card.quiz.map { q ->
                    ExamQuestionItem(
                        cardId = card.id,
                        cardTitle = card.title,
                        category = card.category,
                        question = q.withShuffledOptions()
                    )
                }
            }

            if (items.isEmpty()) {
                configMessage = "Ehhez a tantárgyhoz még nincs elérhető tanmenetkártya."
                return@launch
            }
            configMessage = null
            session.questions = items.shuffled().take(session.questionCount)
            session.examCategory = category
            session.currentIndex = 0
            session.selectedOption = null
            session.elapsedSeconds = 0
            session.result = null
            session.reward = null
            session.phase = ExamPhase.RUNNING
            SoundManager.playClick()
        }
    }

    fun submitAnswer() {
        val selected = session.selectedOption ?: return
        session.questions[session.currentIndex].selectedAnswer = selected

        if (session.currentIndex < session.questions.size - 1) {
            session.currentIndex += 1
            session.selectedOption = null
            SoundManager.playClick()
        } else {
            // Dolgozat vége, kiértékelés, mentés és jutalom
            val result = ExamEvaluator.evaluate(session.questions)
            session.result = result
            session.phase = ExamPhase.RESULT
            if (result.schoolGrade >= 4) SoundManager.playFanfare() else SoundManager.playSuccess()
            val items = session.questions
            val category = session.examCategory
            val duration = session.elapsedSeconds
            scope.launch {
                session.reward = onExamFinished(category, items, result, duration)
            }
        }
    }

    if (showQuitDialog) {
        AlertDialog(
            onDismissRequest = { showQuitDialog = false },
            title = { Text("Abbahagyod a dolgozatot?", fontWeight = FontWeight.Bold) },
            text = { Text("Ha most kilépsz, a megkezdett próbateszt elvész, és nem kapsz érte csillagot.") },
            confirmButton = {
                TextButton(onClick = {
                    showQuitDialog = false
                    session.reset()
                }) { Text("Kilépek") }
            },
            dismissButton = {
                Button(onClick = { showQuitDialog = false }) { Text("Folytatom") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📝 Dolgozat Próbateszt", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (session.phase == ExamPhase.RUNNING) showQuitDialog = true else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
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
            when (session.phase) {
                ExamPhase.CONFIG -> ExamConfigContent(
                    session = session,
                    message = configMessage,
                    onStart = { startExam() }
                )

                ExamPhase.RUNNING -> ExamRunningContent(
                    session = session,
                    onSubmit = { submitAnswer() }
                )

                ExamPhase.RESULT -> {
                    val res = session.result
                    if (res != null) {
                        ExamResultContent(
                            res = res,
                            reward = session.reward,
                            onOpenCard = onOpenCard,
                            onRestart = { session.reset() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamConfigContent(
    session: ExamSession,
    message: String?,
    onStart: () -> Unit
) {
    // 1. DOLGOZAT BEÁLLÍTÁSA
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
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
                        .clickable { session.selectedCategory = cat },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (session.selectedCategory == cat) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = session.selectedCategory == cat,
                            onClick = { session.selectedCategory = cat }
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
                    selected = session.questionCount == 10,
                    onClick = { session.questionCount = 10 },
                    label = { Text("10 kérdés (Gyors)") }
                )
                FilterChip(
                    selected = session.questionCount == 15,
                    onClick = { session.questionCount = 15 },
                    label = { Text("15 kérdés (Témazáró)") }
                )
            }

            if (message != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(message, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onStart,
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

@Composable
private fun ExamRunningContent(
    session: ExamSession,
    onSubmit: () -> Unit
) {
    // 2. DOLGOZAT KITÖLTÉSE
    val currentQ = session.questions.getOrNull(session.currentIndex) ?: return
    val elapsed = session.elapsedSeconds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Fejléc: Idő és kérdésszám
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${session.currentIndex + 1} / ${session.questions.size}. kérdés",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp
                )
                Text(
                    text = "⏱️ ${elapsed / 60}:${(elapsed % 60).toString().padStart(2, '0')}",
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (session.currentIndex + 1).toFloat() / session.questions.size },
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
                AnswerOptionCard(
                    letter = ('A' + idx).toString(),
                    text = opt,
                    isSelected = session.selectedOption == idx,
                    onClick = { session.selectedOption = idx }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onSubmit,
            enabled = session.selectedOption != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = if (session.currentIndex < session.questions.size - 1) "Következő kérdés ▶" else "Dolgozat leadása és Értékelés 🏁",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Betűjeles válaszkártya, a próbadolgozat és a kártyakvíz közösen használja. */
@Composable
fun AnswerOptionCard(
    letter: String,
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    containerColor: Color? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
                ?: if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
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
                    .background(if (isSelected && containerColor == null) Color.White else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected && containerColor == null) MaterialTheme.colorScheme.primary else Color.White,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected && containerColor == null) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ExamResultContent(
    res: ExamResult,
    reward: Reward?,
    onOpenCard: (String) -> Unit,
    onRestart: () -> Unit
) {
    // 3. RÉSZLETES ÉRTÉKELÉS ÉS ÁTISMÉTLENDŐ TÉMÁK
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
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1A202C)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFD700).copy(alpha = 0.3f)
                    ) {
                        Text(
                            text = reward?.message() ?: "+${res.earnedStars} ⭐ jutalom a kitöltésért!",
                            color = Color(0xFF8B6508),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (res.mistakes.isNotEmpty()) {
            item {
                Text(
                    text = "🔍 Átismétlendő témák a biztos ötöshöz (${res.mistakes.size}):",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Koppints a gombra a kapcsolódó kártya átolvasásához! Utána ide térsz vissza.",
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenCard(m.cardId) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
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
                        Text(
                            "Egyetlen hibát sem vétettél, készen állsz a valóságos iskolai felmérőre!",
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp,
                            color = Color(0xFF1A202C)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onRestart,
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
