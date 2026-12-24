package com.maximasoft.luminareef.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.maximasoft.luminareef.ads.BillingManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.domain.model.FpsMode
import com.maximasoft.luminareef.domain.model.TimeOfDay
import com.maximasoft.luminareef.domain.model.Weather
import com.maximasoft.luminareef.render.AquaGLView
import com.maximasoft.luminareef.ui.screens.BreatheScreen
import com.maximasoft.luminareef.ui.screens.CollectionScreen
import com.maximasoft.luminareef.ui.screens.DailyRewardDialog
import com.maximasoft.luminareef.ui.screens.EditorScreen
import com.maximasoft.luminareef.ui.screens.FocusScreen
import com.maximasoft.luminareef.ui.screens.LevelUpDialog
import com.maximasoft.luminareef.ui.screens.SettingsScreen
import com.maximasoft.luminareef.ui.screens.SleepScreen
import com.maximasoft.luminareef.ui.screens.SoundsScreen
import com.maximasoft.luminareef.ui.screens.SplashScreen
import com.maximasoft.luminareef.ui.screens.TanksScreen
import com.maximasoft.luminareef.ui.theme.Reef
import kotlinx.coroutines.delay

enum class Screen { HOME, EDIT, SOUNDS, TANKS, COLLECTION, SETTINGS, FOCUS, BREATHE, SLEEP }

/** Holds the GL view so screens (editor thumbnails) can reach it. */
class AquaHolder { var view: AquaGLView? = null }

@Composable
fun ReefApp(vm: ReefViewModel) {
    var splash by rememberSaveable { mutableStateOf(true) }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var hudVisible by remember { mutableStateOf(true) }
    var lastTouch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var levelUp by remember { mutableStateOf<UiEvent.LevelUp?>(null) }
    var showDaily by remember { mutableStateOf(false) }
    var showRemoveAds by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val holder = remember { AquaHolder() }
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val dailyAvailable by vm.dailyAvailable.collectAsState()
    val inspect by vm.inspect.collectAsState()
    var flashAt by remember { mutableLongStateOf(0L) }

    // events -> snackbars / dialogs
    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                is UiEvent.LevelUp -> levelUp = e
                is UiEvent.Message -> snack.showSnackbar(context.getString(e.res))
                is UiEvent.Unlocked -> snack.showSnackbar(context.getString(R.string.unlocked_x, context.getString(e.nameRes)))
            }
        }
    }
    // auto-hide the HUD so the aquarium is all you see
    LaunchedEffect(lastTouch, screen) {
        hudVisible = true
        if (screen == Screen.HOME) { delay(6000); hudVisible = false }
    }
    // XP for calm watching time
    LaunchedEffect(screen, splash) {
        while (!splash && screen == Screen.HOME) { delay(60_000); vm.watchedMinute() }
    }
    // keep screen on while focusing/breathing; let it sleep in sleep mode
    val activity = context.findActivity()
    DisposableEffect(screen) {
        if (screen == Screen.FOCUS || screen == Screen.BREATHE || screen == Screen.HOME) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { }
    }
    // quality per screen / setting / night
    val night = settings.timeOfDay == TimeOfDay.NIGHT
    LaunchedEffect(settings.fps, settings.nightLowFps, screen, night, settings.tiltParallax) {
        val v = holder.view ?: return@LaunchedEffect
        var fps = when (settings.fps) { FpsMode.SMOOTH -> 60; FpsMode.BALANCED -> 45; FpsMode.SAVER -> 30 }
        var scale = when (settings.fps) { FpsMode.SMOOTH -> 1f; FpsMode.BALANCED -> 0.85f; FpsMode.SAVER -> 0.65f }
        if (screen == Screen.SLEEP) { fps = 20; scale = 0.6f }
        else if (night && settings.nightLowFps) fps = minOf(fps, 30)
        if (screen in setOf(Screen.TANKS, Screen.COLLECTION, Screen.SETTINGS)) fps = minOf(fps, 30)
        v.setQuality(fps, scale)
        v.tiltEnabled = settings.tiltParallax
    }

    BackHandler(enabled = screen != Screen.HOME) {
        if (screen == Screen.EDIT) vm.cancelEdit()
        if (screen == Screen.SLEEP || screen == Screen.BREATHE || screen == Screen.FOCUS) { vm.setDim(1f); vm.forceNight(false) }
        screen = Screen.HOME
    }

    Box(Modifier.fillMaxSize().background(Reef.Abyss)) {
        AquariumSurface(vm, holder, interactive = screen == Screen.HOME || screen == Screen.SLEEP) { lastTouch = System.currentTimeMillis() }

        AnimatedVisibility(screen == Screen.HOME && hudVisible && !splash, enter = fadeIn(tween(400)), exit = fadeOut(tween(900))) {
            HomeHud(vm, dailyAvailable, onDaily = { showDaily = true }, onRemoveAds = { showRemoveAds = true }, onPhoto = {
                flashAt = System.currentTimeMillis()
                holder.view?.capture { bmp -> vm.savePhoto(bmp) }
            }, onOpen = {
                screen = it
                if (it == Screen.EDIT) vm.beginEdit()
                if (it == Screen.TANKS) holder.view?.capture { bmp -> vm.refreshThumb(bmp) }
            })
        }

        Crossfade(screen, animationSpec = tween(350), label = "screens") { s ->
            when (s) {
                Screen.EDIT -> EditorScreen(vm, holder) { screen = Screen.HOME }
                Screen.SOUNDS -> SoundsScreen(vm) { screen = Screen.HOME }
                Screen.TANKS -> TanksScreen(vm, onEdit = { vm.beginEdit(); screen = Screen.EDIT }) { screen = Screen.HOME }
                Screen.COLLECTION -> CollectionScreen(vm) { screen = Screen.HOME }
                Screen.SETTINGS -> SettingsScreen(vm) { screen = Screen.HOME }
                Screen.FOCUS -> FocusScreen(vm) { screen = Screen.HOME }
                Screen.BREATHE -> BreatheScreen(vm) { screen = Screen.HOME }
                Screen.SLEEP -> SleepScreen(vm) { screen = Screen.HOME }
                Screen.HOME -> Unit
            }
        }

        // camera flash for photo mode
        if (flashAt > 0L) {
            val a = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(flashAt) { a.snapTo(0.55f); a.animateTo(0f, tween(450)) }
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = a.value)))
        }

        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))

        if (splash) SplashScreen(onDone = { splash = false })
        if (!splash && showDaily) DailyRewardDialog(vm) { showDaily = false }
        if (!splash && showRemoveAds) com.maximasoft.luminareef.ui.screens.RemoveAdsDialog(vm) { showRemoveAds = false }
        levelUp?.let { LevelUpDialog(it) { levelUp = null } }
        inspect?.let { com.maximasoft.luminareef.ui.screens.FishInfoDialog(vm, it) { vm.closeInspect() } }
    }

    // one-time tip about the new long-press gestures
    LaunchedEffect(splash) {
        if (splash) return@LaunchedEffect
        val prefs = context.getSharedPreferences("tips", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("long_press", false)) {
            delay(9000)
            prefs.edit().putBoolean("long_press", true).apply()
            snack.showSnackbar(context.getString(R.string.tip_long_press))
        }
    }

    // first daily reward prompt pops up by itself once per day
    LaunchedEffect(splash, dailyAvailable) {
        if (!splash && dailyAvailable) { delay(1200); showDaily = true }
    }
}

@Composable
private fun AquariumSurface(vm: ReefViewModel, holder: AquaHolder, interactive: Boolean, onTouch: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var viewRef by remember { mutableStateOf<AquaGLView?>(null) }
    DisposableEffect(lifecycle, viewRef) {
        val v = viewRef
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> v?.onResume()
                Lifecycle.Event.ON_PAUSE -> v?.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { ctx -> AquaGLView(ctx, vm.scene).also { holder.view = it; viewRef = it } }, modifier = Modifier.fillMaxSize())
        if (interactive) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { p ->
                                onTouch()
                                vm.feed(p.x / size.height.toFloat())
                            },
                            onLongPress = { p ->
                                onTouch()
                                val h = size.height.toFloat()
                                vm.longPress(p.x / h, p.y / h)
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            onTouch()
                            val h = size.height.toFloat()
                            vm.touch(change.position.x / h, change.position.y / h)
                        }
                    }
            )
        }
    }
}

@Composable
private fun HomeHud(vm: ReefViewModel, dailyAvailable: Boolean, onDaily: () -> Unit, onRemoveAds: () -> Unit, onPhoto: () -> Unit, onOpen: (Screen) -> Unit) {
    val progress by vm.progress.collectAsState()
    val settings by vm.settings.collectAsState()
    val engine by vm.engine.collectAsState()
    val ent by vm.entitlements.collectAsState()
    val prices by vm.billing.prices.collectAsState()
    Box(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp)) {
        // top-left: level & pearls
        Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
            LevelRing(progress.level, progress.xpIntoLevel / progress.xpForNext.toFloat().coerceAtLeast(1f))
            Spacer(Modifier.width(10.dp))
            PearlChip(progress.pearls)
            if (dailyAvailable) {
                Spacer(Modifier.width(10.dp))
                RoundAction(Icons.Rounded.CardGiftcard, null, size = 42.dp, tint = Reef.Gold, highlight = true, onClick = onDaily)
            }
            if (!ent.removeAds && !ent.premium) {
                Spacer(Modifier.width(10.dp))
                RemoveAdsButton(prices[BillingManager.REMOVE_ADS], onRemoveAds)
            }
        }
        // top-right: ambience quick toggles
        Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val todIcon = when (settings.timeOfDay) {
                TimeOfDay.AUTO -> Icons.Rounded.AutoAwesome
                TimeOfDay.DAY -> Icons.Rounded.WbSunny
                TimeOfDay.SUNSET -> Icons.Rounded.WbTwilight
                TimeOfDay.NIGHT -> Icons.Rounded.DarkMode
            }
            val wIcon = when (settings.weather) {
                Weather.CLEAR -> Icons.Rounded.Cloud
                Weather.RAIN -> Icons.Rounded.WaterDrop
                Weather.STORM -> Icons.Rounded.Thunderstorm
                Weather.SNOW -> Icons.Rounded.Grain
                Weather.RAYS -> Icons.Rounded.LightMode
            }
            RoundAction(Icons.Rounded.PhotoCamera, stringResource(R.string.photo), size = 42.dp, onClick = onPhoto)
            RoundAction(todIcon, stringResource(todLabel(settings.timeOfDay)), size = 42.dp) { vm.cycleTimeOfDay() }
            RoundAction(wIcon, stringResource(weatherLabel(settings.weather)), size = 42.dp) { vm.cycleWeather() }
            if (engine.layers.isNotEmpty()) {
                RoundAction(if (engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(R.string.sounds), size = 42.dp, highlight = engine.playing) { vm.sound.toggle() }
            }
        }
        // bottom dock
        AnimatedVisibility(true, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            com.maximasoft.luminareef.ui.theme.GlassPanel(radius = 30.dp, pad = 10.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundAction(Icons.Rounded.Brush, stringResource(R.string.decorate)) { onOpen(Screen.EDIT) }
                    RoundAction(Icons.Rounded.MusicNote, stringResource(R.string.sounds)) { onOpen(Screen.SOUNDS) }
                    RoundAction(Icons.Rounded.Timer, stringResource(R.string.focus)) { onOpen(Screen.FOCUS) }
                    RoundAction(Icons.Rounded.Air, stringResource(R.string.breathe)) { onOpen(Screen.BREATHE) }
                    RoundAction(Icons.Rounded.Bedtime, stringResource(R.string.sleep)) { onOpen(Screen.SLEEP) }
                    RoundAction(Icons.Rounded.ViewModule, stringResource(R.string.my_tanks)) { onOpen(Screen.TANKS) }
                    RoundAction(Icons.Rounded.CollectionsBookmark, stringResource(R.string.collection)) { onOpen(Screen.COLLECTION) }
                    RoundAction(Icons.Rounded.Settings, stringResource(R.string.settings)) { onOpen(Screen.SETTINGS) }
                }
            }
        }
    }
}

/** One tap from the tank: the one-time purchase that switches every ad off. */
@Composable
private fun RemoveAdsButton(price: String?, onClick: () -> Unit) {
    Row(
        Modifier.height(42.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xE6FFD77A), Color(0xE6FFB347)))).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Rounded.Block, null, tint = Color(0xFF3A2400), modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.remove_ads), color = Color(0xFF3A2400), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        if (price != null) Text(price, color = Color(0xFF6B4300), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
    }
}

fun todLabel(t: TimeOfDay) = when (t) {
    TimeOfDay.AUTO -> R.string.tod_auto
    TimeOfDay.DAY -> R.string.tod_day
    TimeOfDay.SUNSET -> R.string.tod_sunset
    TimeOfDay.NIGHT -> R.string.tod_night
}

fun weatherLabel(w: Weather) = when (w) {
    Weather.CLEAR -> R.string.w_clear
    Weather.RAIN -> R.string.w_rain
    Weather.STORM -> R.string.w_storm
    Weather.SNOW -> R.string.w_snow
    Weather.RAYS -> R.string.w_rays
}

