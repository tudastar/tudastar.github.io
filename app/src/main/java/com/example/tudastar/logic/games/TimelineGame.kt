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
        TimelineEvent("tl_01", "A kerék feltalálása", -3500, "i. e. 3500 körül", "Mezopotámiában használták először a kereket kocsikhoz és fazekassághoz.", "Találmányok"),
        TimelineEvent("tl_15", "A gízai nagy piramis", -2560, "i. e. 2560 körül", "Hufu fáraó sírjául épült Egyiptomban; az ókori világ hét csodájának egyike.", "Történelem"),
        TimelineEvent("tl_02", "Az első ókori olimpia", -776, "i. e. 776", "Görögországban megrendezték az első feljegyzett olimpiai játékokat.", "Történelem"),
        TimelineEvent("tl_16", "Róma alapítása (a monda szerint)", -753, "i. e. 753", "A legenda szerint Romulus alapította a várost a Tiberis partján.", "Történelem"),
        TimelineEvent("tl_03", "A magyar honfoglalás", 896, "895–896", "Árpád vezér vezetésével a magyar törzsek letelepedtek a Kárpát-medencében.", "Történelem"),
        TimelineEvent("tl_04", "Magyar államalapítás", 1000, "1000", "Szent István királyt megkoronázták, megalapítva a keresztény Magyar Királyságot.", "Történelem"),
        TimelineEvent("tl_17", "Az Aranybulla", 1222, "1222", "II. András király kiadta az Aranybullát, amely a nemesek jogait rögzítette.", "Történelem"),
        TimelineEvent("tl_18", "A tatárjárás", 1241, "1241–1242", "A muhi csata után a tatárok végigpusztították az országot; IV. Béla újjáépítette.", "Történelem"),
        TimelineEvent("tl_05", "Gutenberg és a könyvnyomtatás", 1440, "1440 körül", "A mozgatható betűkkel való nyomtatás elterjesztette a könyveket és a tudást.", "Találmányok"),
        TimelineEvent("tl_19", "A nándorfehérvári diadal", 1456, "1456", "Hunyadi János legyőzte a török sereget; ennek emlékére szól a déli harangszó.", "Történelem"),
        TimelineEvent("tl_20", "Mátyás királlyá választása", 1458, "1458", "Hunyadi Mátyást a befagyott Duna jegén kiáltották ki királlyá.", "Történelem"),
        TimelineEvent("tl_06", "Amerika felfedezése", 1492, "1492", "Kolumbusz Kristóf hajóival elérte az amerikai kontinenst.", "Történelem"),
        TimelineEvent("tl_21", "A mohácsi csata", 1526, "1526", "A török sereg legyőzte a magyar hadat; II. Lajos király is életét vesztette.", "Történelem"),
        TimelineEvent("tl_22", "Eger ostroma", 1552, "1552", "Dobó István vezetésével az egri vár védői visszaverték a török sereget.", "Történelem"),
        TimelineEvent("tl_23", "A Rákóczi-szabadságharc kezdete", 1703, "1703", "II. Rákóczi Ferenc vezetésével szabadságharc indult a Habsburgok ellen.", "Történelem"),
        TimelineEvent("tl_07", "A gőzgép tökéletesítése", 1769, "1769", "James Watt gőzgépe elindította az ipari forradalmat a gyárakban és a vasúton.", "Találmányok"),
        TimelineEvent("tl_24", "A Magyar Tudományos Akadémia alapítása", 1825, "1825", "Széchenyi István egyévi jövedelmét ajánlotta fel a tudós társaság megalapítására.", "Történelem"),
        TimelineEvent("tl_08", "1848-as forradalom és szabadságharc", 1848, "1848", "Petőfi Sándor, Kossuth Lajos és a márciusi ifjak kiálltak a magyar szabadságért.", "Történelem"),
        TimelineEvent("tl_25", "A Lánchíd átadása", 1849, "1849", "Elkészült Pest és Buda első állandó hídja, Széchenyi István kezdeményezésére.", "Történelem"),
        TimelineEvent("tl_26", "Budapest egyesítése", 1873, "1873", "Pest, Buda és Óbuda egyesülésével létrejött Budapest.", "Történelem"),
        TimelineEvent("tl_09", "A telefon feltalálása", 1876, "1876", "Graham Bell szabadalmaztatta a telefont, Puskás Tivadar pedig a telefonközpontot.", "Találmányok"),
        TimelineEvent("tl_27", "Edison izzólámpája", 1879, "1879", "Thomas Edison tartósan világító szénszálas izzót mutatott be.", "Találmányok"),
        TimelineEvent("tl_28", "Az első benzinmotoros autó", 1886, "1886", "Karl Benz szabadalmaztatta háromkerekű, benzinmotoros járművét.", "Találmányok"),
        TimelineEvent("tl_29", "Az első mozielőadás", 1895, "1895", "A Lumière fivérek Párizsban mutatták be először filmjeiket a közönségnek.", "Találmányok"),
        TimelineEvent("tl_30", "A budapesti kisföldalatti", 1896, "1896", "A millenniumra megnyílt a kontinentális Európa első földalatti vasútja.", "Találmányok"),
        TimelineEvent("tl_10", "Az első motoros repülőgép", 1903, "1903", "A Wright fivérek sikeresen a levegőbe emelkedtek motoros repülőgépükkel.", "Találmányok"),
        TimelineEvent("tl_11", "C-vitamin felfedezése", 1928, "1928", "Szent-Györgyi Albert kutatásai vezettek a C-vitamin azonosításához (Nobel-díj, 1937).", "Tudomány"),
        TimelineEvent("tl_31", "A penicillin felfedezése", 1928, "1928", "Alexander Fleming felfedezte az első antibiotikumot.", "Tudomány"),
        TimelineEvent("tl_32", "Az első műhold: a Szputnyik–1", 1957, "1957", "A Szovjetunió Föld körüli pályára állította az első mesterséges holdat.", "Világűr"),
        TimelineEvent("tl_33", "Az első ember az űrben", 1961, "1961", "Jurij Gagarin a Vosztok–1 űrhajóval megkerülte a Földet.", "Világűr"),
        TimelineEvent("tl_12", "Az első ember a Holdon", 1969, "1969", "Neil Armstrong az Apollo 11 küldetéssel a Hold felszínére lépett.", "Világűr"),
        TimelineEvent("tl_13", "A Rubik-kocka feltalálása", 1974, "1974", "Rubik Ernő megalkotta a világ leghíresebb térbeli logikai játékát.", "Találmányok"),
        TimelineEvent("tl_34", "Az első magyar űrhajós", 1980, "1980", "Farkas Bertalan a Szojuz–36 űrhajóval jutott el a Szaljut–6 űrállomásra.", "Világűr"),
        TimelineEvent("tl_14", "A Világháló (WWW) születése", 1989, "1989", "Tim Berners-Lee kifejlesztette a modern internet alapját képező webet.", "Technika")
    )

    /** Új kör: azonos évszámú események nem kerülnek egy körbe, hogy a sorrend egyértelmű legyen. */
    fun getNewRound(count: Int = 4): List<TimelineEvent> =
        allEvents.shuffled().distinctBy { it.year }.take(count)

    fun isCorrectOrder(events: List<TimelineEvent>): Boolean {
        for (i in 0 until events.size - 1) {
            if (events[i].year > events[i + 1].year) {
                return false
            }
        }
        return true
    }
}
