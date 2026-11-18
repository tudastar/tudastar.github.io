package com.example.tudastar.logic.games

import kotlin.random.Random

enum class SayingKind(val label: String) {
    PROVERB("Közmondás"),
    IDIOM("Szólás"),
    SIMILE("Szóláshasonlat")
}

/** Egy szólás/közmondás: az eleje, a hiányzó vége és a jelentése. */
data class Saying(
    val start: String,
    val end: String,
    val meaning: String,
    val kind: SayingKind
) {
    val full: String get() = "$start $end"
}

/** Ismert magyar közmondások, szólások és szóláshasonlatok 4. osztályos szinten. */
object SayingsData {
    private val P = SayingKind.PROVERB
    private val I = SayingKind.IDIOM
    private val S = SayingKind.SIMILE

    val all = listOf(
        // KÖZMONDÁSOK
        Saying("Ki korán kel,", "aranyat lel.", "Aki szorgalmas és időben nekilát a dolgának, az sikeres lesz.", P),
        Saying("Lassan járj,", "tovább érsz.", "A nyugodt, megfontolt munka eredményesebb, mint a kapkodás.", P),
        Saying("Aki másnak vermet ás,", "maga esik bele.", "Aki másnak rosszat akar, az maga jár pórul.", P),
        Saying("Sok kicsi", "sokra megy.", "Apránként, kis lépésekben is sokat lehet gyűjteni vagy elérni.", P),
        Saying("Addig üsd a vasat,", "amíg meleg.", "A kedvező alkalmat azonnal ki kell használni.", P),
        Saying("Ajándék lónak", "ne nézd a fogát.", "Az ajándékot ne bíráld, hanem örülj neki.", P),
        Saying("Ki mint vet,", "úgy arat.", "Amilyen munkát végzel, olyan eredményt kapsz.", P),
        Saying("Nem esik messze az alma", "a fájától.", "A gyerek sokban hasonlít a szüleire.", P),
        Saying("Jobb ma egy veréb,", "mint holnap egy túzok.", "Jobb a biztos kicsi, mint a bizonytalan nagy.", P),
        Saying("Kutyából nem lesz", "szalonna.", "A rossz természet nehezen változik meg.", P),
        Saying("Lassú víz", "partot mos.", "A csendes, visszahúzódó ember is képes nagy, meglepő dolgokra.", P),
        Saying("Amelyik kutya ugat,", "az nem harap.", "Aki sokat fenyegetőzik, az többnyire nem tesz semmit.", P),
        Saying("Késő bánat,", "eb gondolat.", "Utólag már hiába bánkódunk, előbb kellett volna gondolkodni.", P),
        Saying("Sok lúd", "disznót győz.", "Sokan együtt erősebbek, mint egyetlen erős ellenfél.", P),
        Saying("Egyik tizenkilenc,", "a másik egy híján húsz.", "A kettő pontosan ugyanolyan, nincs köztük különbség.", P),
        Saying("Több szem", "többet lát.", "Többen együtt több mindent észrevesznek.", P),
        Saying("Mindenki a maga szerencséjének", "a kovácsa.", "A sorsunk nagyrészt a saját kezünkben van.", P),
        Saying("Ne igyál előre", "a medve bőrére.", "Ne örülj előre olyasminek, ami még nem biztos.", P),
        Saying("Beszélni ezüst,", "hallgatni arany.", "Sokszor bölcsebb csendben maradni, mint beszélni.", P),
        Saying("Ahány ház,", "annyi szokás.", "Minden családban, minden helyen mások a szokások.", P),
        Saying("Vak tyúk is", "talál szemet.", "Néha az ügyetlen vagy tájékozatlan is szerencsével jár.", P),
        Saying("Aki mer,", "az nyer.", "Bátorság nélkül nincs siker.", P),
        Saying("A türelem", "rózsát terem.", "Aki türelmesen kivár, az végül szép eredményt ér el.", P),
        Saying("Addig jár a korsó a kútra,", "amíg el nem törik.", "Ha valaki sokszor kockáztat, egyszer biztosan rajtaveszt.", P),
        Saying("Nem mind arany,", "ami fénylik.", "A látszat csalhat: ami szépnek tűnik, nem mindig értékes.", P),
        Saying("Evés közben", "jön meg az étvágy.", "Ha belekezdünk valamibe, egyre több kedvünk lesz hozzá.", P),
        Saying("Ki mint veti ágyát,", "úgy alussza álmát.", "Ahogyan előkészíted a dolgaidat, úgy alakul a sorsod.", P),
        Saying("Okos enged,", "szamár szenved.", "A bölcs ember enged a vitában, a makacs csak magának árt.", P),
        Saying("Gyakorlat teszi", "a mestert.", "Sok gyakorlással lehet valamiben igazán ügyessé válni.", P),
        Saying("A hazug embert hamarabb utolérik,", "mint a sánta kutyát.", "A hazugság hamar kiderül.", P),
        Saying("Jó pap is", "holtig tanul.", "Mindig lehet újat tanulni, a legokosabbak is tanulnak.", P),
        Saying("Amit ma megtehetsz,", "ne halaszd holnapra.", "A feladatokat ne halogasd, végezd el időben.", P),
        Saying("Nincsen rózsa", "tövis nélkül.", "Minden jó dolognak van nehéz vagy kellemetlen oldala is.", P),
        Saying("Egy fecske", "nem csinál nyarat.", "Egyetlen jel még nem jelenti, hogy biztosan bekövetkezik valami.", P),
        Saying("Bagoly mondja verébnek,", "hogy nagyfejű.", "Olyan hibát kifogásol másban, ami neki magának is megvan.", P),
        Saying("Sok szakács", "elsózza a levest.", "Ha túl sokan irányítanak egy munkát, rossz lesz az eredmény.", P),
        Saying("Ne szólj szám,", "nem fáj fejem.", "Jobb hallgatni, mert a beszéd bajt hozhat.", P),
        Saying("Ígéret szép szó,", "ha megtartják, úgy jó.", "Az ígéret csak akkor ér valamit, ha be is tartják.", P),

        // SZÓLÁSOK
        Saying("Madarat lehetne vele", "fogatni.", "Nagyon boldog, jókedvű.", I),
        Saying("Fülig ér", "a szája.", "Nagyon örül, szélesen mosolyog.", I),
        Saying("Kákán is", "csomót keres.", "Ott is hibát keres, ahol nincs.", I),
        Saying("Két legyet üt", "egy csapásra.", "Egyetlen tettel egyszerre két célt ér el.", I),
        Saying("Ég a keze alatt", "a munka.", "Gyorsan és ügyesen dolgozik.", I),
        Saying("Bolhából", "elefántot csinál.", "Egy apróságot hatalmas dolognak tüntet fel.", I),
        Saying("Eső után", "köpönyeg.", "Már késő, elmúlt a megfelelő pillanat.", I),
        Saying("Faképnél", "hagy valakit.", "Váratlanul otthagy valakit.", I),
        Saying("Hátra van még", "a feketeleves.", "A neheze, a kellemetlen rész még csak most jön.", I),
        Saying("Lóvá", "tesz valakit.", "Becsap, rászed valakit.", I),
        Saying("Szöget üt", "a fejébe.", "Elgondolkodtatja, nem hagyja nyugodni valami.", I),
        Saying("Nagy fába", "vágja a fejszéjét.", "Nehéz, nagy feladatba kezd.", I),
        Saying("Rossz fát tesz", "a tűzre.", "Rosszat, tilosat csinál.", I),
        Saying("Égnek áll", "a haja.", "Nagyon megijed vagy felháborodik.", I),
        Saying("Vaj van", "a füle mögött.", "Bűnös valamiben, van takargatnivalója.", I),
        Saying("Az orránál fogva", "vezet valakit.", "Becsapja, kedve szerint irányítja.", I),
        Saying("Nyúlcipőt", "húz.", "Gyorsan elszalad, elmenekül.", I),
        Saying("Kígyót-békát", "kiabál rá.", "Csúnyán szidja, mindenfélét mond rá.", I),
        Saying("Felkopik", "az álla.", "Éhezik, nincs mit ennie.", I),
        Saying("Kihúzza", "a gyufát.", "Annyira bosszant valakit, hogy elfogy a türelme.", I),
        Saying("Kilóg", "a lóláb.", "Kiderül, hogy valami csalás vagy rossz szándék van a dologban.", I),
        Saying("Zöld utat", "kap.", "Engedélyt kap valamire.", I),
        Saying("Fején találja", "a szöget.", "Pontosan eltalálja a lényeget.", I),
        Saying("Tűvé teszi", "a házat.", "Mindent alaposan átkutat, mindenhol keres.", I),

        // SZÓLÁSHASONLATOK
        Saying("Szegény, mint", "a templom egere.", "Nagyon szegény.", S),
        Saying("Büszke, mint", "a páva.", "Nagyon büszke, sokat ad a megjelenésére.", S),
        Saying("Ravasz, mint", "a róka.", "Nagyon ravasz, furfangos.", S),
        Saying("Erős, mint", "a bika.", "Nagyon erős.", S),
        Saying("Fürge, mint", "a mókus.", "Nagyon gyors, ügyes mozgású.", S),
        Saying("Hallgat, mint", "a sír.", "Semmit sem árul el, egy szót sem szól.", S),
        Saying("Éhes, mint", "a farkas.", "Nagyon éhes.", S),
        Saying("Szorgalmas, mint", "a hangya.", "Nagyon szorgalmas, sokat dolgozik.", S),
        Saying("Lassú, mint", "a csiga.", "Nagyon lassú.", S),
        Saying("Úgy él, mint", "hal a vízben.", "Nagyon jól érzi magát, mindene megvan.", S),
        Saying("Gyáva, mint", "a nyúl.", "Nagyon félénk, mindentől megijed.", S),
        Saying("Hideg, mint", "a jég.", "Nagyon hideg.", S),
        Saying("Tiszta, mint", "a patyolat.", "Ragyogóan tiszta.", S),
        Saying("Ugrál, mint", "a bolha.", "Nem marad egy helyben, folyton fészkelődik.", S),
        Saying("Fehér, mint", "a fal.", "Nagyon sápadt (például ijedtében).", S),
        Saying("Dalol, mint", "a pacsirta.", "Szépen, vidáman énekel.", S),
        Saying("Mérges, mint", "a pulyka.", "Nagyon mérges, dühös.", S),
        Saying("Hűséges, mint", "a kutya.", "Nagyon hűséges, kitart valaki mellett.", S)
    )
}

/** Egy kérdés: a szólás befejezése vagy a jelentése. */
data class SayingQuestion(
    val saying: Saying,
    val askMeaning: Boolean,
    val options: List<String>
) {
    val answer: String get() = if (askMeaning) saying.meaning else saying.end
    val prompt: String get() = if (askMeaning) "Mit jelent: „${saying.full}”" else "Fejezd be: „${saying.start} …”"
}

object SayingsQuizGenerator {

    /** A rossz válaszok lehetőleg azonos fajtájú szólásokból jönnek (hasonlat-hasonlat), hogy ne legyen túl könnyű. */
    fun question(saying: Saying, askMeaning: Boolean, all: List<Saying> = SayingsData.all, random: Random = Random.Default): SayingQuestion {
        fun value(s: Saying) = if (askMeaning) s.meaning else s.end
        val correct = value(saying)
        val sameKind = all.filter { it.kind == saying.kind && value(it) != correct }.map(::value).distinct().shuffled(random)
        val others = all.filter { it.kind != saying.kind && value(it) != correct }.map(::value).distinct().shuffled(random)
        val wrong = (sameKind + others).distinct().take(3)
        return SayingQuestion(saying, askMeaning, (wrong + correct).shuffled(random))
    }

    fun round(count: Int = 10, random: Random = Random.Default): List<SayingQuestion> =
        SayingsData.all.shuffled(random).take(count).map { question(it, askMeaning = random.nextInt(3) == 0, random = random) }
}
