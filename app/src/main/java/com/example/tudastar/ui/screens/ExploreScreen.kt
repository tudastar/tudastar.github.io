package com.example.tudastar.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.logic.progress.DailyQuestRules
import com.example.tudastar.logic.progress.DailyQuestState
import com.example.tudastar.ui.viewmodel.ExploreViewModel

@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    quest: DailyQuestState,
    onCardClick: (Card) -> Unit,
    onOpenBookmarks: () -> Unit
) {
    val listState = rememberLazyListState()
    val cards = viewModel.cards

    // Visszatéréskor frissítjük, hogy az olvasott/mentett jelölések naprakészek legyenek
    LaunchedEffect(Unit) { viewModel.reload() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            // KERESŐMEZŐ (ékezetfüggetlen keresés)
            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text("Keresés (pl. delfin, Mátyás, bolygók)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (viewModel.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Keresés törlése")
                        }
                    }
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onOpenBookmarks) {
                Icon(
                    Icons.Default.Bookmarks,
                    contentDescription = "Mentett kártyáim",
                    tint = Color(0xFFD4AF37)
                )
            }
        }

        if (viewModel.searchQuery.isBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            DailyQuestCard(quest)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // KATEGÓRIA VÁLASZTÓ CHIP-EK (Horizontális gördítés)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = viewModel.onlyCurriculum,
                onClick = viewModel::toggleCurriculum,
                label = { Text("🎒 4. osztályos tanmenet") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFFFD700).copy(alpha = 0.35f),
                    selectedLabelColor = Color(0xFF8B6508)
                )
            )
            FilterChip(
                selected = viewModel.selectedCategory == null,
                onClick = { viewModel.updateCategory(null) },
                label = { Text("🌟 Mind") }
            )
            Category.entries.forEach { cat ->
                FilterChip(
                    selected = viewModel.selectedCategory == cat,
                    onClick = { viewModel.updateCategory(if (viewModel.selectedCategory == cat) null else cat) },
                    label = { Text("${cat.icon} ${cat.huName}") }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // EREDMÉNYEK SZÁMA
        Text(
            text = if (viewModel.searchQuery.isNotBlank()) {
                "Keresési találatok: ${cards.size} db kártya"
            } else {
                "${viewModel.selectedCategory?.huName ?: "Minden kártya"} (${cards.size} db)"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (viewModel.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (cards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Nincs találat a megadott feltételekre.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cards, key = { it.id }) { card ->
                    CardListItem(card = card, onClick = { onCardClick(card) })
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun CardListItem(card: Card, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(card.category.icon, fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = card.category.huName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (card.isCurriculum) "🎒 4. o. tanmenet" else card.natGradeTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = card.summary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⏱️ ${card.readTime} perc • ❓ ${card.quiz.size} kérdés",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                Row {
                    if (card.isRead) {
                        Text("✔ Olvasva", fontSize = 11.sp, color = Color(0xFF28A745), fontWeight = FontWeight.Bold)
                    }
                    if (card.isBookmarked) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("⭐ Mentve", fontSize = 11.sp, color = Color(0xFFD4AF37), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** A napi küldetés állása: 2 kártya, 1 kvíz, 1 játék. */
@Composable
private fun DailyQuestCard(quest: DailyQuestState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (quest.isComplete) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (quest.isComplete) "🏅 Mai küldetés teljesítve!" else "🎯 Mai küldetés",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (quest.streakDays > 0) {
                    Text("🔥 ${quest.streakDays} napos sorozat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuestItem("📖", "${minOf(quest.cardsRead, DailyQuestRules.CARDS_GOAL)}/${DailyQuestRules.CARDS_GOAL} kártya", quest.cardsGoalDone)
                QuestItem("🎯", "1 kvíz", quest.quizGoalDone)
                QuestItem("🎮", "1 játék", quest.gameGoalDone)
            }
            if (!quest.isComplete) {
                Text(
                    "Teljesítsd mindhármat: +${DailyQuestRules.BONUS_STARS} ⭐ bónusz!",
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun QuestItem(icon: String, label: String, done: Boolean) {
    Text(
        text = "${if (done) "✅" else icon} $label",
        fontSize = 13.sp,
        fontWeight = if (done) FontWeight.Bold else FontWeight.Normal
    )
}
