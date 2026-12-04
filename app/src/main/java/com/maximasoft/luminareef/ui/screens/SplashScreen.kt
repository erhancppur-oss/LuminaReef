package com.maximasoft.luminareef.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.luminareef.ui.theme.Reef
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

/** Opening: "MAXIMASOFT" surfaces through rising light bubbles, then fades into the living tank. */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val t = remember { Animatable(0f) }
    val logo = remember { Animatable(0f) }
    val out = remember { Animatable(1f) }
    val bubbles = remember { List(46) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.3f + Random.nextFloat(), Random.nextFloat() * 6f) } }
    LaunchedEffect(Unit) {
        launch { t.animateTo(1f, tween(3200, easing = LinearEasing)) }
        logo.animateTo(1f, tween(1300, delayMillis = 250, easing = FastOutSlowInEasing))
        kotlinx.coroutines.delay(1300)
        out.animateTo(0f, tween(650))
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .alpha(out.value)
            .background(Brush.radialGradient(listOf(Color(0xFF0C3557), Color(0xFF041226), Color(0xFF02070F)))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val time = t.value * 3.2f
            // soft light shafts
            for (k in 0 until 5) {
                val x = size.width * (0.15f + k * 0.18f) + sin(time + k) * 20f
                drawRect(
                    Brush.verticalGradient(listOf(Color(0x22BFF6FF), Color.Transparent)),
                    topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(60f + k * 8f, size.height * 0.8f),
                )
            }
            bubbles.forEach { b ->
                val y = size.height * (1.1f - ((b[1] + time * 0.18f * b[2]) % 1.2f))
                val x = size.width * b[0] + sin(time * 2f + b[3]) * 12f
                val r = 3f + b[2] * 9f
                drawCircle(Color(0x33BFF6FF), r, Offset(x, y))
                drawCircle(Color(0x88FFFFFF), r, Offset(x, y), style = Stroke(1.2f))
                drawCircle(Color(0xCCFFFFFF), r * 0.25f, Offset(x - r * 0.35f, y - r * 0.35f))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "MAXIMASOFT",
                modifier = Modifier
                    .scale(0.85f + 0.15f * logo.value)
                    .graphicsLayer { alpha = logo.value; translationY = (1f - logo.value) * 40f },
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(Reef.Aqua, Color.White, Reef.Lilac)),
                    fontSize = 46.sp, fontWeight = FontWeight.Light, letterSpacing = 12.sp,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "LUMINA REEF",
                modifier = Modifier.alpha(((logo.value - 0.5f) * 2f).coerceIn(0f, 1f)),
                color = Reef.TextDim, fontSize = 14.sp, letterSpacing = 8.sp,
            )
        }
    }
}
