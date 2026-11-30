package com.example.consenzy.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.consenzy.brand.Branding
import com.example.consenzy.brand.Neutrals
import com.example.consenzy.brand.ReType

/** The organisation's colours (from its re_type) plus the shared neutrals. */
@Immutable
data class AppColors(
    val primary: Color,
    val primaryDark: Color,
    val tint: Color,
    val background: Color = Color(Neutrals.BACKGROUND),
    val surface: Color = Color(Neutrals.SURFACE),
    val text: Color = Color(Neutrals.TEXT),
    val secondaryText: Color = Color(Neutrals.SECONDARY_TEXT),
    val hairline: Color = Color(Neutrals.HAIRLINE),
    val success: Color = Color(Neutrals.SUCCESS),
    val successText: Color = Color(Neutrals.SUCCESS_TEXT),
    val successBg: Color = Color(Neutrals.SUCCESS_BG),
    val warning: Color = Color(Neutrals.WARNING),
    val warningBg: Color = Color(Neutrals.WARNING_BG),
    val danger: Color = Color(Neutrals.DANGER),
    val dangerText: Color = Color(Neutrals.DANGER_TEXT),
    val dangerBg: Color = Color(Neutrals.DANGER_BG),
    val neutralText: Color = Color(Neutrals.NEUTRAL_TEXT),
    val neutralBg: Color = Color(Neutrals.NEUTRAL_BG),
) {
    companion object {
        fun of(type: ReType) = AppColors(Color(type.primary), Color(type.primaryDark), Color(type.tint))
    }
}

/** The type scale of the design (system font). */
object AppType {
    /** 30/700: the hero amount. */
    val display = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)

    /** 22/700: screen titles. */
    val title = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)

    /** 17/600: card titles. */
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)

    /** 15/400: body. */
    val body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal)

    /** 13/600: labels. */
    val label = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)

    /** 12/400: secondary captions. */
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)

    /** 15/600: button text. */
    val button = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
}

object AppShapes {
    val card = RoundedCornerShape(16.dp)
    val button = RoundedCornerShape(12.dp)
    val hero = RoundedCornerShape(20.dp)
}

val LocalAppColors = staticCompositionLocalOf { AppColors.of(ReType.BANK) }

/** Shortcut for the current organisation's colours. */
val colors: AppColors
    @Composable get() = LocalAppColors.current

/** Material 3 themed with the organisation's colours, the design's type scale and radii (light only). */
@Composable
fun BankTheme(branding: Branding, content: @Composable () -> Unit) {
    val c = remember(branding.reType) { AppColors.of(branding.reType) }
    val scheme = lightColorScheme(
        primary = c.primary,
        onPrimary = Color.White,
        primaryContainer = c.tint,
        onPrimaryContainer = c.primaryDark,
        secondary = c.primary,
        onSecondary = Color.White,
        secondaryContainer = c.tint,
        onSecondaryContainer = c.primaryDark,
        tertiary = c.primary,
        background = c.background,
        onBackground = c.text,
        surface = c.surface,
        onSurface = c.text,
        surfaceVariant = c.background,
        onSurfaceVariant = c.secondaryText,
        surfaceTint = c.surface,
        surfaceBright = c.surface,
        surfaceDim = c.background,
        surfaceContainerLowest = c.surface,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface,
        surfaceContainerHighest = c.hairline,
        outline = c.secondaryText,
        outlineVariant = c.hairline,
        error = c.danger,
        onError = Color.White,
        errorContainer = c.dangerBg,
        onErrorContainer = c.dangerText,
        inverseSurface = c.text,
        inverseOnSurface = Color.White,
        inversePrimary = c.tint,
    )
    val typography = Typography(
        displaySmall = AppType.display,
        headlineLarge = AppType.display,
        headlineMedium = AppType.title,
        headlineSmall = AppType.title,
        titleLarge = AppType.title,
        titleMedium = AppType.headline,
        titleSmall = AppType.button,
        bodyLarge = AppType.body,
        bodyMedium = AppType.body,
        bodySmall = AppType.caption,
        labelLarge = AppType.button,
        labelMedium = AppType.label,
        labelSmall = AppType.caption.copy(fontWeight = FontWeight.Medium),
    )
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = AppShapes.button,
        medium = AppShapes.card,
        large = AppShapes.hero,
        extraLarge = RoundedCornerShape(28.dp),
    )
    CompositionLocalProvider(LocalAppColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}
