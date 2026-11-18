package com.example.tudastar.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.NavHostController
import androidx.navigation.bindToBrowserNavigation
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import kotlin.io.encoding.Base64

actual fun secureRandomBytes(size: Int): ByteArray = Base64.Default.decode(randomBytesBase64(size))

actual fun stripDiacritic(ch: Char): Char = nfdFirstChar(ch.toString()).firstOrNull() ?: ch

@Composable
actual fun rememberTextFileSaver(mimeType: String, onResult: (Boolean) -> Unit): (fileName: String, content: String) -> Unit {
    val callback by rememberUpdatedState(onResult)
    return { fileName, content -> callback(downloadText(fileName, mimeType, content)) }
}

@Composable
actual fun rememberTextFilePicker(onPicked: (PickedFile) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    return {
        pickTextFile(
            onText = { text -> callback(object : PickedFile { override suspend fun readText() = text }) },
            onError = { message -> showToast("A fájl nem olvasható: $message", 3500) }
        )
    }
}

@Composable
actual fun rememberImageSharer(): suspend (image: ImageBitmap, fileName: String, subject: String) -> Unit = { image, fileName, subject ->
    val png = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)?.bytes
        ?: error("A kép nem kódolható")
    shareOrDownloadPng("data:image/png;base64," + Base64.Default.encode(png), fileName, subject)
}

/** Böngészőben nincs értesítés (az emlékeztető beállítása rejtve marad). */
@Composable
actual fun rememberNotificationPermissionRequester(onResult: (Boolean) -> Unit): () -> Boolean = { false }

@OptIn(ExperimentalBrowserHistoryApi::class)
@Composable
actual fun BindPlatformNavigation(navController: NavHostController) {
    LaunchedEffect(navController) { navController.bindToBrowserNavigation() }
}
