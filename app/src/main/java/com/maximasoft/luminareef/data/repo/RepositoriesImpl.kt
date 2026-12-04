package com.maximasoft.luminareef.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maximasoft.luminareef.data.db.Codec
import com.maximasoft.luminareef.data.db.ReefDatabase
import com.maximasoft.luminareef.data.db.UnlockEntity
import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.model.FpsMode
import com.maximasoft.luminareef.domain.model.Season
import com.maximasoft.luminareef.domain.model.SoundMix
import com.maximasoft.luminareef.domain.model.TimeOfDay
import com.maximasoft.luminareef.domain.model.Weather
import com.maximasoft.luminareef.domain.repository.AppSettings
import com.maximasoft.luminareef.domain.repository.AquariumRepository
import com.maximasoft.luminareef.domain.repository.Entitlements
import com.maximasoft.luminareef.domain.repository.MixRepository
import com.maximasoft.luminareef.domain.repository.Progress
import com.maximasoft.luminareef.domain.repository.SettingsRepository
import com.maximasoft.luminareef.domain.repository.UnlockRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

class AquariumRepositoryImpl @Inject constructor(private val db: ReefDatabase) : AquariumRepository {
    override fun observeAll(): Flow<List<Aquarium>> = db.aquariums().observeAll().map { l -> l.map(Codec::toModel) }
    override fun observe(id: Long): Flow<Aquarium?> = db.aquariums().observe(id).map { it?.let(Codec::toModel) }
    override suspend fun get(id: Long): Aquarium? = db.aquariums().get(id)?.let(Codec::toModel)
    override suspend fun save(aquarium: Aquarium): Long =
        db.aquariums().insert(Codec.toEntity(aquarium.copy(updatedAt = System.currentTimeMillis())))
    override suspend fun delete(id: Long) = db.aquariums().delete(id)
    override suspend fun count(): Int = db.aquariums().count()
}

class UnlockRepositoryImpl @Inject constructor(private val db: ReefDatabase) : UnlockRepository {
    override fun observeUnlocked(): Flow<Set<String>> = db.unlocks().observeIds().map { it.toSet() }
    override suspend fun unlock(id: String, source: String) =
        db.unlocks().upsert(UnlockEntity(id, source, System.currentTimeMillis()))
    override suspend fun isUnlocked(id: String) = db.unlocks().has(id) > 0
}

class MixRepositoryImpl @Inject constructor(private val db: ReefDatabase) : MixRepository {
    override fun observeMixes(): Flow<List<SoundMix>> = db.mixes().observeAll().map { l -> l.map(Codec::mixToModel) }
    override suspend fun save(mix: SoundMix): Long = db.mixes().insert(Codec.mixToEntity(mix))
    override suspend fun delete(id: Long) = db.mixes().delete(id)
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reef_settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(@ApplicationContext context: Context) : SettingsRepository {

    private val store = context.dataStore

    private object K {
        val active = longPreferencesKey("active_aquarium")
        val wallpaper = longPreferencesKey("wallpaper_aquarium")
        val tod = stringPreferencesKey("time_of_day")
        val weather = stringPreferencesKey("weather")
        val season = stringPreferencesKey("season")
        val fps = stringPreferencesKey("fps")
        val nightLow = booleanPreferencesKey("night_low_fps")
        val haptics = booleanPreferencesKey("haptics")
        val tilt = booleanPreferencesKey("tilt")
        val volume = floatPreferencesKey("master_volume")
        val mix = stringPreferencesKey("current_mix")
        val focus = intPreferencesKey("focus_min")
        val brk = intPreferencesKey("break_min")
        val breath = intPreferencesKey("breath_pattern")
        val onboarded = booleanPreferencesKey("onboarded")

        val xp = intPreferencesKey("xp")
        val pearls = intPreferencesKey("pearls")
        val lastDaily = longPreferencesKey("last_daily")
        val streak = intPreferencesKey("streak")
        val focusSessions = intPreferencesKey("focus_sessions")
        val focusTotal = intPreferencesKey("focus_total")
        val breathSessions = intPreferencesKey("breath_sessions")
        val feeds = intPreferencesKey("feeds_today")
        val feedsDay = longPreferencesKey("feeds_day")

        val removeAds = booleanPreferencesKey("remove_ads")
        val premium = booleanPreferencesKey("premium")
        val adFreeUntil = longPreferencesKey("ad_free_until")
    }

    private inline fun <reified T : Enum<T>> Preferences.enumOr(key: Preferences.Key<String>, def: T): T =
        this[key]?.let { s -> runCatching { enumValueOf<T>(s) }.getOrNull() } ?: def

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            activeAquariumId = this[K.active] ?: d.activeAquariumId,
            wallpaperAquariumId = this[K.wallpaper] ?: d.wallpaperAquariumId,
            timeOfDay = enumOr(K.tod, d.timeOfDay),
            weather = enumOr(K.weather, d.weather),
            season = enumOr(K.season, d.season),
            fps = enumOr(K.fps, d.fps),
            nightLowFps = this[K.nightLow] ?: d.nightLowFps,
            haptics = this[K.haptics] ?: d.haptics,
            tiltParallax = this[K.tilt] ?: d.tiltParallax,
            masterVolume = this[K.volume] ?: d.masterVolume,
            currentMix = this[K.mix]?.let(Codec::layersFromJson) ?: d.currentMix,
            focusMinutes = this[K.focus] ?: d.focusMinutes,
            breakMinutes = this[K.brk] ?: d.breakMinutes,
            breathPattern = this[K.breath] ?: d.breathPattern,
            onboarded = this[K.onboarded] ?: d.onboarded,
        )
    }

    private fun Preferences.toProgress(): Progress {
        val d = Progress()
        return Progress(
            xp = this[K.xp] ?: d.xp,
            pearls = this[K.pearls] ?: d.pearls,
            lastDailyEpochDay = this[K.lastDaily] ?: d.lastDailyEpochDay,
            streak = this[K.streak] ?: d.streak,
            focusSessions = this[K.focusSessions] ?: d.focusSessions,
            focusMinutes = this[K.focusTotal] ?: d.focusMinutes,
            breathSessions = this[K.breathSessions] ?: d.breathSessions,
            feedsToday = this[K.feeds] ?: d.feedsToday,
            feedsDay = this[K.feedsDay] ?: d.feedsDay,
        )
    }

    private fun Preferences.toEntitlements() = Entitlements(
        removeAds = this[K.removeAds] ?: false,
        premium = this[K.premium] ?: false,
        adFreeUntil = this[K.adFreeUntil] ?: 0L,
    )

    override val settings: Flow<AppSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()
    override val progress: Flow<Progress> = store.data.map { it.toProgress() }.distinctUntilChanged()
    override val entitlements: Flow<Entitlements> = store.data.map { it.toEntitlements() }.distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { p ->
            val s = transform(p.toSettings())
            p[K.active] = s.activeAquariumId
            p[K.wallpaper] = s.wallpaperAquariumId
            p[K.tod] = s.timeOfDay.name
            p[K.weather] = s.weather.name
            p[K.season] = s.season.name
            p[K.fps] = s.fps.name
            p[K.nightLow] = s.nightLowFps
            p[K.haptics] = s.haptics
            p[K.tilt] = s.tiltParallax
            p[K.volume] = s.masterVolume
            p[K.mix] = Codec.layersToJson(s.currentMix)
            p[K.focus] = s.focusMinutes
            p[K.brk] = s.breakMinutes
            p[K.breath] = s.breathPattern
            p[K.onboarded] = s.onboarded
        }
    }

    override suspend fun updateProgress(transform: (Progress) -> Progress) {
        store.edit { p ->
            val s = transform(p.toProgress())
            p[K.xp] = s.xp
            p[K.pearls] = s.pearls
            p[K.lastDaily] = s.lastDailyEpochDay
            p[K.streak] = s.streak
            p[K.focusSessions] = s.focusSessions
            p[K.focusTotal] = s.focusMinutes
            p[K.breathSessions] = s.breathSessions
            p[K.feeds] = s.feedsToday
            p[K.feedsDay] = s.feedsDay
        }
    }

    override suspend fun updateEntitlements(transform: (Entitlements) -> Entitlements) {
        store.edit { p ->
            val e = transform(p.toEntitlements())
            p[K.removeAds] = e.removeAds
            p[K.premium] = e.premium
            p[K.adFreeUntil] = e.adFreeUntil
        }
    }
}

@Suppress("unused")
private val keepImports = listOf(TimeOfDay.AUTO, Weather.CLEAR, Season.NONE, FpsMode.SMOOTH)
