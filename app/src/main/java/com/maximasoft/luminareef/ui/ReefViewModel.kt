package com.maximasoft.luminareef.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maximasoft.luminareef.R
import com.maximasoft.luminareef.ads.AdsManager
import com.maximasoft.luminareef.ads.BillingManager
import com.maximasoft.luminareef.audio.EngineState
import com.maximasoft.luminareef.audio.WaterFx
import com.maximasoft.luminareef.audio.SoundController
import com.maximasoft.luminareef.domain.model.Anchor
import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.model.Catalog
import com.maximasoft.luminareef.domain.model.PlacedDecor
import com.maximasoft.luminareef.domain.model.Season
import com.maximasoft.luminareef.domain.model.SoundMix
import com.maximasoft.luminareef.domain.model.TankFish
import com.maximasoft.luminareef.domain.model.TimeOfDay
import com.maximasoft.luminareef.domain.model.Unlockable
import com.maximasoft.luminareef.domain.model.Weather
import com.maximasoft.luminareef.domain.repository.AppSettings
import com.maximasoft.luminareef.domain.repository.AquariumRepository
import com.maximasoft.luminareef.domain.repository.Entitlements
import com.maximasoft.luminareef.domain.repository.MixRepository
import com.maximasoft.luminareef.domain.repository.Progress
import com.maximasoft.luminareef.domain.repository.SettingsRepository
import com.maximasoft.luminareef.domain.repository.UnlockRepository
import com.maximasoft.luminareef.render.AquaScene
import com.maximasoft.luminareef.render.Env
import com.maximasoft.luminareef.render.Geometry
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.TimeZone
import javax.inject.Inject
import kotlin.random.Random

sealed interface UiEvent {
    data class LevelUp(val level: Int, val pearls: Int) : UiEvent
    data class Message(val res: Int) : UiEvent
    data class Unlocked(val nameRes: Int) : UiEvent
}

/** How an item can be obtained right now. */
enum class LockState { OWNED, BUY_PEARLS, NEED_LEVEL, PREMIUM }

@HiltViewModel
class ReefViewModel @Inject constructor(
    @ApplicationContext private val app: Context,
    private val aquariums: AquariumRepository,
    private val unlocks: UnlockRepository,
    private val mixes: MixRepository,
    private val settingsRepo: SettingsRepository,
    val ads: AdsManager,
    val billing: BillingManager,
    val sound: SoundController,
) : ViewModel() {

    val scene = AquaScene()

    val settings: StateFlow<AppSettings> = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val progress: StateFlow<Progress> = settingsRepo.progress.stateIn(viewModelScope, SharingStarted.Eagerly, Progress())
    val entitlements: StateFlow<Entitlements> = settingsRepo.entitlements.stateIn(viewModelScope, SharingStarted.Eagerly, Entitlements())
    val unlocked: StateFlow<Set<String>> = unlocks.observeUnlocked().stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val tanks: StateFlow<List<Aquarium>> = aquariums.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val savedMixes: StateFlow<List<SoundMix>> = mixes.observeMixes().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val engine: StateFlow<EngineState> get() = sound.engine.state

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    /** The tank currently shown (also the editing draft while editing). */
    private val _tank = MutableStateFlow<Aquarium?>(null)
    val tank: StateFlow<Aquarium?> = _tank.asStateFlow()
    private var beforeEdit: Aquarium? = null

    private val _selected = MutableStateFlow(-1L)
    val selectedDecor: StateFlow<Long> = _selected.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    val dailyAvailable: StateFlow<Boolean> = progress.combine(_ready) { p, r -> r && p.lastDailyEpochDay < today() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        scene.onFishAte = { sound.engine.effect(WaterFx.Fx.NIBBLE, 0.5f); viewModelScope.launch { onFishAte() } }
        viewModelScope.launch { bootstrap() }
        viewModelScope.launch {
            settings.collect { s ->
                scene.env = scene.env.copy(timeOfDay = s.timeOfDay, weather = s.weather, season = s.season)
                if (!engine.value.playing && engine.value.layers.isEmpty()) sound.engine.setMix(s.currentMix)
                sound.engine.setMaster(s.masterVolume)
            }
        }
        sound.engine.onSleepFinished = { viewModelScope.launch { _events.emit(UiEvent.Message(R.string.sleep_finished)) } }
    }

    private suspend fun bootstrap() {
        val s = settingsRepo.settings.first()
        var active = if (s.activeAquariumId != 0L) aquariums.get(s.activeAquariumId) else null
        if (active == null) {
            val existing = aquariums.observeAll().first().firstOrNull()
            active = existing ?: run {
                val starter = Aquarium.starter(app.getString(R.string.starter_tank_name))
                val id = aquariums.save(starter)
                // everything in the starter tank is yours
                (starter.decor.map { it.kindId } + starter.fish.map { it.speciesId }).distinct().forEach { unlocks.unlock(it, "starter") }
                starter.copy(id = id)
            }
            settingsRepo.update { it.copy(activeAquariumId = active.id, wallpaperAquariumId = active.id) }
        }
        show(active)
        _ready.value = true
    }

    private fun show(a: Aquarium) {
        _tank.value = a
        scene.post { it.setAquarium(a) }
    }

    // ------------------------------------------------------------------ unlocks

    fun lockState(item: Unlockable): LockState {
        val r = item.unlock
        val p = progress.value
        return when {
            item.id in unlocked.value -> LockState.OWNED
            r.premium -> if (entitlements.value.premium) LockState.OWNED else LockState.PREMIUM
            p.level < r.level -> LockState.NEED_LEVEL
            r.pearls == 0 -> LockState.OWNED
            else -> LockState.BUY_PEARLS
        }
    }

    fun buyWithPearls(item: Unlockable) {
        viewModelScope.launch {
            val cost = item.unlock.pearls
            if (progress.value.pearls < cost || lockState(item) != LockState.BUY_PEARLS) {
                _events.emit(UiEvent.Message(R.string.not_enough_pearls)); return@launch
            }
            settingsRepo.updateProgress { it.copy(pearls = it.pearls - cost) }
            unlocks.unlock(item.id, "pearls")
            _events.emit(UiEvent.Unlocked(item.nameRes))
        }
    }

    fun unlockWithAd(activity: Activity, item: Unlockable) {
        ads.showRewarded(activity, onReward = {
            viewModelScope.launch {
                unlocks.unlock(item.id, "ad")
                _events.emit(UiEvent.Unlocked(item.nameRes))
            }
        }, onUnavailable = { viewModelScope.launch { _events.emit(UiEvent.Message(R.string.ad_unavailable)) } })
    }

    fun adFreeDay(activity: Activity) {
        ads.showRewarded(activity, onReward = {
            viewModelScope.launch {
                settingsRepo.updateEntitlements { it.copy(adFreeUntil = System.currentTimeMillis() + 24 * 3600_000L) }
                _events.emit(UiEvent.Message(R.string.ad_free_started))
            }
        }, onUnavailable = { viewModelScope.launch { _events.emit(UiEvent.Message(R.string.ad_unavailable)) } })
    }

    fun buy(activity: Activity, productId: String) {
        if (!billing.buy(activity, productId)) viewModelScope.launch { _events.emit(UiEvent.Message(R.string.store_unavailable)) }
    }

    // ------------------------------------------------------------------ progress

    private fun today(): Long {
        val now = System.currentTimeMillis()
        return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
    }

    private suspend fun addXp(amount: Int, pearls: Int = 0) {
        var before = 0
        var after = 0
        settingsRepo.updateProgress {
            before = it.level
            val n = it.copy(xp = it.xp + amount, pearls = it.pearls + pearls)
            after = n.level
            n
        }
        if (after > before) {
            val bonus = 30 + after * 10
            settingsRepo.updateProgress { it.copy(pearls = it.pearls + bonus) }
            _events.emit(UiEvent.LevelUp(after, bonus))
        }
    }

    private suspend fun onFishAte() {
        val d = today()
        var give = false
        settingsRepo.updateProgress {
            val fresh = if (it.feedsDay != d) it.copy(feedsDay = d, feedsToday = 0) else it
            give = fresh.feedsToday < 40
            fresh.copy(feedsToday = fresh.feedsToday + 1)
        }
        if (give) addXp(1)
    }

    fun watchedMinute() = viewModelScope.launch { addXp(2) }

    fun focusCompleted(minutes: Int) = viewModelScope.launch {
        settingsRepo.updateProgress { it.copy(focusSessions = it.focusSessions + 1, focusMinutes = it.focusMinutes + minutes) }
        addXp(minutes * 2, pearls = 10)
        sound.engine.chime()
    }

    fun breathCompleted() = viewModelScope.launch {
        settingsRepo.updateProgress { it.copy(breathSessions = it.breathSessions + 1) }
        addXp(15, pearls = 5)
    }

    val dailyRewards = listOf(20, 30, 40, 50, 60, 80, 150)

    fun claimDaily() = viewModelScope.launch {
        val d = today()
        val p = progress.value
        if (p.lastDailyEpochDay >= d) return@launch
        val streak = if (p.lastDailyEpochDay == d - 1) (p.streak % 7) + 1 else 1
        val reward = dailyRewards[streak - 1]
        settingsRepo.updateProgress { it.copy(lastDailyEpochDay = d, streak = streak) }
        addXp(10, pearls = reward)
        sound.engine.chime(gentle = true)
    }

    // ------------------------------------------------------------------ tank / editor

    fun feed(xWorld: Float) { scene.post { it.dropFood(xWorld) }; sound.engine.effect(WaterFx.Fx.FEED, xWorld / scene.w) }
    fun touch(xWorld: Float, yWorld: Float) = scene.post { it.touch(xWorld, yWorld) }

    /** What the fish inspector shows. */
    data class FishInfo(val fish: TankFish, val species: com.maximasoft.luminareef.domain.model.Species, val full: Float, val rest: Float)

    private val _inspect = MutableStateFlow<FishInfo?>(null)
    val inspect: StateFlow<FishInfo?> = _inspect.asStateFlow()

    /** Long press: open the fish under the finger, or knock on the glass if there is none. */
    fun longPress(xWorld: Float, yWorld: Float) = scene.post { sc ->
        val uid = sc.pickFish(xWorld, yWorld)
        if (uid < 0) { sc.startle(xWorld, yWorld); sound.engine.effect(WaterFx.Fx.GLASS, xWorld / sc.w); return@post }
        val sim = sc.fishByUid(uid) ?: return@post
        val full = sim.full
        val rest = sim.rest
        viewModelScope.launch {
            val tf = _tank.value?.fish?.firstOrNull { it.uid == uid } ?: return@launch
            _inspect.value = FishInfo(tf, sim.sp, full, rest)
        }
    }

    fun closeInspect() { _inspect.value = null }

    fun renameFish(uid: Long, name: String) {
        val a = _tank.value ?: return
        val clean = name.trim().take(20)
        val updated = a.copy(fish = a.fish.map { if (it.uid == uid) it.copy(name = clean) else it })
        _tank.value = updated
        scene.post { it.setAquarium(updated) }
        _inspect.value = _inspect.value?.let { it.copy(fish = it.fish.copy(name = clean)) }
        if (beforeEdit == null) viewModelScope.launch { aquariums.save(updated) }
    }

    /** Photo mode: saves a clean frame of the reef (no UI) to the gallery. */
    fun savePhoto(bmp: Bitmap) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) { runCatching { PhotoSaver.save(app, bmp) }.getOrDefault(false) }
        _events.emit(UiEvent.Message(if (ok) R.string.photo_saved else R.string.photo_failed))
        if (ok) addXp(3)
    }

    fun beginEdit() {
        beforeEdit = _tank.value
        scene.feedingEnabled = false
    }

    fun cancelEdit() {
        beforeEdit?.let { show(it) }
        beforeEdit = null
        select(-1)
        scene.feedingEnabled = true
    }

    private fun mutate(f: (Aquarium) -> Aquarium) {
        val a = _tank.value ?: return
        show(f(a))
    }

    private fun nextUid(a: Aquarium) = (a.decor.maxOfOrNull { it.uid } ?: 0L).coerceAtLeast(a.fish.maxOfOrNull { it.uid } ?: 0L) + 1

    fun addFish(speciesId: String) {
        val sp = Catalog.speciesById(speciesId) ?: return
        mutate { a ->
            if (a.fish.size >= Aquarium.MAX_FISH) { viewModelScope.launch { _events.emit(UiEvent.Message(R.string.tank_full)) }; return@mutate a }
            var uid = nextUid(a)
            val add = List(sp.groupSize.coerceAtMost(Aquarium.MAX_FISH - a.fish.size)) { TankFish(uid++, speciesId, Random.nextInt()) }
            a.copy(fish = a.fish + add)
        }
    }

    fun removeFish(speciesId: String) = mutate { a ->
        val idx = a.fish.indexOfLast { it.speciesId == speciesId }
        if (idx < 0) a else a.copy(fish = a.fish.filterIndexed { i, _ -> i != idx })
    }

    fun addDecor(kindId: String) {
        val k = Catalog.decorById(kindId) ?: return
        mutate { a ->
            if (a.decor.size >= Aquarium.MAX_DECOR) { viewModelScope.launch { _events.emit(UiEvent.Message(R.string.tank_full)) }; return@mutate a }
            val uid = nextUid(a)
            val y = if (k.anchor == Anchor.SURFACE) 0.05f else 0.93f + Random.nextFloat() * 0.04f
            val d = PlacedDecor(uid, kindId, 0.3f + Random.nextFloat() * 0.4f, y, 1f, Random.nextBoolean(), zFor(y, k.anchor))
            _selected.value = uid
            scene.selectedDecor = uid
            a.copy(decor = (a.decor + d).sortedBy { it.z })
        }
    }

    private fun zFor(y: Float, anchor: Anchor) = if (anchor == Anchor.SURFACE) 0.5f else (0.1f + (y - 0.86f) / 0.14f * 0.9f).coerceIn(0.05f, 1f)

    fun select(uid: Long) {
        _selected.value = uid
        scene.selectedDecor = uid
    }

    /** Topmost decor under the point, or -1. */
    fun hitDecor(xWorld: Float, yWorld: Float, w: Float): Long {
        val a = _tank.value ?: return -1
        for (d in a.decor.sortedByDescending { it.z }) {
            val k = Catalog.decorById(d.kindId) ?: continue
            val r = Geometry.decorRect(k, d, w)
            val pad = 0.02f
            if (xWorld in (r[0] - r[2] / 2 - pad)..(r[0] + r[2] / 2 + pad) && yWorld in (r[1] - r[3] / 2 - pad)..(r[1] + r[3] / 2 + pad)) return d.uid
        }
        return -1
    }

    fun moveDecor(uid: Long, dxWorld: Float, dyWorld: Float, w: Float) = mutate { a ->
        a.copy(decor = a.decor.map { d ->
            if (d.uid != uid) d else {
                val k = Catalog.decorById(d.kindId)!!
                val nx = (d.x + dxWorld / w).coerceIn(0f, 1f)
                val ny = if (k.anchor == Anchor.SURFACE) d.y else (d.y + dyWorld).coerceIn(0.86f, 1.0f)
                d.copy(x = nx, y = ny, z = zFor(ny, k.anchor))
            }
        }.sortedBy { it.z })
    }

    fun scaleSelected(factor: Float) = mutate { a ->
        a.copy(decor = a.decor.map { if (it.uid == _selected.value) it.copy(scale = (it.scale * factor).coerceIn(0.4f, 2.2f)) else it })
    }

    fun flipSelected() = mutate { a -> a.copy(decor = a.decor.map { if (it.uid == _selected.value) it.copy(flip = !it.flip) else it }) }

    fun deleteSelected() {
        val uid = _selected.value
        mutate { a -> a.copy(decor = a.decor.filter { it.uid != uid }) }
        select(-1)
    }

    fun setSubstrate(id: String) = mutate { it.copy(substrateId = id) }
    fun setWater(id: String) = mutate { it.copy(waterId = id) }

    /** Saves the draft, renders a thumbnail and then (maybe) shows an interstitial at this natural break. */
    fun saveEdit(activity: Activity, thumb: Bitmap?) {
        val a = _tank.value ?: return
        select(-1)
        scene.feedingEnabled = true
        beforeEdit = null
        viewModelScope.launch {
            val path = thumb?.let { writeThumb(a.id, it) } ?: a.thumbPath
            val saved = a.copy(thumbPath = path)
            aquariums.save(saved)
            _tank.value = saved
            _events.emit(UiEvent.Message(R.string.tank_saved))
            ads.onNaturalBreak(activity) {}
        }
    }

    /** Refreshes the active tank's thumbnail from a live capture (used when opening My Tanks). */
    fun refreshThumb(bmp: Bitmap) {
        val a = _tank.value ?: return
        if (beforeEdit != null) return
        viewModelScope.launch {
            val saved = a.copy(thumbPath = writeThumb(a.id, bmp))
            aquariums.save(saved)
            if (_tank.value?.id == saved.id) _tank.value = saved
        }
    }

    private suspend fun writeThumb(id: Long, bmp: Bitmap): String = withContext(Dispatchers.IO) {
        val dir = File(app.filesDir, "thumbs").apply { mkdirs() }
        val f = File(dir, "tank_${id}_${System.currentTimeMillis()}.jpg")
        val scaled = Bitmap.createScaledBitmap(bmp, 480, (480f * bmp.height / bmp.width).toInt().coerceAtLeast(1), true)
        FileOutputStream(f).use { scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        dir.listFiles()?.filter { it.name.startsWith("tank_${id}_") && it != f }?.forEach { it.delete() }
        f.absolutePath
    }

    fun openTank(a: Aquarium) = viewModelScope.launch {
        settingsRepo.update { it.copy(activeAquariumId = a.id) }
        show(a)
    }

    fun newTank(name: String) = viewModelScope.launch {
        if (tanks.value.size >= 12) { _events.emit(UiEvent.Message(R.string.too_many_tanks)); return@launch }
        val a = Aquarium(
            name = name,
            fish = listOf(TankFish(1, "goldfish", Random.nextInt()), TankFish(2, "goldfish", Random.nextInt())),
            decor = listOf(PlacedDecor(3, "eelgrass", 0.2f, 0.95f, 1f, false, 0.6f), PlacedDecor(4, "rock_round", 0.7f, 0.97f, 1f, false, 0.75f)),
        )
        val id = aquariums.save(a)
        settingsRepo.update { it.copy(activeAquariumId = id) }
        show(a.copy(id = id))
    }

    fun duplicateTank(a: Aquarium, suffix: String) = viewModelScope.launch {
        if (tanks.value.size >= 12) { _events.emit(UiEvent.Message(R.string.too_many_tanks)); return@launch }
        aquariums.save(a.copy(id = 0, name = a.name + " " + suffix, createdAt = System.currentTimeMillis(), thumbPath = a.thumbPath))
    }

    fun renameTank(a: Aquarium, name: String) = viewModelScope.launch {
        val n = a.copy(name = name.take(30))
        aquariums.save(n)
        if (_tank.value?.id == a.id) _tank.value = n
    }

    fun deleteTank(a: Aquarium) = viewModelScope.launch {
        if (tanks.value.size <= 1) { _events.emit(UiEvent.Message(R.string.keep_one_tank)); return@launch }
        aquariums.delete(a.id)
        a.thumbPath?.let { File(it).delete() }
        if (_tank.value?.id == a.id) {
            val other = tanks.value.first { it.id != a.id }
            openTank(other)
        }
    }

    // ------------------------------------------------------------------ environment & settings

    fun updateSettings(f: (AppSettings) -> AppSettings) = viewModelScope.launch { settingsRepo.update(f) }

    fun cycleTimeOfDay() = updateSettings {
        val next = TimeOfDay.entries[(it.timeOfDay.ordinal + 1) % TimeOfDay.entries.size]
        it.copy(timeOfDay = next)
    }

    fun cycleWeather() = updateSettings {
        val next = Weather.entries[(it.weather.ordinal + 1) % Weather.entries.size]
        it.copy(weather = next)
    }

    fun setSeason(s: Season) = updateSettings { it.copy(season = s) }

    /** Dims the aquarium (sleep mode) or restores it. */
    fun setDim(d: Float) { scene.env = scene.env.copy(dim = d) }
    fun forceNight(on: Boolean) {
        scene.env = scene.env.copy(timeOfDay = if (on) TimeOfDay.NIGHT else settings.value.timeOfDay)
    }

    // ------------------------------------------------------------------ sounds

    fun toggleLayer(id: String) {
        val cur = engine.value.layers
        val vol = if (cur.containsKey(id)) 0f else 0.6f
        sound.engine.setLayer(id, vol)
        persistMix()
        if (vol > 0f && !engine.value.playing) sound.play()
    }

    fun setLayerVolume(id: String, v: Float) {
        sound.engine.setLayer(id, v.coerceAtLeast(0.02f))
        persistMix()
    }

    fun applyMix(m: SoundMix, title: String) {
        sound.engine.setMix(m.layers, title)
        persistMix()
        sound.play()
    }

    private fun persistMix() {
        val layers = engine.value.layers
        viewModelScope.launch { settingsRepo.update { it.copy(currentMix = layers) } }
    }

    fun setMaster(v: Float) {
        sound.engine.setMaster(v)
        viewModelScope.launch { settingsRepo.update { it.copy(masterVolume = v) } }
    }

    fun saveMix(name: String) = viewModelScope.launch {
        val layers = engine.value.layers
        if (layers.isEmpty()) return@launch
        mixes.save(SoundMix(name = name.take(30), layers = layers))
        _events.emit(UiEvent.Message(R.string.mix_saved))
    }

    fun deleteMix(m: SoundMix) = viewModelScope.launch { mixes.delete(m.id) }

    fun setSleepTimer(min: Int) = sound.engine.setSleepTimer(min)

    val presets = listOf(
        Triple(R.string.preset_rainy_night, mapOf("rain" to 0.7f, "thunder" to 0.35f, "piano" to 0.45f), "rain"),
        Triple(R.string.preset_ocean_dream, mapOf("ocean" to 0.75f, "ambient" to 0.5f, "bubbles" to 0.25f), "ocean"),
        Triple(R.string.preset_cozy_cabin, mapOf("fire" to 0.7f, "rain" to 0.35f, "lofi" to 0.35f), "fire"),
        Triple(R.string.preset_deep_focus, mapOf("brown" to 0.55f, "lofi" to 0.45f), "lofi"),
        Triple(R.string.preset_forest_morning, mapOf("forest" to 0.7f, "waterfall" to 0.3f, "harp" to 0.35f), "forest"),
        Triple(R.string.preset_zen_garden, mapOf("bowls" to 0.6f, "waterfall" to 0.25f, "crickets" to 0.2f), "bowls"),
        Triple(R.string.preset_aquarium, mapOf("aquarium" to 0.75f, "bubbles" to 0.3f, "piano" to 0.35f), "aquarium"),
    )

    override fun onCleared() {
        scene.onFishAte = null
        super.onCleared()
    }

    @Suppress("unused")
    private val envRef = Env()
}
