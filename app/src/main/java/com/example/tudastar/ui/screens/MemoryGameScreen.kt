package com.example.tudastar.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Közös játékfejléc: cím, jobb oldalon pontszám/állás, vissza gomb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTopBar(title: String, trailing: String?, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
            }
        },
        actions = {
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 16.dp))
            }
        }
    )
}

private data class MemoryTile(val pairIndex: Int, val text: String)

private const val MEMORY_PAIRS = 6

/** Fogalompárosító memória: 6 pár (12 lap), a párok a tananyag memory_pairs táblájából jönnek. */
@Composable
fun MemoryGameScreen(
    loadPairs: suspend (Category?) -> List<MemoryPair>,
    onFinished: suspend (stars: Int) -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf<Category?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var tiles by remember { mutableStateOf<List<MemoryTile>>(emptyList()) }
    val matched = remember { mutableStateListOf<Int>() }
    val faceUp = remember { mutableStateListOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    var isChecking by remember { mutableStateOf(false) }

    LaunchedEffect(category, round) {
        val pairs = loadPairs(category).shuffled().take(MEMORY_PAIRS)
        tiles = pairs.flatMapIndexed { i, p -> listOf(MemoryTile(i, p.a), MemoryTile(i, p.b)) }.shuffled()
        matched.clear()
        faceUp.clear()
        moves = 0
        reward = null
    }

    val finished = tiles.isNotEmpty() && matched.size == tiles.size

    fun onTileClick(index: Int) {
        if (isChecking || index in faceUp || index in matched || finished) return
        faceUp += index
        SoundManager.playClick()
        if (faceUp.size == 2) {
            moves++
            val (first, second) = faceUp.toList()
            if (tiles[first].pairIndex == tiles[second].pairIndex) {
                matched += listOf(first, second)
                faceUp.clear()
                SoundManager.playSuccess()
                if (matched.size == tiles.size) {
                    SoundManager.playFanfare()
                    // Kevés lépés = több csillag (6 lépés a tökéletes játék)
                    val stars = (12 - (moves - MEMORY_PAIRS)).coerceIn(3, 10)
                    scope.launch { reward = onFinished(stars) }
                }
            } else {
                isChecking = true
                scope.launch {
                    delay(900)
                    faceUp.clear()
                    isChecking = false
                }
            }
        }
    }

    Scaffold(topBar = { GameTopBar("🧠 Memória", "$moves lépés", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text("Találd meg az összetartozó párokat!", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = category == null, onClick = { category = null }, label = { Text("🌟 Vegyes") })
                Category.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text("${cat.icon} ${cat.huName}") })
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (finished) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎉 Mind megvan, $moves lépésből!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    reward?.message()?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        RewardBadge(it)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { round++ }, shape = RoundedCornerShape(14.dp)) { Text("Új játék") }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(tiles) { index, tile ->
                    val isMatched = index in matched
                    val isOpen = isMatched || index in faceUp
                    val scale by animateFloatAsState(if (isOpen) 1f else 0.96f, label = "tile")
                    Card(
                        modifier = Modifier
                            .aspectRatio(0.9f)
                            .scale(scale)
                            .semantics { contentDescription = if (isOpen) tile.text else "Lefordított kártya" }
                            .clickable { onTileClick(index) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isMatched -> Color(0xFFD4EDDA)
                                isOpen -> Color(0xFFFFF3CD)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (isOpen) OnLightContainer else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isOpen) tile.text else "?",
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isOpen) 14.sp else 28.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
