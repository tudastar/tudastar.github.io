package com.example.tudastar

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Felületi füstteszt a fő folyamatokra (emulátoron vagy telefonon: ./gradlew connectedDebugAndroidTest).
 * A napi limitet kikapcsolja, hogy a "Mára vége" ablak ne zavarjon.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as TudastarApplication
        app.session.container.screenTimeManager.dailyLimitMinutes = 0
        app.session.container.screenTimeManager.dismissBreak()
        // A tananyag betöltése az első indításkor eltarthat egy ideig
        rule.waitUntilAtLeastOneExists(hasText("Felfedezés"), timeoutMillis = 120_000)
    }

    @Test
    fun ekezet_nelkuli_kereses_megtalalja_matyast() {
        rule.onNode(hasSetTextAction()).performTextInput("matyas")
        rule.waitUntilAtLeastOneExists(hasText("Mátyás király", substring = true), timeoutMillis = 10_000)
    }

    @Test
    fun fulek_es_jatekok_megnyilnak_es_vissza_lehet_lepni() {
        rule.onNodeWithText("Játékok").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Tudástár Játékközpont", substring = true))

        // A játéklista lusta lista: a képernyőn kívüli elemhez előbb oda kell görgetni
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Fejszámoló Mester"))
        rule.onNodeWithText("Fejszámoló Mester").performClick()
        rule.waitUntilAtLeastOneExists(hasText("⌫ Töröl"))
        rule.onNodeWithContentDescription("Vissza").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Tudástár Játékközpont", substring = true))

        rule.onNodeWithText("Próbateszt").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Holnap dolgozatot írsz?", substring = true))

        rule.onNodeWithText("Pajtásom").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Szobám & Játék"))
    }

    @Test
    fun probadolgozat_elindul_kevert_valaszokkal() {
        rule.onNodeWithText("Próbateszt").performClick()
        rule.onNodeWithText("Próbateszt Indítása!").performClick()
        rule.waitUntilAtLeastOneExists(hasText("1 / 10. kérdés"), timeoutMillis = 10_000)
    }
}
