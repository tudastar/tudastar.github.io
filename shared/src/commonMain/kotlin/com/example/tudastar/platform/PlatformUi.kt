package com.example.tudastar.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.navigation.NavHostController

/** A felhasználó által kiválasztott fájl; a tartalma csak megerősítés után olvasódik be. */
interface PickedFile {
    suspend fun readText(): String
}

/**
 * Szöveges fájl mentése. A visszaadott függvény elindítja a mentést (Androidon a rendszer mentési
 * párbeszédablaka, böngészőben letöltés); a végén [onResult] jelzi, sikerült-e.
 */
@Composable
expect fun rememberTextFileSaver(mimeType: String, onResult: (Boolean) -> Unit): (fileName: String, content: String) -> Unit

/** Szöveges fájl kiválasztása (Androidon fájlválasztó, böngészőben feltöltés). */
@Composable
expect fun rememberTextFilePicker(onPicked: (PickedFile) -> Unit): () -> Unit

/** Kép (pl. oklevél) megosztása vagy mentése PNG-ként. */
@Composable
expect fun rememberImageSharer(): suspend (image: ImageBitmap, fileName: String, subject: String) -> Unit

/**
 * Értesítési engedély kérése (Android 13+). A visszaadott függvény igazat ad, ha engedélyt kellett kérni
 * (az eredmény az [onResult]-ba érkezik), hamisat, ha nincs rá szükség.
 */
@Composable
expect fun rememberNotificationPermissionRequester(onResult: (Boolean) -> Unit): () -> Boolean

/** Böngészőben a címsor és a vissza gomb a navigációt követi; Androidon nincs teendő. */
@Composable
expect fun BindPlatformNavigation(navController: NavHostController)
