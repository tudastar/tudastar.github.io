package com.example.tudastar

import android.app.Activity
import android.app.Application
import android.content.Intent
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
import com.example.tudastar.notifications.QuestReminderScheduler
import com.example.tudastar.ui.util.KaraokeTtsManager
import com.example.tudastar.ui.util.ReadingSettings
import com.example.tudastar.ui.util.SoundManager

/**
 * Az app közös objektumai az aktív gyerekprofilhoz. Profilváltáskor új példány készül
 * (saját adatbázis, pajtás, csillagok, napi küldetés).
 */
class AppContainer(app: Application, val profileStore: ProfileStore, val profile: ChildProfile) {
    val dbName = ProfileNames.database(profile.id)
    private fun prefs(base: String) = ProfileNames.prefs(base, profile.id)

    val repository = TudastarRepository(app, dbName)
    val screenTimeManager = ScreenTimeManager(app, prefs("tudastar_screentime"))
    val companionManager = CompanionManager(app, prefs("tudastar_companion"))
    val parentSettings = ParentSettings(app, profileStore)
    val dailyQuest = DailyQuestManager(app, prefs("tudastar_daily"))
    val badges = BadgeManager(app, prefs("tudastar_badges"))
    val gamesPrefs = app.getSharedPreferences(prefs("tudastar_games"), android.content.Context.MODE_PRIVATE)
    val learningRewards = LearningRewards(repository, companionManager, dailyQuest, badges)
    val reminderScheduler = QuestReminderScheduler(app)
    val ttsManager by lazy { KaraokeTtsManager(app) }
}

class TudastarApplication : Application() {

    lateinit var container: AppContainer
        private set

    lateinit var profileStore: ProfileStore
        private set

    /** Több profil esetén induláskor megkérdezzük, ki tanul (folyamatonként egyszer). */
    var profileConfirmed = false

    override fun onCreate() {
        super.onCreate()
        profileStore = ProfileStore(this)
        SoundManager.init(this)
        loadProfile(profileStore.current())
        container.reminderScheduler.applySchedule()
    }

    private fun loadProfile(profile: ChildProfile) {
        ReadingSettings.init(this, ProfileNames.prefs("tudastar_reading", profile.id))
        container = AppContainer(this, profileStore, profile)
    }

    /** Profilváltás: új konténer, és a felület teljesen újraindul (a ViewModel-ek is). */
    fun switchProfile(activity: Activity, profileId: String, askAgain: Boolean = false) {
        container.screenTimeManager.flush()
        profileStore.currentId = profileId
        profileConfirmed = !askAgain
        loadProfile(profileStore.current())
        activity.startActivity(
            Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        activity.finish()
    }
}
