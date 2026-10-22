package com.example.tudastar.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.companion.CompanionRules
import com.example.tudastar.logic.companion.PetCharacters
import com.example.tudastar.logic.companion.PetData
import com.example.tudastar.logic.companion.PetWardrobeCatalog
import com.example.tudastar.logic.companion.WardrobeItem
import com.example.tudastar.ui.util.SoundManager

enum class CompanionTab {
    PLAYROOM,
    WARDROBE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionScreen(
    companionManager: CompanionManager,
    onBack: () -> Unit
) {
    val pet by companionManager.petState.collectAsState()
    var currentTab by remember { mutableStateOf(CompanionTab.PLAYROOM) }
    var speechMessage by remember { mutableStateOf("Szia! Nagyon örülök, hogy itt vagy! Készen állsz ma is tanulni?") }

    // Pulzáló animáció a kabalafigurának simogatáskor
    var isPetting by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPetting) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "PetScale"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🐾 Tanulópajtásom: ${pet.name}", fontWeight = FontWeight.Bold) },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFD700).copy(alpha = 0.25f),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⭐", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${pet.stars} csillag",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B6508),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // FÜL VÁLASZTÓ (Játszótér / Gardrób)
            PrimaryTabRow(selectedTabIndex = currentTab.ordinal) {
                Tab(
                    selected = currentTab == CompanionTab.PLAYROOM,
                    onClick = { currentTab = CompanionTab.PLAYROOM },
                    text = { Text("Szobám & Játék", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Pets, contentDescription = null) }
                )
                Tab(
                    selected = currentTab == CompanionTab.WARDROBE,
                    onClick = { currentTab = CompanionTab.WARDROBE },
                    text = { Text("Gardrób & Csillagbolt", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Checkroom, contentDescription = null) }
                )
            }

            when (currentTab) {
                CompanionTab.PLAYROOM -> {
                    // JÁTSZÓTÉR ÉS KABALA SZOBÁJA
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // SZINT ÉS BOLDOGSÁG SÁV
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Szint", fontSize = 12.sp, color = Color.Gray)
                                    Text("${pet.level}. Szint", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Tapasztalat (XP)", fontSize = 12.sp, color = Color.Gray)
                                    Text("${pet.xp} / ${CompanionRules.XP_PER_LEVEL} XP", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Boldogság", fontSize = 12.sp, color = Color.Gray)
                                    Text("❤️ ${pet.happiness}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE91E63))
                                }
                            }
                        }

                        // BESZÉD BUBORÉK
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFFFF9E6))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "💬 \"$speechMessage\"",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF4A3B00),
                                textAlign = TextAlign.Center
                            )
                        }

                        // KABALAFIGURA MEGJELENÍTÉSE A VISELT RUHÁKKAL
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(200.dp)
                                .scale(scale)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .clickable {
                                    isPetting = true
                                    companionManager.petAnimal()
                                    SoundManager.playSuccess()
                                    speechMessage = listOf(
                                        "Köszönöm a simogatást! Annyira szeretlek!",
                                        "Készen állsz egy 4. osztályos próbatesztre?",
                                        "Kezdjük a környezetismerettel vagy a matekkal?",
                                        "Csodásan tanulunk együtt, büszke vagyok rád!"
                                    ).random()
                                }
                        ) {
                            // Alap kabalafej (Bagoly / Róka / Maci)
                            Text(PetCharacters.icon(pet.characterId), fontSize = 96.sp)

                            // Viselt kiegészítők rátétele
                            val hatItem = PetWardrobeCatalog.items.firstOrNull { it.id == pet.equippedHat }
                            val glassItem = PetWardrobeCatalog.items.firstOrNull { it.id == pet.equippedGlasses }
                            val accItem = PetWardrobeCatalog.items.firstOrNull { it.id == pet.equippedAccessory }

                            if (hatItem != null) {
                                Box(modifier = Modifier.align(Alignment.TopCenter).offset(y = (-10).dp)) {
                                    Text(hatItem.icon, fontSize = 42.sp)
                                }
                            }

                            if (glassItem != null) {
                                Box(modifier = Modifier.align(Alignment.Center).offset(y = (-5).dp)) {
                                    Text(glassItem.icon, fontSize = 38.sp)
                                }
                            }

                            if (accItem != null) {
                                Box(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-10).dp, y = (-10).dp)) {
                                    Text(accItem.icon, fontSize = 38.sp)
                                }
                            }
                        }

                        LaunchedEffect(isPetting) {
                            if (isPetting) {
                                kotlinx.coroutines.delay(200)
                                isPetting = false
                            }
                        }

                        // KARAKTERVÁLASZTÁS
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PetCharacters.all.forEach { character ->
                                FilterChip(
                                    selected = pet.characterId == character.id,
                                    onClick = {
                                        companionManager.selectCharacter(character.id)
                                        speechMessage = "Szia! ${character.description} vagyok. Tanuljunk együtt!"
                                    },
                                    label = { Text("${character.icon} ${character.defaultName}") }
                                )
                            }
                        }

                        // INTERAKCIÓS GOMBOK (Simogatás, Falat, Bátorítás)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    isPetting = true
                                    companionManager.petAnimal()
                                    SoundManager.playSuccess()
                                    speechMessage = "Mmmm, de jólesik a simogatás! Te vagy a legjobb barátom!"
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63))
                            ) {
                                Text("💕 Simogatás", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }

                            Button(
                                onClick = {
                                    if (companionManager.feedSnack()) {
                                        SoundManager.playSuccess()
                                        speechMessage = "Nyami, ez az epres falatka isteni finom volt! Tele vagyok energiával a tanuláshoz!"
                                    } else {
                                        SoundManager.playError()
                                        speechMessage = "Elfogyott a csillagod a nasira. Olvass el egy kártyát, és szerzünk újakat!"
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28A745))
                            ) {
                                Text("🍓 Falat (${CompanionRules.SNACK_PRICE_STARS} ⭐)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }

                CompanionTab.WARDROBE -> {
                    // GARDRÓB ÉS CSILLAGBOLT
                    WardrobeSection(
                        pet = pet,
                        companionManager = companionManager
                    )
                }
            }
        }
    }
}

@Composable
private fun WardrobeSection(
    pet: PetData,
    companionManager: CompanionManager
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Költsd el a tanulással gyűjtött csillagaidat cuki ruhákra!",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(PetWardrobeCatalog.items) { item ->
                WardrobeItemCard(
                    item = item,
                    pet = pet,
                    companionManager = companionManager
                )
            }
        }
    }
}

@Composable
private fun WardrobeItemCard(
    item: WardrobeItem,
    pet: PetData,
    companionManager: CompanionManager
) {
    val isUnlocked = item.id in pet.unlockedItemIds
    val isEquipped = item.id == pet.equippedHat || item.id == pet.equippedGlasses || item.id == pet.equippedAccessory

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (isUnlocked) {
                    companionManager.toggleEquip(item)
                    SoundManager.playClick()
                } else {
                    val success = companionManager.buyItem(item)
                    if (success) {
                        SoundManager.playFanfare()
                        companionManager.toggleEquip(item)
                    } else {
                        SoundManager.playError()
                    }
                }
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEquipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(item.icon, fontSize = 42.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.name,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = item.description,
                fontSize = 11.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (isEquipped) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "Viseli ✨",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else if (isUnlocked) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF28A745).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "Megvan (Felvesz)",
                        color = Color(0xFF28A745),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⭐ ${item.priceStars}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B6508))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Megvesz", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
