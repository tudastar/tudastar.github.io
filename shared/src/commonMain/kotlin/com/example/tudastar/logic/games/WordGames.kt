package com.example.tudastar.logic.games

import kotlin.random.Random

/** Egyszerű feleletválasztós kérdés a szójátékokhoz (helyesírás, kakukktojás, napi rejtvény). */
data class MiniQuestion(
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val tag: String = ""
) {
    val correctOption: String get() = options[answer]
}

/** A helyes és a hibás alakból kérdés, véletlen sorrendű válaszokkal. */
internal fun choiceQuestion(prompt: String, correct: String, wrong: List<String>, explanation: String, tag: String, random: Random): MiniQuestion {
    val options = (wrong + correct).shuffled(random)
    return MiniQuestion(prompt, options, options.indexOf(correct), explanation, tag)
}

// ---------------------------------------------------------------- HELYESÍRÁS-DETEKTÍV

enum class SpellingRule(val label: String, val hint: String) {
    J_LY("j vagy ly?", "A j és az ly ugyanúgy hangzik, ezért a szóképet meg kell jegyezni."),
    COMPOUND("Egybe vagy külön?", "Az összetett szó egy új fogalmat jelöl, ezért egybeírjuk; a jelző és a jelzett szó külön."),
    BA_BAN("-ba vagy -ban?", "Hová? → -ba, -be. Hol? → -ban, -ben."),
    DOUBLE("Egy vagy két betű?", "Figyelj a mássalhangzók hosszára: a hosszút duplán írjuk."),
    VOWEL("Rövid vagy hosszú?", "Figyelj a magánhangzók hosszára: ékezettel (´ vagy ˝) jelöljük a hosszút.")
}

/** Egy helyesírási feladat: helyes és hibás alak, mondatos feladatnál a mondattal (a hely jele: ___). */
data class SpellingItem(val rule: SpellingRule, val correct: String, val wrong: String, val sentence: String? = null)

object SpellingDetective {

    private fun pairs(rule: SpellingRule, raw: String) = raw.trim().split(",").map { it.trim() }.filter { it.isNotEmpty() }.map {
        val (ok, bad) = it.split("|")
        SpellingItem(rule, ok, bad)
    }

    private fun sentences(rule: SpellingRule, raw: String) = raw.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }.map {
        val (sentence, ok, bad) = it.split("|")
        SpellingItem(rule, ok, bad, sentence)
    }

    val items: List<SpellingItem> =
        pairs(SpellingRule.J_LY, """
            gólya|gója, golyó|gojó, király|kiráj, hely|hej, mély|méj, folyó|fojó, folyosó|fojosó, sólyom|sójom,
            bagoly|bagoj, harkály|harkáj, lyuk|juk, pehely|pehej, ibolya|iboja, mosoly|mosoj, gulyás|gujás,
            gereblye|gerebje, osztály|osztáj, pálya|pája, fáklya|fákja, kályha|kájha, selyem|sejem, milyen|mijen,
            olyan|ojan, bélyeg|béjeg, erkély|erkéj, keselyű|kesejű, szakállas|szakájas, gally|gaj, folyik|fojik, boglya|bogja,
            fej|fely, tojás|tolyás, papagáj|papagály, ajtó|alytó, hajó|halyó, sajt|salyt, borjú|borlyú, varjú|varlyú,
            tolvaj|tolvaly, zaj|zaly, száj|szály, tej|tely, vaj|valy, játék|lyáték, jég|lyég, fürj|fürly,
            rajz|ralyz, pajta|palyta, sóhaj|sóhaly, fejsze|felysze
        """) +
        pairs(SpellingRule.COMPOUND, """
            hóember|hó ember, napraforgó|napra forgó, iskolatáska|iskola táska, fürdőszoba|fürdő szoba,
            sárgarépa|sárga répa, focilabda|foci labda, vasútállomás|vasút állomás, hűtőszekrény|hűtő szekrény,
            jegesmedve|jeges medve, katicabogár|katica bogár, rózsaszín|rózsa szín, tűzoltó|tűz oltó,
            kézilabda|kézi labda, mesekönyv|mese könyv, szélmalom|szél malom, virágcsokor|virág csokor,
            napszemüveg|nap szemüveg, hangszer|hang szer, almafa|alma fa, babakocsi|baba kocsi,
            piros alma|pirosalma, nagy ház|nagyház, szép idő|szépidő, kék ég|kékég, színes ceruza|színesceruza,
            sok gyerek|sokgyerek, meleg tea|melegtea, magas fa|magasfa, hideg víz|hidegvíz, hosszú út|hosszúút
        """) +
        sentences(SpellingRule.BA_BAN, """
            Holnap elmegyünk a ___.|moziba|moziban
            A könyv a ___ van.|táskában|táskába
            Beteszem a ceruzát a ___.|fiókba|fiókban
            Nyáron a ___ fürdünk.|Balatonban|Balatonba
            Reggel bemegyek az ___.|iskolába|iskolában
            A tej a ___ van.|hűtőben|hűtőbe
            Kirándulni megyünk az ___.|erdőbe|erdőben
            A halak a ___ úsznak.|vízben|vízbe
            Ültesd a virágot a ___!|cserépbe|cserépben
            A nagymama a ___ főz.|konyhában|konyhába
            Belelépett egy ___.|pocsolyába|pocsolyában
            A madár a ___ énekel.|fészekben|fészekbe
            Tedd a kabátot a ___!|szekrénybe|szekrényben
            A busz a ___ áll.|megállóban|megállóba
            Bedobta a levelet a ___.|postaládába|postaládában
            Anya a ___ dolgozik.|városban|városba
            Este bebújok az ___.|ágyba|ágyban
            Sok gyümölcs van a ___.|kosárban|kosárba
            Öntsd a vizet a ___!|pohárba|pohárban
            A mókus a ___ lakik.|fában|fába
        """) +
        pairs(SpellingRule.DOUBLE, """
            hosszú|hoszú, mellett|melett, ittam|itam, szebb|szeb, több|töb, kedd|ked, reggel|regel, állat|álat,
            kettő|kető, itt|it, ott|ot, hallgat|halgat, csillag|csilag, olló|oló, vissza|visza, ennyi|enyi,
            annyi|anyi, mennyi|menyi, toll|tol, kulcs|kullcs, zene|zenne, tele|telle, hamar|hammar,
            könnyű|könyű, éppen|épen
        """) +
        pairs(SpellingRule.VOWEL, """
            tűz|tüz, kút|kut, híd|hid, víz|viz, fű|fü, nyúl|nyul, tükör|tűkör, körte|kőrte, csütörtök|csűtörtök,
            kenyér|kenyer, hétfő|hetfő, repülő|repűlő, fiú|fiu, gyümölcs|gyűmölcs, bútor|butor, kórház|korház,
            iskola|ískola, utca|útca, szövőszék|szővőszék, cipő|cipö, hűség|hüség, tanító|tanito, búza|buza,
            sün|sűn, mókus|mokus
        """)

    fun question(item: SpellingItem, random: Random): MiniQuestion {
        val prompt = item.sentence ?: "Melyik a helyes?"
        val explanation = buildString {
            if (item.sentence != null) append("Helyesen: ").append(item.sentence.replace("___", item.correct)) else append("Helyesen: ").append(item.correct)
            append(". ").append(item.rule.hint)
        }
        return choiceQuestion(prompt, item.correct, listOf(item.wrong), explanation, item.rule.label, random)
    }

    /** Egy kör: szabályonként vegyesen, véletlen sorrendben. */
    fun round(count: Int, rule: SpellingRule? = null, random: Random = Random.Default): List<MiniQuestion> =
        items.filter { rule == null || it.rule == rule }.shuffled(random).take(count).map { question(it, random) }
}

// ---------------------------------------------------------------- KAKUKKTOJÁS

/** Egy fogalomcsalád: a tagok egymással rokonok, más családdal nincs átfedés. */
data class WordFamily(val label: String, val members: List<String>)

object OddOneOut {

    private fun f(label: String, members: String) = WordFamily(label, members.split(",").map { it.trim() })

    val families = listOf(
        f("gyümölcs", "alma, körte, szilva, cseresznye, banán, narancs, barack, szőlő"),
        f("zöldség", "répa, krumpli, hagyma, karfiol, borsó, retek, zeller, uborka"),
        f("emlős", "kutya, macska, ló, tehén, elefánt, zsiráf, mókus, sün"),
        f("madár", "gólya, veréb, sas, bagoly, cinege, fecske, galamb, rigó"),
        f("hal", "ponty, harcsa, csuka, keszeg, pisztráng, süllő, cápa, lazac"),
        f("rovar", "méhecske, hangya, katica, szöcske, lepke, szúnyog, légy, darázs"),
        f("szín", "piros, kék, zöld, sárga, lila, narancssárga, barna, fekete"),
        f("hangszer", "hegedű, zongora, dob, fuvola, gitár, trombita, cselló, furulya"),
        f("jármű", "autó, busz, villamos, vonat, kerékpár, hajó, repülőgép, motor"),
        f("bútor", "asztal, szék, ágy, szekrény, polc, kanapé, fotel, komód"),
        f("testrész", "kéz, láb, fej, orr, fül, térd, könyök, váll"),
        f("hónap", "január, február, március, április, május, június, október, december"),
        f("a hét napja", "hétfő, kedd, szerda, csütörtök, péntek, szombat, vasárnap"),
        f("bolygó", "Merkúr, Vénusz, Föld, Mars, Jupiter, Szaturnusz, Uránusz, Neptunusz"),
        f("kontinens", "Európa, Ázsia, Afrika, Ausztrália, Antarktisz, Észak-Amerika, Dél-Amerika"),
        f("magyar folyó", "Duna, Tisza, Dráva, Rába, Maros, Körös, Zagyva, Sajó"),
        f("főváros", "Budapest, Bécs, Párizs, Róma, Berlin, London, Madrid, Prága"),
        f("síkidom", "kör, háromszög, négyzet, téglalap, ötszög, hatszög, trapéz, rombusz"),
        f("sport", "foci, úszás, tenisz, kosárlabda, kézilabda, vívás, atlétika, birkózás"),
        f("foglalkozás", "orvos, tanító, pék, szakács, ács, rendőr, tűzoltó, postás"),
        f("ruhadarab", "nadrág, ing, pulóver, szoknya, kabát, sapka, sál, zokni"),
        f("szerszám", "kalapács, fűrész, csavarhúzó, fogó, véső, reszelő, ásó, gereblye"),
        f("konyhai eszköz", "fazék, serpenyő, merőkanál, habverő, szűrő, tálca, kancsó, sodrófa"),
        f("időjárás", "eső, hó, szél, köd, jégeső, zivatar, napsütés, dér"),
        f("páros szám", "2, 4, 6, 8, 10, 12, 14, 16, 18, 20"),
        f("páratlan szám", "1, 3, 5, 7, 9, 11, 13, 15, 17, 19"),
        f("ige (cselekvés)", "fut, ugrik, olvas, ír, énekel, táncol, úszik, rajzol"),
        f("virág", "rózsa, tulipán, ibolya, pipacs, százszorszép, nárcisz, liliom, hóvirág"),
        f("fa", "tölgy, bükk, nyír, fenyő, juhar, gesztenye, fűz, akác")
    )

    fun question(random: Random): MiniQuestion {
        val family = families.random(random)
        val odd = families.filter { it.label != family.label }.random(random)
        val three = family.members.shuffled(random).take(3)
        val intruder = odd.members.random(random)
        val options = (three + intruder).shuffled(random)
        return MiniQuestion(
            prompt = "Melyik a kakukktojás?",
            options = options,
            answer = options.indexOf(intruder),
            explanation = "${three.joinToString(", ")}: ${family.label}. A(z) $intruder viszont ${odd.label}.",
            tag = "Kakukktojás"
        )
    }

    fun round(count: Int, random: Random = Random.Default): List<MiniQuestion> = List(count) { question(random) }
}

// ---------------------------------------------------------------- NAPI REJTVÉNY

/**
 * Napi rejtvény: minden nap ugyanaz a feladatsor (a dátum a véletlenszám-mag), vegyesen:
 * szöveges matekfeladat, helyesírás, kakukktojás és találós kérdés.
 */
object DailyPuzzle {
    const val QUESTIONS = 5
    const val BONUS_STARS = 10

    private val riddles = listOf(
        "Minél többet veszel el belőle, annál nagyobb lesz. Mi az?" to "a gödör",
        "Van feje, de nem gondolkodik; van lába, de nem jár. Mi az?" to "az asztal",
        "Nappal üres, éjjel tele. Mi az?" to "az ágy",
        "Fogai vannak, de nem harap. Mi az?" to "a fésű",
        "Szárnya nincs, mégis repül; szeme nincs, mégis sír. Mi az?" to "a felhő",
        "Minél jobban szárad, annál vizesebb. Mi az?" to "a törülköző",
        "Ég, de nem ég el; világít, de nem tűz. Mi az?" to "a villanykörte",
        "Mindig előtted van, de sosem látod. Mi az?" to "a jövő",
        "Lyukas, mégis megtartja a vizet. Mi az?" to "a szivacs",
        "Négy lába van reggel, kettő délben, három este. Ki az?" to "az ember",
        "Kerek, mint a tányér, mégsem eszel belőle. Mi az?" to "a Hold",
        "Két kezem van, mégsem fogok; arcom van, mégsem nevetek. Mi vagyok?" to "az óra",
        "Kicsi, zöld, ugrál, és brekeg. Mi az?" to "a béka",
        "Hét testvér, de egyik sem találkozik a másikkal. Kik ők?" to "a hét napjai",
        "Mi az, ami mindig jön, de sosem érkezik meg?" to "a holnap",
        "Hó alatt nyílik elsőként, fehér kis harangja van. Mi az?" to "a hóvirág"
    )

    private fun riddle(random: Random): MiniQuestion {
        val (q, a) = riddles.random(random)
        val wrong = riddles.map { it.second }.filter { it != a }.shuffled(random).take(2)
        return choiceQuestion(q, a, wrong, "A megfejtés: $a.", "Találós kérdés", random)
    }

    private fun mathStory(random: Random): MiniQuestion {
        val (text, answer) = when (random.nextInt(4)) {
            0 -> {
                val boxes = random.nextInt(3, 9); val per = random.nextInt(3, 10)
                "Egy dobozban $per ceruza van. Hány ceruza van $boxes dobozban?" to boxes * per
            }
            1 -> {
                val all = random.nextInt(20, 61); val eaten = random.nextInt(5, all / 2)
                "A kosárban $all alma volt. Megettünk $eaten darabot. Hány alma maradt?" to all - eaten
            }
            2 -> {
                val kids = random.nextInt(2, 7); val each = random.nextInt(2, 9)
                "${kids * each} cukrot egyenlően szétosztunk $kids gyerek között. Hány cukrot kap egy gyerek?" to each
            }
            else -> {
                val a = random.nextInt(100, 500); val b = random.nextInt(50, 400)
                "Egy könyv $a oldalas, egy másik $b oldallal hosszabb. Hány oldalas a második könyv?" to a + b
            }
        }
        val wrong = listOf(answer + random.nextInt(1, 6), (answer - random.nextInt(1, 6)).coerceAtLeast(0), answer + 10)
            .distinct().filter { it != answer }.take(3)
        return choiceQuestion(text, answer.toString(), wrong.map { it.toString() }, "A helyes válasz: $answer.", "Fejtörő", random)
    }

    fun seedFor(dayKey: String): Long = dayKey.hashCode().toLong() * 31 + 7

    fun forDay(dayKey: String): List<MiniQuestion> {
        val random = Random(seedFor(dayKey))
        return listOf(
            mathStory(random),
            SpellingDetective.question(SpellingDetective.items.random(random), random),
            OddOneOut.question(random),
            riddle(random),
            mathStory(random)
        )
    }

    /** A napi sorozat: tegnap is megfejtette → +1, különben újraindul. */
    fun nextStreak(previous: Int, lastDay: String?, today: String, yesterday: String): Int = when (lastDay) {
        today -> previous
        yesterday -> previous + 1
        else -> 1
    }
}

// ---------------------------------------------------------------- TANÍTSD MEG A PAJTÁSODNAK!

/**
 * A pajtás "tanul" a gyerektől: a kártya kvízkérdéseiből állításokat mond (néha tévesen),
 * a gyereknek kell eldöntenie, jól tudja-e, és kijavítania.
 */
object TeachPet {
    const val QUESTIONS = 3
    const val YES = "Igen, jól tudod! 👍"
    const val NO = "Nem, ez nem így van! ✋"

    fun round(questions: List<com.example.tudastar.data.model.PracticeQuestion>, petName: String, random: Random = Random.Default): List<MiniQuestion> =
        questions.shuffled(random).take(QUESTIONS).map { q ->
            val s = TrueFalseGenerator.statement(q, random)
            MiniQuestion(
                prompt = "$petName: „Jól tudom? ${q.question.question} – ${s.shownAnswer}”",
                options = listOf(YES, NO),
                answer = if (s.isTrue) 0 else 1,
                explanation = if (s.isTrue) "$petName: „Hurrá, ezt megjegyzem!”"
                else "$petName: „Köszönöm, hogy kijavítottál! A helyes válasz: ${s.correctAnswer}.”",
                tag = ""
            )
        }
}
