package com.wateera.app.core.designsystem

import android.app.Activity
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

enum class WateeraAppLook(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String
) {
    CALM_DOT_GRID(
        "CALM_DOT_GRID",
        "Wateera Calm Dot-Grid",
        "ورق نقطي هادئ (هوية وتيرة)",
        "Warm ivory dot-grid canvas with crisp hairline cards and calm focus",
        "خلفية ورقية نقطية هادئة مع بطاقات نقية وتنظيم بصري مريح للعين"
    ),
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
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CALM_DOT_GRID
    }
}

val LocalWateeraColors = staticCompositionLocalOf { SakinaLightColors }
val LocalWateeraLook = staticCompositionLocalOf { WateeraAppLook.CALM_DOT_GRID }


data class WateeraResponsiveMetrics(
    val horizontalPadding: Dp = 16.dp,
    val sectionSpacing: Dp = 14.dp,
    val maxContentWidth: Dp = 760.dp,
    val isCompact: Boolean = false,
    val isExpanded: Boolean = false
)

val LocalWateeraMetrics = staticCompositionLocalOf { WateeraResponsiveMetrics() }

object WateeraTheme {
    val metrics: WateeraResponsiveMetrics
        @Composable get() = LocalWateeraMetrics.current
    val colors: WateeraExtendedColors
        @Composable get() = LocalWateeraColors.current
    val look: WateeraAppLook
        @Composable get() = LocalWateeraLook.current
}

@Composable
fun WateeraAppTheme(
    themeMode: String = "SYSTEM",
    accentPreset: String = "WATEERA_SAKINA",
    appLook: String = WateeraAppLook.CALM_DOT_GRID.id,
    isRtl: Boolean = true,
    fontScaleStep: Int = 1,
    fontStyle: String = "SANS",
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val responsive = remember(screenWidthDp) {
        when {
            screenWidthDp < 370 -> WateeraResponsiveMetrics(horizontalPadding = 12.dp, sectionSpacing = 10.dp, maxContentWidth = 600.dp, isCompact = true, isExpanded = false)
            screenWidthDp >= 600 -> WateeraResponsiveMetrics(horizontalPadding = 24.dp, sectionSpacing = 16.dp, maxContentWidth = 780.dp, isCompact = false, isExpanded = true)
            else -> WateeraResponsiveMetrics(horizontalPadding = 16.dp, sectionSpacing = 14.dp, maxContentWidth = 680.dp, isCompact = false, isExpanded = false)
        }
    }
    val typography = remember(fontStyle) { wateeraTypography(fontStyle) }
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val baseDensity = LocalDensity.current
    val scaleFactor = when (fontScaleStep.coerceIn(0, 3)) {
        0 -> 0.90f
        2 -> 1.12f
        3 -> 1.24f
        else -> 1.00f
    }
    val adjustedDensity = remember(baseDensity, scaleFactor) {
        Density(density = baseDensity.density, fontScale = baseDensity.fontScale * scaleFactor)
    }
    CompositionLocalProvider(
        LocalWateeraColors provides extended,
        LocalWateeraLook provides resolvedLook,
        LocalWateeraMetrics provides responsive,
        LocalDensity provides adjustedDensity,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(colorScheme = m3Scheme, typography = typography, content = content)
    }
}
