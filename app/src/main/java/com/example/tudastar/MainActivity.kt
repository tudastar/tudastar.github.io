package com.example.tudastar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.tudastar.data.local.DatabaseInitializer
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.repository.SearchRepository
import com.example.tudastar.logic.CertificateData
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.logic.progress.LearningRewards
import com.example.tudastar.logic.screentime.ScreenTimeManager
import com.example.tudastar.ui.screens.*
import com.example.tudastar.ui.util.KaraokeTtsManager
import com.example.tudastar.ui.util.ReadingSettings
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
    private lateinit var parentSettings: ParentSettings
    private lateinit var learningRewards: LearningRewards

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ReadingSettings.init(this)
        repository = SearchRepository(this)
        ttsManager = KaraokeTtsManager(this)
        screenTimeManager = ScreenTimeManager(this)
        companionManager = CompanionManager(this)
        parentSettings = ParentSettings(this)
        learningRewards = LearningRewards(repository, companionManager)

        // KÉPERNYŐIDŐ: csak akkor számol, amikor az app ténylegesen előtérben van
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(1000)
                    screenTimeManager.tickOneSecond()
                }
            }
        }

        setContent {
            MaterialTheme {
                TudastarApp(
                    repository = repository,
                    ttsManager = ttsManager,
                    screenTimeManager = screenTimeManager,
                    companionManager = companionManager,
                    parentSettings = parentSettings,
                    learningRewards = learningRewards
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        screenTimeManager.flush()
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
    companionManager: CompanionManager,
    parentSettings: ParentSettings,
    learningRewards: LearningRewards
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var isDatabaseReady by remember { mutableStateOf(false) }
    var currentTab by remember { mutableStateOf(MainNavigationTab.EXPLORE) }
    var selectedCard by remember { mutableStateOf<Card?>(null) }
    var quizCard by remember { mutableStateOf<Card?>(null) }
    var showBookmarks by remember { mutableStateOf(false) }
    var selectedGame by remember { mutableStateOf<GameType?>(null) }
    var activeCertificate by remember { mutableStateOf<CertificateData?>(null) }

    // A képernyők állapota itt él, így kártyamegnyitás után is megmarad
    val examSession = remember { ExamSession() }
    val exploreState = remember { ExploreState() }

    val shouldBreak by screenTimeManager.shouldTakeBreak.collectAsState()
    val isLimitReached by screenTimeManager.isLimitReached.collectAsState()

    // 1. ADATBÁZIS INICIALIZÁLÁSA: a felület csak a betöltés után jelenik meg
    LaunchedEffect(Unit) {
        DatabaseInitializer.initializeIfNeeded(context)
        isDatabaseReady = true
    }

    fun openCardById(cardId: String) {
        scope.launch {
            repository.getCardById(cardId)?.let { selectedCard = it }
        }
    }

    // 2. RENDSZER VISSZA GOMB: mindig egy szinttel feljebb lép, nem zárja be az appot
    BackHandler(
        enabled = activeCertificate != null || quizCard != null || selectedCard != null ||
            showBookmarks || selectedGame != null || currentTab != MainNavigationTab.EXPLORE
    ) {
        when {
            activeCertificate != null -> activeCertificate = null
            quizCard != null -> quizCard = null
            selectedCard != null -> selectedCard = null
            showBookmarks -> showBookmarks = false
            selectedGame != null -> selectedGame = null
            else -> currentTab = MainNavigationTab.EXPLORE
        }
    }

    if (!isDatabaseReady) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📚", fontSize = 56.sp)
                Spacer(modifier = Modifier.height(12.dp))
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("A tananyag betöltése...", fontWeight = FontWeight.SemiBold)
            }
        }
        return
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
                Button(onClick = {
                    activeCertificate = null
                    quizCard = null
                    selectedCard = null
                    showBookmarks = false
                    selectedGame = null
                    currentTab = MainNavigationTab.PARENT_CORNER
                }) {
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
        quizCard != null -> {
            val card = quizCard!!
            CardQuizScreen(
                card = card,
                onFinished = { correct, total, mistakes ->
                    learningRewards.onCardQuizFinished(card, correct, total, mistakes)
                },
                onBack = { quizCard = null }
            )
        }
        selectedCard != null -> {
            ArticleDetailScreen(
                card = selectedCard!!,
                repository = repository,
                ttsManager = ttsManager,
                onCardRead = { learningRewards.onCardRead(it) },
                onStartQuiz = { quizCard = it },
                onBack = { selectedCard = null }
            )
        }
        showBookmarks -> {
            BookmarksScreen(
                repository = repository,
                onCardClick = { selectedCard = it },
                onBack = { showBookmarks = false }
            )
        }
        selectedGame == GameType.EXAM -> {
            ExamScreen(
                session = examSession,
                repository = repository,
                onExamFinished = { category, items, result, duration ->
                    learningRewards.onExamFinished(category, items, result, duration)
                },
                onOpenCard = { openCardById(it) },
                onBack = { selectedGame = null }
            )
        }
        selectedGame == GameType.TIMELINE -> {
            TimelineGameScreen(
                onWin = { learningRewards.onTimelineWon().message() },
                onBack = { selectedGame = null }
            )
        }
        selectedGame == GameType.DUEL -> {
            var duelRound by remember { mutableIntStateOf(0) }
            var duelQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
            var isLoading by remember { mutableStateOf(true) }
            LaunchedEffect(duelRound) {
                isLoading = true
                duelQuestions = repository.getRandomQuestions(10)
                isLoading = false
            }
            DuelQuizScreen(
                questions = duelQuestions,
                isLoading = isLoading,
                onPlayAgain = { duelRound++ },
                onExit = { selectedGame = null }
            )
        }
        else -> {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        MainNavigationTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    selectedGame = null
                                },
                                icon = { Icon(tab.icon(), contentDescription = null) },
                                label = { Text(tab.label()) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    when (currentTab) {
                        MainNavigationTab.EXPLORE -> {
                            ExploreScreen(
                                state = exploreState,
                                repository = repository,
                                onCardClick = { selectedCard = it },
                                onOpenBookmarks = { showBookmarks = true }
                            )
                        }
                        MainNavigationTab.EXAM -> {
                            ExamScreen(
                                session = examSession,
                                repository = repository,
                                onExamFinished = { category, items, result, duration ->
                                    learningRewards.onExamFinished(category, items, result, duration)
                                },
                                onOpenCard = { openCardById(it) },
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
                                parentSettings = parentSettings,
                                repository = repository,
                                companionManager = companionManager,
                                onShowCertificate = { activeCertificate = it },
                                onOpenCard = { openCardById(it) },
                                onBack = { currentTab = MainNavigationTab.EXPLORE }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun MainNavigationTab.icon() = when (this) {
    MainNavigationTab.EXPLORE -> Icons.Default.Explore
    MainNavigationTab.EXAM -> Icons.Default.Quiz
    MainNavigationTab.COMPANION -> Icons.Default.Pets
    MainNavigationTab.GAMES -> Icons.Default.SportsEsports
    MainNavigationTab.PARENT_CORNER -> Icons.Default.FamilyRestroom
}

private fun MainNavigationTab.label() = when (this) {
    MainNavigationTab.EXPLORE -> "Felfedezés"
    MainNavigationTab.EXAM -> "Próbateszt"
    MainNavigationTab.COMPANION -> "Pajtásom"
    MainNavigationTab.GAMES -> "Játékok"
    MainNavigationTab.PARENT_CORNER -> "Szülői"
}
