package com.maximasoft.luminareef.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.SoundMix
import com.maximasoft.luminareef.ui.LockState
import com.maximasoft.luminareef.ui.Pill
import com.maximasoft.luminareef.ui.ReefViewModel
import com.maximasoft.luminareef.ui.RoundAction
import com.maximasoft.luminareef.ui.soundIcon
import com.maximasoft.luminareef.ui.theme.GlassPanel
import com.maximasoft.luminareef.ui.theme.Reef
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun mmss(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

// ------------------------------------------------------------------------- focus (pomodoro)

@Composable
fun FocusScreen(vm: ReefViewModel, onClose: () -> Unit) {
    val settings by vm.settings.collectAsState()
    var focusMin by rememberSaveable { mutableIntStateOf(settings.focusMinutes) }
    var breakMin by rememberSaveable { mutableIntStateOf(settings.breakMinutes) }
    var onBreak by rememberSaveable { mutableStateOf(false) }
    var running by rememberSaveable { mutableStateOf(false) }
    var remaining by rememberSaveable { mutableLongStateOf(focusMin * 60_000L) }
    var sessions by rememberSaveable { mutableIntStateOf(0) }
    val total = (if (onBreak) breakMin else focusMin) * 60_000L

    DisposableEffect(Unit) { vm.setDim(0.8f); onDispose { vm.setDim(1f) } }
    LaunchedEffect(running, onBreak) {
        var last = System.currentTimeMillis()
        while (running) {
            delay(250)
            val now = System.currentTimeMillis()
            remaining -= now - last
            last = now
            if (remaining <= 0) {
                if (!onBreak) { sessions++; vm.focusCompleted(focusMin) } else vm.sound.engine.chime(gentle = true)
                onBreak = !onBreak
                remaining = (if (onBreak) breakMin else focusMin) * 60_000L
            }
        }
    }
    val frac = 1f - remaining.toFloat() / total.coerceAtLeast(1)

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassPanel(radius = 32.dp, pad = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val st = 10.dp.toPx()
                        drawArc(Color(0x22FFFFFF), -90f, 360f, false, style = Stroke(st))
                        drawArc(
                            Brush.sweepGradient(if (onBreak) listOf(Reef.Lilac, Reef.Coral, Reef.Lilac) else listOf(Reef.Aqua, Reef.Lilac, Reef.Aqua)),
                            -90f, 360f * frac, false, style = Stroke(st, cap = StrokeCap.Round),
                        )
                        coral(this, if (onBreak) 1f else frac)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(if (onBreak) R.string.focus_break else R.string.focus_focus), color = Reef.TextDim, fontSize = 13.sp, letterSpacing = 3.sp)
                        Text(mmss(remaining), color = Reef.Text, fontSize = 48.sp, fontWeight = FontWeight.Light)
                        Text(stringResource(R.string.sessions_n, sessions), color = Reef.TextDim, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.width(28.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.focus_title), color = Reef.Text, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    Text(stringResource(R.string.focus_desc), color = Reef.TextDim, fontSize = 13.sp, modifier = Modifier.width(260.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(25 to 5, 50 to 10, 15 to 3).forEach { (f, b) ->
                            Pill("$f / $b", focusMin == f) {
                                focusMin = f; breakMin = b; onBreak = false; running = false; remaining = f * 60_000L
                                vm.updateSettings { it.copy(focusMinutes = f, breakMinutes = b) }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        RoundAction(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(if (running) R.string.pause else R.string.start), highlight = true) { running = !running }
                        RoundAction(Icons.Rounded.Replay, stringResource(R.string.reset)) { running = false; onBreak = false; remaining = focusMin * 60_000L }
                        RoundAction(Icons.Rounded.Close, stringResource(R.string.close)) { onClose() }
                    }
                }
            }
        }
    }
}

/** A little coral that grows as the focus session progresses. */
private fun coral(d: DrawScope, growth: Float) = with(d) {
    val base = Offset(size.width / 2, size.height * 0.86f)
    fun branch(p: Offset, ang: Float, len: Float, depth: Int, budget: Float) {
        if (budget <= 0f || depth > 5) return
        val l = len * budget.coerceAtMost(1f)
        val e = Offset(p.x + cos(ang) * l, p.y + sin(ang) * l)
        drawLine(Brush.linearGradient(listOf(Reef.Coral, Color(0xFFFFC2D1)), p, e), p, e, strokeWidth = (7f - depth).coerceAtLeast(1.5f) * density, cap = StrokeCap.Round)
        if (budget > 1f) {
            branch(e, ang - 0.45f, len * 0.75f, depth + 1, budget - 1f)
            branch(e, ang + 0.4f, len * 0.7f, depth + 1, budget - 1.2f)
        } else if (depth > 0) drawCircle(Color(0xFFFFE0E8), 3f * density, e)
    }
    branch(base, (-PI / 2).toFloat(), 22f * density, 0, growth * 5f + 0.2f)
}

// ------------------------------------------------------------------------- breathing

private data class BreathPattern(val name: Int, val inhale: Int, val hold: Int, val exhale: Int, val hold2: Int)
private val PATTERNS = listOf(
    BreathPattern(R.string.breath_calm, 4, 0, 6, 0),
    BreathPattern(R.string.breath_478, 4, 7, 8, 0),
    BreathPattern(R.string.breath_box, 4, 4, 4, 4),
)

@Composable
fun BreatheScreen(vm: ReefViewModel, onClose: () -> Unit) {
    val settings by vm.settings.collectAsState()
    var patternIdx by rememberSaveable { mutableIntStateOf(settings.breathPattern.coerceIn(0, PATTERNS.size - 1)) }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableIntStateOf(0) } // 0 in, 1 hold, 2 out, 3 hold
    var count by remember { mutableIntStateOf(0) }
    var cycles by remember { mutableIntStateOf(0) }
    val size = remember { Animatable(0.4f) }
    val haptic = LocalHapticFeedback.current
    val p = PATTERNS[patternIdx]
    val goal = 6

    DisposableEffect(Unit) { vm.setDim(0.55f); onDispose { vm.setDim(1f) } }
    LaunchedEffect(running, patternIdx) {
        if (!running) { size.animateTo(0.4f, tween(800)); return@LaunchedEffect }
        cycles = 0
        while (running) {
            val steps = listOf(0 to p.inhale, 1 to p.hold, 2 to p.exhale, 3 to p.hold2).filter { it.second > 0 }
            for ((ph, secs) in steps) {
                phase = ph
                if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val target = when (ph) { 0 -> 1f; 2 -> 0.4f; else -> size.value }
                for (s in secs downTo 1) {
                    count = s
                    if (ph == 0 || ph == 2) {
                        size.animateTo(size.value + (target - size.value) / s, tween(1000, easing = LinearEasing))
                    } else delay(1000)
                    if (!running) return@LaunchedEffect
                }
            }
            cycles++
            if (cycles == goal) { vm.breathCompleted(); vm.sound.engine.chime(gentle = true) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        val time by produceState(0f) { while (true) withFrameMillis { value = it / 1000f } }
        Canvas(Modifier.fillMaxSize()) { jelly(this, size.value, time) }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 48.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.breathe_title), color = Reef.Text, fontSize = 26.sp, fontWeight = FontWeight.Light)
            Text(stringResource(R.string.breathe_desc), color = Reef.TextDim, fontSize = 13.sp, modifier = Modifier.width(240.dp))
            PATTERNS.forEachIndexed { i, bp ->
                Pill(stringResource(bp.name), patternIdx == i) {
                    patternIdx = i; running = false
                    vm.updateSettings { it.copy(breathPattern = i) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RoundAction(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(if (running) R.string.pause else R.string.start), highlight = true) { running = !running }
                RoundAction(Icons.Rounded.Close, stringResource(R.string.close)) { onClose() }
            }
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (running) {
                Text(stringResource(when (phase) { 0 -> R.string.inhale; 2 -> R.string.exhale; else -> R.string.hold }), color = Reef.Text, fontSize = 30.sp, fontWeight = FontWeight.Light)
                Text(count.toString(), color = Reef.Aqua, fontSize = 56.sp, fontWeight = FontWeight.Thin)
                Text(stringResource(R.string.cycles_n, cycles, goal), color = Reef.TextDim, fontSize = 12.sp)
            } else {
                Text(stringResource(R.string.breathe_ready), color = Reef.TextDim, fontSize = 16.sp)
            }
        }
    }
}

/** A glowing jellyfish whose bell follows your breath. */
private fun jelly(d: DrawScope, k: Float, t: Float) = with(d) {
    val cx = size.width / 2
    val cy = size.height * 0.42f
    val r = size.height * (0.12f + 0.14f * k)
    drawCircle(Brush.radialGradient(listOf(Color(0x66B79CFF), Color(0x00B79CFF)), Offset(cx, cy), r * 2.6f), r * 2.6f, Offset(cx, cy))
    // tentacles
    for (i in 0 until 9) {
        val x0 = cx - r * 0.8f + i * r * 0.2f
        val path = Path().apply {
            moveTo(x0, cy + r * 0.05f)
            for (j in 1..12) {
                val y = cy + r * 0.05f + j * r * 0.14f
                lineTo(x0 + sin(t * 1.6f + j * 0.6f + i) * r * 0.07f * j / 6f, y)
            }
        }
        drawPath(path, Color(0x99E8DDFF), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
    // bell
    val bell = Path().apply {
        moveTo(cx - r, cy)
        cubicTo(cx - r, cy - r * 1.25f, cx + r, cy - r * 1.25f, cx + r, cy)
        for (i in 0 until 10) { val x = cx + r - i * r * 0.2f; quadraticTo(x - r * 0.1f, cy + r * 0.12f, x - r * 0.2f, cy) }
        close()
    }
    drawPath(bell, Brush.radialGradient(listOf(Color(0xEEFFFFFF), Color(0xAAD9C8FF), Color(0x66B79CFF)), Offset(cx, cy - r * 0.5f), r * 1.2f))
    for (s in listOf(-1, 1)) drawCircle(Color(0x66FF9EE0), r * 0.18f, Offset(cx + s * r * 0.32f, cy - r * 0.32f), style = Stroke(r * 0.07f))
    drawOval(Color(0x55FFFFFF), Offset(cx - r * 0.55f, cy - r * 0.82f), Size(r * 0.5f, r * 0.2f))
}

// ------------------------------------------------------------------------- sleep

@Composable
fun SleepScreen(vm: ReefViewModel, onClose: () -> Unit) {
    val engine by vm.engine.collectAsState()
    vm.unlocked.collectAsState().value
    var minutes by rememberSaveable { mutableIntStateOf(45) }
    var sleeping by rememberSaveable { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    LaunchedEffect(showControls, sleeping) { if (sleeping && showControls) { delay(5000); showControls = false } }
    DisposableEffect(sleeping) {
        if (sleeping) { vm.forceNight(true); vm.setDim(0.32f) }
        onDispose { }
    }
    fun stop() {
        sleeping = false
        vm.setDim(1f); vm.forceNight(false)
        vm.setSleepTimer(0)
        vm.sound.pause()
    }

    if (!sleeping) {
        Box(Modifier.fillMaxSize().background(Color(0x88020A16)), contentAlignment = Alignment.Center) {
            GlassPanel(radius = 32.dp, pad = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.sleep_title), color = Reef.Text, fontSize = 24.sp, fontWeight = FontWeight.Light)
                    Text(stringResource(R.string.sleep_desc), color = Reef.TextDim, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.width(560.dp))
                    Text(stringResource(R.string.sleep_timer).uppercase(java.util.Locale.getDefault()), color = Reef.Aqua, fontSize = 12.sp, letterSpacing = 2.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90, 120).forEach { m -> Pill(stringResource(R.string.minutes_short, m), minutes == m) { minutes = m } }
                    }
                    Text(stringResource(R.string.presets).uppercase(java.util.Locale.getDefault()), color = Reef.Aqua, fontSize = 12.sp, letterSpacing = 2.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vm.presets.take(4).forEach { (name, layers, icon) ->
                            val title = stringResource(name)
                            Pill(title, false, icon = soundIcon(icon)) {
                                val allowed = layers.filterKeys { id -> Catalog.soundById(id)?.let { vm.lockState(it) == LockState.OWNED } == true }
                                vm.applyMix(SoundMix(name = title, layers = allowed), title)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        RoundAction(Icons.Rounded.PlayArrow, stringResource(R.string.start_sleep), highlight = true) {
                            if (engine.layers.isEmpty()) vm.applyMix(SoundMix(name = "", layers = mapOf("rain" to 0.6f, "piano" to 0.4f)), "Sleep")
                            vm.setSleepTimer(minutes)
                            vm.sound.play()
                            sleeping = true
                            showControls = true
                        }
                        RoundAction(Icons.Rounded.Close, stringResource(R.string.close)) { onClose() }
                    }
                }
            }
        }
    } else {
        val clock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
        val fade = remember { Animatable(0f) }
        LaunchedEffect(Unit) { fade.animateTo(1f, tween(3000, easing = FastOutSlowInEasing)) }
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f * fade.value))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showControls = true },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(clock.format(Date(now)), color = Color(0x66B8C8FF), fontSize = 64.sp, fontWeight = FontWeight.Thin)
                if (showControls) {
                    val left = if (engine.sleepEndsAt > 0) engine.sleepEndsAt - now else 0L
                    Text(if (left > 0) stringResource(R.string.sleep_left_mmss, mmss(left)) else stringResource(R.string.good_night), color = Color(0x88B8C8FF), fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    RoundAction(Icons.Rounded.Stop, stringResource(R.string.wake_up), tint = Color(0xFFB8C8FF)) { stop(); onClose() }
                }
            }
        }
    }
}
