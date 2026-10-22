package com.example.tudastar.ui.screens

import com.example.tudastar.ui.theme.OnLightContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.games.TimelineEvent
import com.example.tudastar.logic.games.TimelineGameData
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineGameScreen(
    onWin: suspend () -> String?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var rewardMessage by remember { mutableStateOf<String?>(null) }
    var events by remember { mutableStateOf(TimelineGameData.getNewRound(4)) }
    var isChecked by remember { mutableStateOf(false) }
    var isWon by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    fun checkOrder() {
        val correct = TimelineGameData.isCorrectOrder(events)
        isChecked = true
        isWon = correct
        if (correct) {
            score += 50
            scope.launch { rewardMessage = onWin() }
            SoundManager.playFanfare()
        } else {
            SoundManager.playError()
        }
    }

    fun restart() {
        events = TimelineGameData.getNewRound(4)
        isChecked = false
        isWon = false
        rewardMessage = null
        SoundManager.playClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("⏳ Idővonal Rendezés", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                },
                actions = {
                    Text(
                        text = "⭐ $score pont",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Rendezd az eseményeket a legrégebbitől a legújabbig!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(events) { index, event ->
                    TimelineEventCard(
                        event = event,
                        index = index,
                        totalCount = events.size,
                        isChecked = isChecked,
                        isWon = isWon,
                        onMoveUp = {
                            val list = events.toMutableList()
                            val temp = list[index]
                            list[index] = list[index - 1]
                            list[index - 1] = temp
                            events = list
                            SoundManager.playClick()
                        },
                        onMoveDown = {
                            val list = events.toMutableList()
                            val temp = list[index]
                            list[index] = list[index + 1]
                            list[index + 1] = temp
                            events = list
                            SoundManager.playClick()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            rewardMessage?.let {
                Text(it, color = Color(0xFF8B6508), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (!isChecked) {
                Button(
                    onClick = { checkOrder() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sorrend ellenőrzése", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { restart() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWon) Color(0xFF28A745) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isWon) "Ügyes vagy! Következő kör" else "Próbáld újra más kártyákkal!", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TimelineEventCard(
    event: TimelineEvent,
    index: Int,
    totalCount: Int,
    isChecked: Boolean,
    isWon: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isChecked && isWon) Color(0xFFD4EDDA) else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (isChecked && isWon) OnLightContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}.",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = event.description,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 2
                )
                if (isChecked) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Évszám: ${event.yearDisplay}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isWon) Color(0xFF155724) else MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!isChecked) {
                Column {
                    if (index > 0) {
                        IconButton(
                            onClick = onMoveUp,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Fel")
                        }
                    }
                    if (index < totalCount - 1) {
                        IconButton(
                            onClick = onMoveDown,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Le")
                        }
                    }
                }
            }
        }
    }
}
