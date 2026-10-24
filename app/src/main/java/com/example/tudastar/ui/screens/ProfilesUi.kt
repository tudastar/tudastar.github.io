package com.example.tudastar.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.backup.BackupManager
import com.example.tudastar.logic.profile.ChildProfile
import com.example.tudastar.logic.profile.ProfileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Induláskor, ha több gyerek használja az appot: „Ki tanul most?” */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePickerScreen(profiles: List<ChildProfile>, currentId: String, onPick: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Ki tanul most?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(24.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            profiles.forEach { p ->
                Card(
                    modifier = Modifier.width(132.dp).clickable { onPick(p.id) },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (p.id == currentId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(p.avatar, fontSize = 56.sp)
                        Text(p.name.ifBlank { "Felfedező" }, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Szülői sarok: gyerekprofilok kezelése (hozzáadás, átnevezés, avatar, törlés, váltás). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileManagerSection(store: ProfileStore, onSwitch: (String) -> Unit) {
    var profiles by remember { mutableStateOf(store.profiles()) }
    var editing by remember { mutableStateOf<ChildProfile?>(null) }
    var adding by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<ChildProfile?>(null) }
    val currentId = store.currentId

    if (adding || editing != null) {
        val initial = editing
        var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
        var avatar by remember(initial) { mutableStateOf(initial?.avatar ?: store.avatars.first()) }
        AlertDialog(
            onDismissRequest = { adding = false; editing = null },
            title = { Text(if (initial == null) "Új gyerekprofil" else "Profil szerkesztése") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it.take(24) }, label = { Text("Név") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        store.avatars.forEach { a ->
                            FilterChip(selected = avatar == a, onClick = { avatar = a }, label = { Text(a, fontSize = 22.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    if (initial == null) store.add(name, avatar) else store.update(initial.copy(name = name.trim(), avatar = avatar))
                    profiles = store.profiles()
                    adding = false; editing = null
                }) { Text("Mentés") }
            },
            dismissButton = { TextButton(onClick = { adding = false; editing = null }) { Text("Mégse") } }
        )
    }

    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Törlöd ${p.name} profilját?") },
            text = { Text("A profil teljes haladása, pajtása és csillagai véglegesen törlődnek.") },
            confirmButton = {
                Button(onClick = { store.delete(p.id); profiles = store.profiles(); toDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("Törlés")
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Mégse") } }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Testvérek külön profilt kaphatnak: mindenkinek saját haladása, pajtása és csillagai vannak. Több profil esetén induláskor az app megkérdezi, ki tanul.",
            style = MaterialTheme.typography.bodySmall
        )
        profiles.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(p.avatar, fontSize = 28.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(p.name.ifBlank { "Felfedező" }, fontWeight = FontWeight.Bold)
                    if (p.id == currentId) Text("aktív", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = { editing = p }) { Text("Szerkeszt") }
                if (p.id != currentId) {
                    TextButton(onClick = { onSwitch(p.id) }) { Text("Váltás") }
                    if (store.canDelete(p.id)) TextButton(onClick = { toDelete = p }) { Text("Törlés") }
                }
            }
        }
        OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("➕ Új gyerekprofil") }
    }
}

/** Szülői sarok: mentés fájlba és visszaállítás (pl. telefoncseréhez). */
@Composable
fun BackupSection(store: ProfileStore, onRestored: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { BackupManager.export(context, store, it) } }.isSuccess
            }
            Toast.makeText(context, if (ok) "Mentés kész ✅" else "A mentés nem sikerült", Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> confirmRestore = uri }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("Visszaállítás a mentésből?") },
            text = { Text("A jelenlegi haladás minden profilnál lecserélődik a mentésben lévőre.") },
            confirmButton = {
                Button(onClick = {
                    confirmRestore = null
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching { context.contentResolver.openInputStream(uri)!!.use { BackupManager.restore(context, it) } }
                        }
                        result.onSuccess {
                            Toast.makeText(context, "Visszaállítva ($it profil) ✅", Toast.LENGTH_LONG).show()
                            onRestored()
                        }.onFailure {
                            Toast.makeText(context, "Nem sikerült: ${it.message ?: "hibás fájl"}", Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("Visszaállítás") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("Mégse") } }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Az összes profil haladása, pajtása és beállítása egy fájlba menthető (pl. Google Drive-ra), és új telefonon visszaállítható.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exportLauncher.launch("tudastar_mentes_${LocalDate.now()}.json") }, modifier = Modifier.weight(1f)) { Text("💾 Mentés") }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }, modifier = Modifier.weight(1f)) { Text("📂 Visszaállítás") }
        }
    }
}
