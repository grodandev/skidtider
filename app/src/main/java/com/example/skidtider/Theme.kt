package com.example.skidtider

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Färgerna kommer från de två HTML-sidorna: grönt för skidskytte, blått för längdskidor.

data class Palette(
    val bg: Color, val surface: Color, val fg: Color, val muted: Color, val line: Color, val soft: Color,
    val biathlon: Color, val crossCountry: Color,
    val women: Color, val men: Color, val mixed: Color,
    val classic: Color, val free: Color,
    val live: Color, val done: Color,
)

private val Light = Palette(
    bg = Color(0xFFF4F6F5), surface = Color.White, fg = Color(0xFF151D1B), muted = Color(0xFF5C6A66),
    line = Color(0xFFD8E0DD), soft = Color(0xFFE6EEEB),
    biathlon = Color(0xFF1F6B5A), crossCountry = Color(0xFF1C5D99),
    women = Color(0xFFB3366B), men = Color(0xFF2A5FA8), mixed = Color(0xFF7A5A12),
    classic = Color(0xFF1C5D99), free = Color(0xFFB4472A),
    live = Color(0xFFC2410C), done = Color(0xFF8B9894),
)

private val Dark = Palette(
    bg = Color(0xFF0E1513), surface = Color(0xFF15201D), fg = Color(0xFFE3EBE8), muted = Color(0xFF94A39E),
    line = Color(0xFF25332F), soft = Color(0xFF1B2A26),
    biathlon = Color(0xFF5FBFA6), crossCountry = Color(0xFF6AA8E0),
    women = Color(0xFFEC80AC), men = Color(0xFF7FA9EC), mixed = Color(0xFFD9B25C),
    classic = Color(0xFF6AA8E0), free = Color(0xFFE58A6C),
    live = Color(0xFFFB8C55), done = Color(0xFF66746F),
)

val LocalPalette = staticCompositionLocalOf { Light }

@Composable
fun SkidtiderTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val p = if (dark) Dark else Light
    val scheme = if (dark) darkColorScheme(
        primary = p.biathlon, background = p.bg, surface = p.surface, onSurface = p.fg,
        onBackground = p.fg, surfaceVariant = p.soft, onSurfaceVariant = p.muted, outline = p.line,
    ) else lightColorScheme(
        primary = p.biathlon, background = p.bg, surface = p.surface, onSurface = p.fg,
        onBackground = p.fg, surfaceVariant = p.soft, onSurfaceVariant = p.muted, outline = p.line,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
