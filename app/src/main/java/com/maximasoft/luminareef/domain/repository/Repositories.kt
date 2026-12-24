package com.maximasoft.luminareef.domain.repository

import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.model.FpsMode
import com.maximasoft.luminareef.domain.model.Season
import com.maximasoft.luminareef.domain.model.SoundMix
import com.maximasoft.luminareef.domain.model.TimeOfDay
import com.maximasoft.luminareef.domain.model.Weather
import kotlinx.coroutines.flow.Flow

interface AquariumRepository {
    fun observeAll(): Flow<List<Aquarium>>
    fun observe(id: Long): Flow<Aquarium?>
    suspend fun get(id: Long): Aquarium?
    suspend fun save(aquarium: Aquarium): Long
    suspend fun delete(id: Long)
    suspend fun count(): Int
}

interface UnlockRepository {
    fun observeUnlocked(): Flow<Set<String>>
    suspend fun unlock(id: String, source: String)
    suspend fun isUnlocked(id: String): Boolean
}

interface MixRepository {
    fun observeMixes(): Flow<List<SoundMix>>
    suspend fun save(mix: SoundMix): Long
    suspend fun delete(id: Long)
}

data class AppSettings(
    val activeAquariumId: Long = 0,
    val wallpaperAquariumId: Long = 0,
    val timeOfDay: TimeOfDay = TimeOfDay.AUTO,
    val weather: Weather = Weather.RAYS,
    val season: Season = Season.NONE,
    val fps: FpsMode = FpsMode.BALANCED,
    val nightLowFps: Boolean = true,
    val haptics: Boolean = true,
    val tiltParallax: Boolean = true,
    val masterVolume: Float = 0.8f,
    val currentMix: Map<String, Float> = mapOf("aquarium" to 0.75f, "piano" to 0.4f),
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val breathPattern: Int = 0,
    val onboarded: Boolean = false,
)

data class Progress(
    val xp: Int = 0,
    val pearls: Int = 50,
    val lastDailyEpochDay: Long = 0,
    val streak: Int = 0,
    val focusSessions: Int = 0,
    val focusMinutes: Int = 0,
    val breathSessions: Int = 0,
    val feedsToday: Int = 0,
    val feedsDay: Long = 0,
) {
    /** Level curve: level n needs 80*n*(n+1)/2 total xp -> quick early levels, slower later. */
    val level: Int get() = levelFor(xp)
    val xpIntoLevel: Int get() = xp - xpForLevel(level)
    val xpForNext: Int get() = xpForLevel(level + 1) - xpForLevel(level)

    companion object {
        fun xpForLevel(level: Int): Int = 80 * (level - 1) * level / 2
        fun levelFor(xp: Int): Int {
            var l = 1
            while (xpForLevel(l + 1) <= xp) l++
            return l
        }
    }
}

data class Entitlements(
    val removeAds: Boolean = false,
    val premium: Boolean = false,
    val adFreeUntil: Long = 0,
) {
    fun adFree(now: Long = System.currentTimeMillis()) = removeAds || premium || now < adFreeUntil
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    val progress: Flow<Progress>
    val entitlements: Flow<Entitlements>
    suspend fun update(transform: (AppSettings) -> AppSettings)
    suspend fun updateProgress(transform: (Progress) -> Progress)
    suspend fun updateEntitlements(transform: (Entitlements) -> Entitlements)
}
