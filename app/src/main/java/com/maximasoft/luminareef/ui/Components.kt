package com.maximasoft.luminareef.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Sailing
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.maximasoft.luminareef.BuildConfig
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.domain.model.Species
import com.maximasoft.luminareef.domain.model.Unlockable
import com.maximasoft.luminareef.ui.theme.Reef

fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun RoundAction(icon: ImageVector, label: String?, modifier: Modifier = Modifier, size: Dp = 52.dp, tint: Color = Reef.Text, highlight: Boolean = false, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.verticalGradient(if (highlight) listOf(Reef.Aqua.copy(alpha = 0.55f), Reef.AquaDim.copy(alpha = 0.35f)) else listOf(Color(0x8C1A3A5C), Color(0x800A1B30))))
                .border(1.dp, Color(0x40FFFFFF), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(size * 0.48f)) }
        if (label != null) {
            Spacer(Modifier.height(4.dp))
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = Reef.Text.copy(alpha = 0.9f), maxLines = 1)
        }
    }
}

@Composable
fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .background(if (selected) Reef.Aqua.copy(alpha = 0.28f) else Color(0x33FFFFFF))
            .border(1.dp, if (selected) Reef.Aqua else Color(0x22FFFFFF), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = if (selected) Reef.Aqua else Reef.Text, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, color = if (selected) Reef.Aqua else Reef.Text, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun PearlChip(pearls: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0x99081A2E)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PearlDot(14.dp)
        Spacer(Modifier.width(6.dp))
        Text(pearls.toString(), color = Reef.Pearl, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun PearlDot(size: Dp) {
    Canvas(Modifier.size(size)) {
        drawCircle(Brush.radialGradient(listOf(Color.White, Reef.Pearl, Color(0xFFD9C3A0)), center = Offset(this.size.width * 0.35f, this.size.height * 0.35f), radius = this.size.minDimension * 0.7f))
    }
}

@Composable
fun LevelRing(level: Int, frac: Float, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSizeCompat()) {
            drawCircle(Color(0x99081A2E))
            drawArc(Color(0x33FFFFFF), -90f, 360f, false, style = Stroke(4.dp.toPx()))
            drawArc(Brush.sweepGradient(listOf(Reef.Aqua, Reef.Lilac, Reef.Aqua)), -90f, 360f * frac.coerceIn(0f, 1f), false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(level.toString(), color = Reef.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

private fun Modifier.matchParentSizeCompat() = this.then(Modifier.size(48.dp))

fun soundIcon(id: String): ImageVector = when (id) {
    "rain" -> Icons.Rounded.WaterDrop
    "thunder" -> Icons.Rounded.Thunderstorm
    "aquarium" -> Icons.Rounded.SetMeal
    "bubbles" -> Icons.Rounded.BubbleChart
    "ocean" -> Icons.Rounded.Waves
    "waterfall" -> Icons.Rounded.Water
    "forest" -> Icons.Rounded.Forest
    "fire" -> Icons.Rounded.LocalFireDepartment
    "crickets" -> Icons.Rounded.NightsStay
    "piano" -> Icons.Rounded.Piano
    "ambient" -> Icons.Rounded.Cloud
    "lofi" -> Icons.Rounded.Headphones
    "bowls" -> Icons.Rounded.SelfImprovement
    "harp" -> Icons.Rounded.MusicNote
    "whales" -> Icons.Rounded.Sailing
    "chimes" -> Icons.Rounded.NotificationsActive
    else -> Icons.Rounded.GraphicEq
}

/** Grid card for fish / decor / ground / water. */
@Composable
fun ItemCard(item: Unlockable, state: LockState, count: Int = 0, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val rarity = (item as? Species)?.rarity?.ordinal ?: if (item.unlock.premium) 3 else if (item.unlock.pearls > 0) 1 else 0
    Column(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0x5523486E), Color(0x33091A2C))))
            .border(BorderStroke(1.dp, if (state == LockState.OWNED) Reef.rarity(rarity).copy(alpha = 0.6f) else Color(0x22FFFFFF)), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.25f), contentAlignment = Alignment.Center) {
            ArtImage(item.id, Modifier.fillMaxWidth().aspectRatio(1.25f).padding(4.dp))
            if (state != LockState.OWNED) {
                Box(Modifier.matchParentSizeBox().background(Color(0x66041226), RoundedCornerShape(12.dp)))
            }
            if (count > 0) {
                Text("×$count", color = Reef.Aqua, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopEnd).background(Color(0xAA041226), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(item.nameRes), color = Reef.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Spacer(Modifier.height(2.dp))
        LockBadge(item, state)
    }
}

private fun Modifier.matchParentSizeBox() = this.then(Modifier.fillMaxWidth().aspectRatio(1.25f))

@Composable
fun LockBadge(item: Unlockable, state: LockState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        when (state) {
            LockState.OWNED -> Text(stringResource(R.string.owned), color = Reef.AquaDim, fontSize = 11.sp)
            LockState.BUY_PEARLS -> { PearlDot(11.dp); Spacer(Modifier.width(4.dp)); Text(item.unlock.pearls.toString(), color = Reef.Pearl, fontSize = 11.sp) }
            LockState.NEED_LEVEL -> { Icon(Icons.Rounded.Lock, null, tint = Reef.TextDim, modifier = Modifier.size(11.dp)); Spacer(Modifier.width(3.dp)); Text(stringResource(R.string.level_n, item.unlock.level), color = Reef.TextDim, fontSize = 11.sp) }
            LockState.PREMIUM -> { Icon(Icons.Rounded.WorkspacePremium, null, tint = Reef.Gold, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(3.dp)); Text(stringResource(R.string.premium), color = Reef.Gold, fontSize = 11.sp) }
        }
    }
}

/** Adaptive banner – used ONLY on menu screens (tanks, collection, settings). */
@Composable
fun BannerAd(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible) return
    val pulse = rememberInfiniteTransition(label = "b").animateFloat(0.9f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "b")
    @Suppress("UNUSED_VARIABLE") val p by pulse
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            AdView(ctx).apply {
                val dm = ctx.resources.displayMetrics
                val widthDp = (dm.widthPixels / dm.density * 0.6f).toInt()
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
                adUnitId = BuildConfig.AD_BANNER
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}

@Composable
fun TitleBar(title: String, onClose: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge, color = Reef.Text, modifier = Modifier.weight(1f))
        trailing()
        Spacer(Modifier.width(8.dp))
        RoundAction(Icons.Rounded.Close, null, size = 38.dp, onClick = onClose)
    }
}

@Suppress("unused")
private val keep = LocalContext
