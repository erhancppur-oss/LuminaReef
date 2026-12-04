package com.maximasoft.luminareef.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Reef {
    val Abyss = Color(0xFF041226)
    val Deep = Color(0xFF0A2340)
    val Glass = Color(0xB30B2038)
    val GlassStrong = Color(0xE60A1A2E)
    val Edge = Color(0x33FFFFFF)
    val Aqua = Color(0xFF5CF2E0)
    val AquaDim = Color(0xFF2BB8AA)
    val Coral = Color(0xFFFF8FA3)
    val Pearl = Color(0xFFFFF1D6)
    val Gold = Color(0xFFFFD36B)
    val Lilac = Color(0xFFB79CFF)
    val Text = Color(0xFFEAF6FF)
    val TextDim = Color(0xFF9FB6CC)

    fun rarity(i: Int) = when (i) {
        0 -> Color(0xFF9FD8C8)
        1 -> Color(0xFF6FB7FF)
        2 -> Color(0xFFC08BFF)
        else -> Color(0xFFFFC85C)
    }
}

private val scheme = darkColorScheme(
    primary = Reef.Aqua,
    onPrimary = Reef.Abyss,
    secondary = Reef.Coral,
    tertiary = Reef.Lilac,
    background = Reef.Abyss,
    surface = Reef.Deep,
    onSurface = Reef.Text,
    onBackground = Reef.Text,
    surfaceVariant = Color(0xFF16324F),
    onSurfaceVariant = Reef.TextDim,
)

private val type = Typography(
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, fontSize = 28.sp, letterSpacing = 1.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 20.sp, letterSpacing = 0.5.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.4.sp),
)

@Composable
fun ReefTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = scheme, typography = type, content = content)

/** Frosted-glass panel used everywhere over the living aquarium. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    strong: Boolean = false,
    pad: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (strong) listOf(Color(0xF00E2742), Color(0xF0061629))
                    else listOf(Color(0xB8123050), Color(0xB0071A30))
                )
            )
            .border(1.dp, Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color(0x14FFFFFF))), shape)
            .padding(pad),
        content = content,
    )
}
