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
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.logic.games.HungarianLetters
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

private const val SCRAMBLE_ROUNDS = 5

private data class Tile(val id: Int, val letter: String)

/** Magyar szókirakó: 5 szó, a kettős betűk (CS, GY, SZ, ZS, DZS...) egy lapkán vannak. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScrambleGameScreen(
    loadWords: suspend () -> List<ScrambleWord>,
    onFinished: suspend (stars: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableIntStateOf(0) }
    var words by remember { mutableStateOf<List<ScrambleWord>>(emptyList()) }
    var round by remember { mutableIntStateOf(0) }
    var pool by remember { mutableStateOf<List<Tile>>(emptyList()) }
    val answer = remember { mutableStateListOf<Tile>() }
    var correctCount by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<Boolean?>(null) }
    var hintUsed by remember { mutableStateOf(false) }
    var reward by remember { mutableStateOf<Reward?>(null) }

    val word = words.getOrNull(round)
    val finished = words.isNotEmpty() && round >= words.size

    LaunchedEffect(game) {
        words = loadWords().shuffled().take(SCRAMBLE_ROUNDS)
        round = 0
        correctCount = 0
        reward = null
    }

    LaunchedEffect(word) {
        if (word != null) {
            val letters = HungarianLetters.split(word.word, word.lang)
            pool = HungarianLetters.scrambled(letters).mapIndexed { i, l -> Tile(i, l) }
            answer.clear()
            feedback = null
            hintUsed = false
        }
    }

    fun check() {
        val w = word ?: return
        val ok = answer.joinToString("") { it.letter } == w.word.uppercase()
        feedback = ok
        if (ok) {
            correctCount++
            SoundManager.playSuccess()
        } else {
            SoundManager.playError()
        }
    }

    fun next() {
        round++
        if (round >= words.size) {
            SoundManager.playFanfare()
            scope.launch { reward = onFinished(correctCount * 2) }
        }
    }

    Scaffold(topBar = { GameTopBar("🔤 Szókirakó", "${minOf(round + 1, SCRAMBLE_ROUNDS)}/$SCRAMBLE_ROUNDS", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (finished) {
                Spacer(modifier = Modifier.height(40.dp))
                Text("🏁", fontSize = 64.sp)
                Text("$correctCount / ${words.size} szót raktál ki helyesen!", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                reward?.message()?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    RewardBadge(it)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Új játék") }
                return@Column
            }
            if (word == null) {
                CircularProgressIndicator()
                return@Column
            }

            Text("Rakd ki a szót a betűkből!", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "💡 ${word.hint}" + if (hintUsed) "\nAz első betű: ${HungarianLetters.split(word.word, word.lang).first()}" else "",
                    modifier = Modifier.padding(14.dp),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // A kirakott szó (koppintásra visszakerül a betű)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) {
                answer.forEach { tile ->
                    LetterTile(tile.letter, highlighted = true, enabled = feedback == null) {
                        answer.remove(tile)
                        pool = pool + tile
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // A választható betűk
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                pool.forEach { tile ->
                    LetterTile(tile.letter, highlighted = false, enabled = feedback == null) {
                        pool = pool - tile
                        answer += tile
                        SoundManager.playClick()
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            when (feedback) {
                true -> Text("✅ Ügyes! A szó: ${word.word}", fontWeight = FontWeight.Bold, color = Color(0xFF28A745))
                false -> Text("❌ Nem ez az. A helyes szó: ${word.word}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                null -> {}
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (feedback == null) {
                    OutlinedButton(onClick = { hintUsed = true }, enabled = !hintUsed, modifier = Modifier.weight(1f)) { Text("Segítség") }
                    Button(onClick = { check() }, enabled = pool.isEmpty(), modifier = Modifier.weight(1f)) { Text("Ellenőrzés") }
                } else {
                    Button(onClick = { next() }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (round < words.size - 1) "Következő szó ▶" else "Eredmény 🏁")
                    }
                }
            }
        }
    }
}

@Composable
private fun LetterTile(letter: String, highlighted: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) Color(0xFFFFE9A8) else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (highlighted) OnLightContainer else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 52.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(letter, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
