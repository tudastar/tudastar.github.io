package com.example.tudastar.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.badges.BadgeCatalog
import com.example.tudastar.logic.badges.BadgeManager
import com.example.tudastar.logic.badges.BadgeStat
import com.example.tudastar.logic.badges.WeekSummary
import java.time.format.TextStyle
import java.util.Locale

private val HU = Locale.forLanguageTag("hu")

/** Kitüntetések polca és a gyerek heti összefoglalója. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesScreen(badges: BadgeManager, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(topBar = { GameTopBar("🏅 Kitüntetéseim", null, onBack) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("🏅 Polc", fontWeight = FontWeight.Bold) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("📅 A hetem", fontWeight = FontWeight.Bold) })
            }
            if (tab == 0) BadgeShelf(badges) else WeekForChild(badges)
        }
    }
}

@Composable
private fun BadgeShelf(badges: BadgeManager) {
    val earned by badges.earned.collectAsState()
    val values = remember(earned) { badges.values() }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(104.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "${earned.size} / ${BadgeCatalog.all.size} kitüntetés. Mindegyikért +${BadgeCatalog.BONUS_STARS} ⭐ jár!",
                fontWeight = FontWeight.Bold
            )
        }
        items(BadgeCatalog.all) { badge ->
            val has = badge.id in earned
            val progress = ((values[badge.stat] ?: 0).toFloat() / badge.threshold).coerceIn(0f, 1f)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (has) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(modifier = Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (has) badge.icon else "🔒", fontSize = 36.sp, modifier = Modifier.alpha(if (has) 1f else 0.6f))
                    Text(badge.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, maxLines = 2)
                    Text(badge.description, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                    if (!has) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekForChild(badges: BadgeManager) {
    val week = remember { badges.week() }
    val previous = remember { badges.week(1) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(childPraise(week, previous), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        StatRow("📖", "Elolvasott kártya", week[BadgeStat.CARDS_READ])
        StatRow("✏️", "Kvíz", week[BadgeStat.QUIZZES])
        StatRow("🎮", "Játék", week[BadgeStat.GAMES])
        StatRow("⭐", "Gyűjtött csillag", week[BadgeStat.STARS])
        StatRow("💕", "Gondoskodás a pajtásról", week[BadgeStat.CARE])
        StatRow("📅", "Aktív nap", week.activeDays)
        WeekBars(badges, week)
    }
}

@Composable
private fun StatRow(icon: String, label: String, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 24.sp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, modifier = Modifier.weight(1f))
        Text("$value", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
    }
}

/** Napi oszlopok: elolvasott kártya + kvíz + játék. */
@Composable
private fun WeekBars(badges: BadgeManager, week: WeekSummary) {
    val perDay = week.days.map { d -> listOf(BadgeStat.CARDS_READ, BadgeStat.QUIZZES, BadgeStat.GAMES).sumOf { badges.day(d, it) } }
    val max = (perDay.maxOrNull() ?: 0).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth().height(140.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        week.days.forEachIndexed { i, day ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxHeight()) {
                Text("${perDay[i]}", fontSize = 11.sp)
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height((100f * perDay[i] / max).coerceAtLeast(3f).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(barColor)
                )
                Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, HU), fontSize = 11.sp)
            }
        }
    }
}

private fun childPraise(week: WeekSummary, previous: WeekSummary): String {
    val now = week[BadgeStat.CARDS_READ] + week[BadgeStat.QUIZZES] + week[BadgeStat.GAMES]
    val before = previous[BadgeStat.CARDS_READ] + previous[BadgeStat.QUIZZES] + previous[BadgeStat.GAMES]
    return when {
        now == 0 -> "Ezen a héten még nem tanultunk. Kezdjük el ma egy kártyával! 🌱"
        now > before && before > 0 -> "Szuper hét! Többet tanultál, mint a múlt héten! 🚀"
        week.activeDays >= 5 -> "Hű, a hét szinte minden napján tanultál! 🔥"
        else -> "Ügyes voltál ezen a héten! Így tovább! 🌟"
    }
}

// ---------------------------------------------------------------- SZÜLŐI HETI JELENTÉS

fun weeklyReportText(childName: String, week: WeekSummary, previous: WeekSummary, weakTopics: List<String>, earnedThisWeek: List<String>): String {
    val name = childName.ifBlank { "A gyermek" }
    val first = week.days.first(); val last = week.days.last()
    fun trend(stat: BadgeStat): String {
        val d = week[stat] - previous[stat]
        return when { d > 0 -> " (↑ +$d)"; d < 0 -> " (↓ $d)"; else -> "" }
    }
    return buildString {
        appendLine("📚 Tudástár – heti jelentés")
        appendLine("$name, ${first.monthValue}.${first.dayOfMonth}. – ${last.monthValue}.${last.dayOfMonth}.")
        appendLine()
        appendLine("📅 Aktív napok: ${week.activeDays} / 7")
        appendLine("📖 Elolvasott kártyák: ${week[BadgeStat.CARDS_READ]}${trend(BadgeStat.CARDS_READ)}")
        appendLine("✏️ Kvízek: ${week[BadgeStat.QUIZZES]}${trend(BadgeStat.QUIZZES)}, ebből hibátlan: ${week[BadgeStat.PERFECT_QUIZ]}")
        appendLine("🎮 Játékok: ${week[BadgeStat.GAMES]}${trend(BadgeStat.GAMES)}")
        appendLine("⭐ Gyűjtött csillagok: ${week[BadgeStat.STARS]}")
        if (earnedThisWeek.isNotEmpty()) appendLine("🏅 Új kitüntetések: ${earnedThisWeek.joinToString(", ")}")
        if (weakTopics.isNotEmpty()) appendLine("🎯 Érdemes gyakorolni: ${weakTopics.joinToString(", ")}")
    }.trimEnd()
}

fun shareText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

/** A Szülői sarok heti jelentése, megosztás gombbal (üzenetküldő, e-mail). */
@Composable
fun WeeklyReportSection(badges: BadgeManager, childName: String, loadWeakTopics: suspend () -> List<String>) {
    val context = LocalContext.current
    val weak by produceState(emptyList<String>()) { value = loadWeakTopics() }
    val report = remember(weak) {
        val week = badges.week()
        val since = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        val newBadges = BadgeCatalog.all.filter { badges.earnedAt(it.id) >= since && it.id in badges.earned.value }.map { "${it.icon} ${it.name}" }
        weeklyReportText(childName, week, badges.week(1), weak, newBadges)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Text(report, modifier = Modifier.padding(12.dp).fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = { shareText(context, "Tudástár – heti jelentés", report) }, modifier = Modifier.fillMaxWidth()) {
            Text("📤 Jelentés megosztása")
        }
    }
}
