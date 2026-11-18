package com.example.tudastar.logic

import com.example.tudastar.platform.Time
import com.example.tudastar.platform.HuDates

data class CertificateData(
    val id: String,
    val childName: String,
    val title: String,
    val subtitle: String,
    val achievementText: String,
    val stars: Int,
    val cardsRead: Int,
    val quizzesCompleted: Int,
    val dateString: String,
    val badgeIcon: String = "🏆"
)

object CertificateGenerator {

    fun createHonorCertificate(
        childName: String,
        categoryName: String,
        stars: Int,
        cardsRead: Int,
        quizzesCompleted: Int
    ): CertificateData {
        val today = HuDates.long(Time.today())
        return CertificateData(
            id = "cert_${Time.nowMillis()}",
            childName = if (childName.isBlank()) "Kis Felfedező" else childName,
            title = "DÍCSÉRŐ OKLEVÉL",
            subtitle = "Kiemelkedő szorgalomért és tudásszomjért",
            achievementText = "Sikeresen elsajátította a(z) $categoryName témakör legfontosabb ismereteit, és kiváló eredménnyel teljesítette a kvízpróbákat!",
            stars = stars,
            cardsRead = cardsRead,
            quizzesCompleted = quizzesCompleted,
            dateString = today,
            badgeIcon = "🌟"
        )
    }
}
