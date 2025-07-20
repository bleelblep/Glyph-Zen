package com.bleelblep.glyphzenredesign.di

import com.bleelblep.glyphzenredesign.glyph.GlyphAnimationManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface GlyphComponent {
    fun glyphAnimationManager(): GlyphAnimationManager
} 