package com.bleelblep.glyphzenredesign

import android.app.Application
import com.bleelblep.glyphzenredesign.glyph.GlyphManager
import com.bleelblep.glyphzenredesign.utils.LoggingManager
import com.bleelblep.glyphzenredesign.utils.AudioManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class GlyphZenApplication : Application() {

    @Inject
    lateinit var glyphManager: GlyphManager
    
    @Inject
    lateinit var audioManager: AudioManager

    override fun onCreate() {
        super.onCreate()

        // Initialize Logging Manager
        LoggingManager.initialize(this)

        // Initialize Glyph Manager on Nothing phones
        if (glyphManager.isNothingPhone()) {
            glyphManager.initialize()
        }
    }

    override fun onTerminate() {
        super.onTerminate()

        // Clean up Glyph Manager resources
        if (glyphManager.isNothingPhone()) {
            glyphManager.cleanup()
        }
        
        // Clean up Audio Manager resources
        audioManager.stopAllAudio()
        audioManager.cleanup()
    }
} 