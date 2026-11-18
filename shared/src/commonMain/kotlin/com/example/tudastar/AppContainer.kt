package com.example.tudastar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.badges.BadgeManager
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.logic.profile.ChildProfile
import com.example.tudastar.logic.profile.ProfileNames
import com.example.tudastar.logic.profile.ProfileStore
import com.example.tudastar.logic.progress.DailyQuestManager
import com.example.tudastar.logic.progress.LearningRewards
import com.example.tudastar.logic.screentime.ScreenTimeManager
import com.example.tudastar.platform.Platform
import com.example.tudastar.ui.util.ReadingSettings
import com.example.tudastar.ui.util.SoundManager

/**
 * Az app közös objektumai az aktív gyerekprofilhoz. Profilváltáskor új példány készül
 * (saját adattár, pajtás, csillagok, napi küldetés).
 */
class AppContainer(val platform: Platform, val profileStore: ProfileStore, val profile: ChildProfile) {
    val dbName = ProfileNames.database(profile.id)
    private fun prefs(base: String) = ProfileNames.prefs(base, profile.id)

    val repository = TudastarRepository(platform.store(dbName), platform.ioDispatcher)
    val screenTimeManager = ScreenTimeManager(platform, prefs("tudastar_screentime"))
    val companionManager = CompanionManager(platform, prefs("tudastar_companion"))
    val parentSettings = ParentSettings(platform, profileStore)
    val dailyQuest = DailyQuestManager(platform, prefs("tudastar_daily"))
    val badges = BadgeManager(platform, prefs("tudastar_badges"))
    val gamesPrefs = platform.prefs(prefs("tudastar_games"))
    val learningRewards = LearningRewards(repository, companionManager, dailyQuest, badges)
    val reminderScheduler = platform.createReminderScheduler()
    val ttsManager by lazy { platform.createTts() }
}

/**
 * Az app futása: a profilok és az aktív profil konténere. Profilváltáskor a konténer lecserélődik,
 * és a felület (navigáció, ViewModel-ek) teljesen újraépül.
 */
class AppSession(val platform: Platform) {

    val profileStore = ProfileStore(platform)

    /** Több profil esetén induláskor megkérdezzük, ki tanul (indításonként egyszer). */
    var profileConfirmed = false

    var container: AppContainer by mutableStateOf(load(profileStore.current()))
        private set

    init {
        SoundManager.init(platform.sounds)
    }

    private fun load(profile: ChildProfile): AppContainer {
        ReadingSettings.init(platform, ProfileNames.prefs("tudastar_reading", profile.id))
        return AppContainer(platform, profileStore, profile)
    }

    /** Profilváltás: új konténer, a felület újraindul. [askAgain]: újra megjelenik a „Ki tanul most?” választó. */
    fun switchProfile(profileId: String, askAgain: Boolean = false) {
        container.screenTimeManager.flush()
        profileStore.currentId = profileId
        profileConfirmed = !askAgain
        container = load(profileStore.current())
    }
}

/** A futó AppSession a felület számára (profilváltás, platform-szolgáltatások). */
val LocalAppSession = staticCompositionLocalOf<AppSession> { error("Nincs AppSession") }
