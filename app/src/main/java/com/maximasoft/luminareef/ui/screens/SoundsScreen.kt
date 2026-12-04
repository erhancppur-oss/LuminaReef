package com.maximasoft.luminareef.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.SoundGroup
import com.maximasoft.luminareef.domain.model.SoundKind
import com.maximasoft.luminareef.domain.model.SoundMix
import com.maximasoft.luminareef.ui.LockState
import com.maximasoft.luminareef.ui.Pill
import com.maximasoft.luminareef.ui.ReefViewModel
import com.maximasoft.luminareef.ui.RoundAction
import com.maximasoft.luminareef.ui.TitleBar
import com.maximasoft.luminareef.ui.soundIcon
import com.maximasoft.luminareef.ui.theme.GlassPanel
import com.maximasoft.luminareef.ui.theme.Reef
import java.util.concurrent.TimeUnit

val SLEEP_OPTIONS = listOf(0, 15, 30, 45, 60, 90, 120)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundsScreen(vm: ReefViewModel, onClose: () -> Unit) {
    val engine by vm.engine.collectAsState()
    val mixes by vm.savedMixes.collectAsState()
    vm.unlocked.collectAsState().value
    vm.progress.collectAsState().value
    var unlock by remember { mutableStateOf<SoundKind?>(null) }
    var saving by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color(0x66020A16))) {
        GlassPanel(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 16.dp), strong = true, pad = 18.dp) {
            Column {
                TitleBar(stringResource(R.string.sound_mixer), onClose) {
                    RoundAction(if (engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, size = 44.dp, highlight = engine.playing) { vm.sound.toggle() }
                }
                Row(Modifier.fillMaxSize()) {
                    // tiles
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        SoundGroup.entries.forEach { g ->
                            Text(stringResource(groupLabel(g)).uppercase(java.util.Locale.getDefault()), color = Reef.Aqua, fontSize = 12.sp, letterSpacing = 2.sp, modifier = Modifier.padding(vertical = 6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Catalog.sounds.filter { it.group == g }.forEach { s ->
                                    val st = vm.lockState(s)
                                    SoundTile(s, engine.layers[s.id], st,
                                        onToggle = { if (st == LockState.OWNED) vm.toggleLayer(s.id) else unlock = s },
                                        onVolume = { vm.setLayerVolume(s.id, it) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    // controls
                    Column(Modifier.width(270.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = Reef.TextDim)
                            Slider(engine.master, { vm.setMaster(it) }, colors = sliderColors(), modifier = Modifier.weight(1f))
                        }
                        Label(stringResource(R.string.sleep_timer))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val active = if (engine.sleepTotalMs > 0) (engine.sleepTotalMs / 60_000L).toInt() else 0
                            SLEEP_OPTIONS.forEach { m ->
                                Pill(if (m == 0) stringResource(R.string.off) else stringResource(R.string.minutes_short, m), active == m) { vm.setSleepTimer(m) }
                            }
                        }
                        if (engine.sleepEndsAt > 0) {
                            val left = (engine.sleepEndsAt - System.currentTimeMillis()).coerceAtLeast(0)
                            Text(stringResource(R.string.sleep_left, TimeUnit.MILLISECONDS.toMinutes(left).toInt()), color = Reef.TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                        Label(stringResource(R.string.presets))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            vm.presets.forEach { (name, layers, icon) ->
                                val title = stringResource(name)
                                Pill(title, false, icon = soundIcon(icon)) {
                                    val allowed = layers.filterKeys { id -> Catalog.soundById(id)?.let { vm.lockState(it) == LockState.OWNED } == true }
                                    vm.applyMix(SoundMix(name = title, layers = allowed), title)
                                }
                            }
                        }
                        Label(stringResource(R.string.favorites))
                        mixes.forEach { m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Pill(m.name, false, icon = Icons.Rounded.FavoriteBorder, modifier = Modifier.weight(1f)) { vm.applyMix(m, m.name) }
                                Icon(Icons.Rounded.Close, null, tint = Reef.TextDim, modifier = Modifier.size(28.dp).clickable { vm.deleteMix(m) }.padding(4.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Pill(stringResource(R.string.save_mix), true, icon = Icons.Rounded.FavoriteBorder) { if (engine.layers.isNotEmpty()) saving = true }
                    }
                }
            }
        }
    }
    unlock?.let { UnlockDialog(vm, it) { unlock = null } }
    if (saving) NameDialog(stringResource(R.string.save_mix), stringResource(R.string.my_mix_n, mixes.size + 1), { saving = false }) { vm.saveMix(it) }
}

@Composable
private fun Label(t: String) = Text(t.uppercase(java.util.Locale.getDefault()), color = Reef.Aqua, fontSize = 12.sp, letterSpacing = 2.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))

@Composable
private fun sliderColors() = SliderDefaults.colors(thumbColor = Reef.Aqua, activeTrackColor = Reef.Aqua, inactiveTrackColor = Color(0x33FFFFFF))

@Composable
private fun SoundTile(s: SoundKind, volume: Float?, state: LockState, onToggle: () -> Unit, onVolume: (Float) -> Unit) {
    val on = volume != null
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .width(132.dp)
            .clip(shape)
            .background(if (on) Brush.verticalGradient(listOf(Reef.Aqua.copy(alpha = 0.32f), Color(0x33103050))) else Brush.verticalGradient(listOf(Color(0x3323486E), Color(0x22091A2C))))
            .border(1.dp, if (on) Reef.Aqua.copy(alpha = 0.8f) else Color(0x22FFFFFF), shape)
            .clickable(onClick = onToggle)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(soundIcon(s.id), null, tint = if (on) Reef.Aqua else Reef.Text.copy(alpha = 0.8f), modifier = Modifier.size(34.dp))
            if (state != LockState.OWNED) Icon(Icons.Rounded.Lock, null, tint = Reef.Gold, modifier = Modifier.size(14.dp))
        }
        Text(stringResource(s.nameRes), color = Reef.Text, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        if (on) Slider(volume!!, onVolume, colors = sliderColors(), modifier = Modifier.height(28.dp))
        else Spacer(Modifier.height(28.dp))
    }
}

fun groupLabel(g: SoundGroup) = when (g) {
    SoundGroup.NATURE -> R.string.group_nature
    SoundGroup.NOISE -> R.string.group_noise
    SoundGroup.MUSIC -> R.string.group_music
}
