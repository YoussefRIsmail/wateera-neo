package com.wateera.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Immutable
data class WateeraExtendedColors(
    val canvasBg: Color,
    val surfaceCard: Color,
    val surfaceMintTint: Color,
    val inkOutline: Color,
    val primaryEmerald: Color,
    val onPrimaryEmerald: Color,
    val secondaryLilac: Color,
    val onSecondaryLilac: Color,
    val tertiaryLime: Color,
    val onTertiaryLime: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val dividerSubtle: Color,
    val brandGold: Color,
    val dangerMuted: Color,
    val darkPillBg: Color,
    val darkPillText: Color
) {
    /** High-contrast foreground ink for [brandGold] surfaces across light & dark modes. */
    val onBrandGold: Color
        get() = if (canvasBg.luminance() < 0.3f) canvasBg else textPrimary
}

data class WateeraThemePresetInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val inspiration: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchBg: Color
)

/**
 * V8.0 Single Fast Identity:
 * Unified calm Emerald/Teal + warm Amber/Gold palette (clean Light + comfortable Charcoal-Teal Dark).
 * Never uses pure black #000000.
 */
val WateeraThemeCatalog: List<WateeraThemePresetInfo> = listOf(
    WateeraThemePresetInfo(
        id = "WATEERA_EMERALD",
        nameEn = "Wateera Calm Emerald",
        nameAr = "وتيرة الزمردي الهادئ",
        inspiration = "Wateera V8 Unified",
        swatchPrimary = Color(0xFF0B7A6E),
        swatchSecondary = Color(0xFFD48F35),
        swatchBg = Color(0xFFF6F9F8)
    )
)

val LightWateeraColors = WateeraExtendedColors(
    canvasBg = Color(0xFFF6F9F8),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceMintTint = Color(0xFFE7F4F1),
    inkOutline = Color(0xFF1A3A36),
    primaryEmerald = Color(0xFF0B7A6E),
    onPrimaryEmerald = Color(0xFFFFFFFF),
    secondaryLilac = Color(0xFFFDF3E3),
    onSecondaryLilac = Color(0xFF9E5D12),
    tertiaryLime = Color(0xFFE8F7EE),
    onTertiaryLime = Color(0xFF166534),
    textPrimary = Color(0xFF142321),
    textSecondary = Color(0xFF5A6E6B),
    dividerSubtle = Color(0xFFDCE7E4),
    brandGold = Color(0xFFD48F35),
    dangerMuted = Color(0xFFC83E3E),
    darkPillBg = Color(0xFF142321),
    darkPillText = Color(0xFFF6F9F8)
)

val DarkWateeraColors = WateeraExtendedColors(
    canvasBg = Color(0xFF111817),
    surfaceCard = Color(0xFF192221),
    surfaceMintTint = Color(0xFF1C312E),
    inkOutline = Color(0xFF3F6A64),
    primaryEmerald = Color(0xFF2DD4BF),
    onPrimaryEmerald = Color(0xFF092420),
    secondaryLilac = Color(0xFF2E2417),
    onSecondaryLilac = Color(0xFFEBB864),
    tertiaryLime = Color(0xFF152C22),
    onTertiaryLime = Color(0xFF6EE7B7),
    textPrimary = Color(0xFFF2F7F6),
    textSecondary = Color(0xFF9FB5B1),
    dividerSubtle = Color(0xFF263533),
    brandGold = Color(0xFFEBB864),
    dangerMuted = Color(0xFFF07171),
    darkPillBg = Color(0xFF2DD4BF),
    darkPillText = Color(0xFF092420)
)

// Backwards-compatible aliases for any existing references
val SakinaLightColors = LightWateeraColors
val SakinaDarkColors = DarkWateeraColors

fun resolveWateeraPalette(@Suppress("UNUSED_PARAMETER") presetId: String, useDark: Boolean): WateeraExtendedColors =
    if (useDark) DarkWateeraColors else LightWateeraColors
