package com.example.tudastar.logic.games

data class TimelineEvent(
    val id: String,
    val title: String,
    val year: Int,
    val yearDisplay: String,
    val description: String,
    val category: String
)

object TimelineGameData {

    val allEvents = listOf(
        TimelineEvent("tl_01", "A kerék feltalálása", -3500, "i. e. 3500", "Mezopotámiában használták először a kereket kocsikhoz és fazekassághoz.", "Találmányok"),
        TimelineEvent("tl_02", "Az első ókori olimpia", -776, "i. e. 776", "Görögországban megrendezték az első feljegyzett olimpiai játékokat.", "Történelem"),
        TimelineEvent("tl_03", "A magyar honfoglalás", 896, "896", "Árpád vezér vezetésével a magyar törzsek letelepedtek a Kárpát-medencében.", "Történelem"),
        TimelineEvent("tl_04", "Magyar államalapítás", 1000, "1000", "Szent István királyt megkoronázták, megalapítva a keresztény Magyar Királyságot.", "Történelem"),
        TimelineEvent("tl_05", "Gutenberg és a könyvnyomtatás", 1440, "1440", "A mozgatható betűkkel való nyomtatás elterjesztette a könyveket és a tudást.", "Találmányok"),
        TimelineEvent("tl_06", "Amerika felfedezése", 1492, "1492", "Kolumbusz Kristóf hajóival elérte az amerikai kontinenst.", "Történelem"),
        TimelineEvent("tl_07", "A gőzgép tökéletesítése", 1769, "1769", "James Watt gőzgépe elindította az ipari forradalmat a gyárakban és a vasúton.", "Találmányok"),
        TimelineEvent("tl_08", "1848-as forradalom és szabadságharc", 1848, "1848", "Petőfi Sándor, Kossuth Lajos és a márciusi ifjak kiálltak a magyar szabadságért.", "Történelem"),
        TimelineEvent("tl_09", "A telefon feltalálása", 1876, "1876", "Graham Bell szabadalmaztatta a telefont, Puskás Tivadar pedig a telefonközpontot.", "Találmányok"),
        TimelineEvent("tl_10", "Az első motoros repülőgép", 1903, "1903", "A Wright fivérek sikeresen a levegőbe emelkedtek motoros repülőgépükkel.", "Találmányok"),
        TimelineEvent("tl_11", "C-vitamin felfedezése", 1928, "1928", "Szent-Györgyi Albert szegedi paprikából vonta ki a C-vitamint (Nobel-díj).", "Tudomány"),
        TimelineEvent("tl_12", "Az első ember a Holdon", 1969, "1969", "Neil Armstrong az Apollo 11 küldetéssel a Hold felszínére lépett.", "Világűr"),
        TimelineEvent("tl_13", "A Rubik-kocka feltalálása", 1974, "1974", "Rubik Ernő megalkotta a világ leghíresebb térbeli logikai játékát.", "Találmányok"),
        TimelineEvent("tl_14", "A Világháló (WWW) születése", 1989, "1989", "Tim Berners-Lee kifejlesztette a modern internet alapját képező webet.", "Technika")
    )

    fun getNewRound(count: Int = 4): List<TimelineEvent> {
        return allEvents.shuffled().take(count)
    }

    fun isCorrectOrder(events: List<TimelineEvent>): Boolean {
        for (i in 0 until events.size - 1) {
            if (events[i].year > events[i + 1].year) {
                return false
            }
        }
        return true
    }
}
