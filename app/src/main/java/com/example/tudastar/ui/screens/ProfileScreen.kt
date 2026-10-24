package com.example.tudastar.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.model.Category
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.companion.CompanionRules
import com.example.tudastar.logic.companion.PetCharacters
import com.example.tudastar.logic.companion.isUnlockedFor
import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.ui.components.TopicChipFlow
import com.example.tudastar.ui.components.UnlockTopicDialog
import com.example.tudastar.ui.theme.AppBackgroundLayer
import com.example.tudastar.ui.theme.AppBackgroundStyle
import com.example.tudastar.ui.theme.AppBackgrounds
import com.example.tudastar.ui.theme.AppPalette
import com.example.tudastar.ui.theme.Palettes
import com.example.tudastar.ui.theme.ThemeMode
import com.example.tudastar.ui.util.ReadingSettings
import com.example.tudastar.ui.util.SoundManager

/** Profil: becenév, pajtás, csillagok, kinézet (színpaletták), világos/sötét mód, betűméret, témák. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    companionManager: CompanionManager,
    parentSettings: ParentSettings,
    onOpenCompanion: () -> Unit,
    onOpenParent: () -> Unit,
    onBack: () -> Unit,
    onOpenBadges: () -> Unit = {},
    onWriteCard: () -> Unit = {},
    onSwitchProfile: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val pet by companionManager.petState.collectAsState()
    var nickname by remember { mutableStateOf(parentSettings.childName) }
    var paletteToBuy by remember { mutableStateOf<AppPalette?>(null) }
    var backgroundToBuy by remember { mutableStateOf<AppBackgroundStyle?>(null) }
    var topicToUnlock by remember { mutableStateOf<Category?>(null) }

    paletteToBuy?.let { palette ->
        val enough = pet.stars >= palette.price
        AlertDialog(
            onDismissRequest = { paletteToBuy = null },
            title = { Text("${palette.emoji} ${palette.name} kinézet", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (enough) "Ez a kinézet ${palette.price} csillagba kerül. Most ${pet.stars} csillagod van. Megveszed?"
                    else "Ehhez ${palette.price} csillag kell, neked most ${pet.stars} van. Még ${palette.price - pet.stars} hiányzik."
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (enough && companionManager.unlockPalette(palette.id, palette.price)) {
                        ReadingSettings.updatePalette(palette.id)
                        Toast.makeText(context, "🎨 ${palette.name} kinézet feloldva!", Toast.LENGTH_SHORT).show()
                    }
                    paletteToBuy = null
                }) { Text(if (enough) "Megveszem! 🎨" else "Rendben") }
            },
            dismissButton = { if (enough) TextButton(onClick = { paletteToBuy = null }) { Text("Mégse") } }
        )
    }

    backgroundToBuy?.let { bg ->
        val enough = pet.stars >= bg.price
        AlertDialog(
            onDismissRequest = { backgroundToBuy = null },
            title = { Text("${bg.emoji} ${bg.name} háttér", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (enough) "Ez a háttér ${bg.price} csillagba kerül. Most ${pet.stars} csillagod van. Megveszed?"
                    else "Ehhez ${bg.price} csillag kell, neked most ${pet.stars} van. Még ${bg.price - pet.stars} hiányzik."
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (enough && companionManager.unlockBackground(bg.id, bg.price)) {
                        ReadingSettings.updateBackground(bg.id)
                        Toast.makeText(context, "${bg.emoji} ${bg.name} háttér feloldva!", Toast.LENGTH_SHORT).show()
                    }
                    backgroundToBuy = null
                }) { Text(if (enough) "Megveszem!" else "Rendben") }
            },
            dismissButton = { if (enough) TextButton(onClick = { backgroundToBuy = null }) { Text("Mégse") } }
        )
    }

    topicToUnlock?.let { cat ->
        UnlockTopicDialog(
            category = cat,
            stars = pet.stars,
            onConfirm = {
                if (companionManager.unlockTopic(cat.name, cat.unlockPrice)) {
                    Toast.makeText(context, "🔓 ${cat.huName} feloldva!", Toast.LENGTH_SHORT).show()
                }
                topicToUnlock = null
            },
            onDismiss = { topicToUnlock = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("👤 Profilom", fontWeight = FontWeight.Bold) },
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
            // FEJLÉC: pajtás, név, szint, csillagok
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(PetCharacters.icon(pet.characterId), fontSize = 56.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = nickname.ifBlank { "Kis Felfedező" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("és ${pet.name}, a pajtásod • ${pet.level}. szint", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pet.xp / CompanionRules.XP_PER_LEVEL.toFloat() },
                        modifier = Modifier.fillMaxWidth(0.7f).height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text("${pet.xp} / ${CompanionRules.XP_PER_LEVEL} XP a következő szintig", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("⭐ ${pet.stars} csillag", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Összesen gyűjtve: ${pet.totalStarsEarned}", fontSize = 12.sp)
                }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = {
                    nickname = it.take(24)
                    parentSettings.childName = nickname
                },
                label = { Text("A becenevem") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenCompanion, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Checkroom, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gardrób")
                }
                OutlinedButton(onClick = onOpenParent, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FamilyRestroom, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Szülői sarok")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenBadges, modifier = Modifier.weight(1f)) { Text("🏅 Kitüntetéseim") }
                OutlinedButton(onClick = onWriteCard, modifier = Modifier.weight(1f)) { Text("✍️ Saját kártya") }
            }
            onSwitchProfile?.let {
                OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) { Text("🔄 Profilváltás (testvér)") }
            }

            // KINÉZET
            Text("🎨 Kinézet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Palettes.all.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { palette ->
                        val owned = palette.price == 0 || palette.id in pet.unlockedPalettes
                        PaletteTile(
                            palette = palette,
                            owned = owned,
                            selected = ReadingSettings.paletteId == palette.id,
                            modifier = Modifier.weight(1f),
                            onClick = { if (owned) ReadingSettings.updatePalette(palette.id) else paletteToBuy = palette }
                        )
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            // HÁTTÉR
            Text("🖼️ Háttér", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            AppBackgrounds.all.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { bg ->
                        val owned = bg.price == 0 || bg.id in pet.unlockedBackgrounds
                        BackgroundTile(
                            style = bg,
                            owned = owned,
                            selected = ReadingSettings.backgroundId == bg.id,
                            modifier = Modifier.weight(1f),
                            onClick = { if (owned) ReadingSettings.updateBackground(bg.id) else backgroundToBuy = bg }
                        )
                    }
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }

            Text("🔊 Hangok", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Hangeffektek", modifier = Modifier.weight(1f))
                Switch(
                    checked = ReadingSettings.soundEnabled,
                    onCheckedChange = {
                        ReadingSettings.updateSoundEnabled(it)
                        if (it) SoundManager.playSuccess()
                    }
                )
            }

            Text("🌗 Világos vagy sötét", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.SYSTEM to "Automatikus", ThemeMode.LIGHT to "☀️ Világos", ThemeMode.DARK to "🌙 Sötét").forEach { (mode, label) ->
                    FilterChip(
                        selected = ReadingSettings.themeMode == mode,
                        onClick = { ReadingSettings.updateThemeMode(mode) },
                        label = { Text(label) }
                    )
                }
            }

            Text("🔤 Betűméret a kártyákon", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1.0f to "Normál", 1.15f to "Nagy", 1.3f to "Extra nagy").forEach { (mult, label) ->
                    FilterChip(
                        selected = ReadingSettings.fontSizeMultiplier == mult,
                        onClick = { ReadingSettings.updateFontSize(mult) },
                        label = { Text(label) }
                    )
                }
            }

            // TÉMÁK
            Text("📚 Témáim", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "A zárolt témákat csillagért oldhatod fel. Koppints egy lakatos témára!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TopicChipFlow(
                selected = null,
                onSelect = {},
                isUnlocked = { it.isUnlockedFor(pet, parentSettings.allTopicsFree) },
                onLockedClick = { topicToUnlock = it },
                allLabel = null
            )
        }
    }
}

@Composable
private fun PaletteTile(
    palette: AppPalette,
    owned: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.border(3.dp, palette.primary, RoundedCornerShape(18.dp)) else Modifier
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                palette.swatch.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("${palette.emoji} ${palette.name}", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                text = when {
                    selected -> "✔ Ezt használod"
                    owned -> "Kiválaszt"
                    else -> "🔒 ${palette.price} ⭐"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BackgroundTile(
    style: AppBackgroundStyle,
    owned: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Kis előnézet a mintáról
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            ) {
                AppBackgroundLayer(styleId = style.id)
            }
            Text("${style.emoji} ${style.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp))
            Text(
                text = when {
                    selected -> "✔ Ez van"
                    owned -> "Kiválaszt"
                    else -> "🔒 ${style.price} ⭐"
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

