package com.example.tudastar.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.logic.companion.PetCharacters
import com.example.tudastar.logic.companion.PetData
import com.example.tudastar.logic.progress.DailyQuestRules
import com.example.tudastar.logic.progress.DailyQuestState
import com.example.tudastar.ui.components.TopicChipFlow
import com.example.tudastar.ui.components.UnlockTopicDialog
import com.example.tudastar.ui.viewmodel.ExploreViewModel

/**
 * Felfedezés: fent rögzítve csak a keresősor (mentett kártyák és profil gombbal),
 * alatta együtt görgethető a napi küldetés, a témagombok és a kártyák listája.
 */
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    quest: DailyQuestState,
    pet: PetData,
    allTopicsFree: Boolean,
    onUnlockTopic: (Category) -> Boolean,
    onCardClick: (Card) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val cards = viewModel.cards
    var unlockTarget by remember { mutableStateOf<Category?>(null) }

    // Visszatéréskor és feloldás után frissítjük a listát (olvasott/mentett jelölések, új témák)
    LaunchedEffect(pet.unlockedTopics, allTopicsFree) { viewModel.reload() }

    unlockTarget?.let { cat ->
        UnlockTopicDialog(
            category = cat,
            stars = pet.stars,
            onConfirm = {
                unlockTarget = null
                if (onUnlockTopic(cat)) {
                    Toast.makeText(context, "🔓 ${cat.huName} feloldva!", Toast.LENGTH_SHORT).show()
                    viewModel.updateCategory(cat)
                }
            },
            onDismiss = { unlockTarget = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // RÖGZÍTETT KERESŐSOR
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text("Keresés...", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (viewModel.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Keresés törlése")
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(onClick = onOpenBookmarks) {
                Icon(Icons.Default.Bookmarks, contentDescription = "Mentett kártyáim", tint = MaterialTheme.colorScheme.tertiary)
            }
            ProfilePill(pet = pet, onClick = onOpenProfile)
        }

        // GÖRGETHETŐ RÉSZ
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (viewModel.searchQuery.isBlank()) {
                item(key = "quest") { DailyQuestCard(quest) }
            }
            item(key = "topics") {
                TopicChipFlow(
                    selected = viewModel.selectedCategory,
                    onSelect = viewModel::updateCategory,
                    isUnlocked = viewModel::isUnlocked,
                    onLockedClick = { unlockTarget = it },
                    curriculumSelected = viewModel.onlyCurriculum,
                    onToggleCurriculum = viewModel::toggleCurriculum
                )
            }
            item(key = "count") {
                Text(
                    text = if (viewModel.searchQuery.isNotBlank()) {
                        "Keresési találatok: ${cards.size} db kártya"
                    } else {
                        "${viewModel.selectedCategory?.huName ?: "Minden feloldott téma"} (${cards.size} db)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            when {
                viewModel.isLoading -> item(key = "loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                cards.isEmpty() -> item(key = "empty") {
                    Text(
                        text = "Nincs találat a megadott feltételekre.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
                else -> items(cards, key = { it.id }) { card ->
                    val locked = !viewModel.isUnlocked(card.category)
                    CardListItem(
                        card = card,
                        locked = locked,
                        onClick = { if (locked) unlockTarget = card.category else onCardClick(card) }
                    )
                }
            }
        }
    }
}

/** Profil gomb: a pajtás ikonja és a csillagok száma. */
@Composable
private fun ProfilePill(pet: PetData, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(PetCharacters.icon(pet.characterId), fontSize = 22.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text("⭐${pet.stars}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun CardListItem(card: Card, locked: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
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
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = when {
                        locked -> "🔒 ${card.category.unlockPrice} ⭐"
                        card.isCurriculum -> "🎒 4. o. tanmenet"
                        else -> card.natGradeTag
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (locked) FontWeight.Bold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(text = card.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (card.isRead) {
                        Text("✔ Olvasva", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    if (card.isBookmarked) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("⭐ Mentve", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (quest.isComplete) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (quest.isComplete) "🏅 Mai küldetés teljesítve!" else "🎯 Mai küldetés",
                    fontWeight = FontWeight.ExtraBold,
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
