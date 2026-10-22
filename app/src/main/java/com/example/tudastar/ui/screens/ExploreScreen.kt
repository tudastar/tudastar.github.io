package com.example.tudastar.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
import com.example.tudastar.data.repository.SearchRepository
import kotlinx.coroutines.delay

/** A Felfedezés fül állapota; a TudastarApp szintjén él, így kártyamegnyitás után is megmarad. */
class ExploreState {
    var searchQuery by mutableStateOf("")
    var selectedCategory by mutableStateOf<Category?>(null)
    var onlyCurriculum4thGrade by mutableStateOf(false)
    val listState = LazyListState()
}

@Composable
fun ExploreScreen(
    state: ExploreState,
    repository: SearchRepository,
    onCardClick: (Card) -> Unit,
    onOpenBookmarks: () -> Unit
) {
    var cards by remember { mutableStateOf<List<Card>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(state.selectedCategory, state.searchQuery, state.onlyCurriculum4thGrade) {
        // Gépelés közben nem keresünk minden betűre
        if (state.searchQuery.isNotBlank()) delay(250)
        isLoading = cards.isEmpty()
        cards = if (state.searchQuery.isNotBlank()) {
            repository.search(state.searchQuery, state.selectedCategory, state.onlyCurriculum4thGrade)
        } else {
            repository.getCards(state.selectedCategory, state.onlyCurriculum4thGrade)
        }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            // KERESŐMEZŐ (ékezetfüggetlen keresés)
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { state.searchQuery = it },
                placeholder = { Text("Keresés (pl. delfin, Mátyás, bolygók)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { state.searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Törlés")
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

        Spacer(modifier = Modifier.height(10.dp))

        // KATEGÓRIA VÁLASZTÓ CHIP-EK (Horizontális gördítés)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.onlyCurriculum4thGrade,
                onClick = { state.onlyCurriculum4thGrade = !state.onlyCurriculum4thGrade },
                label = { Text("🎒 4. osztályos tanmenet") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFFFD700).copy(alpha = 0.35f),
                    selectedLabelColor = Color(0xFF8B6508)
                )
            )
            FilterChip(
                selected = state.selectedCategory == null,
                onClick = { state.selectedCategory = null },
                label = { Text("🌟 Mind") }
            )
            Category.entries.forEach { cat ->
                FilterChip(
                    selected = state.selectedCategory == cat,
                    onClick = { state.selectedCategory = if (state.selectedCategory == cat) null else cat },
                    label = { Text("${cat.icon} ${cat.huName}") }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // EREDMÉNYEK SZÁMA
        Text(
            text = if (state.searchQuery.isNotBlank()) {
                "Keresési találatok: ${cards.size} db kártya"
            } else {
                "${state.selectedCategory?.huName ?: "Minden kártya"} (${cards.size} db)"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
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
                state = state.listState,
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
