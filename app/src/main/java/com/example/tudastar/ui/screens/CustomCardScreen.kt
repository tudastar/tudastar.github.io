package com.example.tudastar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.CustomCard
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.launch

/** Saját kártya írása: a gyerek megírja, a szülő jóváhagyja (Szülői sarok), és bekerül a tananyagba. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomCardScreen(
    repository: TudastarRepository,
    onWritten: () -> Reward,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf(Category.displayOrder.first()) }
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "", "") }
    var answer by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val mine by produceState(emptyList<CustomCard>(), refresh) { value = repository.getCustomCards() }

    val valid = title.isNotBlank() && text.trim().length >= 20 && question.isNotBlank() && options.all { it.isNotBlank() }

    Scaffold(topBar = { GameTopBar("✍️ Saját kártyám", null, onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Írj egy tanulókártyát arról, amit tudsz! Ha a szüleid jóváhagyják, bekerül a Tudástárba, és a pajtásod is tanulhat belőle.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Téma", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Category.displayOrder.forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text("${c.icon} ${c.huName}") })
                }
            }
            OutlinedTextField(title, { title = it.take(60) }, label = { Text("Cím") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(text, { text = it.take(800) }, label = { Text("Mit tudsz erről? (legalább 20 betű)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(question, { question = it.take(120) }, label = { Text("Kérdés a kártyához") }, modifier = Modifier.fillMaxWidth())
            Text("Válaszok (jelöld a helyeset):", fontWeight = FontWeight.Bold)
            options.forEachIndexed { i, opt ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = answer == i, onClick = { answer = i })
                    OutlinedTextField(opt, { options[i] = it.take(60) }, label = { Text("${'A' + i} válasz") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            message?.let { RewardBadge(it) }
            Button(
                onClick = {
                    scope.launch {
                        repository.addCustomCard(category, title.trim(), text.trim(), question.trim(), options.map { it.trim() }, answer)
                        val reward = onWritten()
                        SoundManager.playFanfare()
                        message = "Elküldve a szüleidnek jóváhagyásra! 🎉" + (reward.message()?.let { " $it" } ?: "")
                        title = ""; text = ""; question = ""; (0..2).forEach { options[it] = "" }; answer = 0
                        refresh++
                    }
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Kártya beküldése", fontWeight = FontWeight.Bold) }

            if (mine.isNotEmpty()) {
                HorizontalDivider()
                Text("Az eddigi kártyáim", fontWeight = FontWeight.Bold)
                mine.forEach { c ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${c.category.icon} ${c.title}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(if (c.approved) "✅ Jóváhagyva" else "⏳ Vár", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

/** Szülői jóváhagyás: a beküldött saját kártyák listája. */
@Composable
fun CustomCardApprovalSection(repository: TudastarRepository) {
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    val cards by produceState(emptyList<CustomCard>(), refresh) { value = repository.getCustomCards() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (cards.isEmpty()) {
            Text("Még nincs beküldött saját kártya. A gyerek a Profil › Saját kártya írása menüben írhat.", style = MaterialTheme.typography.bodyMedium)
        }
        cards.forEach { c ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${c.category.icon} ${c.title}", fontWeight = FontWeight.Bold)
                    Text(c.text, style = MaterialTheme.typography.bodyMedium)
                    Text("❓ ${c.question}", fontWeight = FontWeight.SemiBold)
                    c.options.forEachIndexed { i, o -> Text((if (i == c.answer) "✅ " else "• ") + o, style = MaterialTheme.typography.bodySmall) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!c.approved) {
                            Button(onClick = { scope.launch { repository.approveCustomCard(c.id); refresh++ } }) { Text("Jóváhagyom") }
                        } else {
                            Text("✅ A tananyag része", modifier = Modifier.align(Alignment.CenterVertically))
                        }
                        OutlinedButton(onClick = { scope.launch { repository.deleteCustomCard(c.id); refresh++ } }) { Text("Törlés") }
                    }
                }
            }
        }
    }
}
