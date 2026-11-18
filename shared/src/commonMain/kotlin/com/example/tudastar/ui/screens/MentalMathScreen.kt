package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.games.MathTask
import com.example.tudastar.logic.games.MentalMathGenerator
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

private const val MATH_TASKS = 10

/** Fejszámoló Mester: 10 feladat saját számbillentyűzettel (nem kell a rendszerbillentyűzet). */
@Composable
fun MentalMathScreen(
    onFinished: suspend (stars: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableIntStateOf(0) }
    val tasks = remember(game) { MentalMathGenerator.generate(MATH_TASKS) }
    var index by remember(game) { mutableIntStateOf(0) }
    var input by remember(game) { mutableStateOf("") }
    var correctCount by remember(game) { mutableIntStateOf(0) }
    var feedback by remember(game) { mutableStateOf<Boolean?>(null) }
    var reward by remember(game) { mutableStateOf<Reward?>(null) }
    val wrongTasks = remember(game) { mutableStateListOf<MathTask>() }

    val finished = index >= tasks.size
    val task = tasks.getOrNull(index)

    fun check() {
        val t = task ?: return
        val ok = input.toIntOrNull() == t.answer
        feedback = ok
        if (ok) {
            correctCount++
            SoundManager.playSuccess()
        } else {
            wrongTasks += t
            SoundManager.playError()
        }
    }

    fun next() {
        index++
        input = ""
        feedback = null
        if (index >= tasks.size) {
            SoundManager.playFanfare()
            scope.launch { reward = onFinished(correctCount) }
        }
    }

    Scaffold(topBar = { GameTopBar("🔢 Fejszámoló Mester", "${minOf(index + 1, MATH_TASKS)}/$MATH_TASKS", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (finished || task == null) {
                Spacer(modifier = Modifier.height(32.dp))
                Text(if (correctCount == MATH_TASKS) "🏆" else "🧮", fontSize = 64.sp)
                Text("$correctCount / $MATH_TASKS helyes", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
                reward?.message()?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    RewardBadge(it)
                }
                if (wrongTasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Ezeket érdemes még gyakorolni:", fontWeight = FontWeight.Bold)
                    wrongTasks.forEach { t ->
                        Text(if ("?" in t.text) t.text.replace("?", t.answer.toString()) else "${t.text} → ${t.answer}", fontSize = 15.sp)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Új feladatsor") }
                return@Column
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(task.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.widthIn(min = 180.dp)
            ) {
                Text(
                    text = input.ifEmpty { " " } + if (task.unit.isNotEmpty()) " ${task.unit}" else "",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            when (feedback) {
                true -> Text("✅ Helyes!", color = Color(0xFF28A745), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                false -> Text("❌ A helyes válasz: ${task.answer}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                null -> Spacer(modifier = Modifier.height(24.dp))
            }

            Spacer(modifier = Modifier.weight(1f))

            if (feedback == null) {
                NumberPad(
                    onDigit = { if (input.length < 6) input += it },
                    onDelete = { input = input.dropLast(1) },
                    onSubmit = { check() },
                    submitEnabled = input.isNotEmpty()
                )
            } else {
                Button(onClick = { next() }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) {
                    Text(if (index < MATH_TASKS - 1) "Következő ▶" else "Eredmény 🏁", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun NumberPad(onDigit: (String) -> Unit, onDelete: () -> Unit, onSubmit: () -> Unit, submitEnabled: Boolean) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "OK"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = 420.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isOk = key == "OK"
                    Button(
                        onClick = {
                            when (key) {
                                "⌫" -> onDelete()
                                "OK" -> onSubmit()
                                else -> onDigit(key)
                            }
                        },
                        enabled = !isOk || submitEnabled,
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = if (isOk) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()
                    ) {
                        Text(if (key == "⌫") "⌫ Töröl" else key, fontSize = if (key.length == 1) 22.sp else 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
