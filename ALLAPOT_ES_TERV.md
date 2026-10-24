# Tudástár v2 (4.4) – állapot és fejlesztési terv

*Utolsó frissítés: 2026. október 23.*

## Röviden

A teljes fejlesztési terv (0–6. fázis) elkészült. Ez a fájl összefoglalja:
- mi készült el;
- mit és hogyan ellenőriztem;
- mi maradt még nyitva.

Az egyes lépések részletei a git-történetben vannak (`git log`).

| Fázis | Tartalom | Állapot |
|---|---|---|
| 0. Alapok | git, tartalomellenőrző és -javító szkript | ✅ (távoli repó nincs) |
| 1. Tartalom | ő/ű kódolás, LaTeX, kiegyensúlyozott válaszok, tanmenet-jelölés, 2. félév dátumtól | ✅ |
| 2. Kritikus hibák | keresés, adatréteg, jutalmak, navigáció, kártyakvíz | ✅ |
| 3. Szülői sarok | saját PIN, valós statisztika, képernyőidő, oklevél megosztása | ✅ |
| 4. Architektúra | előre legyártott DB, Navigation, ViewModel-ek, sötét mód, táblagép | ✅ (DataStore és Room tudatosan kimaradt, lásd lent) |
| 5. Funkciók | 4 új játék, ismétlés, napi küldetés, emlékeztető, karakterválasztás | ✅ |
| 6. Kiadás | release build R8-cal, aláírás-konfiguráció, verzió 4.1 | ✅ (saját kulcs és alkalmazásazonosító a te döntésed) |

## Mi készült el

### Tartalom
- **1005 kártya, 2010 kérdés.** A `tools/validate_content.py` 0 hibát jelez.
- **Javítva:**
  - ~1100 hibás ő/ű betű és ~200 nyers LaTeX-képlet;
  - a ferde válaszpozíciók (a helyes válasz 74%-ban a B volt);
  - 3 hibás vagy kétértelmű tanmenetkérdés és 1 elírás.
- **Szakmailag átnézve:** a 450 tanmenetkérdés (1. és 2. félév) egyenként ellenőrizve.
- **Előre legyártott adatbázis:** a `tools/build_content_db.py` a JSON-ból `assets/db/content.db`-t és manifestet készít. Az app ezt egy lépésben importálja, és a tartalom hash-e alapján magától újratölt.

### Adatréteg
- **Séma:** az SQLite v4 külön tartja a tartalmat és a felhasználói adatokat (haladás, eredmények, hibák, ismétlés).
- **Migráció:** v2 → v3 → v4, a régi könyvjelzők, jegyzetek és olvasottság megmarad. A v2 → v3 lépést emulátoron igazoltam.
- **Keresés:** ékezet- és kisbetű-független („matyas” → Mátyás), a címben talált kártyák előre kerülnek.

### Architektúra
- **Navigáció:** Navigation Compose, minden képernyő saját útvonalon. A rendszer vissza gombja egy szintet lép, a fülek állapota megmarad.
- **ViewModel-ek:**
  - `ExamViewModel`: a félkész dolgozat elforgatást, fülváltást és a folyamat leállítását is túléli (`SavedStateHandle`);
  - `ExploreViewModel`: a szűrők és a keresés megmaradnak.
- **Függőségek:** az `AppContainer` / `TudastarApplication` adja őket.
- **Megjelenés:**
  - teljes képernyős (edge-to-edge) felület, javítva a felső üres sáv;
  - sötét mód (rendszer, világos vagy sötét);
  - táblagépen oldalsó navigációs sáv és korlátozott tartalomszélesség.

### Tanulás és játék
- **Felfedezés:** keresés, szűrők, „4. osztályos tanmenet” szűrő, mentett kártyák, napi küldetés kártya.
- **Kártya:**
  - felolvasás, a felolvasott mondat kiemelésével;
  - saját jegyzet;
  - tudáspróba azonnali visszajelzéssel;
  - olvasásért jutalom (8 mp után, csak először).
- **Próbadolgozat:**
  - csak tanmenetkártyákból, kevert válaszokkal;
  - osztályzat 1–5, a hibák listája a kártyák linkjével;
  - az eredmény mentődik.
- **Ismétlés:** a hibázott kérdések Leitner-dobozokban térnek vissza 1, 3, majd 7 nap múlva, amíg „megtanultnak” nem számítanak.
- **Játékok:**
  - Idővonal (34 esemény);
  - Párbaj (két játékos);
  - Memória (398 pár);
  - Szókirakó (magyar kettős betűkkel);
  - Villámkvíz (60 mp, egyéni csúcs);
  - Fejszámoló Mester (generált 4. osztályos feladatok).
- **Napi küldetés:** 2 kártya + 1 kvíz + 1 játék → +15 ⭐ bónusz, napi sorozat (🔥).
- **Pajtás:**
  - karakterválasztás (Bubi, Lili, Misi), gardrób;
  - XP csak tanulásért, szintlépés 100 XP-nként;
  - a falat csillagba kerül, a boldogság naponta lassan csökken.

### Szülői sarok
- **PIN:** saját PIN, sózott SHA-256 hash-ként tárolva, 5 hibás próbálkozás után 60 mp zárolás. Elfelejtett PIN esetén **helyreállító kód** segít.
- **Valós statisztika:**
  - elolvasott kártyák, próbadolgozatok és átlaguk;
  - gyakran hibázott témák, ismétlésre váró kérdések;
  - napi sorozat, 7 napos képernyőidő.
- **Képernyőidő:** napi korlát, „+15 perc csak ma”, szempihentető szünet. Csak előtérben számol.
- **Emlékeztető:** esti értesítés (16–19 óra), csak ha aznap nem volt tanulás. Alapból ki van kapcsolva, a szülő kapcsolja be.
- **Megjelenés és olvasás:** téma, betűméret, meleg papír háttér, diszlexia-mód (sor- és betűköz).
- **Oklevél:** valós adatokkal, képként megosztható.

### Megjelenés, motiváció és új játékok (2026. október 23., második kör)
- **Új ikon és nyitókép:** a robotos kép az alkalmazásikon (adaptív ikon, minden felbontásban), és ez jelenik meg nyitáskor is: a rendszer nyitóképe, utána egy legalább 1,5 mp-es saját nyitókép színátmenetes háttéren.
- **Design:**
  - az ikon színvilágára épül: levendula, menta és meleg barack/arany kiegészítők, rózsaszín nélkül;
  - kerekded, gyerekbarát **Nunito** betűtípus (OFL licenc, `licenses/Nunito-OFL.txt`);
  - nagyobb lekerekítések.
- **Kinézetek:** 6 színpaletta világos és sötét változattal. A Levendula és a Menta ingyenes; az Óceán 150, a Barack 200, az Erdő 250, a Galaxis 350 ⭐.
- **Profil menü:** a Felfedezés keresősora mellől érhető el (pajtás-ikon és csillagszám). Tartalma:
  - becenév, pajtás és szint, csillagok;
  - kinézet, világos vagy sötét mód, betűméret;
  - téma-feloldások;
  - gyors gombok a gardróbhoz és a Szülői sarokhoz.
- **Felfedezés:**
  - csak a keresősor rögzített, a többi görgethető;
  - a témagombok több sorban vannak, ebben a sorrendben: Mind, Matek, Magyar, Környezet, Angol, 🎒 4. osztály, majd a többi téma.
- **Zárolt témák:**
  - a matek, a magyar, a környezet és az angol ingyenes;
  - a többi 9 téma 100–250 ⭐-ért nyílik, a gombon 🔒 és az ár látszik;
  - keresésnél a zárolt témák kártyái is megjelennek, lakattal;
  - a Szülői sarokban mindet ingyen fel lehet oldani.
- **Csillaggazdaság:**
  - a gardrób árai 60–650 ⭐ közöttiek, a kínálat 12-ről 18 tárgyra bővült;
  - a napi küldetés bónusza 20 ⭐;
  - a játékokból naponta legfeljebb 60 ⭐ gyűjthető (játékonként 15).

  Egy átlagos tanulós nap kb. 60–90 ⭐-ot hoz, így egy alap tárgy egy nap, a különlegesek egy-két hét tanulás.
- **Új játékok:**
  - **Témakvíz:** sima feleletválasztós kvíz időkorlát nélkül, választható témából, 5, 10 vagy 15 kérdéssel;
  - **Igaz vagy hamis?**;
  - **Betűvadász:** szókitaláló lufikkal, magyar ábécés billentyűzettel.

### Térképes kvíz és Szóláskiegészítő (2026. október 24.)
- **Térképes kvíz:** valódi Magyarország-térkép, a Natural Earth közkincs adataiból, `tools/build_map_data.py`. A 19 vármegye és Budapest, a Balaton, a Fertő tó és a Tisza-tó, 14 folyó, valamint városok, csúcsok és tájak. Öt mód:
  - **Vármegyék:** a kiemelt vármegye neve, vagy „koppints a térképen”;
  - **Székhelyek:** a vármegye székhelye, illetve a megjelölt város neve;
  - **Vizek:** folyók és tavak;
  - **Tájak:** melyik nagytájon van a megjelölt hely (pl. Kékes-tető, Hortobágy, Tihanyi-félsziget);
  - **Vegyes.**

  Az érintésfelismerés pont-a-sokszögben vizsgálattal működik. A teszt minden vármegyeszékhelyet a saját vármegyéjébe tesz.
- **Szóláskiegészítő:** 80 közmondás, szólás és szóláshasonlat jelentéssel. A gyerek kiegészíti a szólás végét, vagy kiválasztja, mit jelent, és a válasz után mindig megkapja a teljes szólást és a jelentését.

### Kártyák, háttér, hangok (2026. október 24., második kör)
- **Évfolyamjelölés eltávolítva:** sehol nincs osztálysáv. A kártya fejlécében a téma színes címkéje látszik, tanmenetkártyán „🎒 Tanmenet” címkével.
- **Felfedezés:**
  - nincsenek darabszámok;
  - a kártyák véletlen sorrendben jönnek, témaváltáskor és **hosszabb lehúzásos frissítéskor** újrakeverednek, visszalépéskor a sorrend megmarad;
  - keresésnél relevancia szerinti a sorrend.
- **Új kártyadizájn:**
  - témaszínű ikonlapka, kiemelkedő fehér kártya;
  - „ÚJ” jelölés az olvasatlanokon, zöld ✓ az olvasottakon;
  - mentés csillaggal közvetlenül a kártyán;
  - „🎒 Tanmenet” jelzés alul.
- **Háttér:** egyszínű és színátmenet (ingyenes), pöttyök (80 ⭐), csillagos ég (120 ⭐), buborékok (120 ⭐), a kinézet színeiből. Olvasáskor sima felület van alatta.
- **Hangeffektek:** szintetizált, lágy, harangszerű hangok (`tools/build_sounds.py`, `res/raw`), SoundPoollal. A Profilban kikapcsolhatók.

### Kiadás
- **Önálló, új app:** a csomagazonosító `hu.tudastar.v2`, az ikon alatti név **„Tudástár v2”**. A telefon új appként, szűzen telepíti, a régi „Tudástár” (`com.example.tudastar`) mellé. Adat nem jön át a régiből.
- **Verzió:** 4.4 (`versionCode` 8).
- **Telepítőfájlok a projektmappában:** `Tudastar_v2_debug.apk` és `Tudastar_v2_release.apk` (nincsenek gitben).
- **Release build:** R8 kódkicsinyítés és erőforrás-szűkítés; az adatbázisban név szerint tárolt enumok neve védett.
- **Aláírás:** a `keystore.properties` fájlból (minta: `keystore.properties.example`, nem kerül gitbe). Saját kulcs nélkül a release build a debug kulccsal ír alá, így telepíthető, de áruházba nem tölthető fel.

## Ellenőrzés

| Mit | Eredmény |
|---|---|
| `python tools/validate_content.py` | 1005 kártya, 2010 kérdés, 0 hiba |
| `./gradlew testDebugUnitTest` | 32/32 zöld (az új: térképadat és székhelyek, térképes és szólás-kérdések, témasorrend és -árak, feloldás, napi játékcsillag-határ, igaz-hamis, betűvadász; korábbról: keresés-normalizálás Kotlin és Python között 1005 címen, tartalom–DB szinkron, válaszkeverés, osztályzás, pajtás, PIN, helyreállító kód, játéklogika, Leitner, napi sorozat) |
| Felületi tesztek emulátoron (`AppSmokeTest`) | 3/3 zöld: ékezet nélküli keresés, fülek és játékok vissza gombbal, próbadolgozat indítása |
| `./gradlew assembleDebug` / `assembleRelease` | sikeres; a release APK 3,3 MB (a debug 20 MB) |
| Emulátor: frissítés a régi (v2) verzióról | a könyvjelző, a jegyzet és 3 olvasott jelölés megmaradt, a tartalom importja 1 mp |
| Emulátor: release, tiszta telepítés | a tananyag betöltése 0,3 mp (korábban 35–50 mp); R8 után is működik |
| Emulátor: sérült adatbázis | az app észleli az elavult tartalomtáblákat, újralétrehozza őket, a felhasználói adat érintetlen |
| Emulátor: sötét mód, memóriajáték | olvasható színek; a kártyák forgatása és a lépésszámláló működik |

A tesztelés közben talált és javított hiba: egy sérült vagy félbeszakadt frissítésből maradt adatbázison a tartalom betöltése se a gyors, se a tartalék úton nem sikerült. Most önjavító ellenőrzés fut előtte (`ensureContentSchema`).

## Tudatos döntések

- **DataStore helyett SharedPreferences marad.** A beállítások kicsik és szinkron olvasásúak (pl. a képernyőidő másodpercenként). A váltás sok kockázattal járna, és nem hozna érezhető előnyt.
- **Room helyett SQLiteOpenHelper marad.** A séma kicsi és tesztelt, a migrációk kézzel megírva működnek. A Room-ra váltás egy újabb migrációt kockáztatna a gyerek meglévő adatain.
- **Google-mentés:** az app adatait az Android biztonsági mentése menti, a PIN hash-ét is. Így visszaállítás után sem állíthat be a gyerek új PIN-t.
- **Új alkalmazásazonosító (`hu.tudastar.v2`), kérésre.** A cél a szűz, önálló telepítés volt; a régi app adatai nem jönnek át. A debug és a release ugyanezt az azonosítót és ugyanazt a debug kulcsot használja, ezért egymást frissítik, nem két külön app lesz. Ha később saját release kulcs készül, az azzal aláírt APK nem frissíti a debug kulccsal aláírtat: előtte el kell távolítani.

## Játékötletek a következő körre

- **Helyesírás-detektív:** két írásmódból kell a helyeset választani (j/ly, egybe/külön, -ba/-be). Új tartalom kell hozzá, kb. 100 szópár.
- **Kakukktojás:** négy fogalomból melyik nem illik a többihez. A memóriapárokból automatikusan generálható.
- **Szorzótábla-verseny:** a gyerek a pajtása ellen versenyez, a pajtás „gondolkodási ideje” a nehézséggel nő.
- **Napi rejtvény:** naponta egy logikai fejtörő extra csillagért.

## Nyitott tételek

1. **Távoli (GitHub) repó** – még nincs, a commitok csak helyben vannak.
2. **Saját release kulcs** – a `keytool` parancs a `keystore.properties.example` fájlban van. A kulcsot és a jelszót biztonságos helyen kell tartani.
3. **A régi, nem tanmenet-kártyák (~555 db, 1110 kérdés) szakmai átnézése** – a tanmenetkérdések (450) átnézve, a többi még nem.
4. **A PIN-t az állítja be, aki először nyitja meg a Szülői sarkot** – frissítés után nyisd meg te először.
5. **A `.git/worktrees/baseline` maradványmappa** – a Google Drive zárolja, nyugodtan törölhető.

## Fejlesztői jegyzetek

**Tartalom módosítása:**
1. JSON szerkesztése az `app/src/main/assets/content*/` mappában.
2. `python tools/fix_content.py` (kódolás, LaTeX, válaszpozíciók).
3. `python tools/build_content_db.py` – ez a validátort is lefuttatja, és újragenerálja az adatbázist.
4. A `ContentDbUpToDateTest` elbukik, ha a 3. lépés kimaradt.

**Adatbázis-séma:** `DATABASE_VERSION` növelése és új `if (oldVersion < N)` ág az `onUpgrade`-ben. A felhasználói táblákat soha ne dobd el.

**Tesztek:**
- `./gradlew testDebugUnitTest` – JVM unit tesztek;
- `./gradlew connectedDebugAndroidTest` – felületi füstteszt emulátoron vagy telefonon.

**Build:** a kimenet a `C:/temp/tudastar_build` mappába megy (a Google Drive zárolásai miatt). A Gradle démon 4 GB-ot kér: emulátorral együtt sok RAM kell, ezért érdemes a buildet és az emulátort nem egyszerre futtatni.
