package com.jugger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Paleta oficial extraída del Manual de Marca e Identidad Visual — Jugger Colombia 2025–2026.
 */
object JuggerColors {
    // Tricolor primario
    val AzulRey = Color(0xFF053287)
    val AzulNoche = Color(0xFF031D52)
    val AzulDinamico = Color(0xFF1D56B8)
    val AzulAcero = Color(0xFF7CAAD5)
    val AzulSuave = Color(0xFFEEF3FA)

    val Oro = Color(0xFFECC81E)
    val OroWcag = Color(0xFF8C6D00)
    val OroTextoClaro = Color(0xFF6B5300)
    val OroSuave = Color(0xFFFDF8E1)

    val Carmesi = Color(0xFFA10F2A)
    val CarmesiOscuro = Color(0xFF7A0B20)
    val CarmesiProfundo = Color(0xFF5C0717)
    val CarmesiSuave = Color(0xFFFBECEF)
    val CarmesiDarkWcag = Color(0xFFF48A9D)

    val NegroCarbon = Color(0xFF020202)

    // Semáforo / KPI
    val VerdeSeguro = Color(0xFF1E8449)
    val VerdeSuave = Color(0xFFEAF7EE)
    val VerdeTexto = Color(0xFF145A32)
    val VerdeDark = Color(0xFF4ADE80)

    // Neutros Light
    val FondoClaro = Color(0xFFF4F6FA)
    val SuperficieClara = Color(0xFFFFFFFF)
    val TextoClaro = Color(0xFF111827)
    val GrisMedio = Color(0xFF5A6475)
    val BordeClaro = Color(0xFFDCE2EC)

    // Neutros Dark
    val FondoOscuro = Color(0xFF0B1220)
    val SuperficieOscura = Color(0xFF131E33)
    val SuperficieAltOscura = Color(0xFF1A2945)
    val TextoOscuro = Color(0xFFF1F5F9)
    val GrisOscuroMuted = Color(0xFFA9B8CF)
    val BordeOscuro = Color(0xFF253655)

    // Zonas Arbitrales (Reglamento 2025)
    val ZonaAC = Color(0xFFC678DD)
    val ZonaAS = Color(0xFF3B49DF)
    val ZonaAM1 = Color(0xFFF5B041)
    val ZonaAM2 = Color(0xFFA10F2A)
    val ZonaAPP = Color(0xFF8FB98D)

    fun refereeRoleColor(role: String): Color = when (role.uppercase()) {
        "AC" -> ZonaAC
        "AS" -> ZonaAS
        "AM1" -> ZonaAM1
        "AM2" -> ZonaAM2
        "APP" -> ZonaAPP
        else -> AzulRey
    }
}

private val ArbitralLightColorScheme = lightColorScheme(
    primary = JuggerColors.Carmesi,
    onPrimary = Color.White,
    primaryContainer = JuggerColors.CarmesiSuave,
    onPrimaryContainer = JuggerColors.CarmesiOscuro,
    secondary = JuggerColors.AzulRey,
    onSecondary = Color.White,
    secondaryContainer = JuggerColors.AzulSuave,
    onSecondaryContainer = JuggerColors.AzulNoche,
    tertiary = JuggerColors.OroWcag,
    onTertiary = Color.White,
    tertiaryContainer = JuggerColors.OroSuave,
    onTertiaryContainer = JuggerColors.OroTextoClaro,
    background = JuggerColors.FondoClaro,
    onBackground = JuggerColors.TextoClaro,
    surface = JuggerColors.SuperficieClara,
    onSurface = JuggerColors.TextoClaro,
    surfaceVariant = JuggerColors.AzulSuave,
    onSurfaceVariant = JuggerColors.GrisMedio,
    outline = JuggerColors.BordeClaro,
    outlineVariant = JuggerColors.BordeClaro,
    error = JuggerColors.Carmesi,
    onError = Color.White,
    errorContainer = JuggerColors.CarmesiSuave,
    onErrorContainer = JuggerColors.CarmesiOscuro
)

private val ArbitralDarkColorScheme = darkColorScheme(
    primary = JuggerColors.Carmesi,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A0E1B),
    onPrimaryContainer = JuggerColors.CarmesiDarkWcag,
    secondary = JuggerColors.AzulAcero,
    onSecondary = JuggerColors.FondoOscuro,
    secondaryContainer = JuggerColors.SuperficieAltOscura,
    onSecondaryContainer = JuggerColors.TextoOscuro,
    tertiary = JuggerColors.Oro,
    onTertiary = JuggerColors.FondoOscuro,
    tertiaryContainer = Color(0xFF332B10),
    onTertiaryContainer = JuggerColors.Oro,
    background = JuggerColors.FondoOscuro,
    onBackground = JuggerColors.TextoOscuro,
    surface = JuggerColors.SuperficieOscura,
    onSurface = JuggerColors.TextoOscuro,
    surfaceVariant = JuggerColors.SuperficieAltOscura,
    onSurfaceVariant = JuggerColors.GrisOscuroMuted,
    outline = JuggerColors.BordeOscuro,
    outlineVariant = JuggerColors.BordeOscuro,
    error = JuggerColors.CarmesiDarkWcag,
    onError = JuggerColors.FondoOscuro,
    errorContainer = Color(0xFF4A0E1B),
    onErrorContainer = JuggerColors.CarmesiDarkWcag
)

private val JuegoLightColorScheme = lightColorScheme(
    primary = JuggerColors.AzulRey,
    onPrimary = Color.White,
    primaryContainer = JuggerColors.AzulSuave,
    onPrimaryContainer = JuggerColors.AzulNoche,
    secondary = JuggerColors.AzulDinamico,
    onSecondary = Color.White,
    secondaryContainer = JuggerColors.AzulSuave,
    onSecondaryContainer = JuggerColors.AzulNoche,
    tertiary = JuggerColors.OroWcag,
    onTertiary = Color.White,
    tertiaryContainer = JuggerColors.OroSuave,
    onTertiaryContainer = JuggerColors.OroTextoClaro,
    background = JuggerColors.FondoClaro,
    onBackground = JuggerColors.TextoClaro,
    surface = JuggerColors.SuperficieClara,
    onSurface = JuggerColors.TextoClaro,
    surfaceVariant = JuggerColors.AzulSuave,
    onSurfaceVariant = JuggerColors.GrisMedio,
    outline = JuggerColors.BordeClaro,
    outlineVariant = JuggerColors.BordeClaro,
    error = JuggerColors.Carmesi,
    onError = Color.White,
    errorContainer = JuggerColors.CarmesiSuave,
    onErrorContainer = JuggerColors.CarmesiOscuro
)

private val JuegoDarkColorScheme = darkColorScheme(
    primary = JuggerColors.AzulDinamico,
    onPrimary = Color.White,
    primaryContainer = JuggerColors.AzulNoche,
    onPrimaryContainer = JuggerColors.AzulAcero,
    secondary = JuggerColors.AzulAcero,
    onSecondary = JuggerColors.FondoOscuro,
    secondaryContainer = JuggerColors.SuperficieAltOscura,
    onSecondaryContainer = JuggerColors.TextoOscuro,
    tertiary = JuggerColors.Oro,
    onTertiary = JuggerColors.FondoOscuro,
    tertiaryContainer = Color(0xFF332B10),
    onTertiaryContainer = JuggerColors.Oro,
    background = JuggerColors.FondoOscuro,
    onBackground = JuggerColors.TextoOscuro,
    surface = JuggerColors.SuperficieOscura,
    onSurface = JuggerColors.TextoOscuro,
    surfaceVariant = JuggerColors.SuperficieAltOscura,
    onSurfaceVariant = JuggerColors.GrisOscuroMuted,
    outline = JuggerColors.BordeOscuro,
    outlineVariant = JuggerColors.BordeOscuro,
    error = JuggerColors.CarmesiDarkWcag,
    onError = JuggerColors.FondoOscuro,
    errorContainer = Color(0xFF4A0E1B),
    onErrorContainer = JuggerColors.CarmesiDarkWcag
)

/**
 * Paleta categórica oficial de 8 colores para equipos (Manual de Marca 2025–2026).
 */
val TeamColorPresets = listOf(
    0xFF053287L, // Azul Rey Jugger
    0xFFECC81EL, // Amarillo Oro Jugger
    0xFFA10F2AL, // Rojo Carmesí Jugger
    0xFF1E88A8L, // Azul Turquesa
    0xFF2E7D32L, // Verde Deportivo
    0xFFD97706L, // Ámbar Competitivo
    0xFF4C1D95L, // Púrpura Real
    0xFF5A6475L  // Gris Independiente
)

@Composable
fun JuggerTheme(
    darkTheme: Boolean = false,
    arbitralLine: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        arbitralLine && darkTheme -> ArbitralDarkColorScheme
        arbitralLine && !darkTheme -> ArbitralLightColorScheme
        !arbitralLine && darkTheme -> JuegoDarkColorScheme
        else -> JuegoLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = JuggerTypography,
        content = content
    )
}
