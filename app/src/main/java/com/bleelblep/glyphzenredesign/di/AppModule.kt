package com.bleelblep.glyphzenredesign.di

import android.content.Context
import com.bleelblep.glyphzenredesign.glyph.GlyphAnimationManager
import com.bleelblep.glyphzenredesign.glyph.GlyphController
import com.bleelblep.glyphzenredesign.glyph.GlyphManager
import com.bleelblep.glyphzenredesign.ui.theme.FontState
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository
import com.bleelblep.glyphzenredesign.ui.theme.ThemeState
import com.bleelblep.glyphzenredesign.utils.AudioManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.EntryPoint
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideGlyphManager(@ApplicationContext context: Context): GlyphManager {
        return GlyphManager(context)
    }

    @Provides
    @Singleton
    fun provideGlyphController(
        @ApplicationContext context: Context,
        glyphManager: GlyphManager
    ): GlyphController {
        return GlyphController(context, glyphManager)
    }

    @Provides
    @Singleton
    fun provideGlyphAnimationManager(
        glyphManager: GlyphManager,
        audioManager: AudioManager,
        settingsRepository: SettingsRepository
    ): GlyphAnimationManager {
        return GlyphAnimationManager(glyphManager, audioManager, settingsRepository)
    }

    @Provides
    @Singleton
    fun provideSettingsRepository(
        @ApplicationContext context: Context
    ): SettingsRepository = SettingsRepository(context)

    @Provides
    @Singleton
    fun provideFontState(
        settingsRepository: SettingsRepository
    ): FontState = FontState(settingsRepository)

    @Provides
    @Singleton
    fun provideThemeState(
        settingsRepository: SettingsRepository
    ): ThemeState = ThemeState(settingsRepository)

    @Provides
    @Singleton
    fun provideAudioManager(
        @ApplicationContext context: Context
    ): AudioManager = AudioManager(context)

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SettingsRepositoryEntryPoint {
        fun getSettingsRepository(): SettingsRepository
    }
} 