package com.example.tudastar.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class GameType {
    EXAM,
    TOPIC_QUIZ,
    TRUE_FALSE,
    LETTER_HUNT,
    MAP_QUIZ,
    SAYINGS,
    TIMELINE,
    DUEL,
    MEMORY,
    SCRAMBLE,
    LIGHTNING,
    MENTAL_MATH,
    SPELLING,
    ODD_ONE_OUT,
    TIMES_RACE,
    DAILY_PUZZLE
}

@Composable
fun GamesHubScreen(
    onSelectGame: (GameType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "🎮 Tudástár Játékközpont",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Gyakorold a tanultakat játékosan és gyűjts csillagokat! Napi egy játék a küldetés része.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GameMenuCard(
                    icon = "📝",
                    title = "Dolgozat Próbateszt (4. osztály)",
                    subtitle = "Valós iskolai felmérő környezetismeretből, matekból és magyar nyelvtanból!",
                    badge = "Iskolai felkészítő",
                    badgeColor = Color(0xFF5B4BD6),
                    onClick = { onSelectGame(GameType.EXAM) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🧩",
                    title = "Napi rejtvény",
                    subtitle = "Minden nap új, 5 feladatos fejtörő: matek, helyesírás, kakukktojás, találós kérdés. Napi bónusz és sorozat!",
                    badge = "Naponta új",
                    badgeColor = Color(0xFFC2185B),
                    onClick = { onSelectGame(GameType.DAILY_PUZZLE) }
                )
            }

            item {
                GameMenuCard(
                    icon = "❓",
                    title = "Témakvíz",
                    subtitle = "Sima feleletválasztós kvíz időkorlát nélkül, abból a témából, amit választasz.",
                    badge = "Kvíz",
                    badgeColor = Color(0xFF7B5FD9),
                    onClick = { onSelectGame(GameType.TOPIC_QUIZ) }
                )
            }

            item {
                GameMenuCard(
                    icon = "✅",
                    title = "Igaz vagy hamis?",
                    subtitle = "Gyors döntések: tényleg ez a helyes válasz? Két gomb, sok nevetés.",
                    badge = "Gyors",
                    badgeColor = Color(0xFF2FA897),
                    onClick = { onSelectGame(GameType.TRUE_FALSE) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🎈",
                    title = "Betűvadász",
                    subtitle = "Találd ki a szót a meghatározásból, mielőtt minden lufi kipukkad!",
                    badge = "Magyar nyelv",
                    badgeColor = Color(0xFFD9893B),
                    onClick = { onSelectGame(GameType.LETTER_HUNT) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🔍",
                    title = "Helyesírás-detektív",
                    subtitle = "j vagy ly? Egybe vagy külön? -ba vagy -ban? Nyomozd ki a helyes alakot – 150 feladat!",
                    badge = "Magyar nyelv",
                    badgeColor = Color(0xFFD9893B),
                    onClick = { onSelectGame(GameType.SPELLING) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🥚",
                    title = "Kakukktojás",
                    subtitle = "Három összetartozik, egy kilóg a sorból. Megtalálod?",
                    badge = "Gondolkodtató",
                    badgeColor = Color(0xFF6F42C1),
                    onClick = { onSelectGame(GameType.ODD_ONE_OUT) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🗺️",
                    title = "Térképes kvíz",
                    subtitle = "Vármegyék, székhelyek, vizek, tájak, hegységek, szomszédos országok és „Hol van?” – Magyarország térképén.",
                    badge = "Környezetismeret",
                    badgeColor = Color(0xFF1E9E8A),
                    onClick = { onSelectGame(GameType.MAP_QUIZ) }
                )
            }

            item {
                GameMenuCard(
                    icon = "💬",
                    title = "Szóláskiegészítő",
                    subtitle = "„Madarat lehetne vele …” – fejezd be a szólást, és tudd meg, mit jelent! 80 szólás és közmondás.",
                    badge = "Magyar nyelv",
                    badgeColor = Color(0xFFD9893B),
                    onClick = { onSelectGame(GameType.SAYINGS) }
                )
            }

            item {
                GameMenuCard(
                    icon = "⏳",
                    title = "Idővonal Rendezés",
                    subtitle = "34 történelmi esemény és nagy találmány időrendbe rakása.",
                    badge = "Újdonság",
                    badgeColor = Color(0xFF28A745),
                    onClick = { onSelectGame(GameType.TIMELINE) }
                )
            }

            item {
                GameMenuCard(
                    icon = "⚔️",
                    title = "Kétjátékos Párbaj Kvíz",
                    subtitle = "Osztott képernyős gyorsasági kvíz két játékosnak egyetlen tableten vagy telefonon!",
                    badge = "Családi / 2 Játékos",
                    badgeColor = Color(0xFF17A2B8),
                    onClick = { onSelectGame(GameType.DUEL) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🧠",
                    title = "Fogalom Párosító Memória",
                    subtitle = "398 fogalompár 13 témából: keresd meg az összetartozókat!",
                    badge = "Gondolkodtató",
                    badgeColor = Color(0xFF6F42C1),
                    onClick = { onSelectGame(GameType.MEMORY) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🔤",
                    title = "Magyar Szókirakó",
                    subtitle = "Betűkből kirakósdi, amely kezeli a kettős betűket (CS, GY, SZ, ZS, DZS).",
                    badge = "Magyar nyelv",
                    badgeColor = Color(0xFFFD7E14),
                    onClick = { onSelectGame(GameType.SCRAMBLE) }
                )
            }

            item {
                GameMenuCard(
                    icon = "⚡",
                    title = "Villámkvíz",
                    subtitle = "60 másodperc, minél több helyes válasz – döntsd meg a saját csúcsodat!",
                    badge = "Gyorsasági",
                    badgeColor = Color(0xFFE0A800),
                    onClick = { onSelectGame(GameType.LIGHTNING) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🔢",
                    title = "Fejszámoló Mester",
                    subtitle = "Szorzótábla, osztás, kerek tízesek és mértékváltás alsó tagozatosoknak.",
                    badge = "Matematika",
                    badgeColor = Color(0xFF007BFF),
                    onClick = { onSelectGame(GameType.MENTAL_MATH) }
                )
            }

            item {
                GameMenuCard(
                    icon = "🏁",
                    title = "Szorzótábla-verseny",
                    subtitle = "Versenyezz a pajtásoddal: ki old meg előbb 15 szorzást?",
                    badge = "Matematika",
                    badgeColor = Color(0xFF007BFF),
                    onClick = { onSelectGame(GameType.TIMES_RACE) }
                )
            }
        }
    }
}

@Composable
fun GameMenuCard(
    icon: String,
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 36.sp)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = badge,
                        color = badgeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
