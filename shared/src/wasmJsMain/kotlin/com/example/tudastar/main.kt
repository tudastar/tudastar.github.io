package com.example.tudastar

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.ComposeViewport
import com.example.tudastar.platform.WebPlatform
import com.example.tudastar.platform.hideLoader
import com.example.tudastar.platform.isPageVisible
import com.example.tudastar.platform.onPageHidden
import com.example.tudastar.platform.requestPersistentStorage
import com.example.tudastar.resources.Res
import com.example.tudastar.ui.TudastarApp
import com.example.tudastar.ui.theme.TudastarTheme
import kotlinx.browser.document
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A böngészős változat belépési pontja (index.html → tudastar.js → ez a függvény). */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    requestPersistentStorage()
    val session = AppSession(WebPlatform())

    // KÉPERNYŐIDŐ: csak akkor számol, amikor a lap látható (mint Androidon az előtérben lévő app)
    MainScope().launch {
        while (true) {
            delay(1000)
            if (isPageVisible()) session.container.screenTimeManager.tickOneSecond()
        }
    }
    onPageHidden { session.container.screenTimeManager.flush() }

    ComposeViewport(document.getElementById("app")!!) {
        // A canvasos felület nem látja a rendszer betűtípusait: az emojik (Twemoji) és néhány
        // szimbólum (nyilak, ✓) tartalék betűtípusként töltődik be, mielőtt az app megjelenik.
        val fontResolver = LocalFontFamilyResolver.current
        var fontsReady by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            runCatching {
                val emoji = Res.readBytes("files/Twemoji.Mozilla.ttf")
                val symbols = Res.readBytes("files/SymbolsFallback.ttf")
                fontResolver.preload(FontFamily(Font("Twemoji", emoji), Font("SymbolsFallback", symbols)))
            }
            fontsReady = true
            hideLoader()
        }
        if (fontsReady) {
            TudastarTheme {
                TudastarApp(session)
            }
        }
    }
}
