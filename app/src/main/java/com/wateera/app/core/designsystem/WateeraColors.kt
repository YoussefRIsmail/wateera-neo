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

val DarkWateeraColors = WateeraExtendedColors(
    canvasBg = Color(0xFF0C1514),
    surfaceCard = Color(0xFF142220),
    surfaceMintTint = Color(0xFF192D2A),
    inkOutline = Color(0xFF345650),
    primaryEmerald = Color(0xFF2DD4BF),
    onPrimaryEmerald = Color(0xFF07231F),
    secondaryLilac = Color(0xFF2E1E42),
    onSecondaryLilac = Color(0xFFDFB8FF),
    tertiaryLime = Color(0xFF243818),
    onTertiaryLime = Color(0xFFBEF264),
    textPrimary = Color(0xFFEEF6F4),
    textSecondary = Color(0xFF9BB2AE),
    dividerSubtle = Color(0xFF233834),
    brandGold = Color(0xFFF3C969),
    dangerMuted = Color(0xFFF87171),
    darkPillBg = Color(0xFF2DD4BF),
    darkPillText = Color(0xFF07231F)
)
