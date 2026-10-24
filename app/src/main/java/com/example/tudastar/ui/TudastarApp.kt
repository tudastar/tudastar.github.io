package com.example.tudastar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tudastar.AppContainer
import com.example.tudastar.TudastarApplication
import com.example.tudastar.data.model.practiceQuestions
import com.example.tudastar.logic.badges.BadgeCatalog
import com.example.tudastar.logic.badges.BadgeStat
import com.example.tudastar.logic.companion.PetCharacters
import com.example.tudastar.logic.games.DailyPuzzle
import com.example.tudastar.logic.games.OddOneOut
import com.example.tudastar.logic.games.SpellingDetective
import com.example.tudastar.logic.games.TeachPet
import com.example.tudastar.logic.games.TimesRace
import com.example.tudastar.data.local.DatabaseInitializer
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.logic.CertificateData
import com.example.tudastar.logic.CertificateGenerator
import com.example.tudastar.logic.companion.isUnlockedFor
import com.example.tudastar.ui.components.SplashContent
import com.example.tudastar.ui.theme.AppBackgroundLayer
import com.example.tudastar.ui.util.ReadingSettings
import com.example.tudastar.logic.games.HungaryMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.tudastar.ui.screens.*
import com.example.tudastar.ui.viewmodel.AppViewModelFactory
import com.example.tudastar.ui.viewmodel.ExamViewModel
import com.example.tudastar.ui.viewmodel.ExploreViewModel

/** Az app útvonalai. A kártya-azonosítók csak [a-z0-9_] karaktereket tartalmaznak, így URL-be tehetők. */
object Routes {
    const val EXPLORE = "explore"
    const val EXAM = "exam"
    const val COMPANION = "companion"
    const val GAMES = "games"
    const val PARENT = "parent"
    const val CARD = "card/{cardId}"
    const val CARD_QUIZ = "cardQuiz/{cardId}"
    const val BOOKMARKS = "bookmarks"
    const val CERTIFICATE = "certificate"
    const val REVIEW = "review"
    const val GAME = "game/{type}"
    const val PROFILE = "profile"
    const val BADGES = "badges"
    const val WRITE_CARD = "writeCard"
    const val TEACH = "teach/{cardId}"

    fun card(id: String) = "card/$id"
    fun cardQuiz(id: String) = "cardQuiz/$id"
    fun teach(id: String) = "teach/$id"
    fun game(type: GameType) = "game/${type.name}"
}

private const val SPLASH_MIN_MILLIS = 1500L

private enum class TopTab(val route: String, val label: String, val icon: ImageVector) {
    EXPLORE(Routes.EXPLORE, "Felfedezés", Icons.Default.Explore),
    EXAM(Routes.EXAM, "Próbateszt", Icons.Default.Quiz),
    COMPANION(Routes.COMPANION, "Pajtásom", Icons.Default.Pets),
    GAMES(Routes.GAMES, "Játékok", Icons.Default.SportsEsports),
    PARENT(Routes.PARENT, "Szülői", Icons.Default.FamilyRestroom)
}

/** Fülváltás: a fülek állapota (görgetés, félkész dolgozat) megmarad, a vissza gomb a Felfedezésre visz. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun TudastarApp(container: AppContainer) {
    val context = LocalContext.current
    val navController = rememberNavController()
    var isDatabaseReady by remember { mutableStateOf(false) }
    var splashTimeOver by remember { mutableStateOf(false) }

    // A felület csak a tananyag betöltése után jelenik meg (nincs üres lista az első indításkor)
    LaunchedEffect(Unit) {
        DatabaseInitializer.initializeIfNeeded(context, container.dbName)
        isDatabaseReady = true
    }
    // A nyitókép legalább egy rövid ideig látszik, akkor is, ha a tananyag gyorsan betöltődik
    LaunchedEffect(Unit) {
        delay(SPLASH_MIN_MILLIS)
        splashTimeOver = true
    }

    if (!isDatabaseReady || !splashTimeOver) {
        SplashContent()
        return
    }

    // Több gyerekprofil esetén: „Ki tanul most?”
    val app = context.applicationContext as TudastarApplication
    var askProfile by remember { mutableStateOf(!app.profileConfirmed && app.profileStore.profiles().size > 1) }
    if (askProfile) {
        ProfilePickerScreen(app.profileStore.profiles(), container.profile.id) { id ->
            if (id == container.profile.id) {
                app.profileConfirmed = true
                askProfile = false
            } else {
                context.findActivity()?.let { app.switchProfile(it, id) }
            }
        }
        return
    }

    // Kitüntetések: a korábbi haladás egyszeri beszámítása
    LaunchedEffect(Unit) {
        container.learningRewards.backfillBadges().badges.forEach { b ->
            toast(context, "${b.icon} Új kitüntetés: ${b.name}! +${BadgeCatalog.BONUS_STARS} ⭐")
        }
    }

    // A pajtás szükségletei akkor is fogynak, ha nem a pajtás képernyője látszik (a ❗ jelzéshez)
    LaunchedEffect(Unit) {
        while (true) {
            container.companionManager.refreshNeeds()
            delay(60_000)
        }
    }

    val screenTime = container.screenTimeManager
    val shouldBreak by screenTime.shouldTakeBreak.collectAsState()
    val isLimitReached by screenTime.isLimitReached.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = TopTab.entries.any { it.route == currentRoute }
    val useRail = LocalConfiguration.current.screenWidthDp >= 600

    // SZÜNET ÉS SZEMKÍMÉLŐ PÁRBESZÉDABLAK (20-20-20 SZABÁLY)
    if (shouldBreak) {
        AlertDialog(
            onDismissRequest = { screenTime.dismissBreak() },
            title = { Text("👀 Pihentesd a szemed!", fontWeight = FontWeight.Bold) },
            text = { Text("Ügyesen tanultál! Most nézz a távolba (legalább az ablakon ki) 20 másodpercig, és pislogj párat, hogy megpihenjen a szemed.") },
            confirmButton = { Button(onClick = { screenTime.dismissBreak() }) { Text("Kész, mehetünk tovább!") } }
        )
    }

    // NAPI LIMIT ELÉRVE: csak a Szülői sarok érhető el
    if (isLimitReached && currentRoute != Routes.PARENT && currentRoute != Routes.CERTIFICATE) {
        AlertDialog(
            onDismissRequest = { /* Nem zárható be, csak szülői kóddal */ },
            title = { Text("⏰ Mára vége a tanulási időnek!", fontWeight = FontWeight.Bold) },
            text = { Text("Elérted a szüleid által beállított napi tanulási időkorlátot. Nagyszerű munkát végeztél ma, ideje mozogni egy jót a szabadban!") },
            confirmButton = {
                Button(onClick = { navController.navigateToTab(Routes.PARENT) }) { Text("Szülői Sarok megnyitása") }
            }
        )
    }

    // A választott háttér (minta) a teljes app mögött
    AppBackgroundLayer(styleId = ReadingSettings.backgroundId)

    Scaffold(
        // A rendszersávokat a belső képernyők kezelik; itt csak az alsó navigációs sáv helyét hagyjuk ki
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTopLevel && !useRail) {
                NavigationBar {
                    TopTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            if (isTopLevel && useRail) {
                NavigationRail {
                    Spacer(modifier = Modifier.height(12.dp))
                    TopTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
            // Táblagépen a tartalom szélessége korlátozott, hogy a sorok olvashatók maradjanak
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                TudastarNavHost(
                    navController = navController,
                    container = container,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun TudastarNavHost(
    navController: NavHostController,
    container: AppContainer,
    modifier: Modifier
) {
    val repository = container.repository
    val rewards = container.learningRewards
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = Routes.EXPLORE, modifier = modifier) {
        composable(Routes.EXPLORE) {
            val viewModel: ExploreViewModel = viewModel(factory = AppViewModelFactory)
            val quest by container.dailyQuest.state.collectAsState()
            val pet by container.companionManager.petState.collectAsState()
            ExploreScreen(
                viewModel = viewModel,
                quest = quest,
                pet = pet,
                allTopicsFree = container.parentSettings.allTopicsFree,
                onUnlockTopic = { cat -> container.companionManager.unlockTopic(cat.name, cat.unlockPrice) },
                onCardClick = { navController.navigate(Routes.card(it.id)) },
                onOpenBookmarks = { navController.navigate(Routes.BOOKMARKS) },
                onOpenProfile = { navController.navigate(Routes.PROFILE) }
            )
        }
        composable(Routes.PROFILE) {
            val context = LocalContext.current
            ProfileScreen(
                companionManager = container.companionManager,
                parentSettings = container.parentSettings,
                onOpenCompanion = { navController.navigateToTab(Routes.COMPANION) },
                onOpenParent = { navController.navigateToTab(Routes.PARENT) },
                onBack = back,
                onOpenBadges = { navController.navigate(Routes.BADGES) },
                onWriteCard = { navController.navigate(Routes.WRITE_CARD) },
                onSwitchProfile = if (container.profileStore.profiles().size > 1) {
                    { context.findActivity()?.let { (context.applicationContext as TudastarApplication).switchProfile(it, container.profile.id, askAgain = true) } }
                } else null
            )
        }
        composable(Routes.BADGES) {
            BadgesScreen(badges = container.badges, onBack = back)
        }
        composable(Routes.WRITE_CARD) {
            CustomCardScreen(repository = repository, onWritten = { rewards.onCustomCardWritten() }, onBack = back)
        }
        composable(Routes.TEACH, arguments = listOf(navArgument("cardId") { type = NavType.StringType })) { entry ->
            val cardId = entry.arguments?.getString("cardId").orEmpty()
            val card by produceState<Card?>(initialValue = null, cardId) { value = repository.getCardById(cardId) }
            val pet = container.companionManager.petState.collectAsState().value
            card?.let { c ->
                MiniQuizScreen(
                    title = "🐾 Tanítsd meg a pajtásodat!",
                    intro = "${pet.name} elolvasta veled a kártyát, de még bizonytalan. Segíts neki: jól tudja?",
                    newRound = { TeachPet.round(c.practiceQuestions(), pet.name) },
                    onFinished = { correct, _ ->
                        val taught = container.gamesPrefs.getStringSet("taught_cards", emptySet()) ?: emptySet()
                        val first = c.id !in taught
                        if (first) container.gamesPrefs.edit().putStringSet("taught_cards", taught + c.id).apply()
                        rewards.onPetTaught(first, correct)
                    },
                    onBack = back,
                    replayLabel = null,
                    resultText = { ok, total -> if (ok == total) "${pet.name} mindent megtanult tőled! 🎓" else "$ok / $total – ${pet.name} sokat tanult tőled!" }
                )
            } ?: LoadingBox()
        }
        composable(Routes.EXAM) {
            val viewModel: ExamViewModel = viewModel(factory = AppViewModelFactory)
            ExamScreen(
                viewModel = viewModel,
                onOpenCard = { navController.navigate(Routes.card(it)) },
                onOpenReview = { navController.navigate(Routes.REVIEW) },
                onBack = { navController.navigateToTab(Routes.EXPLORE) }
            )
        }
        composable(Routes.COMPANION) {
            val context = LocalContext.current
            CompanionScreen(
                companionManager = container.companionManager,
                onBack = { navController.navigateToTab(Routes.EXPLORE) },
                onCared = { rewards.onPetCared().badges.forEach { b -> toast(context, "${b.icon} Új kitüntetés: ${b.name}! +${BadgeCatalog.BONUS_STARS} ⭐") } }
            )
        }
        composable(Routes.GAMES) {
            GamesHubScreen(
                onSelectGame = { type ->
                    if (type == GameType.EXAM) navController.navigateToTab(Routes.EXAM) else navController.navigate(Routes.game(type))
                }
            )
        }
        composable(Routes.PARENT) {
            val context = LocalContext.current
            ParentCornerScreen(
                screenTimeManager = container.screenTimeManager,
                parentSettings = container.parentSettings,
                repository = repository,
                companionManager = container.companionManager,
                dailyQuest = container.dailyQuest,
                reminderScheduler = container.reminderScheduler,
                onShowCertificate = { navController.navigate(Routes.CERTIFICATE) },
                onOpenCard = { navController.navigate(Routes.card(it)) },
                onBack = { navController.navigateToTab(Routes.EXPLORE) },
                badges = container.badges,
                profileStore = container.profileStore,
                onSwitchProfile = { id -> context.findActivity()?.let { (context.applicationContext as TudastarApplication).switchProfile(it, id) } }
            )
        }
        composable(Routes.CARD, arguments = listOf(navArgument("cardId") { type = NavType.StringType })) { entry ->
            val cardId = entry.arguments?.getString("cardId").orEmpty()
            val card by produceState<Card?>(initialValue = null, cardId) { value = repository.getCardById(cardId) }
            card?.let {
                ArticleDetailScreen(
                    card = it,
                    repository = repository,
                    ttsManager = container.ttsManager,
                    onCardRead = { c -> rewards.onCardRead(c) },
                    onStartQuiz = { c -> navController.navigate(Routes.cardQuiz(c.id)) },
                    onBack = back,
                    onTeachPet = if (it.quiz.isNotEmpty()) { c -> navController.navigate(Routes.teach(c.id)) } else null
                )
            } ?: LoadingBox()
        }
        composable(Routes.CARD_QUIZ, arguments = listOf(navArgument("cardId") { type = NavType.StringType })) { entry ->
            val cardId = entry.arguments?.getString("cardId").orEmpty()
            val card by produceState<Card?>(initialValue = null, cardId) { value = repository.getCardById(cardId) }
            card?.let {
                CardQuizScreen(
                    card = it,
                    onFinished = { correct, total, mistakes -> rewards.onCardQuizFinished(it, correct, total, mistakes) },
                    onBack = back
                )
            } ?: LoadingBox()
        }
        composable(Routes.BOOKMARKS) {
            BookmarksScreen(
                repository = repository,
                onCardClick = { navController.navigate(Routes.card(it.id)) },
                onBack = back
            )
        }
        composable(Routes.REVIEW) {
            ReviewScreen(repository = repository, rewards = rewards, onBack = back)
        }
        composable(Routes.CERTIFICATE) {
            val certificate by produceState<CertificateData?>(initialValue = null) {
                val stats = repository.getLearningStats()
                value = CertificateGenerator.createHonorCertificate(
                    childName = container.parentSettings.childName,
                    categoryName = "Minden Tantárgy és Tudomány",
                    stars = container.companionManager.petState.value.totalStarsEarned,
                    cardsRead = stats.cardsRead,
                    quizzesCompleted = stats.quizzesCompleted
                )
            }
            certificate?.let { CertificateScreen(certificate = it, onBack = back) } ?: LoadingBox()
        }
        composable(Routes.GAME, arguments = listOf(navArgument("type") { type = NavType.StringType })) { entry ->
            val type = runCatching { GameType.valueOf(entry.arguments?.getString("type").orEmpty()) }.getOrNull()
            val pet by container.companionManager.petState.collectAsState()
            val isUnlocked: (Category) -> Boolean = { it.isUnlockedFor(pet, container.parentSettings.allTopicsFree) }
            when (type) {
                GameType.TOPIC_QUIZ -> TopicQuizScreen(
                    isUnlocked = isUnlocked,
                    loadQuestions = { topics, count -> repository.getPracticeQuestions(topics, count) },
                    onFinished = { correct, mistakes ->
                        rewards.onTopicQuizFinished(correct, mistakes.map { it.cardId to it.question.id })
                    },
                    onBack = back
                )
                GameType.TRUE_FALSE -> TrueFalseScreen(
                    loadQuestions = { repository.getPracticeQuestions(Category.displayOrder.filter(isUnlocked), 12) },
                    onFinished = { score, mistakes ->
                        rewards.onGameFinished(score, mistakes.map { it.cardId to it.question.id })
                    },
                    onBack = back
                )
                GameType.MAP_QUIZ -> {
                    val context = LocalContext.current
                    MapQuizScreen(
                        loadMap = {
                            withContext(Dispatchers.IO) {
                                HungaryMap.parse(context.assets.open("map/hungary_map.json").bufferedReader().use { it.readText() })
                            }
                        },
                        onFinished = { score -> rewards.onGameFinished(score, extra = mapOf(BadgeStat.MAP to score)) },
                        onBack = back
                    )
                }
                GameType.SAYINGS -> SayingsScreen(
                    onFinished = { score -> rewards.onGameFinished(score) },
                    onBack = back
                )
                GameType.LETTER_HUNT -> LetterHuntScreen(
                    loadWords = { repository.getScrambleWords() },
                    onFinished = { stars -> rewards.onGameFinished(stars) },
                    onBack = back
                )
                GameType.TIMELINE -> TimelineGameScreen(
                    onWin = { rewards.onGameFinished(stars = 5).message() },
                    onBack = back
                )
                GameType.DUEL -> DuelRoute(container, onExit = back)
                GameType.MEMORY -> MemoryGameScreen(
                    isUnlocked = isUnlocked,
                    loadPairs = { category -> repository.getMemoryPairs(category) },
                    onFinished = { stars -> rewards.onGameFinished(stars) },
                    onBack = back
                )
                GameType.SCRAMBLE -> ScrambleGameScreen(
                    loadWords = { repository.getScrambleWords() },
                    onFinished = { stars -> rewards.onGameFinished(stars) },
                    onBack = back
                )
                GameType.LIGHTNING -> LightningQuizScreen(
                    loadQuestions = { repository.getRandomPracticeQuestions(60, curriculumOnly = false) },
                    onFinished = { score, mistakes ->
                        rewards.onGameFinished(score / 2, mistakes.map { it.cardId to it.question.id })
                    },
                    onBack = back
                )
                GameType.MENTAL_MATH -> MentalMathScreen(
                    onFinished = { stars -> rewards.onGameFinished(stars) },
                    onBack = back
                )
                GameType.SPELLING -> MiniQuizScreen(
                    title = "🔍 Helyesírás-detektív",
                    intro = "Nyomozz! Melyik alak a helyes?",
                    newRound = { SpellingDetective.round(10) },
                    onFinished = { correct, _ -> rewards.onGameFinished(correct, extra = mapOf(BadgeStat.SPELLING to correct)) },
                    onBack = back
                )
                GameType.ODD_ONE_OUT -> MiniQuizScreen(
                    title = "🥚 Kakukktojás",
                    intro = "Három szó összetartozik, egy kilóg a sorból. Melyik?",
                    newRound = { OddOneOut.round(10) },
                    onFinished = { correct, _ -> rewards.onGameFinished(correct) },
                    onBack = back
                )
                GameType.TIMES_RACE -> {
                    val pet by container.companionManager.petState.collectAsState()
                    TimesRaceScreen(
                        petIcon = PetCharacters.icon(pet.characterId),
                        petName = pet.name,
                        onFinished = { won, _ -> rewards.onGameFinished(TimesRace.stars(won)) },
                        onBack = back
                    )
                }
                GameType.DAILY_PUZZLE -> DailyPuzzleRoute(container, onBack = back)
                GameType.EXAM, null -> LaunchedEffect(Unit) { back() }
            }
        }
    }
}

@Composable
private fun DuelRoute(container: AppContainer, onExit: () -> Unit) {
    var duelRound by remember { mutableIntStateOf(0) }
    var duelQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    LaunchedEffect(duelRound) {
        isLoading = true
        duelQuestions = container.repository.getRandomQuestions(10)
        isLoading = false
    }
    DuelQuizScreen(
        questions = duelQuestions,
        isLoading = isLoading,
        onPlayAgain = { duelRound++ },
        onExit = onExit
    )
}

/** Napi rejtvény: naponta egyszer jár érte bónusz, a sorozat (egymást követő napok) nő. */
@Composable
private fun DailyPuzzleRoute(container: AppContainer, onBack: () -> Unit) {
    val prefs = container.gamesPrefs
    val today = java.time.LocalDate.now().toString()
    val yesterday = java.time.LocalDate.now().minusDays(1).toString()
    val solvedToday = prefs.getString("puzzle_last_day", null) == today
    MiniQuizScreen(
        title = "🧩 Napi rejtvény",
        intro = if (solvedToday) "A mai rejtvényt már megfejtetted – most csak gyakorlásként játszhatod. Holnap új jön!"
        else "Minden nap új rejtvény! Fejtsd meg, és jár a napi bónusz: +${DailyPuzzle.BONUS_STARS} ⭐",
        newRound = { DailyPuzzle.forDay(today) },
        onFinished = { correct, _ ->
            if (prefs.getString("puzzle_last_day", null) == today) {
                null
            } else {
                val streak = DailyPuzzle.nextStreak(prefs.getInt("puzzle_streak", 0), prefs.getString("puzzle_last_day", null), today, yesterday)
                prefs.edit().putString("puzzle_last_day", today).putInt("puzzle_streak", streak).apply()
                container.learningRewards.onGameFinished(correct + DailyPuzzle.BONUS_STARS, extra = mapOf(BadgeStat.PUZZLE to 1))
            }
        },
        onBack = onBack,
        replayLabel = null,
        resultText = { c, t -> "$c / $t helyes • 🔥 ${prefs.getInt("puzzle_streak", 1)} napos rejtvénysorozat" }
    )
}

private fun toast(context: android.content.Context, text: String) =
    android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_LONG).show()

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
