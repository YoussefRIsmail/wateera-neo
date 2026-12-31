package com.wateera.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class WateeraAppLook(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String
) {
    TACTILE_EDITORIAL(
        "TACTILE_EDITORIAL",
        "Tactile Editorial",
        "التحريري الملموس (الأصلي)",
        "Signature outlined cards with tactile bottom shadow lip",
        "بطاقات محدّدة بظل سفلي ملموس (تصميم وتيرة الأصلي)"
    ),
    PAPER_JOURNAL(
        "PAPER_JOURNAL",
        "Paper Journal",
        "مظهر الورق والمفكرة",
        "Warm parchment surfaces with subtle notebook paper lines",
        "خامات ورقية دافئة مع خطوط دفتر هادئة في كل الشاشات"
    ),
    SOFT_MINIMAL(
        "SOFT_MINIMAL",
        "Soft Minimal",
        "عصري ناعم (بدون حواف)",
        "Clean soft-elevated cards with smooth hairline borders",
        "بطاقات ناعمة بظلال خفيفة وحواف دائرية هادئة"
    ),
    NEO_GLASS(
        "NEO_GLASS",
        "Neo-Glass Calm",
        "زجاجي شفاف هادئ",
        "Frosted translucent surfaces with crisp accent outlines",
        "أسطح زجاجية هادئة بإطار لوني ناعم"
    ),
    HIGH_CONTRAST(
        "HIGH_CONTRAST",
        "High-Contrast Crisp",
        "تباين عالٍ واضح",
        "Bold crisp borders for maximum clarity day & night",
        "حدود واضحة وتباين عالٍ لأفضل قراءة نهاراً وليلاً"
    );

    companion object {
        fun fromId(id: String?): WateeraAppLook =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TACTILE_EDITORIAL
    }
}

val LocalWateeraColors = staticCompositionLocalOf { LightWateeraColors }
val LocalWateeraLook = staticCompositionLocalOf { WateeraAppLook.TACTILE_EDITORIAL }

object WateeraTheme {
    val colors: WateeraExtendedColors
        @Composable get() = LocalWateeraColors.current
    val look: WateeraAppLook
        @Composable get() = LocalWateeraLook.current
}

@Composable
fun WateeraAppTheme(
    themeMode: String = "SYSTEM",
    accentPreset: String = "EMERALD",
    appLook: String = WateeraAppLook.TACTILE_EDITORIAL.id,
    isRtl: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }
    val resolvedLook = remember(appLook) { WateeraAppLook.fromId(appLook) }
    val extended = remember(useDark, accentPreset) { resolveWateeraPalette(accentPreset, useDark) }
    val m3Scheme = remember(useDark, extended) {
        if (useDark) {
            darkColorScheme(
                primary = extended.primaryEmerald,
                onPrimary = extended.onPrimaryEmerald,
                secondary = extended.onSecondaryLilac,
                background = extended.canvasBg,
                surface = extended.surfaceCard,
                onBackground = extended.textPrimary,
                onSurface = extended.textPrimary,
                outline = extended.inkOutline
            )
        } else {
            lightColorScheme(
                primary = extended.primaryEmerald,
                onPrimary = extended.onPrimaryEmerald,
                secondary = extended.onSecondaryLilac,
                background = extended.canvasBg,
                surface = extended.surfaceCard,
                onBackground = extended.textPrimary,
                onSurface = extended.textPrimary,
                outline = extended.inkOutline
            )
        }
    }
    val typography = remember { wateeraTypography() }
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalWateeraColors provides extended,
        LocalWateeraLook provides resolvedLook,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(colorScheme = m3Scheme, typography = typography, content = content)
    }
}
