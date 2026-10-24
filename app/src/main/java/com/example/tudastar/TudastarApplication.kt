package com.example.tudastar

import android.app.Application
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.logic.progress.DailyQuestManager
import com.example.tudastar.logic.progress.LearningRewards
import com.example.tudastar.logic.screentime.ScreenTimeManager
import com.example.tudastar.notifications.QuestReminderScheduler
import com.example.tudastar.ui.util.KaraokeTtsManager
import com.example.tudastar.ui.util.ReadingSettings
import com.example.tudastar.ui.util.SoundManager

/** Az app közös objektumai. Egy példány él a folyamat teljes élettartama alatt. */
class AppContainer(app: Application) {
    val repository = TudastarRepository(app)
    val screenTimeManager = ScreenTimeManager(app)
    val companionManager = CompanionManager(app)
    val parentSettings = ParentSettings(app)
    val dailyQuest = DailyQuestManager(app)
    val learningRewards = LearningRewards(repository, companionManager, dailyQuest)
    val reminderScheduler = QuestReminderScheduler(app)
    val ttsManager by lazy { KaraokeTtsManager(app) }
}

class TudastarApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ReadingSettings.init(this)
        SoundManager.init(this)
        container = AppContainer(this)
        container.reminderScheduler.applySchedule()
    }
}
