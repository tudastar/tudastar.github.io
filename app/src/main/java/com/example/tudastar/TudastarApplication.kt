package com.example.tudastar

import android.app.Application
import com.example.tudastar.platform.AndroidPlatform

/** Az Android app: létrehozza a közös AppSession-t (profilok, aktív profil konténere). */
class TudastarApplication : Application() {

    lateinit var session: AppSession
        private set

    override fun onCreate() {
        super.onCreate()
        session = AppSession(AndroidPlatform(this))
        session.container.reminderScheduler.applySchedule()
    }
}
