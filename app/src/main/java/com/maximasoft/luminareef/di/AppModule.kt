package com.maximasoft.luminareef.di

import android.content.Context
import androidx.room.Room
import com.maximasoft.luminareef.data.db.ReefDatabase
import com.maximasoft.luminareef.data.repo.AquariumRepositoryImpl
import com.maximasoft.luminareef.data.repo.MixRepositoryImpl
import com.maximasoft.luminareef.data.repo.SettingsRepositoryImpl
import com.maximasoft.luminareef.data.repo.UnlockRepositoryImpl
import com.maximasoft.luminareef.domain.repository.AquariumRepository
import com.maximasoft.luminareef.domain.repository.MixRepository
import com.maximasoft.luminareef.domain.repository.SettingsRepository
import com.maximasoft.luminareef.domain.repository.UnlockRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ReefDatabase =
        Room.databaseBuilder(context, ReefDatabase::class.java, "reef.db").build()

    @Provides
    @Singleton
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun aquariums(impl: AquariumRepositoryImpl): AquariumRepository
    @Binds @Singleton abstract fun unlocks(impl: UnlockRepositoryImpl): UnlockRepository
    @Binds @Singleton abstract fun mixes(impl: MixRepositoryImpl): MixRepository
    @Binds @Singleton abstract fun settings(impl: SettingsRepositoryImpl): SettingsRepository
}
