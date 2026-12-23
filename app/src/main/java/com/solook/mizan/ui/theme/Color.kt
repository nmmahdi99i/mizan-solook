package com.solook.mizan.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.solook.mizan.domain.model.SpiritualAxis

// ==============================================================================
// Locked Light Mode Palette — Warm Ivory (SPEC.md Section 6.1)
// ==============================================================================
val LightBackground = Color(0xFFFAF8F5)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF2EEE6)
val LightOutlineVariant = Color(0xFFE6E0D5)
val LightOnBackground = Color(0xFF1C242B)
val LightOnSurfaceVariant = Color(0xFF5B6670)
val LightPrimary = Color(0xFF0E7C7B)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD6F1F0)
val LightOnPrimaryContainer = Color(0xFF063B3A)
val LightSecondary = Color(0xFFB5892E)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFF8EED6)
val LightOnSecondaryContainer = Color(0xFF4B360A)
val LightError = Color(0xFFB91C1C)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF7F1D1D)

// ==============================================================================
// Locked Dark Mode Palette — OLED Deep Navy Charcoal (SPEC.md Section 6.1)
// ==============================================================================
val DarkBackground = Color(0xFF0B0F17)
val DarkSurface = Color(0xFF131A26)
val DarkSurfaceVariant = Color(0xFF1B2434)
val DarkOutlineVariant = Color(0xFF263247)
val DarkOnBackground = Color(0xFFEEF2F7)
val DarkOnSurfaceVariant = Color(0xFF9BA7B8)
val DarkPrimary = Color(0xFF2DD4BF)
val DarkOnPrimary = Color(0xFF042F2E)
val DarkPrimaryContainer = Color(0xFF103E3D)
val DarkOnPrimaryContainer = Color(0xFF99F6E4)
val DarkSecondary = Color(0xFFE5B95C)
val DarkOnSecondary = Color(0xFF2D2005)
val DarkSecondaryContainer = Color(0xFF3A2D12)
val DarkOnSecondaryContainer = Color(0xFFFDE6A8)
val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF3B151B)
val DarkOnErrorContainer = Color(0xFFFECACA)

/**
 * Extended semantic color tokens for the 6 spiritual/fortress axes,
 * vessel progression bars, spiritual residue glow, and warning banners.
 */
@Immutable
data class MizanExtendedColors(
    val isDark: Boolean,
    val axisPeace: Color,
    val axisConnection: Color,
    val axisMetaphysical: Color,
    val axisShield: Color,
    val axisJinnDefense: Color,
    val axisJinnOffense: Color,
    val warningBg: Color,
    val warningText: Color,
    val residueGlow: Color,
    val expandedCapFill: Color,
    val positiveDelta: Color,
    val negativeDelta: Color,
    val goldAccent: Color,
    val cardBorder: Color
) {
    fun colorForAxis(axis: SpiritualAxis): Color = when (axis) {
        SpiritualAxis.PEACE -> axisPeace
        SpiritualAxis.CONNECTION -> axisConnection
        SpiritualAxis.METAPHYSICAL -> axisMetaphysical
        SpiritualAxis.SHIELD -> axisShield
        SpiritualAxis.JINN_DEFENSE -> axisJinnDefense
        SpiritualAxis.JINN_OFFENSE -> axisJinnOffense
    }
}

val LightMizanExtendedColors = MizanExtendedColors(
    isDark = false,
    axisPeace = Color(0xFF0E7C7B),
    axisConnection = Color(0xFF1B8A5A),
    axisMetaphysical = Color(0xFF4F46E5),
    axisShield = Color(0xFFC78A1F),
    axisJinnDefense = Color(0xFFC25E1A),
    axisJinnOffense = Color(0xFF9F1239),
    warningBg = Color(0xFFFEF3C7),
    warningText = Color(0xFF92400E),
    residueGlow = Color(0xFFD97706),
    expandedCapFill = Color(0xFF0E7C7B).copy(alpha = 0.14f),
    positiveDelta = Color(0xFF15803D),
    negativeDelta = Color(0xFFBE123C),
    goldAccent = Color(0xFFB5892E),
    cardBorder = LightOutlineVariant
)

val DarkMizanExtendedColors = MizanExtendedColors(
    isDark = true,
    axisPeace = Color(0xFF2DD4BF),
    axisConnection = Color(0xFF34D399),
    axisMetaphysical = Color(0xFF818CF8),
    axisShield = Color(0xFFFBBF24),
    axisJinnDefense = Color(0xFFFB923C),
    axisJinnOffense = Color(0xFFFB7185),
    warningBg = Color(0xFF2E2212),
    warningText = Color(0xFFFCD34D),
    residueGlow = Color(0xFFF59E0B),
    expandedCapFill = Color(0xFF2DD4BF).copy(alpha = 0.18f),
    positiveDelta = Color(0xFF4ADE80),
    negativeDelta = Color(0xFFFB7185),
    goldAccent = Color(0xFFE5B95C),
    cardBorder = DarkOutlineVariant
)

val MizanLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = Color(0xFFCFC7B8),
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

val MizanDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = Color(0xFF818CF8),
    onTertiary = Color(0xFF1E1B4B),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = Color(0xFF394863),
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)
