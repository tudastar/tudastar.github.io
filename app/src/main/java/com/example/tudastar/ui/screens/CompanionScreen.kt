package com.example.tudastar.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.companion.CareAction
import com.example.tudastar.logic.companion.CareResult
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.companion.CompanionRules
import com.example.tudastar.logic.companion.PetCareRules
import com.example.tudastar.logic.companion.PetCharacters
import com.example.tudastar.logic.companion.PetData
import com.example.tudastar.logic.companion.PetNeed
import com.example.tudastar.logic.companion.PetWardrobeCatalog
import com.example.tudastar.logic.companion.RoomCatalog
import com.example.tudastar.logic.companion.RoomItem
import com.example.tudastar.logic.companion.RoomSlot
import com.example.tudastar.ui.theme.OnLightContainer
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.delay

enum class CompanionTab(val label: String) {
    ROOM("🏠 Szoba"),
    WARDROBE("👗 Gardrób"),
    FURNITURE("🛋️ Bútorok")
}

/**
 * A pajtás (tamagocsi): szükségletek (étel, ital, energia, tisztaság, jókedv), amelyek valós időben fogynak,
 * gondozás csillagért vagy ingyen, berendezhető szoba és gardrób.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionScreen(
    companionManager: CompanionManager,
    onBack: () -> Unit,
    onCared: () -> Unit = {}
) {
    val pet by companionManager.petState.collectAsState()
    var currentTab by remember { mutableStateOf(CompanionTab.ROOM) }
    var speech by remember { mutableStateOf<String?>(null) }

    // A szükségletek a képernyő nyitva tartása alatt is fogynak (és az alvás véget ér)
    LaunchedEffect(Unit) {
        while (true) {
            companionManager.refreshNeeds()
            delay(30_000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🐾 ${pet.name}", fontWeight = FontWeight.Bold) },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "⭐ ${pet.stars}",
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = currentTab.ordinal) {
                CompanionTab.entries.forEach { tab ->
                    Tab(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        text = { Text(tab.label, fontWeight = FontWeight.Bold) }
                    )
                }
            }
            when (currentTab) {
                CompanionTab.ROOM -> RoomTab(
                    pet = pet,
                    speech = speech,
                    onCare = { action ->
                        val result = companionManager.care(action)
                        speech = careMessage(result, action.thanks)
                        if (result == CareResult.OK) {
                            SoundManager.playSuccess()
                            onCared()
                        } else {
                            SoundManager.playClick()
                        }
                    },
                    onSleep = {
                        val result = companionManager.sleep()
                        speech = careMessage(result, "Jó éjt! Egy kis szundi, és újra tele leszek energiával. 💤")
                        SoundManager.playClick()
                        if (result == CareResult.OK) onCared()
                    },
                    onSelectCharacter = { id ->
                        companionManager.selectCharacter(id)
                        speech = "Szia! ${PetCharacters.all.first { it.id == id }.description} vagyok. Tanuljunk együtt!"
                    }
                )
                CompanionTab.WARDROBE -> WardrobeSection(pet, companionManager)
                CompanionTab.FURNITURE -> FurnitureSection(pet, companionManager)
            }
        }
    }
}

private fun careMessage(result: CareResult, thanks: String): String = when (result) {
    CareResult.OK -> thanks
    CareResult.NOT_NEEDED -> "Köszönöm, most nem kérek! 😊"
    CareResult.NO_STARS -> "Ehhez kevés a csillagod. Tanuljunk együtt, és szerzünk! ⭐"
    CareResult.SLEEPING -> "Psszt… most alszom. 💤"
}

/** A pajtás saját mondata: a legsürgetőbb kérése, vagy ha minden rendben, valami vidám. */
private fun idleMessage(pet: PetData): String = when {
    pet.isSleeping -> "Zzz… 💤"
    PetCareRules.isSick(pet.needs) -> "Nem érzem jól magam… Kérlek, gondoskodj rólam! 🤒"
    pet.urgentNeed != null -> pet.urgentNeed!!.request
    pet.happiness > 85 -> "Annyira jó veled! Olvassunk el együtt egy kártyát? 📖"
    else -> "Szia! Mit csináljunk ma? Tanulunk vagy játszunk?"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomTab(
    pet: PetData,
    speech: String?,
    onCare: (CareAction) -> Unit,
    onSleep: () -> Unit,
    onSelectCharacter: (String) -> Unit
) {
    var bounce by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (bounce) 1.15f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "petBounce")
    LaunchedEffect(bounce) { if (bounce) { delay(220); bounce = false } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // SZÜKSÉGLETEK
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PetNeed.entries.forEach { need -> NeedBar(need, pet.needs[need]) }
                Text(
                    "${pet.level}. szint • ${pet.xp}/${CompanionRules.XP_PER_LEVEL} XP • Hangulat: ${pet.happiness}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // SZÖVEGBUBORÉK
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFFF6DA),
            contentColor = OnLightContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "💬 ${speech ?: idleMessage(pet)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(14.dp)
            )
        }

        // SZOBA
        RoomScene(pet = pet, petScale = scale, onPetClick = {
            bounce = true
            onCare(CareAction.CUDDLE)
        })

        // GONDOZÁS
        Text("Gondoskodj rólam:", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CareAction.entries.forEach { action ->
                FilledTonalButton(
                    onClick = {
                        bounce = true
                        onCare(action)
                    },
                    enabled = !pet.isSleeping,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("${action.emoji} ${action.label}" + if (action.price > 0) " · ${action.price}⭐" else "", fontWeight = FontWeight.SemiBold)
                }
            }
            FilledTonalButton(onClick = onSleep, enabled = !pet.isSleeping, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                Text("😴 Altatás", fontWeight = FontWeight.SemiBold)
            }
        }

        // KARAKTERVÁLASZTÁS
        Text("Ki legyen a pajtásod?", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PetCharacters.all.forEach { character ->
                FilterChip(
                    selected = pet.characterId == character.id,
                    onClick = { onSelectCharacter(character.id) },
                    label = { Text("${character.icon} ${character.defaultName}") }
                )
            }
        }
    }
}

@Composable
private fun NeedBar(need: PetNeed, value: Float) {
    val color = when {
        value >= 60f -> Color(0xFF34A853)
        value >= 30f -> Color(0xFFF4B400)
        else -> Color(0xFFE5534B)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("${need.emoji} ${need.label}", modifier = Modifier.width(140.dp), fontSize = 14.sp)
        LinearProgressIndicator(
            progress = { value / 100f },
            color = color,
            trackColor = color.copy(alpha = 0.18f),
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp))
        )
        Text("${value.toInt()}%", modifier = Modifier.width(44.dp).padding(start = 6.dp), fontSize = 12.sp)
    }
}

/** A pajtás szobája: fal, padló, a megvett bútorok a helyükön, középen a pajtás a ruháiban. */
@Composable
private fun RoomScene(pet: PetData, petScale: Float, onPetClick: () -> Unit) {
    val wall = MaterialTheme.colorScheme.secondaryContainer
    val floor = MaterialTheme.colorScheme.tertiaryContainer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(0f to wall, 0.66f to wall, 0.66f to floor, 1f to floor))
    ) {
        @Composable
        fun item(slot: RoomSlot, align: Alignment, size: Int, x: Int = 0, y: Int = 0) {
            RoomCatalog.byId(pet.room[slot])?.let {
                Text(it.icon, fontSize = size.sp, modifier = Modifier.align(align).offset(x.dp, y.dp))
            }
        }
        item(RoomSlot.WALL_LEFT, Alignment.TopStart, 46, 20, 18)
        item(RoomSlot.WALL_RIGHT, Alignment.TopEnd, 42, (-20), 18)
        item(RoomSlot.LAMP, Alignment.CenterStart, 40, 14, 10)
        item(RoomSlot.BED, Alignment.BottomStart, 64, 10, (-6))
        item(RoomSlot.PLANT, Alignment.BottomEnd, 52, (-12), (-10))
        item(RoomSlot.TOY, Alignment.BottomCenter, 34, 70, (-12))

        // Pajtás a ruháival
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 20.dp)
                .size(150.dp)
                .scale(petScale)
                .clip(CircleShape)
                .clickable(onClick = onPetClick)
                .alpha(if (pet.isSleeping) 0.75f else 1f)
        ) {
            Text(PetCharacters.icon(pet.characterId), fontSize = 84.sp)
            PetWardrobeCatalog.items.firstOrNull { it.id == pet.equippedHat }?.let {
                Text(it.icon, fontSize = 36.sp, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-6).dp))
            }
            PetWardrobeCatalog.items.firstOrNull { it.id == pet.equippedGlasses }?.let {
                Text(it.icon, fontSize = 32.sp, modifier = Modifier.align(Alignment.Center).offset(y = (-4).dp))
            }
            PetWardrobeCatalog.items.firstOrNull { it.id == pet.equippedAccessory }?.let {
                Text(it.icon, fontSize = 32.sp, modifier = Modifier.align(Alignment.BottomEnd))
            }
            when {
                pet.isSleeping -> Text("💤", fontSize = 34.sp, modifier = Modifier.align(Alignment.TopEnd))
                PetCareRules.isSick(pet.needs) -> Text("🤒", fontSize = 30.sp, modifier = Modifier.align(Alignment.TopEnd))
                pet.urgentNeed != null -> Text("❗", fontSize = 30.sp, modifier = Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

@Composable
private fun WardrobeSection(pet: PetData, companionManager: CompanionManager) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Költsd el a tanulással gyűjtött csillagaidat ruhákra! Koppints a megvett ruhára a felvételhez.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(PetWardrobeCatalog.items) { item ->
                val owned = item.id in pet.unlockedItemIds
                val equipped = item.id == pet.equippedHat || item.id == pet.equippedGlasses || item.id == pet.equippedAccessory
                ShopTile(
                    icon = item.icon,
                    name = item.name,
                    description = item.description,
                    status = when {
                        equipped -> "Viseli ✨"
                        owned -> "Megvan – felvesz"
                        else -> "⭐ ${item.priceStars} – megvesz"
                    },
                    highlighted = equipped,
                    onClick = {
                        if (owned) {
                            companionManager.toggleEquip(item)
                            SoundManager.playClick()
                        } else if (companionManager.buyItem(item)) {
                            companionManager.toggleEquip(item)
                            SoundManager.playFanfare()
                        } else {
                            SoundManager.playError()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FurnitureSection(pet: PetData, companionManager: CompanionManager) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Rendezd be a pajtásod szobáját! Helyenként egy bútor lehet kint; koppints a megvettre a ki-/bepakoláshoz.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(RoomCatalog.items) { item: RoomItem ->
                val owned = item.id in pet.unlockedRoomItems
                val placed = pet.room[item.slot] == item.id
                ShopTile(
                    icon = item.icon,
                    name = item.name,
                    description = item.slot.label,
                    status = when {
                        placed -> "A szobában ✨"
                        owned -> "Megvan – kirak"
                        else -> "⭐ ${item.price} – megvesz"
                    },
                    highlighted = placed,
                    onClick = {
                        if (owned) {
                            companionManager.toggleRoomItem(item)
                            SoundManager.playClick()
                        } else if (companionManager.buyRoomItem(item)) {
                            SoundManager.playFanfare()
                        } else {
                            SoundManager.playError()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ShopTile(icon: String, name: String, description: String, status: String, highlighted: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 40.sp)
            Text(name, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
            Spacer(modifier = Modifier.height(6.dp))
            Text(status, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
