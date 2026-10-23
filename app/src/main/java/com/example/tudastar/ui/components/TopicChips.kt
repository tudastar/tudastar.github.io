package com.example.tudastar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tudastar.data.model.Category

/**
 * Témaválasztó gombok több sorban (nem kell oldalra görgetni), ebben a sorrendben:
 * [Mind], Matek, Magyar, Környezet, Angol, [4. osztályos tanmenet], majd a többi téma.
 * A zárolt témák lakattal és az árukkal jelennek meg; koppintásra [onLockedClick] hívódik.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicChipFlow(
    selected: Category?,
    onSelect: (Category?) -> Unit,
    isUnlocked: (Category) -> Boolean,
    onLockedClick: (Category) -> Unit,
    modifier: Modifier = Modifier,
    allLabel: String? = "🌟 Mind",
    curriculumSelected: Boolean? = null,
    onToggleCurriculum: () -> Unit = {}
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        if (allLabel != null) {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(allLabel) })
        }
        Category.displayOrder.forEachIndexed { index, cat ->
            if (index == 4 && curriculumSelected != null) {
                FilterChip(
                    selected = curriculumSelected,
                    onClick = onToggleCurriculum,
                    label = { Text("🎒 4. osztály", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                )
            }
            if (isUnlocked(cat)) {
                FilterChip(
                    selected = selected == cat,
                    onClick = { onSelect(if (selected == cat) null else cat) },
                    label = { Text("${cat.icon} ${shortName(cat)}") }
                )
            } else {
                FilterChip(
                    selected = false,
                    onClick = { onLockedClick(cat) },
                    label = { Text("🔒 ${shortName(cat)} · ${cat.unlockPrice}⭐") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

/** Rövid témanevek a gombokra (a teljes név a kártyákon látszik). */
fun shortName(cat: Category): String = when (cat) {
    Category.MATH_LOGIC -> "Matek"
    Category.HUNGARIAN -> "Magyar"
    Category.NATURE_SCIENCE -> "Környezet"
    Category.ENGLISH -> "Angol"
    Category.HUMAN_BODY -> "Emberi test"
    Category.EARTH -> "Föld"
    Category.CULTURES -> "Kultúrák"
    Category.ARTS_EMOTIONS -> "Művészet"
    Category.INVENTIONS -> "Találmányok"
    else -> cat.huName
}

/** Téma feloldása csillagért: megerősítés, vagy ha nincs elég csillag, hogy mennyi hiányzik. */
@Composable
fun UnlockTopicDialog(
    category: Category,
    stars: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val price = category.unlockPrice
    val enough = stars >= price
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${category.icon} ${category.huName}", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                if (enough) {
                    "Ez a téma $price csillagba kerül. Most $stars csillagod van. Feloldod?"
                } else {
                    "Ehhez a témához $price csillag kell, neked most $stars van. Még ${price - stars} csillag hiányzik – " +
                        "olvass kártyákat, tölts ki kvízeket és teljesítsd a napi küldetést!"
                }
            )
        },
        confirmButton = {
            if (enough) {
                Button(onClick = onConfirm) { Text("Feloldom! 🔓") }
            } else {
                Button(onClick = onDismiss) { Text("Rendben") }
            }
        },
        dismissButton = {
            if (enough) TextButton(onClick = onDismiss) { Text("Mégse") }
        }
    )
}
