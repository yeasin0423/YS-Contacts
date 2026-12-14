package com.ys.contacts.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The YS-One UI token set, shared with YS-Messages so the two apps read as one
 * family: a grey page, a white card, and anything recessed one shade darker
 * than the page. The accent is the only value that moves.
 */
@Immutable
data class YsColors(
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val page: Color,
    val card: Color,
    val well: Color,
    val wellStrong: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkFaint: Color,
    val hairline: Color,
    val bubbleIn: Color,
    val bubbleOut: Color,
    val onBubbleIn: Color,
    val onBubbleOut: Color,
    val danger: Color,
    val success: Color,
    val isDark: Boolean,
)

private val Light = YsColors(
    accent = Color(0xFF3482FF),
    onAccent = Color.White,
    accentSoft = Color(0x143482FF),
    page = Color(0xFFF3F4F7),
    card = Color(0xFFFFFFFF),
    well = Color(0xFFEDEEF2),
    wellStrong = Color(0xFFE2E5EA),
    ink = Color(0xFF111318),
    inkMuted = Color(0xFF585C65),
    inkFaint = Color(0xFF858B95),
    hairline = Color(0xFFE6E7EC),
    bubbleIn = Color(0xFFFFFFFF),
    bubbleOut = Color(0xFFD5E6FB),
    onBubbleIn = Color(0xFF111318),
    onBubbleOut = Color(0xFF0A2138),
    danger = Color(0xFFE5484D),
    success = Color(0xFF12A150),
    isDark = false,
)

private val Dark = YsColors(
    accent = Color(0xFF4C93FF),
    onAccent = Color(0xFF04121F),
    accentSoft = Color(0x2E4C93FF),
    page = Color(0xFF000000),
    card = Color(0xFF141518),
    well = Color(0xFF1E2024),
    wellStrong = Color(0xFF2A2D33),
    ink = Color(0xFFF1F2F5),
    inkMuted = Color(0xFFB6BCC6),
    inkFaint = Color(0xFF8D94A0),
    hairline = Color(0xFF26282D),
    bubbleIn = Color(0xFF1E2024),
    bubbleOut = Color(0xFF1D3E60),
    onBubbleIn = Color(0xFFF1F2F5),
    onBubbleOut = Color(0xFFE3EFFC),
    danger = Color(0xFFFF6B6F),
    success = Color(0xFF35C46F),
    isDark = true,
)

/** Accent seeds, in the order One UI lists them. */
data class AccentOption(val name: String, val light: Color, val dark: Color)

val AccentSeeds: List<AccentOption> = listOf(
    AccentOption("Blue", Color(0xFF3482FF), Color(0xFF4C93FF)),
    AccentOption("Green", Color(0xFF12A150), Color(0xFF35C46F)),
    AccentOption("Mint", Color(0xFF00A19C), Color(0xFF33C2BD)),
    AccentOption("Purple", Color(0xFF7C5CFF), Color(0xFF9C82FF)),
    AccentOption("Pink", Color(0xFFE8457E), Color(0xFFFF6E9E)),
    AccentOption("Red", Color(0xFFE5484D), Color(0xFFFF6B6F)),
    AccentOption("Orange", Color(0xFFEE7B1A), Color(0xFFFF9642)),
    AccentOption("Yellow", Color(0xFFD9A500), Color(0xFFF2BE1F)),
    AccentOption("Graphite", Color(0xFF5A6472), Color(0xFF8A94A3)),
)

val LocalYsColors = staticCompositionLocalOf { Light }

@Composable
fun YsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentIndex: Int = 0,
    useSystemAccent: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val seed = AccentSeeds.getOrElse(accentIndex) { AccentSeeds[0] }
    val base = if (darkTheme) Dark else Light

    val accent = when {
        useSystemAccent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            (if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).primary
        darkTheme -> seed.dark
        else -> seed.light
    }
    val ys = base.copy(
        accent = accent,
        accentSoft = accent.copy(alpha = if (darkTheme) 0.20f else 0.11f),
        onAccent = if (darkTheme) readableOn(accent) else Color.White,
    )

    val scheme: ColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = ys.accent,
            onPrimary = ys.onAccent,
            primaryContainer = ys.accentSoft,
            onPrimaryContainer = ys.accent,
            secondary = ys.accent,
            onSecondary = ys.onAccent,
            background = ys.page,
            onBackground = ys.ink,
            surface = ys.card,
            onSurface = ys.ink,
            surfaceVariant = ys.well,
            onSurfaceVariant = ys.inkMuted,
            surfaceContainer = ys.card,
            surfaceContainerHigh = ys.well,
            surfaceContainerHighest = ys.wellStrong,
            outline = ys.hairline,
            outlineVariant = ys.hairline,
            error = ys.danger,
        )
    } else {
        lightColorScheme(
            primary = ys.accent,
            onPrimary = ys.onAccent,
            primaryContainer = ys.accentSoft,
            onPrimaryContainer = ys.accent,
            secondary = ys.accent,
            onSecondary = ys.onAccent,
            background = ys.page,
            onBackground = ys.ink,
            surface = ys.card,
            onSurface = ys.ink,
            surfaceVariant = ys.well,
            onSurfaceVariant = ys.inkMuted,
            surfaceContainer = ys.card,
            surfaceContainerHigh = ys.well,
            surfaceContainerHighest = ys.wellStrong,
            outline = ys.hairline,
            outlineVariant = ys.hairline,
            error = ys.danger,
        )
    }

    CompositionLocalProvider(LocalYsColors provides ys) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ysTypography(),
            shapes = YsShapes,
            content = content,
        )
    }
}

/** Black or white on an accent fill, weighted the way One UI does it. */
fun readableOn(color: Color): Color {
    val luminance = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return if (luminance > 0.62f) Color(0xFF10131A) else Color.White
}

fun Color.mix(other: Color, ratio: Float): Color {
    val r = ratio.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * r,
        green = green + (other.green - green) * r,
        blue = blue + (other.blue - blue) * r,
        alpha = alpha + (other.alpha - alpha) * r,
    )
}

private val Sans = FontFamily.Default

/** One UI runs a tight, slightly condensed scale. */
fun ysTypography(scale: Float = 1f): Typography {
    val s = scale.coerceIn(0.85f, 1.25f)
    fun ts(size: Float, line: Float, weight: FontWeight, tracking: Float = 0f) = TextStyle(
        fontFamily = Sans,
        fontSize = (size * s).sp,
        lineHeight = (line * s).sp,
        fontWeight = weight,
        letterSpacing = tracking.sp,
    )
    return Typography(
        displayLarge = ts(34f, 40f, FontWeight.Bold, -0.7f),
        displayMedium = ts(30f, 36f, FontWeight.Bold, -0.6f),
        headlineLarge = ts(27f, 33f, FontWeight.Bold, -0.5f),
        headlineMedium = ts(23f, 29f, FontWeight.SemiBold, -0.4f),
        headlineSmall = ts(20f, 26f, FontWeight.SemiBold, -0.3f),
        titleLarge = ts(19f, 25f, FontWeight.SemiBold, -0.2f),
        titleMedium = ts(17f, 23f, FontWeight.Medium, -0.1f),
        titleSmall = ts(15.5f, 20f, FontWeight.Medium, 0f),
        bodyLarge = ts(17f, 24f, FontWeight.Normal, 0f),
        bodyMedium = ts(15.5f, 22f, FontWeight.Normal, 0f),
        bodySmall = ts(13.5f, 18f, FontWeight.Normal, 0.05f),
        labelLarge = ts(15.5f, 21f, FontWeight.Medium, 0.1f),
        labelMedium = ts(13.5f, 18f, FontWeight.Medium, 0.2f),
        labelSmall = ts(12.5f, 16f, FontWeight.Medium, 0.3f),
    )
}

val YsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
