package com.solook.mizan.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.solook.mizan.data.local.prefs.AppThemeMode

val LocalMizanColors = staticCompositionLocalOf { LightMizanExtendedColors }

object MizanThemeExtras {
    val colors: MizanExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMizanColors.current

    val fonts: MizanFontFamilies
        @Composable
        @ReadOnlyComposable
        get() = LocalMizanFonts.current
}

/**
 * Root theme enforcing 100% RTL layout direction regardless of Android OS locale,
 * dynamic Light/Dark color schemes, and zero-crash Persian/Arabic font loading.
 */
@Composable
fun MizanTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) MizanDarkColorScheme else MizanLightColorScheme
    val extendedColors = if (isDark) DarkMizanExtendedColors else LightMizanExtendedColors

    val context = LocalContext.current
    val fontFamilies = remember(context) { loadMizanFontFamilies(context) }
    val typography = remember(fontFamilies) { buildMizanTypography(fontFamilies.persianUiFont) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMizanColors provides extendedColors,
        LocalMizanFonts provides fontFamilies
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
