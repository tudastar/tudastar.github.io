package com.example.tudastar.notifications

/**
 * Napi tanulási emlékeztető. Androidon AlarmManager + értesítés; a böngészős változatban nem érhető el
 * (isSupported = false, a Szülői sarok ilyenkor elrejti a beállítást).
 */
interface QuestReminderScheduler {
    val isSupported: Boolean
    var isEnabled: Boolean

    /** Az emlékeztető órája (0–23). */
    var hourOfDay: Int

    /** A beállítások szerint ütemez vagy töröl. */
    fun applySchedule()
    fun ensureChannel()
}

/** Emlékeztető nélküli platform (böngésző): a beállítás nem jelenik meg. */
class NoReminderScheduler : QuestReminderScheduler {
    override val isSupported = false
    override var isEnabled = false
    override var hourOfDay = 17
    override fun applySchedule() {}
    override fun ensureChannel() {}
}
