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

data class WateeraThemePresetInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val inspiration: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchBg: Color
)

val WateeraThemeCatalog: List<WateeraThemePresetInfo> = listOf(
    WateeraThemePresetInfo("EMERALD", "Wateera Mint", "نعناع وتيرة", "Signature Tactile", Color(0xFF0D7A6E), Color(0xFFF1E4FF), Color(0xFFF3FAF8)),
    WateeraThemePresetInfo("NORD", "Nordic Frost", "صقيع الشمال", "Obsidian Nord", Color(0xFF3B6E8C), Color(0xFFE5EDF5), Color(0xFFF2F6FA)),
    WateeraThemePresetInfo("CATPPUCCIN", "Catppuccin Pastel", "كاتبوتشينو باستيل", "AnuPpuccin", Color(0xFF7287FD), Color(0xFFF2E2FF), Color(0xFFF6F4FB)),
    WateeraThemePresetInfo("THINGS", "Things Clean Blue", "أزرق Things النقي", "Things 3", Color(0xFF2563EB), Color(0xFFDBEAFE), Color(0xFFF5F8FC)),
    WateeraThemePresetInfo("EVERFOREST", "Everforest Sage", "غابة المريمية", "Everforest", Color(0xFF4D7C5D), Color(0xFFE6F2D9), Color(0xFFF8F6EE)),
    WateeraThemePresetInfo("ROSE_PINE", "Rosé Pine Dawn", "ورد الصنوبر", "Rosé Pine", Color(0xFFB4637A), Color(0xFFFBE7EE), Color(0xFFFAF4ED)),
    WateeraThemePresetInfo("TOKYO_NIGHT", "Tokyo Night", "ليل طوكيو", "Tokyo Night", Color(0xFF4F46E5), Color(0xFFE0E7FF), Color(0xFFF3F5FC)),
    WateeraThemePresetInfo("SOLARIZED", "Solarized Paper", "ورق دافئ مريح للعين", "Solarized", Color(0xFF2AA198), Color(0xFFEEE8D5), Color(0xFFFDF6E3)),
    WateeraThemePresetInfo("RED_GRAPHITE", "Bear Graphite", "جرافيت أحمر أنيق", "Bear App", Color(0xFFD9464A), Color(0xFFFEE2E2), Color(0xFFFAFAFA)),
    WateeraThemePresetInfo("DRACULA", "Dracula Vivid", "دراكولا الحيوي", "Dracula", Color(0xFF7C3AED), Color(0xFFEDE9FE), Color(0xFFF7F5FF))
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

// Brighter, high-contrast Dark Slate-Mint theme for clear readability & sharp outlines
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

fun resolveWateeraPalette(presetId: String, useDark: Boolean): WateeraExtendedColors {
    if (!useDark) {
        return when (presetId.uppercase()) {
            "NORD" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFF2F6FA), surfaceMintTint = Color(0xFFE5EFF7), inkOutline = Color(0xFF2E3440),
                primaryEmerald = Color(0xFF3B6E8C), secondaryLilac = Color(0xFFE8E4F8), onSecondaryLilac = Color(0xFF5E4B8B),
                tertiaryLime = Color(0xFFE2F2D5), onTertiaryLime = Color(0xFF3B5E2B), darkPillBg = Color(0xFF2E3440)
            )
            "CATPPUCCIN" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFF6F4FB), surfaceMintTint = Color(0xFFECE9FA), inkOutline = Color(0xFF302D41),
                primaryEmerald = Color(0xFF7287FD), secondaryLilac = Color(0xFFF3E2FF), onSecondaryLilac = Color(0xFF8839EF),
                tertiaryLime = Color(0xFFDDF5E4), onTertiaryLime = Color(0xFF2E6B42), darkPillBg = Color(0xFF302D41)
            )
            "THINGS" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFF5F8FC), surfaceMintTint = Color(0xFFE8F0FE), inkOutline = Color(0xFF1E293B),
                primaryEmerald = Color(0xFF2563EB), secondaryLilac = Color(0xFFEDE9FE), onSecondaryLilac = Color(0xFF6D28D9),
                tertiaryLime = Color(0xFFFEF3C7), onTertiaryLime = Color(0xFF92400E), darkPillBg = Color(0xFF1E293B)
            )
            "EVERFOREST" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFF8F6EE), surfaceMintTint = Color(0xFFEDF3E5), inkOutline = Color(0xFF2D353B),
                primaryEmerald = Color(0xFF4D7C5D), secondaryLilac = Color(0xFFF5E6E8), onSecondaryLilac = Color(0xFF9E4B64),
                tertiaryLime = Color(0xFFEBF4D2), onTertiaryLime = Color(0xFF4A6621), darkPillBg = Color(0xFF2D353B)
            )
            "ROSE_PINE" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFFAF4ED), surfaceMintTint = Color(0xFFF7E9EC), inkOutline = Color(0xFF393552),
                primaryEmerald = Color(0xFFB4637A), secondaryLilac = Color(0xFFEEE8F9), onSecondaryLilac = Color(0xFF6E579B),
                tertiaryLime = Color(0xFFF9EFE0), onTertiaryLime = Color(0xFF8A5A20), darkPillBg = Color(0xFF393552)
            )
            "TOKYO_NIGHT" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFF3F5FC), surfaceMintTint = Color(0xFFE6ECFA), inkOutline = Color(0xFF1F2335),
                primaryEmerald = Color(0xFF4F46E5), secondaryLilac = Color(0xFFEDE9FE), onSecondaryLilac = Color(0xFF6D28D9),
                tertiaryLime = Color(0xFFDCFCE7), onTertiaryLime = Color(0xFF166534), darkPillBg = Color(0xFF1F2335)
            )
            "SOLARIZED" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFFDF6E3), surfaceCard = Color(0xFFFFFCF2), surfaceMintTint = Color(0xFFEEE8D5), inkOutline = Color(0xFF073642),
                primaryEmerald = Color(0xFF2AA198), secondaryLilac = Color(0xFFF1E8F7), onSecondaryLilac = Color(0xFF6C71C4),
                tertiaryLime = Color(0xFFEBEFD0), onTertiaryLime = Color(0xFF5D6B00), darkPillBg = Color(0xFF073642)
            )
            "RED_GRAPHITE" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFFAFAFA), surfaceMintTint = Color(0xFFFEF2F2), inkOutline = Color(0xFF262626),
                primaryEmerald = Color(0xFFD9464A), secondaryLilac = Color(0xFFF3E8FF), onSecondaryLilac = Color(0xFF7E22CE),
                tertiaryLime = Color(0xFFECFCCB), onTertiaryLime = Color(0xFF3F6212), darkPillBg = Color(0xFF262626)
            )
            "DRACULA" -> LightWateeraColors.copy(
                canvasBg = Color(0xFFF7F5FF), surfaceMintTint = Color(0xFFEDE9FE), inkOutline = Color(0xFF282A36),
                primaryEmerald = Color(0xFF7C3AED), secondaryLilac = Color(0xFFFCE7F3), onSecondaryLilac = Color(0xFFBE185D),
                tertiaryLime = Color(0xFFDCFCE7), onTertiaryLime = Color(0xFF15803D), darkPillBg = Color(0xFF282A36)
            )
            else -> LightWateeraColors
        }
    } else {
        // Every dark theme uses bright, elevated slate surfaces & crisp outlines for effortless readability
        return when (presetId.uppercase()) {
            "NORD" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF242933), surfaceCard = Color(0xFF2E3440), surfaceMintTint = Color(0xFF354252),
                inkOutline = Color(0xFF6E88A6), primaryEmerald = Color(0xFF88C0D0), onPrimaryEmerald = Color(0xFF1B242E),
                textPrimary = Color(0xFFECEFF4), textSecondary = Color(0xFFC5D0E0), darkPillBg = Color(0xFF88C0D0), darkPillText = Color(0xFF1B242E)
            )
            "CATPPUCCIN" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF24273A), surfaceCard = Color(0xFF30344A), surfaceMintTint = Color(0xFF393E59),
                inkOutline = Color(0xFF8A94C7), primaryEmerald = Color(0xFFC6A0F6), onPrimaryEmerald = Color(0xFF1E1D2F),
                textPrimary = Color(0xFFCAD3F5), textSecondary = Color(0xFFA5ADCB), darkPillBg = Color(0xFFC6A0F6), darkPillText = Color(0xFF1E1D2F)
            )
            "THINGS" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF1B2230), surfaceCard = Color(0xFF252E40), surfaceMintTint = Color(0xFF263854),
                inkOutline = Color(0xFF6384B8), primaryEmerald = Color(0xFF60A5FA), onPrimaryEmerald = Color(0xFF0E1B30),
                textPrimary = Color(0xFFF1F5F9), textSecondary = Color(0xFFCBD5E1), darkPillBg = Color(0xFF60A5FA), darkPillText = Color(0xFF0E1B30)
            )
            "EVERFOREST" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF272E33), surfaceCard = Color(0xFF323C41), surfaceMintTint = Color(0xFF37473E),
                inkOutline = Color(0xFF7D9A7E), primaryEmerald = Color(0xFFA7C080), onPrimaryEmerald = Color(0xFF1E261C),
                textPrimary = Color(0xFFD3C6AA), textSecondary = Color(0xFFB5B9A7), darkPillBg = Color(0xFFA7C080), darkPillText = Color(0xFF1E261C)
            )
            "ROSE_PINE" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF232136), surfaceCard = Color(0xFF2E2B45), surfaceMintTint = Color(0xFF3E314A),
                inkOutline = Color(0xFF9A80B0), primaryEmerald = Color(0xFFEBBCBA), onPrimaryEmerald = Color(0xFF2A1822),
                textPrimary = Color(0xFFE0DEF4), textSecondary = Color(0xFFC4BBD9), darkPillBg = Color(0xFFEBBCBA), darkPillText = Color(0xFF2A1822)
            )
            "TOKYO_NIGHT" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF1F2335), surfaceCard = Color(0xFF292E42), surfaceMintTint = Color(0xFF2F3859),
                inkOutline = Color(0xFF6F84C4), primaryEmerald = Color(0xFF7AA2F7), onPrimaryEmerald = Color(0xFF141B2E),
                textPrimary = Color(0xFFE2E8FF), textSecondary = Color(0xFFB4C0E8), darkPillBg = Color(0xFF7AA2F7), darkPillText = Color(0xFF141B2E)
            )
            "SOLARIZED" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF0B3540), surfaceCard = Color(0xFF124452), surfaceMintTint = Color(0xFF15525E),
                inkOutline = Color(0xFF569AA8), primaryEmerald = Color(0xFF35C4B8), onPrimaryEmerald = Color(0xFF062524),
                textPrimary = Color(0xFFFDF6E3), textSecondary = Color(0xFFC5D5D1), darkPillBg = Color(0xFF35C4B8), darkPillText = Color(0xFF062524)
            )
            "RED_GRAPHITE" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF222428), surfaceCard = Color(0xFF2E3136), surfaceMintTint = Color(0xFF422E31),
                inkOutline = Color(0xFF8C6B70), primaryEmerald = Color(0xFFF87171), onPrimaryEmerald = Color(0xFF2B1012),
                textPrimary = Color(0xFFF5F5F5), textSecondary = Color(0xFFC7CCD4), darkPillBg = Color(0xFFF87171), darkPillText = Color(0xFF2B1012)
            )
            "DRACULA" -> DarkWateeraColors.copy(
                canvasBg = Color(0xFF282A36), surfaceCard = Color(0xFF343746), surfaceMintTint = Color(0xFF413A5E),
                inkOutline = Color(0xFF8F83C7), primaryEmerald = Color(0xFFBD93F9), onPrimaryEmerald = Color(0xFF1E172E),
                textPrimary = Color(0xFFF8F8F2), textSecondary = Color(0xFFCFCDE0), darkPillBg = Color(0xFFBD93F9), darkPillText = Color(0xFF1E172E)
            )
            else -> DarkWateeraColors
        }
    }
}
