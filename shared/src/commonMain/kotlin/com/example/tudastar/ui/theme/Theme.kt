package com.example.tudastar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.ExperimentalTextApi
import org.jetbrains.compose.resources.Font
import com.example.tudastar.resources.Res
import com.example.tudastar.resources.nunito
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tudastar.ui.util.ReadingSettings

/**
 * Sötét szövegszín a fixen világos hátterű dobozokhoz (zöld/sárga/piros visszajelzések, "Tudtad-e?"),
 * hogy sötét témában is olvashatók maradjanak.
 */
val OnLightContainer = Color(0xFF1A202C)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Választható kinézet (színpaletta). Az ingyenesek ára 0, a többi csillagért oldható fel a Profilban. */
data class AppPalette(
    val id: String,
    val name: String,
    val emoji: String,
    val price: Int,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
) {
    val swatch: List<Color> get() = listOf(primary, secondary, tertiary)
}

object Palettes {
    // Az ikon színvilágából indulva: levendula + menta, rózsaszín helyett meleg barack/arany kiegészítőkkel
    val all = listOf(
        AppPalette("lavender", "Levendula", "💜", 0, Color(0xFF7B5FD9), Color(0xFF2FA897), Color(0xFFD9893B)),
        AppPalette("mint", "Menta", "🌿", 0, Color(0xFF1E9E8A), Color(0xFF7B5FD9), Color(0xFFE07B54)),
        AppPalette("ocean", "Óceán", "🌊", 150, Color(0xFF2F6FD8), Color(0xFF1FA3C2), Color(0xFFE9A23B)),
        AppPalette("peach", "Barack", "🍑", 200, Color(0xFFD2633C), Color(0xFF2A9D8F), Color(0xFF7E5CCF)),
        AppPalette("forest", "Erdő", "🌲", 250, Color(0xFF3E8E4E), Color(0xFFB7862C), Color(0xFF6E5BC9)),
        AppPalette("galaxy", "Galaxis", "🌌", 350, Color(0xFF5B4BD6), Color(0xFFA855C9), Color(0xFF2FB3C9))
    )

    val default: AppPalette get() = all.first()

    fun byId(id: String?): AppPalette = all.firstOrNull { it.id == id } ?: default
}

private val White = Color.White
private val Black = Color.Black

/** Világos színséma a paletta három alapszínéből (a konténerek fehér felé keverve). */
private fun lightScheme(p: AppPalette): ColorScheme = lightColorScheme(
    primary = p.primary,
    onPrimary = White,
    primaryContainer = lerp(p.primary, White, 0.82f),
    onPrimaryContainer = lerp(p.primary, Black, 0.62f),
    secondary = p.secondary,
    onSecondary = White,
    secondaryContainer = lerp(p.secondary, White, 0.80f),
    onSecondaryContainer = lerp(p.secondary, Black, 0.65f),
    tertiary = p.tertiary,
    onTertiary = White,
    tertiaryContainer = lerp(p.tertiary, White, 0.80f),
    onTertiaryContainer = lerp(p.tertiary, Black, 0.65f),
    background = lerp(p.primary, White, 0.965f),
    onBackground = Color(0xFF1D1A24),
    surface = lerp(p.primary, White, 0.965f),
    onSurface = Color(0xFF1D1A24),
    surfaceVariant = lerp(p.primary, White, 0.87f),
    onSurfaceVariant = Color(0xFF4A4458),
    surfaceContainerLowest = White,
    surfaceContainerLow = lerp(p.primary, White, 0.95f),
    surfaceContainer = lerp(p.primary, White, 0.92f),
    surfaceContainerHigh = lerp(p.primary, White, 0.89f),
    surfaceContainerHighest = lerp(p.primary, White, 0.86f),
    outline = lerp(p.primary, Color(0xFF79747E), 0.7f),
    outlineVariant = lerp(p.primary, White, 0.75f)
)

/** Sötét színséma: világosított alapszínek sötét, enyhén színezett háttéren. */
private fun darkScheme(p: AppPalette): ColorScheme = darkColorScheme(
    primary = lerp(p.primary, White, 0.45f),
    onPrimary = lerp(p.primary, Black, 0.60f),
    primaryContainer = lerp(p.primary, Black, 0.40f),
    onPrimaryContainer = lerp(p.primary, White, 0.82f),
    secondary = lerp(p.secondary, White, 0.45f),
    onSecondary = lerp(p.secondary, Black, 0.65f),
    secondaryContainer = lerp(p.secondary, Black, 0.50f),
    onSecondaryContainer = lerp(p.secondary, White, 0.80f),
    tertiary = lerp(p.tertiary, White, 0.40f),
    onTertiary = lerp(p.tertiary, Black, 0.65f),
    tertiaryContainer = lerp(p.tertiary, Black, 0.50f),
    onTertiaryContainer = lerp(p.tertiary, White, 0.80f),
    background = lerp(p.primary, Black, 0.90f),
    onBackground = Color(0xFFE8E1EE),
    surface = lerp(p.primary, Black, 0.90f),
    onSurface = Color(0xFFE8E1EE),
    surfaceVariant = lerp(p.primary, Black, 0.70f),
    onSurfaceVariant = Color(0xFFCBC3D9),
    surfaceContainerLowest = lerp(p.primary, Black, 0.93f),
    surfaceContainerLow = lerp(p.primary, Black, 0.88f),
    surfaceContainer = lerp(p.primary, Black, 0.85f),
    surfaceContainerHigh = lerp(p.primary, Black, 0.81f),
    surfaceContainerHighest = lerp(p.primary, Black, 0.77f),
    outline = lerp(p.primary, Color(0xFF938F99), 0.7f),
    outlineVariant = lerp(p.primary, Black, 0.60f)
)

/** Nunito: kerekded, gyerekbarát betűtípus (változtatható vastagságú, a magyar ékezetekkel együtt). */
@OptIn(ExperimentalTextApi::class)
@Composable
private fun nunitoFamily(): FontFamily = FontFamily(
    listOf(400, 500, 600, 700, 800, 900).map { w ->
        Font(Res.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    }
)

private val BaseTypography = Typography()

private fun appTypography(Nunito: FontFamily) = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = Nunito),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = Nunito),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = Nunito),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = Nunito),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = Nunito),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = Nunito),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = Nunito),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = Nunito),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = Nunito),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = Nunito),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = Nunito),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = Nunito),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = Nunito),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = Nunito),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = Nunito)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TudastarTheme(content: @Composable () -> Unit) {
    val dark = when (ReadingSettings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = Palettes.byId(ReadingSettings.paletteId)
    val scheme = if (dark) darkScheme(palette) else lightScheme(palette)
    val nunito = nunitoFamily()
    val typography = remember(nunito) { appTypography(nunito) }
    // A képernyők háttere átlátszó, a tényleges hátteret (és a választott mintát) az AppBackgroundLayer rajzolja
    CompositionLocalProvider(LocalAppBackgroundColor provides scheme.background) {
        MaterialTheme(
            colorScheme = scheme.copy(background = Color.Transparent),
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
