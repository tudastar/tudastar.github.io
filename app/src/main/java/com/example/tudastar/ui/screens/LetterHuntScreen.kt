package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.logic.games.LetterHuntRound
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

private const val LETTER_HUNT_WORDS = 5

/** Betűvadász: a szó betűit kell kitalálni a meghatározás alapján, minden rossz tipp kipukkaszt egy lufit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LetterHuntScreen(
    loadWords: suspend () -> List<ScrambleWord>,
    onFinished: suspend (stars: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableIntStateOf(0) }
    var words by remember { mutableStateOf<List<ScrambleWord>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var round by remember { mutableStateOf<LetterHuntRound?>(null) }
    var tick by remember { mutableIntStateOf(0) } // a LetterHuntRound nem Compose-állapot, ez frissíti a felületet
    var totalStars by remember { mutableIntStateOf(0) }
    var solved by remember { mutableIntStateOf(0) }
    var reward by remember { mutableStateOf<Reward?>(null) }

    LaunchedEffect(game) {
        words = loadWords().filter { it.lang == "hu" }.shuffled().take(LETTER_HUNT_WORDS)
        index = 0
        totalStars = 0
        solved = 0
        reward = null
        round = words.firstOrNull()?.let { LetterHuntRound(it.word) }
    }

    val finished = words.isNotEmpty() && index >= words.size
    val r = round

    fun nextWord() {
        index++
        if (index < words.size) {
            round = LetterHuntRound(words[index].word)
        } else {
            SoundManager.playFanfare()
            scope.launch { reward = onFinished(totalStars) }
        }
    }

    Scaffold(topBar = { GameTopBar("🎈 Betűvadász", "${minOf(index + 1, LETTER_HUNT_WORDS)}/$LETTER_HUNT_WORDS", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // A tick olvasása miatt rajzolódik újra a felület minden tipp után
            if (tick < 0) return@Column
            if (finished) {
                Spacer(modifier = Modifier.height(40.dp))
                Text("🎉", fontSize = 64.sp)
                Text("$solved / ${words.size} szót találtál ki!", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                reward?.message()?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    RewardBadge(it)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { game++ }, shape = RoundedCornerShape(14.dp)) { Text("Új játék") }
                return@Column
            }
            if (r == null) {
                CircularProgressIndicator()
                return@Column
            }
            val word = words[index]

            // Lufik: ennyi rossz tipp fér még bele
            Text(
                text = "🎈".repeat(r.livesLeft) + "💥".repeat(r.maxLives - r.livesLeft),
                fontSize = 28.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("💡 ${word.hint}", modifier = Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = if (r.isLost) r.word.toList().joinToString(" ") else r.masked(),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                color = if (r.isLost) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            when {
                r.isWon -> Text("✅ Kitaláltad! +${r.stars()} ⭐", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                r.isLost -> Text("Kipukkadt az összes lufi. A szó: ${r.word}", fontWeight = FontWeight.Bold)
                else -> Spacer(modifier = Modifier.height(20.dp))
            }

            Spacer(modifier = Modifier.weight(1f))

            if (r.isOver) {
                Button(onClick = { nextWord() }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) {
                    Text(if (index < words.size - 1) "Következő szó ▶" else "Eredmény 🏁", fontWeight = FontWeight.Bold)
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LetterHuntRound.HUNGARIAN_KEYBOARD.forEach { letter ->
                        val used = letter in r.guessedLetters
                        FilledTonalButton(
                            onClick = {
                                val hit = r.guess(letter)
                                tick++
                                if (hit) SoundManager.playClick() else SoundManager.playError()
                                if (r.isWon) {
                                    solved++
                                    totalStars += r.stars()
                                    SoundManager.playSuccess()
                                }
                            },
                            enabled = !used,
                            contentPadding = PaddingValues(0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(width = 42.dp, height = 46.dp)
                        ) {
                            Text(letter.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
