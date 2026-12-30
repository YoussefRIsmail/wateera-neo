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

val LocalWateeraColors = staticCompositionLocalOf { LightWateeraColors }

object WateeraTheme {
    val colors: WateeraExtendedColors
        @Composable get() = LocalWateeraColors.current
}

@Composable
fun WateeraAppTheme(
    themeMode: String = "SYSTEM",
    accentPreset: String = "EMERALD",
    isRtl: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }

    val extended = remember(useDark, accentPreset) {
        val base = if (useDark) DarkWateeraColors else LightWateeraColors
        when (accentPreset) {
            "LILAC" -> base.copy(
                primaryEmerald = if (useDark) base.onSecondaryLilac else base.onSecondaryLilac
            )
            "OCEAN" -> base.copy(
                primaryEmerald = if (useDark) androidx.compose.ui.graphics.Color(0xFF38BDF8)
                else androidx.compose.ui.graphics.Color(0xFF125B6B)
            )
            else -> base
        }
    }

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
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            content = content
        )
    }
}
