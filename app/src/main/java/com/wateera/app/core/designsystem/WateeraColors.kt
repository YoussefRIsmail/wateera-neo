package com.wateera.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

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
)

val LightWateeraColors = WateeraExtendedColors(
    canvasBg = Color(0xFFF3FAF8),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceMintTint = Color(0xFFEAF7F3),
    inkOutline = Color(0xFF122422),
    primaryEmerald = Color(0xFF0D7A6E),
    onPrimaryEmerald = Color(0xFFFFFFFF),
    secondaryLilac = Color(0xFFF1E4FF),
    onSecondaryLilac = Color(0xFF6B21A8),
    tertiaryLime = Color(0xFFE3F9A8),
    onTertiaryLime = Color(0xFF365314),
    textPrimary = Color(0xFF10201E),
    textSecondary = Color(0xFF526865),
    dividerSubtle = Color(0xFFD7E6E2),
    brandGold = Color(0xFFE8BC5D),
    dangerMuted = Color(0xFFC24141),
    darkPillBg = Color(0xFF122422),
    darkPillText = Color(0xFFFFFFFF)
)

// Lighter, brighter, high-contrast Dark Slate-Mint theme for clear readability & sharp outlines
val DarkWateeraColors = WateeraExtendedColors(
    canvasBg = Color(0xFF162321),
    surfaceCard = Color(0xFF213431),
    surfaceMintTint = Color(0xFF1E3E39),
    inkOutline = Color(0xFF578E85),
    primaryEmerald = Color(0xFF2DD4BF),
    onPrimaryEmerald = Color(0xFF062520),
    secondaryLilac = Color(0xFF3D2B59),
    onSecondaryLilac = Color(0xFFF0DBFF),
    tertiaryLime = Color(0xFF2E471C),
    onTertiaryLime = Color(0xFFD9F99D),
    textPrimary = Color(0xFFF7FCFB),
    textSecondary = Color(0xFFBFD8D3),
    dividerSubtle = Color(0xFF35524D),
    brandGold = Color(0xFFF5D076),
    dangerMuted = Color(0xFFFCA5A5),
    darkPillBg = Color(0xFF2DD4BF),
    darkPillText = Color(0xFF062520)
)
