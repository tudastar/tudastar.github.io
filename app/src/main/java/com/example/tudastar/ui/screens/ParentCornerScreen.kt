package com.example.tudastar.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.LearningStats
import com.example.tudastar.data.repository.SearchRepository
import com.example.tudastar.logic.CertificateData
import com.example.tudastar.logic.CertificateGenerator
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.logic.screentime.ScreenTimeManager
import com.example.tudastar.ui.util.ReadingSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentCornerScreen(
    screenTimeManager: ScreenTimeManager,
    parentSettings: ParentSettings,
    repository: SearchRepository,
    companionManager: CompanionManager,
    onShowCertificate: (CertificateData) -> Unit,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    var isUnlocked by remember { mutableStateOf(false) }

    if (!isUnlocked) {
        ParentLock(parentSettings = parentSettings, onUnlocked = { isUnlocked = true })
        return
    }

    var dailyLimit by remember { mutableIntStateOf(screenTimeManager.dailyLimitMinutes) }
    var breakInterval by remember { mutableIntStateOf(screenTimeManager.breakIntervalMinutes) }
    var childName by remember { mutableStateOf(parentSettings.childName) }
    var showPinChange by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf<LearningStats?>(null) }

    val secondsSpent by screenTimeManager.secondsSpentToday.collectAsState()
    val bonusMinutes by screenTimeManager.bonusMinutesToday.collectAsState()
    val pet by companionManager.petState.collectAsState()

    LaunchedEffect(Unit) {
        stats = repository.getLearningStats()
    }

    if (showPinChange) {
        PinChangeDialog(
            onDismiss = { showPinChange = false },
            onSave = { pin ->
                parentSettings.setPin(pin)
                showPinChange = false
            }
        )
    }

    // SZÜLŐI MŰSZERFAL ÉS BEÁLLÍTÁSOK
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("👨‍👩‍👧 Szülői Felügyelet & Statisztika", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // NAPI HASZNÁLATI IDŐ MUTATÓ
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mai tanulási idő:", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${secondsSpent / 60} perc ${secondsSpent % 60} mp",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val remaining = screenTimeManager.remainingSecondsToday()
                            Text(
                                text = if (remaining == null) "Nincs napi korlát" else "Ma még hátra: ${remaining / 60} perc" +
                                    if (bonusMinutes > 0) " (ebből +$bonusMinutes perc ajándék)" else "",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (dailyLimit > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = { screenTimeManager.addBonusMinutesToday(15) }) {
                            Icon(Icons.Default.MoreTime, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+15 perc csak ma")
                        }
                    }
                }
            }

            // ELMÚLT 7 NAP
            SectionTitle("📅 Az elmúlt 7 nap")
            SectionCard {
                val days = remember(secondsSpent / 60) { screenTimeManager.getRecentDays(7) }
                val maxSeconds = maxOf(days.maxOf { it.seconds }, dailyLimit * 60, 60)
                days.forEach { day ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(day.label, fontSize = 12.sp, modifier = Modifier.width(110.dp))
                        LinearProgressIndicator(
                            progress = { day.seconds.toFloat() / maxSeconds },
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        Text("${day.seconds / 60} p", fontSize = 12.sp, modifier = Modifier.width(44.dp).padding(start = 6.dp))
                    }
                }
            }

            // TANULÁSI STATISZTIKA (valós adatokból)
            SectionTitle("📊 Tanulási statisztika")
            val s = stats
            if (s == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                SectionCard {
                    StatRow("📖 Elolvasott kártyák", "${s.cardsRead} / ${s.totalCards}")
                    StatRow("🎒 4. osztályos tanmenet", "${s.curriculumCardsRead} / ${s.curriculumCardsTotal}")
                    StatRow("📝 Próbadolgozatok", "${s.examsTaken} db")
                    StatRow(
                        "🏅 Próbadolgozatok átlaga",
                        s.averageExamGrade?.let { String.format(Locale("hu", "HU"), "%.1f", it) } ?: "–"
                    )
                    StatRow("🎯 Kártyakvízek", "${s.cardQuizzesTaken} db")
                    StatRow("⭐ Összesen gyűjtött csillag", "${pet.totalStarsEarned}")
                    StatRow("🐾 Pajtás szintje", "${pet.level}. szint")
                }

                if (s.recentExams.isNotEmpty()) {
                    SectionTitle("🗓️ Legutóbbi próbadolgozatok")
                    SectionCard {
                        val dateFormat = SimpleDateFormat("MMM d. HH:mm", Locale("hu", "HU"))
                        s.recentExams.forEach { exam ->
                            StatRow(
                                "${dateFormat.format(Date(exam.createdAt))} • ${exam.category?.huName ?: "Vegyes"}",
                                "${exam.grade ?: "–"} (${exam.percentage}%)"
                            )
                        }
                    }
                }

                if (s.weakTopics.isNotEmpty()) {
                    SectionTitle("🔍 Gyakran hibázott témák")
                    Text(
                        "Ezeket érdemes együtt átnézni. Koppints egy témára a kártya megnyitásához.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    SectionCard {
                        s.weakTopics.forEach { topic ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenCard(topic.cardId) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${topic.category.icon} ${topic.title}", modifier = Modifier.weight(1f), fontSize = 14.sp)
                                Text("${topic.mistakes} hiba", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // KÉPERNYŐIDŐ ÉS PIHENŐIDŐ KORLÁTOZÁS
            SectionTitle("⏱️ Képernyőidő és Egészség")
            SectionCard {
                Text("Napi tanulási korlát:", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Nincs", 20 to "20 perc", 30 to "30 perc", 45 to "45 perc").forEach { (mins, label) ->
                        FilterChip(
                            selected = dailyLimit == mins,
                            onClick = {
                                dailyLimit = mins
                                screenTimeManager.dailyLimitMinutes = mins
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Szempihentető szünet emlékeztető (20-20-20 szabály):", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10 to "10 perc", 15 to "15 perc", 20 to "20 perc").forEach { (mins, label) ->
                        FilterChip(
                            selected = breakInterval == mins,
                            onClick = {
                                breakInterval = mins
                                screenTimeManager.breakIntervalMinutes = mins
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // OLVASÁSI ÉS AKADÁLYMENTESÍTÉSI BEÁLLÍTÁSOK
            SectionTitle("📖 Olvasási és Szemkímélő Mód")
            SectionCard {
                Text("Betűméret a kártyákon:", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.0f to "Normál", 1.15f to "Nagy", 1.3f to "Extra nagy").forEach { (mult, label) ->
                        FilterChip(
                            selected = ReadingSettings.fontSizeMultiplier == mult,
                            onClick = { ReadingSettings.updateFontSize(mult) },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                SettingSwitch(
                    title = "Meleg papír háttér (Kékfény-csökkentés)",
                    subtitle = "Szemkímélő borostyán tónus az esti olvasáshoz",
                    checked = ReadingSettings.isWarmPaperMode,
                    onCheckedChange = { ReadingSettings.updateWarmPaperMode(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                SettingSwitch(
                    title = "Diszlexia-barát mód",
                    subtitle = "Nagyobb sorköz és betűköz a könnyebb olvasáshoz",
                    checked = ReadingSettings.isDyslexiaMode,
                    onCheckedChange = { ReadingSettings.updateDyslexiaMode(it) }
                )
            }

            // DICSÉRŐ OKLEVÉL GENERÁLÁSA
            SectionTitle("🏆 Gyermek Elismerése & Oklevél")
            SectionCard {
                OutlinedTextField(
                    value = childName,
                    onValueChange = {
                        childName = it
                        parentSettings.childName = it
                    },
                    label = { Text("Gyermek neve az oklevélen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val cert = CertificateGenerator.createHonorCertificate(
                            childName = childName,
                            categoryName = "Minden Tantárgy és Tudomány",
                            stars = pet.totalStarsEarned,
                            cardsRead = stats?.cardsRead ?: 0,
                            quizzesCompleted = stats?.quizzesCompleted ?: 0
                        )
                        onShowCertificate(cert)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dicsérő Oklevél Előnézete és Kiállítása", fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }

            // BIZTONSÁG
            SectionTitle("🔒 Biztonság")
            SectionCard {
                OutlinedButton(onClick = { showPinChange = true }) {
                    Icon(Icons.Default.Password, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Szülői PIN kód módosítása")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Elfelejtett PIN esetén: Android Beállítások › Alkalmazások › Tudástár › Tárhely › Adatok törlése. " +
                        "Figyelem: ez a gyermek haladását is törli.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

/** PIN-képernyő: első alkalommal PIN-beállítás, utána PIN-ellenőrzés kizárással. */
@Composable
private fun ParentLock(
    parentSettings: ParentSettings,
    onUnlocked: () -> Unit
) {
    var hasPin by remember { mutableStateOf(parentSettings.hasPin()) }
    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(54.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Szülői Sarok",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasPin) {
                        "A beállítások eléréséhez add meg a szülői PIN kódot:"
                    } else {
                        "Első belépés: állíts be egy 4 jegyű szülői PIN kódot. Ne áruld el a gyermekednek!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                PinField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it
                        errorText = null
                    },
                    label = if (hasPin) "PIN kód" else "Új PIN kód (4 számjegy)",
                    isError = errorText != null
                )

                if (!hasPin) {
                    Spacer(modifier = Modifier.height(8.dp))
                    PinField(
                        value = pinConfirm,
                        onValueChange = {
                            pinConfirm = it
                            errorText = null
                        },
                        label = "PIN kód még egyszer",
                        isError = errorText != null
                    )
                }

                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (!hasPin) {
                            when {
                                !ParentSettings.isValidPin(pinInput) -> errorText = "A PIN pontosan 4 számjegyből álljon."
                                pinInput != pinConfirm -> errorText = "A két PIN kód nem egyezik."
                                else -> {
                                    parentSettings.setPin(pinInput)
                                    hasPin = true
                                    onUnlocked()
                                }
                            }
                        } else {
                            when (val check = parentSettings.checkPin(pinInput)) {
                                ParentSettings.PinCheck.Ok -> onUnlocked()
                                is ParentSettings.PinCheck.Wrong -> {
                                    errorText = "Hibás PIN kód. Még ${check.attemptsLeft} próbálkozás."
                                    pinInput = ""
                                }
                                is ParentSettings.PinCheck.LockedOut -> {
                                    errorText = "Túl sok hibás próbálkozás. Várj ${check.secondsLeft} másodpercet."
                                    pinInput = ""
                                }
                            }
                        }
                    },
                    enabled = pinInput.length == ParentSettings.PIN_LENGTH,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (hasPin) "Belépés" else "PIN mentése és belépés", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PinChangeDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Új szülői PIN kód", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                PinField(value = pin, onValueChange = { pin = it; error = null }, label = "Új PIN kód", isError = error != null)
                Spacer(modifier = Modifier.height(8.dp))
                PinField(value = confirm, onValueChange = { confirm = it; error = null }, label = "Még egyszer", isError = error != null)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    !ParentSettings.isValidPin(pin) -> error = "A PIN pontosan 4 számjegyből álljon."
                    pin != confirm -> error = "A két PIN kód nem egyezik."
                    else -> onSave(pin)
                }
            }) { Text("Mentés") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Mégse") }
        }
    )
}

@Composable
private fun PinField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(ParentSettings.PIN_LENGTH)) },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        isError = isError,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 12.sp, color = Color.Gray)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
