package com.example.tudastar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.KaraokeTtsManager
import com.example.tudastar.ui.theme.color
import com.example.tudastar.ui.util.ReadingSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ennyi idő után számít egy kártya elolvasottnak (és ekkor jár érte a jutalom). */
private const val READ_THRESHOLD_MILLIS = 8_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(
    card: Card,
    repository: TudastarRepository,
    ttsManager: KaraokeTtsManager,
    onCardRead: suspend (Card) -> Reward,
    onStartQuiz: (Card) -> Unit,
    onBack: () -> Unit,
    onTeachPet: ((Card) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var isBookmarked by remember(card.id) { mutableStateOf(card.isBookmarked) }
    var noteText by remember(card.id) { mutableStateOf(card.userNote.orEmpty()) }
    var savedNote by remember(card.id) { mutableStateOf(card.userNote.orEmpty()) }
    val isTtsPlaying by ttsManager.isPlaying.collectAsState()
    val speakingIndex by ttsManager.currentSentenceIndex.collectAsState()

    val explanationSentences = remember(card.explanation) {
        card.explanation.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
    }

    DisposableEffect(Unit) {
        onDispose {
            ttsManager.stop()
        }
    }

    // Olvasottnak jelölés: ha a gyerek legalább néhány másodpercig a kártyán marad
    LaunchedEffect(card.id) {
        delay(READ_THRESHOLD_MILLIS)
        onCardRead(card).message()?.let {
            Toast.makeText(context, "📖 Elolvastad! $it", Toast.LENGTH_SHORT).show()
        }
    }

    val letterSpacing = ReadingSettings.letterSpacingSp.sp

    // Olvasáshoz sima felület (a választott mintás háttér itt nem látszik, hogy ne zavarja az olvasást)
    val backgroundColor = if (ReadingSettings.isWarmPaperMode) ReadingSettings.warmPaperBackground else MaterialTheme.colorScheme.surface
    val textColor = if (ReadingSettings.isWarmPaperMode) ReadingSettings.warmPaperText else MaterialTheme.colorScheme.onBackground

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(card.category.huName, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                isBookmarked = repository.toggleBookmark(card.id)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Mentés",
                            tint = if (isBookmarked) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // TÉMA- ÉS TANMENETCÍMKE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${card.category.icon} ${card.category.huName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(card.category.color)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                if (card.isCurriculum) {
                    Text(
                        text = "🎒 Tanmenet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "⏱️ ${card.readTime} perc olvasás",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }

            Text(
                text = card.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                fontSize = (22 * ReadingSettings.fontSizeMultiplier).sp
            )

            // TTS HANGVEZÉRLŐ SÁV
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (isTtsPlaying) {
                                    ttsManager.stop()
                                } else {
                                    ttsManager.readCardSentences(explanationSentences)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isTtsPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Felolvasás",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (isTtsPlaying) "Felolvasás folyamatban..." else "Mondatok felolvasása",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row {
                        IconButton(onClick = { ReadingSettings.updateWarmPaperMode(!ReadingSettings.isWarmPaperMode) }) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = "Szemkímélő mód",
                                tint = if (ReadingSettings.isWarmPaperMode) Color(0xFFD4AF37) else Color.Gray
                            )
                        }
                    }
                }
            }

            // ÖSSZEFOGLALÓ
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Text(
                    text = card.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    fontSize = (16 * ReadingSettings.fontSizeMultiplier).sp,
                    letterSpacing = letterSpacing,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // HÉTKÖZNAPI KAPCSOLÓDÁS
            if (card.everyday.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE8F4FD))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "👀 Nézz körül a világban!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0056B3)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = card.everyday,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1A202C),
                        fontSize = (15 * ReadingSettings.fontSizeMultiplier).sp
                    )
                }
            }

            // RÉSZLETES MAGYARÁZAT (KARAOKE MONDATKÖVETÉSSEL)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Részletes magyarázat:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(8.dp))

                explanationSentences.forEachIndexed { index, sentence ->
                    val isCurrent = isTtsPlaying && speakingIndex == index
                    Text(
                        text = sentence,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCurrent) Color(0xFF5B3A00) else textColor,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        fontSize = (16 * ReadingSettings.fontSizeMultiplier).sp,
                        lineHeight = (22 * ReadingSettings.lineSpacingMultiplier * ReadingSettings.fontSizeMultiplier).sp,
                        letterSpacing = letterSpacing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isCurrent) Color(0xFFFFF3CD) else Color.Transparent)
                            .padding(vertical = 3.dp, horizontal = if (isCurrent) 6.dp else 0.dp)
                    )
                }
            }

            // TUDTAD-E?
            if (card.didYouKnow.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFF8E1))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "💡 Tudtad-e?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB78103)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = card.didYouKnow,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF333333),
                        fontSize = (15 * ReadingSettings.fontSizeMultiplier).sp
                    )
                }
            }

            // FONTOS TUDNIVALÓK (TAKEAWAYS)
            if (card.takeaways.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Jegyezd meg:", fontWeight = FontWeight.Bold, color = textColor)
                    Spacer(modifier = Modifier.height(6.dp))
                    card.takeaways.forEach { takeaway ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text("• ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = takeaway,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor,
                                fontSize = (15 * ReadingSettings.fontSizeMultiplier).sp
                            )
                        }
                    }
                }
            }

            // SAJÁT JEGYZET
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("✏️ Saját jegyzetem:", fontWeight = FontWeight.Bold, color = textColor)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Mit szeretnél megjegyezni ebből a kártyából?") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )
                if (noteText != savedNote) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                repository.saveNote(card.id, noteText)
                                savedNote = noteText
                                Toast.makeText(context, "Jegyzet elmentve", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Jegyzet mentése")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // KVÍZ INDÍTÁSA GOMB
            if (card.quiz.isNotEmpty()) {
                Button(
                    onClick = { onStartQuiz(card) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Quiz, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tudáspróba indítása (${card.quiz.size} kérdés)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (onTeachPet != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onTeachPet(card) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("🐾 Tanítsd meg a pajtásodnak!", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
