package com.example.tudastar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.data.local.DatabaseInitializer
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.repository.SearchRepository
import com.example.tudastar.logic.CertificateData
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.screentime.ScreenTimeManager
import com.example.tudastar.ui.screens.*
import com.example.tudastar.ui.util.KaraokeTtsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MainNavigationTab {
    EXPLORE,
    EXAM,
    COMPANION,
    GAMES,
    PARENT_CORNER
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: SearchRepository
    private lateinit var ttsManager: KaraokeTtsManager
    private lateinit var screenTimeManager: ScreenTimeManager
    private lateinit var companionManager: CompanionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = SearchRepository(this)
        ttsManager = KaraokeTtsManager(this)
        screenTimeManager = ScreenTimeManager(this)
        companionManager = CompanionManager(this)

        setContent {
            MaterialTheme {
                TudastarApp(
                    repository = repository,
                    ttsManager = ttsManager,
                    screenTimeManager = screenTimeManager,
                    companionManager = companionManager
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsManager.shutdown()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TudastarApp(
    repository: SearchRepository,
    ttsManager: KaraokeTtsManager,
    screenTimeManager: ScreenTimeManager,
    companionManager: CompanionManager
) {
    val scope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(MainNavigationTab.EXPLORE) }
    var selectedCard by remember { mutableStateOf<Card?>(null) }
    var selectedGame by remember { mutableStateOf<GameType?>(null) }
    var activeCertificate by remember { mutableStateOf<CertificateData?>(null) }

    val shouldBreak by screenTimeManager.shouldTakeBreak.collectAsState()
    val isLimitReached by screenTimeManager.isLimitReached.collectAsState()

    // 1. ADATBÁZIS AUTOMATIKUS INICIALIZÁLÁSA INDULÁSKOR
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        DatabaseInitializer.initializeIfNeeded(context)
    }

    // 2. KÉPERNYŐIDŐ MÁSODPERC-SZÁMLÁLÓ
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            screenTimeManager.tickOneSecond()
        }
    }

    // 3. SZÜNET ÉS SZEMKÍMÉLŐ PÁRBESZÉDABLAK (20-20-20 SZABÁLY)
    if (shouldBreak) {
        AlertDialog(
            onDismissRequest = { screenTimeManager.dismissBreak() },
            title = { Text("👀 Pihentesd a szemed!", fontWeight = FontWeight.Bold) },
            text = {
                Text("Ügyesen tanultál! Most nézz a távolba (legalább az ablakon ki) 20 másodpercig, és pislogj párat, hogy megpihenjen a szemed.")
            },
            confirmButton = {
                Button(onClick = { screenTimeManager.dismissBreak() }) {
                    Text("Kész, mehetünk tovább!")
                }
            }
        )
    }

    // NAPI LIMIT ELÉRVE FIGYELMEZTETÉS
    if (isLimitReached && currentTab != MainNavigationTab.PARENT_CORNER) {
        AlertDialog(
            onDismissRequest = { /* Nem zárható be csak szülői kóddal */ },
            title = { Text("⏰ Mára vége a tanulási időnek!", fontWeight = FontWeight.Bold) },
            text = {
                Text("Elérted a szüleid által beállított napi tanulási időkorlátot. Nagyszerű munkát végeztél ma, ideje mozogni egy jót a szabadban!")
            },
            confirmButton = {
                Button(onClick = { currentTab = MainNavigationTab.PARENT_CORNER }) {
                    Text("Szülői Sarok megnyitása")
                }
            }
        )
    }

    // KÉPERNYŐ-NAVIGÁCIÓ KEZELÉSE
    when {
        activeCertificate != null -> {
            CertificateScreen(
                certificate = activeCertificate!!,
                onBack = { activeCertificate = null }
            )
        }
        selectedCard != null -> {
            ArticleDetailScreen(
                card = selectedCard!!,
                repository = repository,
                ttsManager = ttsManager,
                onStartQuiz = { /* Kvíz indítása */ },
                onBack = { selectedCard = null }
            )
        }
        selectedGame == GameType.EXAM -> {
            ExamScreen(
                repository = repository,
                onOpenCard = { cardId ->
                    scope.launch {
                        val c = repository.getCardById(cardId)
                        if (c != null) {
                            selectedCard = c
                        }
                    }
                },
                onBack = { selectedGame = null }
            )
        }
        selectedGame == GameType.TIMELINE -> {
            TimelineGameScreen(
                onBack = { selectedGame = null }
            )
        }
        selectedGame == GameType.DUEL -> {
            var duelQuestions by remember { mutableStateOf<List<com.example.tudastar.data.model.QuizQuestion>>(emptyList()) }
            LaunchedEffect(Unit) {
                val card = repository.getCardsByCategory(com.example.tudastar.data.model.Category.ANIMALS).firstOrNull()
                duelQuestions = card?.quiz ?: listOf(
                    com.example.tudastar.data.model.QuizQuestion(
                        id = "d1",
                        question = "Melyik állat a leggyorsabb szárazföldi futó?",
                        options = listOf("Oroszlán", "Gepárd", "Gazella", "Ló"),
                        answer = 1,
                        explanation = "A gepárd akár 100-120 km/h sebességgel is tud futni."
                    ),
                    com.example.tudastar.data.model.QuizQuestion(
                        id = "d2",
                        question = "Melyik a legnagyobb emlős a Földön?",
                        options = listOf("Afrikai elefánt", "Kék bálna", "Zsiráf", "Jegesmedve"),
                        answer = 1,
                        explanation = "A kék bálna a valaha élt legnagyobb állat."
                    )
                )
            }
            DuelQuizScreen(
                questions = duelQuestions,
                onFinish = { _, _ -> selectedGame = null }
            )
        }
        else -> {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentTab == MainNavigationTab.EXPLORE,
                            onClick = {
                                currentTab = MainNavigationTab.EXPLORE
                                selectedGame = null
                            },
                            icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                            label = { Text("Felfedezés") }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainNavigationTab.EXAM,
                            onClick = {
                                currentTab = MainNavigationTab.EXAM
                                selectedGame = null
                            },
                            icon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                            label = { Text("Próbateszt") }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainNavigationTab.COMPANION,
                            onClick = {
                                currentTab = MainNavigationTab.COMPANION
                                selectedGame = null
                            },
                            icon = { Icon(Icons.Default.Pets, contentDescription = null) },
                            label = { Text("Pajtásom") }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainNavigationTab.GAMES,
                            onClick = {
                                currentTab = MainNavigationTab.GAMES
                                selectedGame = null
                            },
                            icon = { Icon(Icons.Default.SportsEsports, contentDescription = null) },
                            label = { Text("Játékok") }
                        )
                        NavigationBarItem(
                            selected = currentTab == MainNavigationTab.PARENT_CORNER,
                            onClick = {
                                currentTab = MainNavigationTab.PARENT_CORNER
                                selectedGame = null
                            },
                            icon = { Icon(Icons.Default.FamilyRestroom, contentDescription = null) },
                            label = { Text("Szülői") }
                        )
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    when (currentTab) {
                        MainNavigationTab.EXPLORE -> {
                            ExploreScreen(
                                repository = repository,
                                onCardClick = { selectedCard = it }
                            )
                        }
                        MainNavigationTab.EXAM -> {
                            ExamScreen(
                                repository = repository,
                                onOpenCard = { cardId ->
                                    scope.launch {
                                        val c = repository.getCardById(cardId)
                                        if (c != null) {
                                            selectedCard = c
                                        }
                                    }
                                },
                                onBack = { currentTab = MainNavigationTab.EXPLORE }
                            )
                        }
                        MainNavigationTab.COMPANION -> {
                            CompanionScreen(
                                companionManager = companionManager,
                                onBack = { currentTab = MainNavigationTab.EXPLORE }
                            )
                        }
                        MainNavigationTab.GAMES -> {
                            GamesHubScreen(
                                onSelectGame = { selectedGame = it }
                            )
                        }
                        MainNavigationTab.PARENT_CORNER -> {
                            ParentCornerScreen(
                                screenTimeManager = screenTimeManager,
                                onShowCertificate = { activeCertificate = it },
                                onBack = { currentTab = MainNavigationTab.EXPLORE }
                            )
                        }
                    }
                }
            }
        }
    }
}
