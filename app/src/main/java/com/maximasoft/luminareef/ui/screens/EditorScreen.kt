package com.maximasoft.luminareef.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.DecorCategory
import com.maximasoft.luminareef.domain.model.Unlockable
import com.maximasoft.luminareef.ui.AquaHolder
import com.maximasoft.luminareef.ui.ArtImage
import com.maximasoft.luminareef.ui.ItemCard
import com.maximasoft.luminareef.ui.LockState
import com.maximasoft.luminareef.ui.Pill
import com.maximasoft.luminareef.ui.ReefViewModel
import com.maximasoft.luminareef.ui.RoundAction
import com.maximasoft.luminareef.ui.findActivity
import com.maximasoft.luminareef.ui.theme.GlassPanel
import com.maximasoft.luminareef.ui.theme.Reef

private enum class EditTab(val label: Int) { FISH(R.string.tab_fish), DECOR(R.string.tab_decor), PLANTS(R.string.tab_plants), GROUND(R.string.tab_ground), WATER(R.string.tab_water) }

@Composable
fun EditorScreen(vm: ReefViewModel, holder: AquaHolder, onClose: () -> Unit) {
    val tank by vm.tank.collectAsState()
    val selected by vm.selectedDecor.collectAsState()
    vm.unlocked.collectAsState().value
    vm.progress.collectAsState().value
    vm.entitlements.collectAsState().value
    var tab by rememberSaveable { mutableStateOf(EditTab.FISH) }
    var unlockItem by remember { mutableStateOf<Unlockable?>(null) }
    val activity = LocalContext.current.findActivity()
    val a = tank ?: return

    Box(Modifier.fillMaxSize()) {
        // gesture layer over the aquarium: pick & drag decorations
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        val h = size.height.toFloat()
                        vm.select(vm.hitDecor(p.x / h, p.y / h, size.width / h))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(onDragStart = { p ->
                        val h = size.height.toFloat()
                        val hit = vm.hitDecor(p.x / h, p.y / h, size.width / h)
                        if (hit >= 0) vm.select(hit)
                    }) { change, drag ->
                        change.consume()
                        val h = size.height.toFloat()
                        val uid = vm.selectedDecor.value
                        if (uid >= 0) vm.moveDecor(uid, drag.x / h, drag.y / h, size.width / h)
                    }
                }
        )

        // left palette
        GlassPanel(Modifier.padding(12.dp).width(360.dp).fillMaxHeight(), strong = true, pad = 12.dp) {
            Column {
                Text(stringResource(R.string.decorate), style = androidx.compose.material3.MaterialTheme.typography.titleLarge, color = Reef.Text)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EditTab.entries) { t -> Pill(stringResource(t.label), t == tab) { tab = t } }
                }
                Spacer(Modifier.height(10.dp))
                if (tab == EditTab.FISH) {
                    val counts = a.fish.groupingBy { it.speciesId }.eachCount()
                    if (counts.isNotEmpty()) {
                        Text(stringResource(R.string.in_tank_n, a.fish.size), color = Reef.TextDim, fontSize = 12.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            items(counts.entries.toList()) { (id, n) ->
                                Row(
                                    Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x33FFFFFF)).clickable { vm.removeFish(id) }.padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ArtImage(id, Modifier.size(width = 40.dp, height = 26.dp))
                                    Text("×$n", color = Reef.Text, fontSize = 12.sp)
                                    Icon(Icons.Rounded.Remove, null, tint = Reef.Coral, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                val items: List<Unlockable> = when (tab) {
                    EditTab.FISH -> Catalog.species
                    EditTab.DECOR -> Catalog.decor.filter { it.category != DecorCategory.PLANT }
                    EditTab.PLANTS -> Catalog.decor.filter { it.category == DecorCategory.PLANT }
                    EditTab.GROUND -> Catalog.substrates
                    EditTab.WATER -> Catalog.waters
                }
                LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { it.id }) { item ->
                        val st = vm.lockState(item)
                        val count = when (tab) {
                            EditTab.FISH -> a.fish.count { it.speciesId == item.id }
                            EditTab.GROUND -> if (a.substrateId == item.id) 1 else 0
                            EditTab.WATER -> if (a.waterId == item.id) 1 else 0
                            else -> a.decor.count { it.kindId == item.id }
                        }
                        ItemCard(item, st, count) {
                            if (st != LockState.OWNED) unlockItem = item
                            else when (tab) {
                                EditTab.FISH -> vm.addFish(item.id)
                                EditTab.GROUND -> vm.setSubstrate(item.id)
                                EditTab.WATER -> vm.setWater(item.id)
                                else -> vm.addDecor(item.id)
                            }
                        }
                    }
                }
            }
        }

        // top-right: cancel / save
        Row(Modifier.align(Alignment.TopEnd).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundAction(Icons.Rounded.Close, stringResource(R.string.cancel)) { vm.cancelEdit(); onClose() }
            RoundAction(Icons.Rounded.Check, stringResource(R.string.save), highlight = true) {
                val act = activity
                val v = holder.view
                vm.select(-1)
                if (v != null && act != null) {
                    v.capture { bmp -> act.runOnUiThread { vm.saveEdit(act, bmp); onClose() } }
                } else {
                    if (act != null) vm.saveEdit(act, null)
                    onClose()
                }
            }
        }

        // selection toolbar
        if (selected >= 0) {
            GlassPanel(Modifier.align(Alignment.BottomEnd).padding(18.dp), radius = 28.dp, pad = 10.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RoundAction(Icons.Rounded.ZoomOut, stringResource(R.string.smaller), size = 44.dp) { vm.scaleSelected(0.87f) }
                    RoundAction(Icons.Rounded.ZoomIn, stringResource(R.string.bigger), size = 44.dp) { vm.scaleSelected(1.15f) }
                    RoundAction(Icons.Rounded.Flip, stringResource(R.string.flip), size = 44.dp) { vm.flipSelected() }
                    RoundAction(Icons.Rounded.Delete, stringResource(R.string.delete), size = 44.dp, tint = Reef.Coral) { vm.deleteSelected() }
                }
            }
        } else {
            Text(
                stringResource(R.string.edit_hint),
                color = Reef.Text.copy(alpha = 0.8f), fontSize = 13.sp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).background(Color(0x66041226), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
    unlockItem?.let { UnlockDialog(vm, it) { unlockItem = null } }
}
