package com.solook.mizan.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class MizanFontFamilies(
    val persianUiFont: FontFamily,
    val arabicDuaFont: FontFamily
)

val LocalMizanFonts = staticCompositionLocalOf {
    MizanFontFamilies(
        persianUiFont = FontFamily.SansSerif,
        arabicDuaFont = FontFamily.Serif
    )
}

/**
 * Zero-crash dynamic font loader (SPEC.md Section 1.4).
 * Never references R.font.* directly so Gradle builds succeed cleanly even when binary .ttf files
 * are not committed to Git. Dropping Vazirmatn/Amiri .ttf files into res/font/ automatically
 * activates them at runtime.
 */
@SuppressLint("DiscouragedApi")
fun loadMizanFontFamilies(context: Context): MizanFontFamilies {
    val resources = context.resources
    val pkg = context.packageName

    val vazirRegular = resources.getIdentifier("vazirmatn_regular", "font", pkg)
    val vazirMedium = resources.getIdentifier("vazirmatn_medium", "font", pkg)
    val vazirBold = resources.getIdentifier("vazirmatn_bold", "font", pkg)

    val persianFamily = if (vazirRegular != 0) {
        runCatching {
            val fonts = mutableListOf(Font(vazirRegular, FontWeight.Normal))
            if (vazirMedium != 0) fonts += Font(vazirMedium, FontWeight.Medium)
            if (vazirBold != 0) fonts += Font(vazirBold, FontWeight.Bold)
            FontFamily(fonts)
        }.getOrDefault(FontFamily.SansSerif)
    } else {
        FontFamily.SansSerif
    }

    val amiriRegular = resources.getIdentifier("amiri_regular", "font", pkg)
    val amiriBold = resources.getIdentifier("amiri_bold", "font", pkg)

    val arabicFamily = if (amiriRegular != 0) {
        runCatching {
            val fonts = mutableListOf(Font(amiriRegular, FontWeight.Normal))
            if (amiriBold != 0) fonts += Font(amiriBold, FontWeight.Bold)
            FontFamily(fonts)
        }.getOrDefault(FontFamily.Serif)
    } else {
        FontFamily.Serif
    }

    return MizanFontFamilies(
        persianUiFont = persianFamily,
        arabicDuaFont = arabicFamily
    )
}

fun buildMizanTypography(persianUiFont: FontFamily): Typography {
    return Typography(
        displaySmall = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 42.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 34.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 30.sp
        ),
        titleLarge = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 28.sp
        ),
        titleMedium = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        titleSmall = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 22.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 24.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 22.sp
        ),
        bodySmall = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = persianUiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    )
}
