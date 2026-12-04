package com.maximasoft.luminareef.ui.screens

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.app.WallpaperManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.maximasoft.luminareef.BuildConfig
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.ads.BillingManager
import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.DecorCategory
import com.maximasoft.luminareef.domain.model.FpsMode
import com.maximasoft.luminareef.domain.model.Season
import com.maximasoft.luminareef.domain.model.TimeOfDay
import com.maximasoft.luminareef.domain.model.Unlockable
import com.maximasoft.luminareef.domain.model.Weather
import com.maximasoft.luminareef.ui.ArtThumbs
import com.maximasoft.luminareef.ui.BannerAd
import com.maximasoft.luminareef.ui.ItemCard
import com.maximasoft.luminareef.ui.Pill
import com.maximasoft.luminareef.ui.ReefViewModel
import com.maximasoft.luminareef.ui.RoundAction
import com.maximasoft.luminareef.ui.TitleBar
import com.maximasoft.luminareef.ui.findActivity
import com.maximasoft.luminareef.ui.todLabel
import com.maximasoft.luminareef.ui.weatherLabel
import com.maximasoft.luminareef.ui.theme.GlassPanel
import com.maximasoft.luminareef.ui.theme.Reef
import com.maximasoft.luminareef.wallpaper.AquaWallpaperService

/** Menu screens float over the dimmed aquarium. Banner ads appear only here. */
@Composable
private fun MenuFrame(vm: ReefViewModel, title: String, onClose: () -> Unit, trailing: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    val adFree by vm.ads.adFree.collectAsState()
    val canAds by vm.ads.canRequestAds.collectAsState()
    Box(Modifier.fillMaxSize().background(Color(0x99020A16))) {
        GlassPanel(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 16.dp), strong = true, pad = 18.dp) {
            Column(Modifier.fillMaxSize()) {
                TitleBar(title, onClose, trailing)
                Box(Modifier.weight(1f)) { content() }
                BannerAd(visible = !adFree && canAds, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

// ------------------------------------------------------------------------- tanks

@Composable
fun TanksScreen(vm: ReefViewModel, onEdit: () -> Unit, onClose: () -> Unit) {
    val tanks by vm.tanks.collectAsState()
    val current by vm.tank.collectAsState()
    var rename by remember { mutableStateOf<Aquarium?>(null) }
    var delete by remember { mutableStateOf<Aquarium?>(null) }
    var create by remember { mutableStateOf(false) }
    MenuFrame(vm, stringResource(R.string.my_tanks), onClose) {
        LazyVerticalGrid(GridCells.Adaptive(230.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(tanks, key = { it.id }) { t ->
                val isCurrent = t.id == current?.id
                Column(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x3323486E))
                        .border(1.dp, if (isCurrent) Reef.Aqua else Color(0x22FFFFFF), RoundedCornerShape(18.dp))
                        .clickable { vm.openTank(t); onClose() }.padding(8.dp)
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Brush.verticalGradient(listOf(Color(0xFF3FA9C0), Color(0xFF0B3555))))) {
                        val img = remember(t.thumbPath) { t.thumbPath?.let { ArtThumbs.file(it) } }
                        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text("🐠", fontSize = 40.sp, modifier = Modifier.align(Alignment.Center))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(t.name, color = Reef.Text, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.tank_stats, t.fish.size, t.decor.size), color = Reef.TextDim, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        RoundAction(Icons.Rounded.Edit, null, size = 34.dp) { vm.openTank(t); onEdit() }
                        RoundAction(Icons.Rounded.ContentCopy, null, size = 34.dp) { vm.duplicateTank(t, "2") }
                        RoundAction(androidx.compose.material.icons.Icons.Rounded.Restore, null, size = 34.dp) { rename = t }
                        RoundAction(Icons.Rounded.Delete, null, size = 34.dp, tint = Reef.Coral) { delete = t }
                    }
                }
            }
            item {
                Column(
                    Modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(18.dp)).clickable { create = true }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, null, tint = Reef.Aqua, modifier = Modifier.size(48.dp))
                    }
                    Text(stringResource(R.string.new_tank), color = Reef.Aqua)
                }
            }
        }
    }
    rename?.let { t -> NameDialog(stringResource(R.string.rename), t.name, { rename = null }) { vm.renameTank(t, it) } }
    if (create) NameDialog(stringResource(R.string.new_tank), stringResource(R.string.default_tank_name, tanks.size + 1), { create = false }) { vm.newTank(it) }
    delete?.let { t ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { DialogImmersive(); Text(stringResource(R.string.delete_tank_q, t.name)) },
            confirmButton = { TextButton({ vm.deleteTank(t); delete = null }) { Text(stringResource(R.string.delete), color = Reef.Coral) } },
            dismissButton = { TextButton({ delete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogImmersive(); Text(title) },
        text = { OutlinedTextField(text, { text = it.take(30) }, singleLine = true) },
        confirmButton = { TextButton({ if (text.isNotBlank()) onOk(text.trim()); onDismiss() }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ------------------------------------------------------------------------- collection / shop

private enum class ShopTab(val label: Int) { FISH(R.string.tab_fish), DECOR(R.string.tab_decor), PLANTS(R.string.tab_plants), GROUND(R.string.tab_ground), WATER(R.string.tab_water), SOUNDS(R.string.sounds) }

@Composable
fun CollectionScreen(vm: ReefViewModel, onClose: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(ShopTab.FISH) }
    var item by remember { mutableStateOf<Unlockable?>(null) }
    vm.unlocked.collectAsState().value
    vm.progress.collectAsState().value
    val ent by vm.entitlements.collectAsState()
    val prices by vm.billing.prices.collectAsState()
    val activity = LocalContext.current.findActivity()
    val all: List<Unlockable> = Catalog.species + Catalog.decor + Catalog.substrates + Catalog.waters + Catalog.sounds
    val owned = all.count { vm.lockState(it) == com.maximasoft.luminareef.ui.LockState.OWNED }
    MenuFrame(vm, stringResource(R.string.collection), onClose, trailing = {
        Text(stringResource(R.string.collected_n, owned, all.size), color = Reef.TextDim, fontSize = 13.sp)
    }) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(ShopTab.entries) { t -> Pill(stringResource(t.label), t == tab) { tab = t } } }
                Spacer(Modifier.height(10.dp))
                val list: List<Unlockable> = when (tab) {
                    ShopTab.FISH -> Catalog.species
                    ShopTab.DECOR -> Catalog.decor.filter { it.category != DecorCategory.PLANT }
                    ShopTab.PLANTS -> Catalog.decor.filter { it.category == DecorCategory.PLANT }
                    ShopTab.GROUND -> Catalog.substrates
                    ShopTab.WATER -> Catalog.waters
                    ShopTab.SOUNDS -> Catalog.sounds
                }
                LazyVerticalGrid(GridCells.Adaptive(118.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(list, key = { it.id }) { u ->
                        if (tab == ShopTab.SOUNDS) SoundCard(vm, u) { item = u }
                        else ItemCard(u, vm.lockState(u)) { item = u }
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            // store column
            Column(Modifier.width(250.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StoreCard(Icons.Rounded.WorkspacePremium, Reef.Gold, stringResource(R.string.premium_pack), stringResource(R.string.premium_desc),
                    if (ent.premium) stringResource(R.string.owned) else prices[BillingManager.PREMIUM] ?: stringResource(R.string.buy)) {
                    if (!ent.premium) activity?.let { vm.buy(it, BillingManager.PREMIUM) }
                }
                StoreCard(Icons.Rounded.Block, Reef.Coral, stringResource(R.string.remove_ads), stringResource(R.string.remove_ads_desc),
                    if (ent.removeAds) stringResource(R.string.owned) else prices[BillingManager.REMOVE_ADS] ?: stringResource(R.string.buy)) {
                    if (!ent.removeAds) activity?.let { vm.buy(it, BillingManager.REMOVE_ADS) }
                }
                StoreCard(Icons.Rounded.OndemandVideo, Reef.Aqua, stringResource(R.string.ad_free_day), stringResource(R.string.ad_free_day_desc), stringResource(R.string.watch)) {
                    activity?.let { vm.adFreeDay(it) }
                }
            }
        }
    }
    item?.let { UnlockDialog(vm, it) { item = null } }
}

@Composable
private fun SoundCard(vm: ReefViewModel, u: Unlockable, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x3323486E)).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(com.maximasoft.luminareef.ui.soundIcon(u.id), null, tint = Reef.Aqua, modifier = Modifier.size(42.dp).padding(4.dp))
        Text(stringResource(u.nameRes), color = Reef.Text, fontSize = 12.sp, maxLines = 1)
        com.maximasoft.luminareef.ui.LockBadge(u, vm.lockState(u))
    }
}

@Composable
private fun StoreCard(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, title: String, desc: String, action: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f), Color(0x22091A2C))))
            .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint)
            Spacer(Modifier.width(8.dp))
            Text(title, color = Reef.Text, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(4.dp))
        Text(desc, color = Reef.TextDim, fontSize = 12.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(8.dp))
        Text(action, color = tint, fontWeight = FontWeight.SemiBold)
    }
}

// ------------------------------------------------------------------------- settings

private val LANGS = listOf(
    "" to R.string.language_system, "en" to null, "tr" to null, "de" to null, "es" to null, "fr" to null, "it" to null, "pt" to null,
    "ru" to null, "ar" to null, "hi" to null, "in" to null, "ja" to null, "ko" to null, "zh" to null,
)
private val LANG_NAMES = mapOf(
    "en" to "English", "tr" to "Türkçe", "de" to "Deutsch", "es" to "Español", "fr" to "Français", "it" to "Italiano", "pt" to "Português",
    "ru" to "Русский", "ar" to "العربية", "hi" to "हिन्दी", "in" to "Bahasa Indonesia", "ja" to "日本語", "ko" to "한국어", "zh" to "中文",
)

@Composable
fun SettingsScreen(vm: ReefViewModel, onClose: () -> Unit) {
    val s by vm.settings.collectAsState()
    val ent by vm.entitlements.collectAsState()
    val context = LocalContext.current
    val activity = context.findActivity()
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-').substringBefore(',')
    MenuFrame(vm, stringResource(R.string.settings), onClose) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Section(stringResource(R.string.language))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LANGS) { (tag, res) ->
                        val name = res?.let { stringResource(it) } ?: LANG_NAMES[tag] ?: tag
                        Pill(name, current == tag) {
                            AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
                        }
                    }
                }
            }
            item {
                Section(stringResource(R.string.ambience))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TimeOfDay.entries) { t -> Pill(stringResource(todLabel(t)), s.timeOfDay == t) { vm.updateSettings { it.copy(timeOfDay = t) } } }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Weather.entries) { w -> Pill(stringResource(weatherLabel(w)), s.weather == w) { vm.updateSettings { it.copy(weather = w) } } }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Season.entries) { se -> Pill(stringResource(seasonLabel(se)), s.season == se) { vm.setSeason(se) } }
                }
            }
            item {
                Section(stringResource(R.string.performance))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FpsMode.entries) { f -> Pill(stringResource(fpsLabel(f)), s.fps == f) { vm.updateSettings { it.copy(fps = f) } } }
                }
                Toggle(stringResource(R.string.night_low_fps), s.nightLowFps) { v -> vm.updateSettings { it.copy(nightLowFps = v) } }
                Toggle(stringResource(R.string.tilt_parallax), s.tiltParallax) { v -> vm.updateSettings { it.copy(tiltParallax = v) } }
            }
            item {
                Section(stringResource(R.string.live_wallpaper))
                Text(stringResource(R.string.live_wallpaper_desc), color = Reef.TextDim, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Pill(stringResource(R.string.set_wallpaper), true) {
                    vm.updateSettings { it.copy(wallpaperAquariumId = vm.tank.value?.id ?: it.wallpaperAquariumId) }
                    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                        .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, AquaWallpaperService::class.java))
                    runCatching { context.startActivity(intent) }.onFailure {
                        runCatching { context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
                    }
                }
            }
            item {
                Section(stringResource(R.string.purchases))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(if (ent.premium) stringResource(R.string.premium_owned) else stringResource(R.string.premium_pack), ent.premium, icon = Icons.Rounded.WorkspacePremium) {
                        if (!ent.premium) activity?.let { vm.buy(it, BillingManager.PREMIUM) }
                    }
                    Pill(if (ent.removeAds) stringResource(R.string.ads_removed) else stringResource(R.string.remove_ads), ent.removeAds, icon = Icons.Rounded.Block) {
                        if (!ent.removeAds) activity?.let { vm.buy(it, BillingManager.REMOVE_ADS) }
                    }
                    Pill(stringResource(R.string.restore), false, icon = Icons.Rounded.Restore) { vm.billing.restore() }
                }
            }
            item {
                Section(stringResource(R.string.privacy))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (vm.ads.privacyOptionsRequired) Pill(stringResource(R.string.privacy_options), false) { activity?.let { vm.ads.showPrivacyOptions(it) } }
                    Pill(stringResource(R.string.privacy_policy), false) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://erhancppur-oss.github.io/LuminaReef/privacy.html"))) }
                    }
                    Pill(stringResource(R.string.rate_app), false) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))) }
                    }
                }
            }
            item {
                Section(stringResource(R.string.about))
                Text(stringResource(R.string.about_text), color = Reef.TextDim, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.developed_by) + "  •  v" + BuildConfig.VERSION_NAME, color = Reef.Aqua, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun Section(t: String) {
    Text(t.uppercase(java.util.Locale.getDefault()), color = Reef.Aqua, fontSize = 12.sp, letterSpacing = 2.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Reef.Text, modifier = Modifier.weight(1f))
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Reef.AquaDim))
    }
}

fun seasonLabel(s: Season) = when (s) {
    Season.NONE -> R.string.season_none
    Season.SPRING -> R.string.season_spring
    Season.SUMMER -> R.string.season_summer
    Season.AUTUMN -> R.string.season_autumn
    Season.WINTER -> R.string.season_winter
}

fun fpsLabel(f: FpsMode) = when (f) {
    FpsMode.SMOOTH -> R.string.fps_smooth
    FpsMode.BALANCED -> R.string.fps_balanced
    FpsMode.SAVER -> R.string.fps_saver
}
