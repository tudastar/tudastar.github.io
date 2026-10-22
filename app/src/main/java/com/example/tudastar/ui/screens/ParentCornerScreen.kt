package com.example.tudastar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.CertificateData
import com.example.tudastar.logic.CertificateGenerator
import com.example.tudastar.logic.screentime.ScreenTimeManager
import com.example.tudastar.ui.util.ReadingSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentCornerScreen(
    screenTimeManager: ScreenTimeManager,
    onShowCertificate: (CertificateData) -> Unit,
    onBack: () -> Unit
) {
    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    var dailyLimit by remember { mutableIntStateOf(screenTimeManager.dailyLimitMinutes) }
    var breakInterval by remember { mutableIntStateOf(screenTimeManager.breakIntervalMinutes) }

    var childName by remember { mutableStateOf("Bence") }
    val secondsSpent by screenTimeManager.secondsSpentToday.collectAsState()

    if (!isUnlocked) {
        // PIN KÓD MEGERŐSÍTÉSE
        Box(
            modifier = Modifier
                .fillMaxSize()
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
                        text = "A beállítások eléréséhez add meg a szülői PIN kódot (Alapértelmezett: 1234):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            pinError = false
                        },
                        label = { Text("4 jegyű PIN kód") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        isError = pinError,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (pinError) {
                        Text("Hibás PIN kód! Próbáld: 1234", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (pinInput == "1234" || pinInput == "0000") {
                                isUnlocked = true
                            } else {
                                pinError = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Belépés", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    // SZÜLŐI MŰSZERFAL ÉS BEÁLLÍTÁSOK
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("👨‍👩‍👧 Szülői Felügyelet & Statisztika", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Vissza")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                    }
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // KÉPERNYŐIDŐ ÉS PIHENŐIDŐ KORLÁTOZÁS
            Text("⏱️ Képernyőidő és Egészség", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
            }

            // OLVASÁSI ÉS AKADÁLYMENTESÍTÉSI BEÁLLÍTÁSOK
            Text("📖 Olvasási és Szemkímélő Mód", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Meleg papír háttér (Kékfény-csökkentés)", fontWeight = FontWeight.Medium)
                            Text("Szemkímélő borostyán tónus az esti olvasáshoz", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = ReadingSettings.isWarmPaperMode,
                            onCheckedChange = { ReadingSettings.isWarmPaperMode = it }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Diszlexia-barát mód", fontWeight = FontWeight.Medium)
                            Text("Nagyobb sorköz és betűköz a könnyebb olvasáshoz", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = ReadingSettings.isDyslexiaMode,
                            onCheckedChange = {
                                ReadingSettings.isDyslexiaMode = it
                                ReadingSettings.lineSpacingMultiplier = if (it) 1.5f else 1.2f
                            }
                        )
                    }
                }
            }

            // DICSÉRŐ OKLEVÉL GENERÁLÁSA
            Text("🏆 Gyermek Elismerése & Oklevél", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = childName,
                        onValueChange = { childName = it },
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
                                stars = 120,
                                cardsRead = 45,
                                quizzesCompleted = 38
                            )
                            onShowCertificate(cert)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37))
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dicsérő Oklevél Előnézete és Kiállítása", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
            }
        }
    }
}
