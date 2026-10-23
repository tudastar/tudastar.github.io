package com.example.tudastar.data.model

/**
 * A Tudástár 13 fő kategóriája, magyar megnevezésekkel és Nemzeti Alaptanterv (NAT) tantárgyi megfeleléssel.
 */
enum class Category(
    val huName: String,
    val icon: String,
    val description: String,
    val natSubject: String,
    val natGrade: String
) {
    ANIMALS(
        huName = "Állatok",
        icon = "🐾",
        description = "Gerincesek, emlősök, rovarok és az állatvilág csodái",
        natSubject = "Környezetismeret / Természettudomány",
        natGrade = "1-4. osztály"
    ),
    ENGLISH(
        huName = "Angol nyelv",
        icon = "🇬🇧",
        description = "Hasznos szavak, kifejezések és alapmondatok",
        natSubject = "Idegen nyelv (Angol)",
        natGrade = "2-5. osztály"
    ),
    HUMAN_BODY(
        huName = "Emberi test",
        icon = "🫀",
        description = "Csontok, szervek, érzékszervek és egészség",
        natSubject = "Környezetismeret / Egészségtan",
        natGrade = "3-5. osztály"
    ),
    EARTH(
        huName = "Föld és földrajz",
        icon = "🌍",
        description = "Kontinensek, óceánok, hegyek és éghajlat",
        natSubject = "Földrajz / Környezetismeret",
        natGrade = "3-6. osztály"
    ),
    NATURE_SCIENCE(
        huName = "Környezet és természet",
        icon = "🌿",
        description = "Növények, időjárás, ökoszisztéma és védelem",
        natSubject = "Környezetismeret / Biológia",
        natGrade = "1-4. osztály"
    ),
    CULTURES(
        huName = "Kultúrák és népek",
        icon = "🏛️",
        description = "Hagyományok, ünnepek, világvallások és népszokások",
        natSubject = "Hon- és népismeret",
        natGrade = "4-6. osztály"
    ),
    HUNGARIAN(
        huName = "Magyar nyelv",
        icon = "📚",
        description = "Helyesírás, mondatfajták, szófajok és kifejezések",
        natSubject = "Magyar nyelv és irodalom",
        natGrade = "2-4. osztály"
    ),
    MATH_LOGIC(
        huName = "Matematika és logika",
        icon = "🔢",
        description = "Mértékváltás, kerekítés, szorzás, fejszámolás és logikai rejtvények",
        natSubject = "Matematika",
        natGrade = "2-4. osztály"
    ),
    ARTS_EMOTIONS(
        huName = "Művészet és érzelmek",
        icon = "🎨",
        description = "Festészet, zene, érzelmi intelligencia és kifejezés",
        natSubject = "Vizuális kultúra / Ének-zene",
        natGrade = "1-4. osztály"
    ),
    SPORT(
        huName = "Sport és mozgás",
        icon = "⚽",
        description = "Sportágak szabályai, olimpiák és egészséges mozgás",
        natSubject = "Testnevelés és egészségfejlesztés",
        natGrade = "1-6. osztály"
    ),
    INVENTIONS(
        huName = "Találmányok és technika",
        icon = "💡",
        description = "A keréktől a számítógépig, nagy magyar és nemzetközi feltalálók",
        natSubject = "Technika és tervezés",
        natGrade = "3-6. osztály"
    ),
    HISTORY(
        huName = "Történelem",
        icon = "⚔️",
        description = "Ókor, lovagkor, várak és a magyar történelem nagy eseményei",
        natSubject = "Történelem",
        natGrade = "4-6. osztály"
    ),
    SPACE(
        huName = "Világűr",
        icon = "🚀",
        description = "Naprendszer, bolygók, csillagok és űrkutatás",
        natSubject = "Természettudomány / Fizika",
        natGrade = "3-6. osztály"
    );

    /**
     * Feloldási ár csillagban. A négy fő tantárgy mindig ingyenes; a többi téma csillagért nyílik meg
     * (a szülő a Szülői sarokban mindet ingyen feloldhatja).
     */
    val unlockPrice: Int
        get() = when (this) {
            MATH_LOGIC, HUNGARIAN, NATURE_SCIENCE, ENGLISH -> 0
            ANIMALS -> 100
            SPORT -> 120
            HUMAN_BODY, EARTH -> 150
            SPACE, HISTORY -> 200
            INVENTIONS, CULTURES, ARTS_EMOTIONS -> 250
        }

    companion object {
        /** Megjelenítési sorrend: matek, magyar, környezet, angol, utána a többi téma. */
        val displayOrder: List<Category> = listOf(
            MATH_LOGIC, HUNGARIAN, NATURE_SCIENCE, ENGLISH,
            ANIMALS, HUMAN_BODY, EARTH, SPACE, HISTORY, INVENTIONS, CULTURES, ARTS_EMOTIONS, SPORT
        )

        fun fromString(name: String?): Category {
            if (name == null) return ANIMALS
            return try {
                valueOf(name.uppercase().trim())
            } catch (_: Exception) {
                entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ANIMALS
            }
        }
    }
}
