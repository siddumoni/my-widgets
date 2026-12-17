package com.aura.widgets.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.widgets.data.AppSettings

@Immutable
data class AuraStyle(
    val spacing: Dp = 16.dp,
    val transparency: Float = 1f,
    val animation: Float = 1f,
    val haptics: Boolean = true,
)

val LocalAuraStyle = compositionLocalOf { AuraStyle() }

private val AuraTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, fontSize = 56.sp, letterSpacing = (-1.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.4.sp),
)

private fun accentScheme(accent: Color, dark: Boolean): ColorScheme {
    val bg = if (dark) Color(0xFF0E0E12) else Color(0xFFF7F5FB)
    val surface = if (dark) Color(0xFF17171D) else Color(0xFFFFFFFF)
    return if (dark) darkColorScheme(
        primary = lerp(accent, Color.White, 0.35f), onPrimary = Color(0xFF1B1035),
        primaryContainer = lerp(accent, Color.Black, 0.45f), onPrimaryContainer = Color.White,
        secondary = lerp(accent, Color(0xFF1FD1C4), 0.5f), tertiary = Color(0xFF1FD1C4),
        background = bg, surface = surface, surfaceVariant = Color(0xFF23232C),
        surfaceContainer = Color(0xFF1C1C24), surfaceContainerHigh = Color(0xFF24242D),
        onSurface = Color(0xFFEDEAF5), onSurfaceVariant = Color(0xFFB3AFC2), outline = Color(0xFF3A3A47),
    ) else lightColorScheme(
        primary = accent, onPrimary = Color.White,
        primaryContainer = lerp(accent, Color.White, 0.8f), onPrimaryContainer = lerp(accent, Color.Black, 0.6f),
        secondary = lerp(accent, Color(0xFF0E8F86), 0.5f), tertiary = Color(0xFF0E8F86),
        background = bg, surface = surface, surfaceVariant = Color(0xFFEDE9F5),
        surfaceContainer = Color(0xFFF1EEF8), surfaceContainerHigh = Color(0xFFE9E5F3),
        onSurface = Color(0xFF1A1823), onSurfaceVariant = Color(0xFF5E5A6E), outline = Color(0xFFCFCADB),
    )
}

@Composable
fun AuraTheme(s: AppSettings, content: @Composable () -> Unit) {
    val dark = when (s.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    val scheme = if (s.dynamicColor) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else accentScheme(Color(s.accent.toInt()), dark)
    val k = s.cornerScale
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((6 * k).dp), small = RoundedCornerShape((12 * k).dp),
        medium = RoundedCornerShape((18 * k).dp), large = RoundedCornerShape((26 * k).dp),
        extraLarge = RoundedCornerShape((36 * k).dp),
    )
    val style = AuraStyle((16 * s.spacingScale).dp, s.transparency, s.animationIntensity, s.haptics)
    CompositionLocalProvider(LocalAuraStyle provides style) {
        MaterialTheme(colorScheme = scheme, typography = AuraTypography, shapes = shapes, content = content)
    }
}

/** Translucent surface with a soft edge highlight. Honors the global transparency setting. */
@Composable
fun Modifier.glass(shape: Shape = MaterialTheme.shapes.large): Modifier {
    val t = LocalAuraStyle.current.transparency
    val c = MaterialTheme.colorScheme.onSurface
    return this
        .clip(shape)
        .background(Brush.linearGradient(listOf(c.copy(alpha = 0.10f * t + 0.02f), c.copy(alpha = 0.04f * t + 0.02f))))
}

@Composable
fun AuraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), Color.Transparent)), shape)
    Box((if (onClick != null) base.clickable(onClick = onClick) else base).padding(LocalAuraStyle.current.spacing)) { content() }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier.padding(PaddingValues(horizontal = LocalAuraStyle.current.spacing)), content = content)
}

fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)
