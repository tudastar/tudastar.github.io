# Tudástár v4 – állapot és fejlesztési terv

*Utolsó frissítés: 2026. október 22.*

## Röviden

A 0–3. fázis elkészült:
- a tartalmi hibák javítva;
- a kritikus kódhibák javítva;
- a Szülői sarok újraírva, valós statisztikával.

Állapot:
- A kód lefordul, mind a 12 unit teszt zöld.
- Emulátoron végigpróbálva: frissítés régi verzióról, keresés, próbadolgozat, jutalmak, PIN, képernyőidő.
- A 4–6. fázis (architektúra, új játékok, kiadás) még hátravan.

## Elvégezve

### 0. fázis – Alapok
- **Git-tár** a projektben (`main` ág), helyi commitokkal. Távoli (GitHub) repó még nincs.
- `.gitignore` és `.gitattributes` (LF sorvégek, a `gradlew` így Linuxon is fut).
- **`tools/validate_content.py`** – tartalomellenőrző. Ezeket vizsgálja:
  - hibás ő/ű betűk és nyers LaTeX;
  - érvénytelen válaszindex, ismétlődő válaszlehetőség, duplikált azonosító;
  - hibás dátum, ferde válaszpozíció-eloszlás.
- **`tools/fix_content.py`** – idempotens javító szkript.

### 1. fázis – Tartalom
- ~1100 hibás `õ`/`û` karakter javítva a 75 új tanmenetkártyában (és 6 helyen a Kotlin-szövegekben).
- ~200 nyers LaTeX-blokk olvasható szöveggé alakítva (`56 · 100`, `→`, `cm²`, `°C`, `□`).
- A tanmenetkártyák helyes válasza eddig 74%-ban a „B” volt, most egyenletes. Az app a válaszlehetőségeket futás közben is megkeveri (próbadolgozat, kártyakvíz, párbaj).
- Egy ismétlődő válaszlehetőség javítva (`mag4_tm23_q1`).
- **Tanmenet-jelölés:** a `"curriculum": true` mező a `*_tm*` kártyákon és a `content_2felev` fájlokban. A „4. osztályos tanmenet” szűrő és a próbadolgozat erre épül, nem a `pack == 9` feltételre.
- **A 2. félév anyaga az `availableFrom` dátumtól (2026-12-20) látszik.**

### 2. fázis – Kritikus hibák
- **Keresés:** a régi keresőindex Androidon soha nem töltődött fel. A 1005 beszúrásból 1005 „constraint failed” hibával bukott el, ezt emulátoron igazoltam. Helyette normalizált `search_text` oszlop és `LIKE` keresés van. A keresés ékezet- és kisbetű-független („matyas” → Mátyás), több szóra is működik, a címben találtak kerülnek előre.
- **Adatbázis v3:** külön táblában a tartalom és a felhasználói adat (`card_progress`, `quiz_results`, `quiz_mistakes`).
  - A tartalom új `CONTENT_VERSION`-nél újratöltődik, adatvesztés nélkül.
  - A v2-ről való frissítés átmenti a régi könyvjelzőket, jegyzeteket és olvasottságot (emulátoron igazolva).
- **Indítás:** betöltőképernyő, amíg a tananyag betöltődik. Nincs többé üres lista az első indításkor.
- **Jutalmak** (`logic/progress/LearningRewards.kt`): olvasás (8 mp után, csak először), kártyakvíz, próbadolgozat és Idővonal után csillag és XP jár. A pajtás 100 XP-nként szintet lép.
- **Próbadolgozat:** az állapota megmarad, ha az eredménylapról kártyát nyit a gyerek, majd visszalép. Kilépés előtt megerősítést kér, csak tanmenetkártyákból kérdez, és az eredményt elmenti.
- **Kártya:** működik a „Tudáspróba indítása” (új `CardQuizScreen`), és van saját jegyzet mentéssel.
- **Navigáció:** a rendszer „vissza” gomb mindig egy szintet lép, nem zárja be az appot. Az Idővonalban és a párbajban van kilépés. Elforgatáskor nem vész el az állapot.
- A **Mentett kártyák** a Felfedezés képernyőről érhetők el. A „Mind” szűrő tényleg minden kártyát mutat. A Felfedezés szűrői és görgetési pozíciója megmarad.
- **Párbaj:** 10 véletlen kérdés a teljes tananyagból, és végeredmény-képernyő.
- **Pajtás:** a simogatás nem ad XP-t (nem lehet „farmolni”), a falat 5 ⭐-ba kerül, a boldogság naponta lassan csökken.
- **Képernyőidő:** csak előtérben számol, kezeli a napváltást.
- Az **olvasási beállítások** megmaradnak az újraindítás után. A diszlexia-mód betűközt is ad, és választható a betűméret.
- A még el nem készült játékok (Memória, Szókirakó, Villámkvíz, Fejszámoló) „Hamarosan” jelzéssel le vannak tiltva.

### 3. fázis – Szülői sarok
- **Saját PIN** első belépéskor. Sózott SHA-256 hash-ként tárolódik, sehol nem jelenik meg. 5 hibás próbálkozás után 60 másodperc zárolás jön. A PIN módosítható.
- **Valós statisztika:**
  - elolvasott kártyák (összes és tanmenet);
  - próbadolgozatok száma és átlaga, legutóbbi 5 dolgozat;
  - kártyakvízek, gyűjtött csillagok, pajtás szintje.
- **Gyakran hibázott témák:** koppintásra megnyílik a kártya.
- **Képernyőidő:** a mai idő, a hátralévő idő, **+15 perc csak ma**, és 7 napos grafikon.
- **Oklevél:** a gyermek neve elmentődik, az adatok valósak, az oklevél **képként megosztható vagy menthető** (FileProvider).

## Ellenőrzés

| Mit | Eredmény |
|---|---|
| `python tools/validate_content.py` | 1005 kártya, 2010 kérdés, 0 hiba |
| `./gradlew testDebugUnitTest` | 12/12 zöld (keresés-normalizálás, válaszkeverés, osztályzás, pajtás-szabályok, PIN) |
| `./gradlew assembleDebug` | sikeres |
| Emulátor: frissítés v2-ről | könyvjelző, jegyzet és 2 olvasott kártya átjött, a tartalom újratöltődött |
| Emulátor: felület | PIN-beállítás, hibás PIN, +15 perc, statisztika, keresés („matyas” → 6 találat), próbadolgozat (mindig „A” → 3/10), jutalom, eredménylap megmarad |

## Ismert korlátok és teendők

1. **Lassú első indítás frissítés után.** Az emulátoron 35–50 mp, de a gépen akkor alig volt szabad memória, és a régi verzió is kb. 40 mp volt ugyanott. **Valódi telefonon mérd le.** Ha lassú, a 4. fázisban előre legyártott adatbázisfájl a megoldás.
2. **A PIN-t az állítja be, aki először nyitja meg a Szülői sarkot.** Frissítés után nyisd meg te először.
3. A fül-képernyők tetején nagy az üres sáv (egymásba ágyazott Scaffold-ok). Ez a módosítás előtt is így volt. → 4. fázis.
4. A napi küldetés-értesítés (`QuestReminderReceiver`) üres, a pajtáskarakter választásához nincs felület. → 5. fázis.
5. Távoli repó még nincs. Javaslat: privát GitHub repó (`gh repo create --private`).
6. A `.git/worktrees/baseline` mappa a teszt maradványa, a Google Drive zárolta. Nyugodtan törölhető.

## Következő lépések

### 4. fázis – Architektúra (2–3 nap)
- ViewModel-ek a képernyőkhöz és `rememberSaveable`, hogy az állapot a folyamat leállítását is túlélje.
- Navigation Compose a kézi `when`-navigáció helyett. Közben az egymásba ágyazott Scaffold-ok javítása.
- DataStore a SharedPreferences helyett.
- **Előre legyártott SQLite-adatbázis** asset: Python-szkript build időben, az első indításkor csak fájlmásolás történik.
- `SearchRepository` → `TudastarRepository` átnevezés, Room-ra váltás mérlegelése.
- Felületi tesztek (Compose UI test) a fő folyamatokra.

### 5. fázis – Új funkciók (3–5 nap)
- Memória (398 pár) és Szókirakó (337 szó) – az adat megvan.
- Villámkvíz, Fejszámoló Mester (generált feladatokkal).
- „Ismétlendők” lista a hibázott kérdésekből, időzített ismétléssel.
- Napi küldetés értesítéssel (WorkManager), pajtáskarakter választása.
- Sötét mód, tabletes elrendezés.

### 6. fázis – Kiadás (½ nap)
- Saját `applicationId` (nem `com.example.*`), aláírás, `isMinifyEnabled = true`, verziószám.

## Fejlesztői jegyzetek

**Tartalom módosítása:**
1. JSON szerkesztése az `app/src/main/assets/content*/` mappában.
2. `python tools/fix_content.py`, majd `python tools/validate_content.py` – 0 hibának kell lennie.
3. **`DatabaseInitializer.CONTENT_VERSION` növelése**, különben a telepített app nem tölti újra a tartalmat.

**Adatbázis-séma módosítása:** `DATABASE_VERSION` növelése, és új `if (oldVersion < N)` ág az `onUpgrade`-ben. A felhasználói táblákat soha ne dobd el.

**Build:** a kimenet a `C:/temp/tudastar_build` mappába megy (a Google Drive zárolásai miatt). A Gradle démon 4 GB-ot kér, ezért emulátorral együtt sok memória kell.
