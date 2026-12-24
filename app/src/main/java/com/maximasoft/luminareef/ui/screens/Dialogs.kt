package com.maximasoft.luminareef.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.ads.BillingManager
import com.maximasoft.luminareef.domain.model.Species
import com.maximasoft.luminareef.domain.model.Unlockable
import com.maximasoft.luminareef.ui.ArtImage
import com.maximasoft.luminareef.ui.LockBadge
import com.maximasoft.luminareef.ui.LockState
import com.maximasoft.luminareef.ui.PearlDot
import com.maximasoft.luminareef.ui.ReefViewModel
import com.maximasoft.luminareef.ui.UiEvent
import com.maximasoft.luminareef.ui.findActivity
import com.maximasoft.luminareef.ui.theme.GlassPanel
import com.maximasoft.luminareef.ui.theme.Reef

@Composable
fun UnlockDialog(vm: ReefViewModel, item: Unlockable, onDismiss: () -> Unit) {
    val progress by vm.progress.collectAsState()
    vm.unlocked.collectAsState().value
    val activity = LocalContext.current.findActivity()
    val state = vm.lockState(item)
    ReefDialog(onDismiss) {
        GlassPanel(Modifier.width(440.dp), strong = true, pad = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(170.dp).clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFF1E5C80), Color(0xFF0A2340)))), contentAlignment = Alignment.Center) {
                    ArtImage(item.id, Modifier.size(150.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(item.nameRes), color = Reef.Text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    LockBadge(item, state)
                    if (item is Species) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(item.factRes), color = Reef.TextDim, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    when (state) {
                        LockState.OWNED -> Text(stringResource(R.string.owned), color = Reef.Aqua)
                        LockState.NEED_LEVEL -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = Reef.TextDim, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.reach_level, item.unlock.level), color = Reef.TextDim, fontSize = 13.sp)
                        }
                        LockState.BUY_PEARLS -> Button(
                            onClick = { vm.buyWithPearls(item); onDismiss() },
                            enabled = progress.pearls >= item.unlock.pearls,
                            colors = ButtonDefaults.buttonColors(containerColor = Reef.Aqua, contentColor = Reef.Abyss),
                        ) {
                            PearlDot(14.dp); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.unlock_for, item.unlock.pearls))
                        }
                        LockState.PREMIUM -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { activity?.let { vm.unlockWithAd(it, item) }; onDismiss() },
                                colors = ButtonDefaults.buttonColors(containerColor = Reef.Aqua, contentColor = Reef.Abyss),
                            ) { Icon(Icons.Rounded.OndemandVideo, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.watch_to_unlock)) }
                            OutlinedButton(onClick = { activity?.let { vm.buy(it, BillingManager.PREMIUM) }; onDismiss() }) {
                                Icon(Icons.Rounded.WorkspacePremium, null, tint = Reef.Gold); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.get_premium), color = Reef.Gold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyRewardDialog(vm: ReefViewModel, onDismiss: () -> Unit) {
    val progress by vm.progress.collectAsState()
    val available by vm.dailyAvailable.collectAsState()
    val today = if (available) (if (progress.streak in 1..6) progress.streak + 1 else 1) else progress.streak
    ReefDialog(onDismiss) {
        GlassPanel(Modifier.width(560.dp), strong = true, pad = 20.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.daily_title), color = Reef.Text, fontSize = 22.sp, fontWeight = FontWeight.Light)
                Text(stringResource(R.string.daily_sub), color = Reef.TextDim, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    vm.dailyRewards.forEachIndexed { i, r ->
                        val day = i + 1
                        val claimed = day < today || (!available && day == today)
                        val isToday = day == today && available
                        val pulse by rememberInfiniteTransition(label = "d").animateFloat(1f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "d")
                        Column(
                            Modifier
                                .scale(if (isToday) pulse else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isToday) Reef.Aqua.copy(alpha = 0.3f) else Color(0x33FFFFFF))
                                .border(1.dp, if (isToday) Reef.Aqua else Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(stringResource(R.string.day_n, day), color = Reef.TextDim, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            PearlDot(if (day == 7) 26.dp else 18.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(if (claimed) "✓" else "+$r", color = if (claimed) Reef.AquaDim else Reef.Pearl, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (available) {
                    Button(onClick = { vm.claimDaily(); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = Reef.Aqua, contentColor = Reef.Abyss)) {
                        Text(stringResource(R.string.claim))
                    }
                } else {
                    Text(stringResource(R.string.come_back_tomorrow), color = Reef.TextDim)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
                }
            }
        }
    }
}

/** The one-time purchase that switches every ad off, with the localised price from Play. */
@Composable
fun RemoveAdsDialog(vm: ReefViewModel, onDismiss: () -> Unit) {
    val prices by vm.billing.prices.collectAsState()
    val price = prices[com.maximasoft.luminareef.ads.BillingManager.REMOVE_ADS]
    val activity = LocalContext.current.findActivity()
    ReefDialog(onDismiss) {
        GlassPanel(Modifier.width(430.dp), strong = true, pad = 24.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.remove_ads), color = Reef.Gold, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.remove_ads_desc), color = Reef.Text, fontSize = 15.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.one_time_note), color = Reef.TextDim, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Reef.Text) }
                    Button(
                        onClick = { onDismiss(); activity?.let { vm.buy(it, com.maximasoft.luminareef.ads.BillingManager.REMOVE_ADS) } },
                        colors = ButtonDefaults.buttonColors(containerColor = Reef.Gold, contentColor = Color(0xFF3A2400)),
                    ) { Text(stringResource(R.string.buy) + (price?.let { " · $it" } ?: ""), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun LevelUpDialog(e: UiEvent.LevelUp, onDismiss: () -> Unit) {
    ReefDialog(onDismiss) {
        GlassPanel(Modifier.width(380.dp).clickable(onClick = onDismiss), strong = true, pad = 24.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val glow by rememberInfiniteTransition(label = "l").animateFloat(0.9f, 1.1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "l")
                Text(stringResource(R.string.level_up), color = Reef.Aqua, fontSize = 15.sp, letterSpacing = 4.sp)
                Text(e.level.toString(), color = Reef.Text, fontSize = 64.sp, fontWeight = FontWeight.Light, modifier = Modifier.scale(glow))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PearlDot(18.dp); Spacer(Modifier.width(6.dp)); Text("+${e.pearls}", color = Reef.Pearl, fontSize = 18.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.level_up_sub), color = Reef.TextDim, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Keeps a dialog's own window full screen, so system bars don't pop back over the reef. */
@Composable
fun DialogImmersive() {
    val view = LocalView.current
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.let { w ->
            WindowCompat.getInsetsController(w, w.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }
}

/** Dialog sized by its content (not the platform's narrow default) and kept immersive. */
@Composable
fun ReefDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DialogImmersive()
        Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onDismiss), contentAlignment = Alignment.Center) {
            Box(Modifier.clickable(interactionSource = null, indication = null) { }) { content() }
        }
    }
}

/** Fish card opened by long-pressing a fish: species, fact, mood and a name you give it. */
@Composable
fun FishInfoDialog(vm: ReefViewModel, info: ReefViewModel.FishInfo, onDismiss: () -> Unit) {
    var name by androidx.compose.runtime.remember(info.fish.uid) { androidx.compose.runtime.mutableStateOf(info.fish.name) }
    val sp = info.species
    val moodRes = when {
        info.rest > 0.5f -> R.string.mood_sleepy
        info.full < 0.25f -> R.string.mood_hungry
        info.full > 0.9f -> R.string.mood_full
        else -> R.string.mood_content
    }
    val rarityRes = when (sp.rarity) {
        com.maximasoft.luminareef.domain.model.Rarity.COMMON -> R.string.rarity_common
        com.maximasoft.luminareef.domain.model.Rarity.RARE -> R.string.rarity_rare
        com.maximasoft.luminareef.domain.model.Rarity.EPIC -> R.string.rarity_epic
        com.maximasoft.luminareef.domain.model.Rarity.LEGENDARY -> R.string.rarity_legendary
    }
    val save = { if (name != info.fish.name) vm.renameFish(info.fish.uid, name); onDismiss() }
    ReefDialog(save) {
        GlassPanel(Modifier.width(500.dp), strong = true, pad = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(150.dp).clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFF1E5C80), Color(0xFF0A2340)))), contentAlignment = Alignment.Center) {
                    ArtImage(sp.id, Modifier.size(130.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (info.fish.name.isNotBlank()) info.fish.name else stringResource(sp.nameRes), color = Reef.Text, fontSize = 21.sp, fontWeight = FontWeight.Medium)
                    Text(stringResource(sp.nameRes) + " · " + stringResource(rarityRes), color = Reef.Aqua, fontSize = 12.sp, letterSpacing = 1.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(sp.factRes), color = Reef.TextDim, fontSize = 13.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.mood_label) + ": " + stringResource(moodRes), color = Reef.Pearl, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(20) },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.fish_name_hint), color = Reef.TextDim) },
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Reef.Text, unfocusedTextColor = Reef.Text,
                            focusedBorderColor = Reef.Aqua, unfocusedBorderColor = Color(0x44FFFFFF), cursorColor = Reef.Aqua,
                        ),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { save() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = save, colors = ButtonDefaults.buttonColors(containerColor = Reef.Aqua, contentColor = Reef.Abyss)) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}
