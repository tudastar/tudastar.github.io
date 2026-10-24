package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.tudastar.logic.games.TimesRace
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Szorzótábla-verseny a pajtás ellen: aki előbb ér célba (15 helyes válasz), az nyer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimesRaceScreen(
    petIcon: String,
    petName: String,
    onFinished: suspend (won: Boolean, correct: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var level by remember { mutableStateOf<TimesRace.Level?>(null) }
    var game by remember { mutableIntStateOf(0) }
    var task by remember(game) { mutableStateOf(TimesRace.task()) }
    var input by remember(game) { mutableStateOf("") }
    var mine by remember(game) { mutableIntStateOf(0) }
    var pets by remember(game) { mutableIntStateOf(0) }
    var wrongFlash by remember(game) { mutableStateOf(false) }
    var winner by remember(game) { mutableStateOf<Boolean?>(null) }
    var reward by remember(game) { mutableStateOf<Reward?>(null) }

    fun finish(childWon: Boolean) {
        if (winner != null) return
        winner = childWon
        if (childWon) SoundManager.playFanfare() else SoundManager.playError()
        scope.launch { reward = onFinished(childWon, mine) }
    }

    // A pajtás a választott tempóban "számol"
    LaunchedEffect(game, level) {
        val l = level ?: return@LaunchedEffect
        while (winner == null) {
            delay(TimesRace.petDelayMillis(l))
            if (winner != null) break
            if (TimesRace.petAnswersRight(l)) pets++
            if (pets >= TimesRace.GOAL) finish(false)
        }
    }

    Scaffold(topBar = { GameTopBar("🏁 Szorzótábla-verseny", null, onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val l = level
            if (l == null) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(petIcon, fontSize = 72.sp)
                Text("$petName kihív egy versenyre!", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, textAlign = TextAlign.Center)
                Text("Aki előbb old meg ${TimesRace.GOAL} szorzást, az nyer. Milyen gyors legyen $petName?", textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(20.dp))
                TimesRace.Level.entries.forEach { lv ->
                    Button(onClick = { level = lv; game++ }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(14.dp)) {
                        Text("${lv.icon} ${lv.label}", fontWeight = FontWeight.Bold)
                    }
                }
                return@Column
            }

            RaceLane("🧒 Te", mine, MaterialTheme.colorScheme.primary)
            RaceLane("$petIcon $petName", pets, MaterialTheme.colorScheme.tertiary)
            Spacer(modifier = Modifier.height(12.dp))

            val w = winner
            if (w != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(if (w) "🏆" else petIcon, fontSize = 64.sp)
                Text(if (w) "Gyorsabb voltál, győztél!" else "$petName most gyorsabb volt. Visszavágó?", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, textAlign = TextAlign.Center)
                reward?.message()?.let { Spacer(modifier = Modifier.height(8.dp)); RewardBadge(it) }
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Visszavágó") }
                TextButton(onClick = { level = null }) { Text("Másik tempó") }
                return@Column
            }

            Text(task.text, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (wrongFlash) Color(0xFFF8D7DA) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.widthIn(min = 160.dp).padding(vertical = 8.dp)
            ) {
                Text(input.ifEmpty { " " }, fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            LaunchedEffect(wrongFlash) { if (wrongFlash) { delay(350); wrongFlash = false } }
            Spacer(modifier = Modifier.weight(1f))
            NumberPad(
                onDigit = { if (input.length < 3) input += it },
                onDelete = { input = input.dropLast(1) },
                onSubmit = {
                    if (input.toIntOrNull() == task.answer) {
                        mine++
                        SoundManager.playClick()
                        if (mine >= TimesRace.GOAL) finish(true) else task = TimesRace.task(previous = task)
                    } else {
                        wrongFlash = true
                        SoundManager.playError()
                    }
                    input = ""
                },
                submitEnabled = input.isNotEmpty()
            )
        }
    }
}

@Composable
private fun RaceLane(label: String, progress: Int, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row {
            Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("$progress / ${TimesRace.GOAL} 🏁", fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { progress / TimesRace.GOAL.toFloat() },
            color = color,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))
        )
    }
}
