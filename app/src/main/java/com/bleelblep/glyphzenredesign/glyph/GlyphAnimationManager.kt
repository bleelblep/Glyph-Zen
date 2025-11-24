package com.bleelblep.glyphzenredesign.glyph

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancel
import javax.inject.Inject
import javax.inject.Singleton
import com.bleelblep.glyphzenredesign.utils.LoggingManager
import com.bleelblep.glyphzenredesign.utils.AudioManager
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository

/**
 * Manager class for creating and running glyph animations.
 * Includes comprehensive animations with proper phone model support.
 * 
 * FIXES IMPLEMENTED:
 * 1. Brightness staying on after animations - Fixed by adding proper turnOff() calls
 * 2. Individual channel mapping - Updated to match official Nothing Developer Kit documentation
 * 3. Animation cleanup - Added ensureCleanup() and resetGlyphs() functions
 * 4. Error handling - All animations now have proper try-catch with cleanup
 * 5. Channel constants - Using official Glyph.* constants instead of custom mappings
 * 
 * Following official Nothing Developer Kit documentation:
 * https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit
 */
@Singleton
class GlyphAnimationManager @Inject constructor(
    private val glyphManager: GlyphManager,
    private val audioManager: AudioManager,
    private val settingsRepository: SettingsRepository
) {
    private val TAG = "GlyphAnimationManager"
    
    init {
        // BASIC INITIALIZATION LOG - THIS MUST SHOW UP!
        android.util.Log.e("GLYPHZEN_INIT", "🚀🚀🚀 GlyphAnimationManager CREATED 🚀🚀🚀")
        android.util.Log.w("GLYPHZEN_INIT", "⚡⚡⚡ Class initialized successfully ⚡⚡⚡")
        Log.i(TAG, "GlyphAnimationManager initialized")
    }
    private val handler = Handler(Looper.getMainLooper())
    private var isAnimationRunning = false
    private val animationScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Settings for animation
    private var maxBrightness = 4000      // Default max brightness
    private var animationSpeed = 1.0f     // Default speed multiplier

    /**
     * Check if an animation is currently running
     */
    fun isAnimationActive(): Boolean {
        return isAnimationRunning
    }

    // Phone (1) segments
    private object Phone1 {
        const val A = 0
        const val B = 1
        const val C_START = 2 // C1-C4 are 2-5
        const val E = 6
        const val D_START = 7 // D1_1-D1_8 are 7-14
    }

    // Phone (2) segments - corrected mapping
    private val c1Segments = listOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18)
    private val aSegments = listOf(0, 1)           // A1, A2
    private val bSegments = listOf(2)              // B
    private val cOtherSegments = listOf(19, 20, 21, 22, 23) // C2-C6
    private val dSegments = listOf(25, 26, 27, 28, 29, 30, 31, 32) // D1_1 to D1_8
    private val eSegments = listOf(24)             // E1

    // Phone (2a/2a+) segments
    private object Phone2a {
        const val C_START = 0  // C1-C24 segments (0-23)
        const val B = 24       // B segment
        const val A = 25       // A segment
    }

    // Phone (3a/3a Pro) segments
    private object Phone3a {
        const val B_START = 0   // B1-B5 segments (0-4)
        const val A_START = 20  // A1-A11 segments (20-30)
    }

    /**
     * Reset all glyphs by turning them off
     * Essential for preventing brightness staying on after animations
     */
    private suspend fun resetGlyphs() {
        withContext(Dispatchers.Default) {
            try {
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@withContext
                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
            } catch (e: Exception) {
                Log.e(TAG, "Error resetting glyphs: ${e.message}")
            }
        }
    }

    /**
     * Ensure proper cleanup when animation is interrupted or completed
     */
    private suspend fun ensureCleanup() {
        try {
            isAnimationRunning = false
            glyphManager.mGM?.turnOff()
            delay(100)
            Log.d(TAG, "Animation cleanup completed")
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup: ${e.message}")
        }
    }

    /**
     * Stop any currently running animations
     */
    fun stopAnimations() {
        isAnimationRunning = false
        try {
            // Stop all audio immediately
            audioManager.stopAllAudio()
            // Stop glyph animations
            glyphManager.turnOffAll()
            Log.d(TAG, "Animations and audio stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping animations: ${e.message}")
        }
    }

    /**
     * Play completion sound if enabled in settings
     */
    private fun playCompletionSound() {
        try {
            Log.d(TAG, "=== COMPLETION SOUND DEBUG ===")
            Log.d(TAG, "Settings enabled: ${settingsRepository.getCompletionSoundEnabled()}")
            Log.d(TAG, "Audio file exists: ${audioManager.hasAudioFile()}")
            Log.d(TAG, "Audio manager ready: ${audioManager.isReady()}")
            
            // Check if completion sound is enabled in settings
            if (!settingsRepository.getCompletionSoundEnabled()) {
                Log.d(TAG, "Completion sound disabled in settings")
                return
            }
            
            // Check if audio file exists
            if (!audioManager.hasAudioFile()) {
                Log.d(TAG, "Audio file not found - completion sound will be silent")
                return
            }
            
            if (audioManager.isReady()) {
                Log.d(TAG, "Playing breathing completion sound")
                audioManager.playCompletionSound()
            } else {
                Log.w(TAG, "Audio manager not ready for completion sound")
                // Try to play anyway in case it's a timing issue
                Log.d(TAG, "Attempting to play anyway...")
                audioManager.playCompletionSound()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing completion sound: ${e.message}")
        }
    }

    /**
     * Start ambient audio for breathing sessions
     */
    private fun startAmbientAudio() {
        try {
            Log.d(TAG, "=== AMBIENT AUDIO DEBUG ===")
            Log.d(TAG, "Settings enabled: ${settingsRepository.getAmbientSoundEnabled()}")
            Log.d(TAG, "Audio manager ready: ${audioManager.isReady()}")
            Log.d(TAG, "Ambient audio file exists: ${audioManager.hasAmbientAudioFile()}")
            
            // Check if ambient sound is enabled in settings
            if (!settingsRepository.getAmbientSoundEnabled()) {
                Log.d(TAG, "Ambient sound disabled in settings")
                return
            }
            
            if (audioManager.isReady() && audioManager.hasAmbientAudioFile()) {
                Log.d(TAG, "Starting ambient audio for breathing session")
                audioManager.playAmbientAudio(0.3f) // 30% volume for ambient
            } else {
                Log.w(TAG, "Ambient audio not ready or file not found")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting ambient audio: ${e.message}")
        }
    }

    /**
     * Fade out ambient audio before cycle completion
     */
    private fun fadeOutAmbientAudio() {
        try {
            Log.d(TAG, "Fading out ambient audio before cycle completion")
            audioManager.fadeOutAmbientAudio(3000L) // 3 second fade-out for longer babbling sound
        } catch (e: Exception) {
            Log.e(TAG, "Error fading out ambient audio: ${e.message}")
        }
    }

    /**
     * Start fade out during the last cycle to ensure it completes before the end
     */
    private fun startEarlyFadeOut() {
        try {
            Log.d(TAG, "Starting early fade-out for ambient audio")
            audioManager.fadeOutAmbientAudio(4000L) // 4 second fade-out to ensure it completes
        } catch (e: Exception) {
            Log.e(TAG, "Error starting early fade-out: ${e.message}")
        }
    }

    /**
     * Stop ambient audio immediately
     */
    private fun stopAmbientAudio() {
        try {
            Log.d(TAG, "Stopping ambient audio")
            audioManager.stopAmbientAudio()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping ambient audio: ${e.message}")
        }
    }

    /**
     * Run a wave animation across the phone's glyph segments
     */
    suspend fun runWaveAnimation() {
        Log.d(TAG, "runWaveAnimation called")
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - wave animation will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting wave animation")
            resetGlyphs()

            when {
                Common.is20111() -> runPhone1WaveAnimation()
                Common.is22111() -> runPhone2WaveAnimation()
                Common.is23111() || Common.is23113() -> runPhone2aWaveAnimation()
                Common.is24111() -> runPhone3aWaveAnimation()
                else -> runDefaultWaveAnimation()
            }
        } finally {
            isAnimationRunning = false
            glyphManager.turnOffAll()
        }
    }

    private suspend fun runPhone1WaveAnimation() {
        // Optimized timing for smoother wave effect
        val stepDuration = 80L  // Reduced from 150L for smoother flow
        val fadeDelay = 20L     // Reduced from 50L for quicker transitions
        
        // Organized segments for logical wave progression
        val segments = listOf(
            Phone1.A, Phone1.B,
            Phone1.C_START, Phone1.C_START + 1, Phone1.C_START + 2, Phone1.C_START + 3,
            Phone1.E,
            Phone1.D_START, Phone1.D_START + 1, Phone1.D_START + 2, Phone1.D_START + 3,
            Phone1.D_START + 4, Phone1.D_START + 5, Phone1.D_START + 6, Phone1.D_START + 7
        )

        Log.d(TAG, "Phone 1: Starting optimized wave animation with ${segments.size} segments")

        for ((index, segment) in segments.withIndex()) {
            if (!isAnimationRunning) break

            try {
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                builder.buildChannel(segment, maxBrightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                delay(stepDuration)

                // More efficient turn off - only if not the last segment
                if (index < segments.size - 1) {
                    glyphManager.mGM?.turnOff()
                    delay(fadeDelay)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phone 1 wave step $index: ${e.message}")
                delay(stepDuration)
            }
        }
        
        // Final cleanup
        glyphManager.turnOffAll()
        Log.d(TAG, "Phone 1 wave animation completed")
    }

    private suspend fun runPhone2WaveAnimation() {
        // Optimized timing for smoother wave effect
        val segmentFadeSteps = 12 // Steps for fade in/out per segment
        val fadeStepDelay = 7L     // 7ms per step = 84ms total fade time per segment
        val segmentPauseDuration = 30L // Brief pause between segments
        
        val segments = aSegments + bSegments + c1Segments + cOtherSegments + eSegments + dSegments

        Log.d(TAG, "Phone 2: Starting optimized wave animation with ${segments.size} segments")

        for (segment in segments) {
            if (!isAnimationRunning) break

            try {
                // Smooth fade in
                for (step in 0..segmentFadeSteps) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Brief pause at full brightness
                delay(segmentPauseDuration)

                // Smooth fade out
                for (step in segmentFadeSteps downTo 0) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Ensure segment is fully off
                glyphManager.turnOffAll()
                delay(10L)
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phone 2 wave segment $segment: ${e.message}")
                delay(100L)
            }
        }
    }

    private suspend fun runPhone2aWaveAnimation() {
        // Optimized timing for smoother wave effect
        val segmentFadeSteps = 10 // Steps for fade in/out per segment
        val fadeStepDelay = 8L     // 8ms per step = 80ms total fade time per segment
        val segmentPauseDuration = 20L // Brief pause between segments
        val finalSegmentPause = 40L // Longer pause for A and B segments

        Log.d(TAG, "Phone 2a: Starting optimized wave animation")

        // Wave through C segments with smooth transitions
        for (i in 0 until 24) {
            if (!isAnimationRunning) break

            try {
                val segment = Phone2a.C_START + i
                
                // Smooth fade in
                for (step in 0..segmentFadeSteps) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Brief pause at full brightness
                delay(segmentPauseDuration)

                // Smooth fade out
                for (step in segmentFadeSteps downTo 0) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Ensure segment is fully off
                glyphManager.turnOffAll()
                delay(10L)
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phone 2a wave C segment $i: ${e.message}")
                delay(100L)
            }
        }

        // A and B segments with extended smooth transitions
        val finalSegments = listOf(Phone2a.A, Phone2a.B)
        for (segment in finalSegments) {
            if (!isAnimationRunning) break

            try {
                // Extended smooth fade in for final segments
                for (step in 0..(segmentFadeSteps * 2)) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / (segmentFadeSteps * 2)
                    val brightness = (progress * maxBrightness).toInt()
                    
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Extended pause at full brightness
                delay(finalSegmentPause)

                // Extended smooth fade out for final segments
                for (step in (segmentFadeSteps * 2) downTo 0) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / (segmentFadeSteps * 2)
                    val brightness = (progress * maxBrightness).toInt()
                    
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Ensure segment is fully off
                glyphManager.turnOffAll()
                delay(20L)
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phone 2a wave final segment $segment: ${e.message}")
                delay(100L)
            }
        }
    }

    private suspend fun runPhone3aWaveAnimation() {
        // Optimized timing for smoother wave effect
        val segmentFadeSteps = 15 // More steps for Phone 3a's fewer segments
        val fadeStepDelay = 8L     // 8ms per step = 120ms total fade time per segment
        val segmentPauseDuration = 25L // Brief pause between segments

        Log.d(TAG, "Phone 3a: Starting optimized wave animation")

        // A segments with smooth transitions
        for (i in 0 until 11) {
            if (!isAnimationRunning) break

            try {
                val segment = Phone3a.A_START + i
                
                // Smooth fade in
                for (step in 0..segmentFadeSteps) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Brief pause at full brightness
                delay(segmentPauseDuration)

                // Smooth fade out
                for (step in segmentFadeSteps downTo 0) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Ensure segment is fully off
                glyphManager.turnOffAll()
                delay(10L)
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phone 3a wave A segment $i: ${e.message}")
                delay(120L)
            }
        }

        // B segments with smooth transitions
        for (i in 0 until 5) {
            if (!isAnimationRunning) break

            try {
                val segment = Phone3a.B_START + i
                
                // Smooth fade in
                for (step in 0..segmentFadeSteps) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Brief pause at full brightness
                delay(segmentPauseDuration)

                // Smooth fade out
                for (step in segmentFadeSteps downTo 0) {
                    if (!isAnimationRunning) break
                    
                    val progress = step.toFloat() / segmentFadeSteps
                    val brightness = (progress * maxBrightness).toInt()
                    
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                    builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(fadeStepDelay)
                }

                // Ensure segment is fully off
                glyphManager.turnOffAll()
                delay(10L)
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phone 3a wave B segment $i: ${e.message}")
                delay(120L)
            }
        }
    }

    private suspend fun runDefaultWaveAnimation() {
        val stepDuration = 150L

        for (i in 0..14) {
            if (!isAnimationRunning) break

            try {
                val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                builder.buildChannel(i, maxBrightness)

                val frame = builder.build()
                glyphManager.mGM?.toggle(frame)
                delay(stepDuration)

                glyphManager.turnOffAll()
                delay(50)
            } catch (e: Exception) {
                delay(stepDuration)
            }
        }
    }

    /**
     * Run optimized pulse animation with device-specific timing
     * Enhanced with easing curves for natural motion across all devices
     */
    private suspend fun runPulseAnimation(repeat: Int) {
        Log.d(TAG, "Running optimized pulse animation with easing curves")
        
        try {
            // Device-specific pulse configuration for optimal smoothness
            val pulseConfig = when {
                Common.is22111() -> {
                    // NP2 has 20+ segments, needs more steps and faster timing
                    PulseConfig(steps = 80, stepDelay = 25L) // Ultra-smooth for NP2
                }
                Common.is20111() -> {
                    // NP1 has 11 segments, balanced configuration
                    PulseConfig(steps = 60, stepDelay = 33L) // Balanced for NP1
                }
                else -> {
                    // NP2a/2a+, NP3a/3a Pro - moderate configuration
                    PulseConfig(steps = 60, stepDelay = 33L) // Standard smooth pulse
                }
            }
            
            repeat(repeat) { cycle ->
                if (!isAnimationRunning) return@repeat
                
                Log.d(TAG, "Pulse cycle ${cycle + 1}/$repeat with ${pulseConfig.steps} steps @ ${pulseConfig.stepDelay}ms")

                // FADE UP - Enhanced smooth fade in using easing curves
                for (step in 0..pulseConfig.steps) {
                if (!isAnimationRunning) break

                    val progress = step.toFloat() / pulseConfig.steps
                    val easedProgress = easeInOutQuad(progress) // Natural acceleration/deceleration
                    val brightness = (easedProgress * maxBrightness).toInt()

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // Apply to all segments based on device type
                        when {
                            Common.is20111() -> {
                                // NP1 - C1 segments
                                for (segment in c1Segments) {
                                    builder.buildChannel(segment, brightness)
                                }
                            }
                            Common.is22111() -> {
                                // NP2 - All segments for comprehensive pulse
                                for (segment in c1Segments) builder.buildChannel(segment, brightness)
                                for (segment in aSegments) builder.buildChannel(segment, brightness)
                                for (segment in bSegments) builder.buildChannel(segment, brightness)
                                for (segment in cOtherSegments) builder.buildChannel(segment, brightness)
                                for (segment in dSegments) builder.buildChannel(segment, brightness)
                                for (segment in eSegments) builder.buildChannel(segment, brightness)
                            }
                            else -> {
                                // NP2a/2a+, NP3a/3a Pro - All available segments
                                for (segment in aSegments) builder.buildChannel(segment, brightness)
                                for (segment in bSegments) builder.buildChannel(segment, brightness)
                                for (segment in c1Segments) builder.buildChannel(segment, brightness)
                                for (segment in cOtherSegments) builder.buildChannel(segment, brightness)
                                for (segment in dSegments) builder.buildChannel(segment, brightness)
                                for (segment in eSegments) builder.buildChannel(segment, brightness)
                            }
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(pulseConfig.stepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in pulse fade up step $step: ${e.message}")
                        delay(pulseConfig.stepDelay)
                    }
                }

                // FADE DOWN - Enhanced smooth fade out using easing curves
                for (step in pulseConfig.steps downTo 0) {
                    if (!isAnimationRunning) break

                    val progress = step.toFloat() / pulseConfig.steps
                    val easedProgress = easeInOutQuad(progress) // Natural acceleration/deceleration
                    val brightness = (easedProgress * maxBrightness).toInt()

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // Apply to all segments based on device type
                        when {
                            Common.is20111() -> {
                                // NP1 - C1 segments
                                for (segment in c1Segments) {
                                    builder.buildChannel(segment, brightness)
                                }
                            }
                            Common.is22111() -> {
                                // NP2 - All segments for comprehensive pulse
                                for (segment in c1Segments) builder.buildChannel(segment, brightness)
                                for (segment in aSegments) builder.buildChannel(segment, brightness)
                                for (segment in bSegments) builder.buildChannel(segment, brightness)
                                for (segment in cOtherSegments) builder.buildChannel(segment, brightness)
                                for (segment in dSegments) builder.buildChannel(segment, brightness)
                                for (segment in eSegments) builder.buildChannel(segment, brightness)
                            }
                            else -> {
                                // NP2a/2a+, NP3a/3a Pro - All available segments
                                for (segment in aSegments) builder.buildChannel(segment, brightness)
                                for (segment in bSegments) builder.buildChannel(segment, brightness)
                                for (segment in c1Segments) builder.buildChannel(segment, brightness)
                                for (segment in cOtherSegments) builder.buildChannel(segment, brightness)
                                for (segment in dSegments) builder.buildChannel(segment, brightness)
                                for (segment in eSegments) builder.buildChannel(segment, brightness)
                            }
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(pulseConfig.stepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in pulse fade down step $step: ${e.message}")
                        delay(pulseConfig.stepDelay)
                    }
                }

                // Brief pause between pulses (device-optimized)
                if (cycle < repeat - 1) {
                    delay(200L) // 200ms pause between pulses
                }
            }

                    } catch (e: Exception) {
            Log.e(TAG, "Error in pulse animation: ${e.message}")
        } finally {
            glyphManager.turnOffAll()
            Log.d(TAG, "Pulse animation completed with device-optimized timing")
        }
    }

    /**
     * Configuration class for device-specific pulse timing
     */
    private data class PulseConfig(
        val steps: Int,      // Number of brightness steps for smooth transition
        val stepDelay: Long  // Delay between steps in milliseconds
    )

    /**
     * Run pulse effect (fade in/out) using device-optimized smooth transitions
     * @param cycles number of pulse cycles to run
     */
    suspend fun runPulseEffect(cycles: Int) {
        // BASIC PULSE TEST LOG
        android.util.Log.e("GLYPHZEN_PULSE", "💓💓💓 PULSE EFFECT STARTED - CYCLES: $cycles 💓💓💓")
        
        Log.d(TAG, "runPulseEffect called with cycles: $cycles")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - pulse effect will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting device-optimized pulse effect")
            resetGlyphs()
            runPulseAnimation(cycles)
        } catch (e: Exception) {
            Log.e(TAG, "Error in pulse effect: ${e.message}")
        } finally {
            isAnimationRunning = false
            Log.d(TAG, "Pulse effect completed")
        }
    }

    /**
     * Ease-in-out quadratic function for natural motion
     */
    private fun easeInOutQuad(t: Float): Float {
        return if (t < 0.5f) {
            2f * t * t
        } else {
            1f - 2f * (1f - t) * (1f - t)
        }
    }

    /**
     * Run breathing animation using D1 sequence for NP1, C1 sequence for NP2
     * @param is478Pattern true for 4-7-8 breathing, false for box breathing
     * @param cycles number of breathing cycles to run
     */
    suspend fun runBreathingAnimation(is478Pattern: Boolean, cycles: Int) {
        // ABSOLUTE BASIC TEST LOGS - THESE MUST SHOW UP!
        android.util.Log.e("GLYPHZEN_TEST", "❌❌❌ BREATHING ANIMATION STARTED ❌❌❌")
        android.util.Log.w("GLYPHZEN_TEST", "⚠️⚠️⚠️ Pattern: $is478Pattern, Cycles: $cycles ⚠️⚠️⚠️")
        android.util.Log.i("GLYPHZEN_TEST", "ℹ️ℹ️ℹ️ Using basic Android Log directly ℹ️ℹ️ℹ️")
        
        Log.d(TAG, "runBreathingAnimation called - is478Pattern: $is478Pattern, cycles: $cycles")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - breathing animation will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting breathing animation")
            resetGlyphs()

            // Start ambient audio for breathing session
            startAmbientAudio()

            when {
                Common.is20111() -> runPhone1D1BreathingAnimation(is478Pattern, cycles)
                Common.is22111() -> runPhone2C1BreathingAnimation(is478Pattern, cycles)
                Common.is23111() || Common.is23113() -> runPhone2aBreathingAnimation(is478Pattern, cycles)
                Common.is24111() -> runPhone3aBreathingAnimation(is478Pattern, cycles)
                else -> {
                    Log.d(TAG, "Breathing animation not supported on this device model")
                }
            }

        } finally {
            // Stop all audio when animation ends (either completed or cancelled)
            audioManager.stopAllAudio()
            ensureCleanup()
        }
    }

    /**
     * Phone 1 D1-based breathing animation using optimized smooth transitions
     * @param is478Pattern true for 4-7-8 breathing, false for box breathing
     * @param cycles number of breathing cycles to run
     */
    private suspend fun runPhone1D1BreathingAnimation(is478Pattern: Boolean, cycles: Int) {
        Log.d(TAG, "Running Phone 1 D1 breathing animation using optimized toggle() method")
        
        // D1 segments for Phone 1 (channels 7-14)
        val d1Segments = listOf(7, 8, 9, 10, 11, 12, 13, 14) // D1_1 to D1_8
        val supportingSegments = listOf(0, 1, 2, 3, 4, 5, 6) // A, B, C1-C4, E

        // Breathing timing configuration
        val inhaleDuration = 4000L // 4 seconds inhale
        val holdDuration = if (is478Pattern) 7000L else 4000L // 7 seconds for 4-7-8, 4 seconds for box
        val exhaleDuration = if (is478Pattern) 8000L else 4000L // 8 seconds for 4-7-8, 4 seconds for box
        val secondHoldDuration = if (is478Pattern) 0L else 4000L // 0 for 4-7-8, 4 seconds for box

        // Timing diagnostics setup
        val patternName = if (is478Pattern) "4-7-8" else "Box"
        val totalCycleDuration = inhaleDuration + holdDuration + exhaleDuration + secondHoldDuration
        val transitionDuration = 1000L // 1 second between cycles
        val totalTransitions = maxOf(0, cycles - 1) // No transition after last cycle
        val totalAnimationDuration = (totalCycleDuration * cycles) + (totalTransitions * transitionDuration)
        val animationStartTime = System.currentTimeMillis()
        
        Log.i(TAG, "🫁 NP1 TIMING DIAGNOSTICS - Pattern: $patternName")
        Log.i(TAG, "📊 Inhale: ${inhaleDuration}ms | Hold: ${holdDuration}ms | Exhale: ${exhaleDuration}ms | 2nd Hold: ${secondHoldDuration}ms")
        Log.i(TAG, "⏱️ Total cycle duration: ${totalCycleDuration}ms (${totalCycleDuration/1000f}s)")
        Log.i(TAG, "🔄 Cycles: $cycles | Transitions: $totalTransitions × ${transitionDuration}ms")
        Log.i(TAG, "🔄 Total animation duration: ${totalAnimationDuration}ms (${totalAnimationDuration/1000f}s)")
        Log.i(TAG, "🎯 Frame rate: 50ms (20fps) with DRIFT COMPENSATION | Animation started at: ${animationStartTime}")
        Log.i(TAG, "⚡ DRIFT COMPENSATION ACTIVE - Timing should be much more accurate!")
        
        // Test logcat visibility
        Log.e(TAG, "❌ ERROR TEST - If you see this, logcat is working!")
        Log.w(TAG, "⚠️ WARNING TEST - Check your log level filter!")
        Log.i(TAG, "ℹ️ INFO TEST - This is the level used for timing!")
        Log.d(TAG, "🐛 DEBUG TEST - Lower priority than timing logs")

        try {
            // Define minimum breathing brightness once for consistency
            val minBreathingBrightness = (maxBrightness * 0.15f).toInt() // 15% minimum brightness - never go completely dark

        for (cycle in 0 until cycles) {
            if (!isAnimationRunning) break

                val cycleStartTime = System.currentTimeMillis()
                val elapsedSinceStart = cycleStartTime - animationStartTime
                Log.i(TAG, "🔄 D1 Cycle ${cycle + 1}/$cycles - Pattern: $patternName | Elapsed: ${elapsedSinceStart}ms")

                // PHASE 1: INHALE - Precise 4-second timing with drift compensation
                val frameRate = 50L // 50ms per frame = 20fps for smooth animation
                val inhaleSteps = (inhaleDuration / frameRate).toInt() // Exact steps for precise timing
                
                val inhaleStartTime = System.currentTimeMillis()
                Log.i(TAG, "🔵 INHALE START - Steps: $inhaleSteps | Expected duration: ${inhaleDuration}ms | Step delay: ${frameRate}ms")

                                for (step in 0..inhaleSteps) {
                    if (!isAnimationRunning) break

                    val progress = step.toFloat() / inhaleSteps
                    val easedProgress = easeInOutQuad(progress)
                    
                    // For subsequent cycles, start from minimum brightness to avoid blink
                    val brightness = if (cycle == 0) {
                        // First cycle: start from 0 as normal
                        (easedProgress * maxBrightness).toInt()
                    } else {
                        // Subsequent cycles: blend from minimum to max to eliminate blink
                        val brightnessRange = maxBrightness - minBreathingBrightness
                        minBreathingBrightness + (easedProgress * brightnessRange).toInt()
                    }

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments breathe together with smooth progression
                        d1Segments.forEach { segment ->
                            builder.buildChannel(segment, brightness)
                        }
                        supportingSegments.forEach { segment ->
                            builder.buildChannel(segment, brightness)
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        
                        // DRIFT COMPENSATION: Calculate how long this step should take
                        val targetTime = inhaleStartTime + (step + 1) * frameRate
                        val currentTime = System.currentTimeMillis()
                        val compensatedDelay = maxOf(0L, targetTime - currentTime)
                        
                        // Log compensation every 20 steps to monitor drift correction
                        if (step % 20 == 0 && step > 0) {
                            val currentDrift = currentTime - targetTime + compensatedDelay
                            Log.d(TAG, "🔧 INHALE Step $step: Drift: ${currentDrift}ms | Compensated delay: ${compensatedDelay}ms")
                        }
                        
                        delay(compensatedDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in inhale step $step: ${e.message}")
                        delay(frameRate)
                    }
                }

                val inhaleEndTime = System.currentTimeMillis()
                val actualInhaleDuration = inhaleEndTime - inhaleStartTime
                val inhaleDrift = actualInhaleDuration - inhaleDuration
                Log.i(TAG, "🔵 INHALE END - Expected: ${inhaleDuration}ms | Actual: ${actualInhaleDuration}ms | Drift: ${inhaleDrift}ms")

                                // PHASE 2: HOLD - Maintain full brightness with drift compensation
                val holdStartTime = System.currentTimeMillis()
                val holdSteps = (holdDuration / frameRate).toInt() // Exact steps for precise timing
                Log.i(TAG, "🟡 HOLD START - Steps: $holdSteps | Expected duration: ${holdDuration}ms | Step delay: ${frameRate}ms")

                repeat(holdSteps) { step ->
                    if (!isAnimationRunning) return@repeat

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                        // Maintain all segments at full brightness
                        d1Segments.forEach { segment ->
                            builder.buildChannel(segment, maxBrightness)
                        }
                        supportingSegments.forEach { segment ->
                            builder.buildChannel(segment, maxBrightness)
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        
                        // DRIFT COMPENSATION: Calculate how long this step should take
                        val targetTime = holdStartTime + (step + 1) * frameRate
                        val currentTime = System.currentTimeMillis()
                        val compensatedDelay = maxOf(0L, targetTime - currentTime)
                        
                        delay(compensatedDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in hold phase: ${e.message}")
                        delay(frameRate)
                    }
                }

                val holdEndTime = System.currentTimeMillis()
                val actualHoldDuration = holdEndTime - holdStartTime
                val holdDrift = actualHoldDuration - holdDuration
                Log.i(TAG, "🟡 HOLD END - Expected: ${holdDuration}ms | Actual: ${actualHoldDuration}ms | Drift: ${holdDrift}ms")

                                // PHASE 3: EXHALE - Precise timing with drift compensation
                val exhaleStartTime = System.currentTimeMillis()
                val exhaleSteps = (exhaleDuration / frameRate).toInt() // Exact steps for precise timing
                Log.i(TAG, "🔴 EXHALE START - Steps: $exhaleSteps | Expected duration: ${exhaleDuration}ms | Step delay: ${frameRate}ms")

                // Start early fade-out during the last cycle's exhale phase
                if (cycle == cycles - 1) {
                    // Start fade-out halfway through the last exhale to ensure it completes
                    val fadeOutStartStep = exhaleSteps / 2
                    Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
                }

                for ((index, step) in (exhaleSteps downTo 1).withIndex()) { // Stop at 1 instead of 0 to maintain minimum brightness
                    if (!isAnimationRunning) break

                    // Start fade-out during the last cycle's exhale phase
                    if (cycle == cycles - 1 && step == exhaleSteps / 2) {
                        Log.d(TAG, "Starting early fade-out during last exhale phase")
                        startEarlyFadeOut()
                    }

                    val progress = step.toFloat() / exhaleSteps
                    val easedProgress = easeInOutQuad(progress)
                    // Ensure brightness never goes below minimum breathing level
                    val brightness = maxOf(minBreathingBrightness, (easedProgress * maxBrightness).toInt())

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments fade out together but maintain minimum brightness
                        d1Segments.forEach { segment ->
                            builder.buildChannel(segment, brightness)
                        }
                        supportingSegments.forEach { segment ->
                            builder.buildChannel(segment, brightness)
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        
                        // DRIFT COMPENSATION: Calculate how long this step should take
                        val targetTime = exhaleStartTime + (index + 1) * frameRate
                        val currentTime = System.currentTimeMillis()
                        val compensatedDelay = maxOf(0L, targetTime - currentTime)
                        
                        delay(compensatedDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in exhale step $step: ${e.message}")
                        delay(frameRate)
                    }
                }

                val exhaleEndTime = System.currentTimeMillis()
                val actualExhaleDuration = exhaleEndTime - exhaleStartTime
                val exhaleDrift = actualExhaleDuration - exhaleDuration
                Log.i(TAG, "🔴 EXHALE END - Expected: ${exhaleDuration}ms | Actual: ${actualExhaleDuration}ms | Drift: ${exhaleDrift}ms")

            // PHASE 4: SECOND HOLD (Box breathing only)
            if (!is478Pattern && secondHoldDuration > 0) {
                                        val secondHoldStartTime = System.currentTimeMillis()
                    val secondHoldSteps = (secondHoldDuration / frameRate).toInt() // Exact steps for precise timing
                    Log.i(TAG, "🟣 SECOND HOLD START - Steps: $secondHoldSteps | Expected duration: ${secondHoldDuration}ms | Step delay: ${frameRate}ms")
                    
                    repeat(secondHoldSteps) { step ->
                        if (!isAnimationRunning) return@repeat
                        
                        try {
                            // Maintain steady minimum breathing brightness during second hold
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                            
                            d1Segments.forEach { segment ->
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            supportingSegments.forEach { segment ->
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            
                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            
                            // DRIFT COMPENSATION: Calculate how long this step should take
                            val targetTime = secondHoldStartTime + (step + 1) * frameRate
                            val currentTime = System.currentTimeMillis()
                            val compensatedDelay = maxOf(0L, targetTime - currentTime)
                            
                            delay(compensatedDelay)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in second hold phase: ${e.message}")
                            delay(frameRate)
                        }
                    }
                    
                    val secondHoldEndTime = System.currentTimeMillis()
                    val actualSecondHoldDuration = secondHoldEndTime - secondHoldStartTime
                    val secondHoldDrift = actualSecondHoldDuration - secondHoldDuration
                    Log.i(TAG, "🟣 SECOND HOLD END - Expected: ${secondHoldDuration}ms | Actual: ${actualSecondHoldDuration}ms | Drift: ${secondHoldDrift}ms")
                }

                // Cycle completion timing
                val cycleEndTime = System.currentTimeMillis()
                val actualCycleDuration = cycleEndTime - cycleStartTime
                val cycleDrift = actualCycleDuration - totalCycleDuration
                Log.i(TAG, "✅ CYCLE ${cycle + 1} COMPLETE - Expected: ${totalCycleDuration}ms | Actual: ${actualCycleDuration}ms | Drift: ${cycleDrift}ms")

                // Smooth transition between cycles - maintain minimum brightness instead of pause
                if (cycle < cycles - 1) {
                    Log.d(TAG, "Transition to next breathing cycle - maintaining minimum glow")
                                        // Brief smooth transition maintaining minimum brightness (1 second) with drift compensation
                    val transitionDuration = 1000L
                    val transitionSteps = (transitionDuration / frameRate).toInt()
                    val transitionStartTime = System.currentTimeMillis()
                    
                    repeat(transitionSteps) { step ->
                        if (!isAnimationRunning) return@repeat
                        
                        try {
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                            
                            d1Segments.forEach { segment ->
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            supportingSegments.forEach { segment ->
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            
                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            
                            // DRIFT COMPENSATION: Calculate how long this step should take
                            val targetTime = transitionStartTime + (step + 1) * frameRate
                            val currentTime = System.currentTimeMillis()
                            val compensatedDelay = maxOf(0L, targetTime - currentTime)
                            
                            delay(compensatedDelay)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in cycle transition: ${e.message}")
                            delay(frameRate)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in Phone 1 breathing animation: ${e.message}")
        } finally {
            val animationEndTime = System.currentTimeMillis()
            val totalActualDuration = animationEndTime - animationStartTime
            val totalDrift = totalActualDuration - totalAnimationDuration
            
            Log.i(TAG, "🏁 NP1 ANIMATION COMPLETE")
            Log.i(TAG, "📈 Expected total: ${totalAnimationDuration}ms (${totalAnimationDuration/1000f}s)")
            Log.i(TAG, "📈 Actual total: ${totalActualDuration}ms (${totalActualDuration/1000f}s)")
            Log.i(TAG, "📈 Total drift: ${totalDrift}ms (${totalDrift/1000f}s)")
            Log.i(TAG, "📈 Drift per cycle: ${totalDrift/cycles}ms")
            
            // Play completion sound after animation finishes
            delay(100) // Small delay to ensure audio system is ready
            playCompletionSound()
            
        glyphManager.turnOffAll()
            Log.d(TAG, "Phone 1 breathing animation completed")
        }
    }

    /**
     * Phone 2 C1-based breathing animation using optimized smooth transitions
     * Uses C1 segments (channels 3-18) for inhale/exhale
     */
    private suspend fun runPhone2C1BreathingAnimation(is478Pattern: Boolean, cycles: Int) {
        Log.d(TAG, "Running Phone 2 C1 breathing animation using optimized toggle() method")
        
        // Timing diagnostics setup
        val animationStartTime = System.currentTimeMillis()
        val patternName = if (is478Pattern) "4-7-8" else "Box"
        Log.i(TAG, "🫁 NP2 TIMING DIAGNOSTICS - Pattern: $patternName | Started at: ${animationStartTime}")
        
        // Breathing timing configuration
        val inhaleDuration = 4000L // 4 seconds inhale
        val holdDuration = if (is478Pattern) 7000L else 4000L // 7 seconds for 4-7-8, 4 seconds for box
        val exhaleDuration = if (is478Pattern) 8000L else 4000L // 8 seconds for 4-7-8, 4 seconds for box
        val secondHoldDuration = if (is478Pattern) 0L else 4000L // 0 for 4-7-8, 4 seconds for box

        try {
            // Define minimum breathing brightness once for consistency
            val minBreathingBrightness = (maxBrightness * 0.15f).toInt() // 15% minimum brightness - never go completely dark

        for (cycle in 0 until cycles) {
            if (!isAnimationRunning) break

                Log.d(TAG, "C1 breathing cycle ${cycle + 1}/$cycles - Pattern: ${if (is478Pattern) "4-7-8" else "Box"}")

                // PHASE 1: INHALE - Precise 4-second timing
                val frameRate = 50L // 50ms per frame = 20fps for smooth animation
                val inhaleSteps = (inhaleDuration / frameRate).toInt() // Exact steps for precise timing
                val inhaleStepDelay = frameRate // Fixed 50ms delay

                for (step in 0..inhaleSteps) {
                if (!isAnimationRunning) break

                    val progress = step.toFloat() / inhaleSteps
                    val easedProgress = easeInOutQuad(progress)
                    
                    // For subsequent cycles, start from minimum brightness to avoid blink
                    val brightness = if (cycle == 0) {
                        // First cycle: start from 0 as normal
                        (easedProgress * maxBrightness).toInt()
                    } else {
                        // Subsequent cycles: blend from minimum to max to eliminate blink
                        val brightnessRange = maxBrightness - minBreathingBrightness
                        minBreathingBrightness + (easedProgress * brightnessRange).toInt()
                    }

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments breathe together with smooth progression
                        for (segment in c1Segments) {
                            builder.buildChannel(segment, brightness)
                        }
                    for (segment in aSegments) builder.buildChannel(segment, brightness)
                    for (segment in bSegments) builder.buildChannel(segment, brightness)
                    for (segment in cOtherSegments) builder.buildChannel(segment, brightness)
                    for (segment in dSegments) builder.buildChannel(segment, brightness)
                    for (segment in eSegments) builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                        delay(inhaleStepDelay)
                } catch (e: Exception) {
                        Log.e(TAG, "Error in inhale step $step: ${e.message}")
                        delay(inhaleStepDelay)
                }
            }

                // PHASE 2: HOLD - Maintain full brightness with precise timing
            Log.d(TAG, "C1 breathing: hold phase")
                val holdSteps = (holdDuration / frameRate).toInt() // Exact steps for precise timing
                val holdStepDelay = frameRate // Fixed 50ms delay

            repeat(holdSteps) {
                if (!isAnimationRunning) return@repeat

                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                        // Maintain all segments at full brightness
                    for (segment in c1Segments) {
                        builder.buildChannel(segment, maxBrightness)
                    }
                    for (segment in aSegments) builder.buildChannel(segment, maxBrightness)
                    for (segment in bSegments) builder.buildChannel(segment, maxBrightness)
                    for (segment in cOtherSegments) builder.buildChannel(segment, maxBrightness)
                    for (segment in dSegments) builder.buildChannel(segment, maxBrightness)
                    for (segment in eSegments) builder.buildChannel(segment, maxBrightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                        delay(holdStepDelay)
                } catch (e: Exception) {
                        Log.e(TAG, "Error in hold phase: ${e.message}")
                        delay(holdStepDelay)
                }
            }

                // PHASE 3: EXHALE - Precise timing based on pattern duration
            Log.d(TAG, "C1 breathing: exhale phase")
                val exhaleSteps = (exhaleDuration / frameRate).toInt() // Exact steps for precise timing
                val exhaleStepDelay = frameRate // Fixed 50ms delay

                // Start early fade-out during the last cycle's exhale phase
                if (cycle == cycles - 1) {
                    val fadeOutStartStep = exhaleSteps / 2
                    Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
                }

                for (step in exhaleSteps downTo 1) { // Stop at 1 instead of 0 to maintain minimum brightness
                if (!isAnimationRunning) break

                    // Start fade-out during the last cycle's exhale phase
                    if (cycle == cycles - 1 && step == exhaleSteps / 2) {
                        Log.d(TAG, "Starting early fade-out during last exhale phase")
                        startEarlyFadeOut()
                    }

                    val progress = step.toFloat() / exhaleSteps
                    val easedProgress = easeInOutQuad(progress)
                    // Ensure brightness never goes below minimum breathing level
                    val brightness = maxOf(minBreathingBrightness, (easedProgress * maxBrightness).toInt())

                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments fade out together but maintain minimum brightness
                        for (segment in c1Segments) {
                            builder.buildChannel(segment, brightness)
                        }
                    for (segment in aSegments) builder.buildChannel(segment, brightness)
                    for (segment in bSegments) builder.buildChannel(segment, brightness)
                    for (segment in cOtherSegments) builder.buildChannel(segment, brightness)
                    for (segment in dSegments) builder.buildChannel(segment, brightness)
                    for (segment in eSegments) builder.buildChannel(segment, brightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                        delay(exhaleStepDelay)
                } catch (e: Exception) {
                        Log.e(TAG, "Error in exhale step $step: ${e.message}")
                        delay(exhaleStepDelay)
                }
            }

            // PHASE 4: SECOND HOLD (Box breathing only)
            if (!is478Pattern && secondHoldDuration > 0) {
                    Log.d(TAG, "C1 breathing: second hold phase (Box breathing)")
                    
                    val secondHoldSteps = (secondHoldDuration / frameRate).toInt() // Exact steps for precise timing
                    val secondHoldStepDelay = frameRate // Fixed 50ms delay
                
                repeat(secondHoldSteps) {
                    if (!isAnimationRunning) return@repeat
                    
                    try {
                            // Maintain steady minimum breathing brightness during second hold
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                        
                            for (segment in c1Segments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            for (segment in aSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in bSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in cOtherSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in dSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in eSegments) builder.buildChannel(segment, minBreathingBrightness)
                            
                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            delay(secondHoldStepDelay)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in second hold phase: ${e.message}")
                            delay(secondHoldStepDelay)
                        }
                    }
                }

                // Smooth transition between cycles - maintain minimum brightness instead of pause
                if (cycle < cycles - 1) {
                    Log.d(TAG, "Transition to next breathing cycle - maintaining minimum glow")
                    // Brief smooth transition maintaining minimum brightness (1 second)
                    val transitionSteps = (1000L / frameRate).toInt() // 1 second transition
                    repeat(transitionSteps) { 
                        if (!isAnimationRunning) return@repeat
                        
                        try {
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                            
                            for (segment in c1Segments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            for (segment in aSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in bSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in cOtherSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in dSegments) builder.buildChannel(segment, minBreathingBrightness)
                            for (segment in eSegments) builder.buildChannel(segment, minBreathingBrightness)
                        
                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                            delay(frameRate) // Fixed 50ms delay
                    } catch (e: Exception) {
                            Log.e(TAG, "Error in cycle transition: ${e.message}")
                            delay(100)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in Phone 2 breathing animation: ${e.message}")
        } finally {
            val animationEndTime = System.currentTimeMillis()
            val totalActualDuration = animationEndTime - animationStartTime
            Log.i(TAG, "🏁 NP2 ANIMATION COMPLETE - Duration: ${totalActualDuration}ms (${totalActualDuration/1000f}s)")
            
            // Play completion sound after animation finishes
            delay(100) // Small delay to ensure audio system is ready
            playCompletionSound()
            
        glyphManager.turnOffAll()
            Log.d(TAG, "Phone 2 breathing animation completed")
        }
    }

    /**
     * Run a notification effect (quick flash pattern)
     */
    suspend fun runNotificationEffect() {
        Log.d(TAG, "runNotificationEffect called")
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - notification effect will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting notification effect")
            resetGlyphs()

            // Quick double flash
            repeat(2) {
                if (!isAnimationRunning) return@repeat

                // Flash all segments
                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return

                    when {
                        Common.is22111() -> {
                            for (segment in aSegments) builder.buildChannel(segment, maxBrightness)
                            for (segment in bSegments) builder.buildChannel(segment, maxBrightness)
                            for (segment in c1Segments) builder.buildChannel(segment, maxBrightness)
                            for (segment in cOtherSegments) builder.buildChannel(segment, maxBrightness)
                            for (segment in dSegments) builder.buildChannel(segment, maxBrightness)
                            for (segment in eSegments) builder.buildChannel(segment, maxBrightness)
                        }
                        Common.is20111() -> {
                            builder.buildChannel(Phone1.A, maxBrightness)
                            builder.buildChannel(Phone1.B, maxBrightness)
                            for (i in 0..3) builder.buildChannel(Phone1.C_START + i, maxBrightness)
                            builder.buildChannel(Phone1.E, maxBrightness)
                            for (i in 0..7) builder.buildChannel(Phone1.D_START + i, maxBrightness)
                        }
                        Common.is23111() || Common.is23113() -> {
                            for (i in 0 until 24) builder.buildChannel(Phone2a.C_START + i, maxBrightness)
                            builder.buildChannel(Phone2a.A, maxBrightness)
                            builder.buildChannel(Phone2a.B, maxBrightness)
                        }
                        Common.is24111() -> {
                            for (i in 0 until 11) builder.buildChannel(Phone3a.A_START + i, maxBrightness)
                            for (i in 0 until 5) builder.buildChannel(Phone3a.B_START + i, maxBrightness)
                        }
                    }

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(100)

                    glyphManager.turnOffAll()
                    delay(100)
                } catch (e: Exception) {
                    delay(200)
                }
            }
        } finally {
            isAnimationRunning = false
            glyphManager.turnOffAll()
        }
    }

    /**
     * Test individual Glyph channel
     * @param channelIndex The channel index (1-11 for UI, internally mapped to appropriate ranges)
     * @param bypassServiceCheck Whether to bypass service state check for direct testing
     */
    suspend fun testGlyphChannel(channelIndex: Int, bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testGlyphChannel called with index: $channelIndex")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - channel test will not run")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        // Map UI channel index (1-11) to actual hardware channels
        val actualChannels = mapChannelIndexToHardwareChannels(channelIndex)
        if (actualChannels.isEmpty()) {
            Log.w(TAG, "No channels mapped for index $channelIndex")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Testing channel $channelIndex (hardware channels: $actualChannels)")
            
            // Ensure all glyphs are off before starting
            glyphManager.mGM?.turnOff()
            delay(200)

            // Flash the specific channel(s) 3 times
            repeat(3) {
                if (!isAnimationRunning) return@repeat

                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return

                    // Light up the mapped channels
                    for (channel in actualChannels) {
                        builder.buildChannel(channel, maxBrightness)
                    }

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(300)

                    // Explicitly turn off after each flash
                    glyphManager.mGM?.turnOff()
                    delay(200)
                } catch (e: Exception) {
                    Log.e(TAG, "Error testing channel $channelIndex: ${e.message}")
                    // Ensure cleanup on error
                    glyphManager.mGM?.turnOff()
                    delay(500)
                }
            }
        } finally {
            isAnimationRunning = false
            // Final cleanup - ensure all glyphs are definitely off
            glyphManager.mGM?.turnOff()
            delay(100)
            Log.d(TAG, "Channel $channelIndex test completed with cleanup")
        }
    }

    /**
     * Map UI channel index to actual hardware channel numbers based on phone model
     * Following official Nothing Developer Kit documentation mapping
     * Using logical zones rather than individual channels for better UX
     * @param channelIndex UI channel index (1-8 for logical zones)
     * @return List of hardware channel numbers
     */
    private fun mapChannelIndexToHardwareChannels(channelIndex: Int): List<Int> {
        return when {
            Common.is22111() -> { // Nothing Phone 2 - Logical zones
                when (channelIndex) {
                    1 -> listOf(0, 1) // Camera Zone (A1 + A2)
                    2 -> listOf(2) // Top Strip (B1)
                    3 -> listOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18) // C1 Ring (all C1 segments)
                    4 -> listOf(19, 20, 21, 22, 23) // Other C segments (C2-C6)
                    5 -> listOf(24) // E1 segment
                    6 -> listOf(25, 26, 27, 28, 29, 30, 31, 32) // Bottom Ring (all D1 segments)
                    7 -> listOf(0, 1, 2) // Camera Zone (A1 + A2) + Top Strip (B1)
                    8 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32) // All zones
                    9 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32) // All zones (duplicate for 9 buttons)
                    else -> emptyList()
                }
            }
            
            Common.is20111() -> { // Nothing Phone 1 - Logical zones
                when (channelIndex) {
                    1 -> listOf(0) // A zone
                    2 -> listOf(1) // B zone
                    3 -> listOf(2, 3, 4, 5) // C zone (C1-C4)
                    4 -> listOf(6) // E zone
                    5 -> listOf(7, 8, 9, 10, 11, 12, 13, 14) // D ring (all D segments)
                    6 -> listOf(0, 1, 6) // Top zones (A + B + E)
                    7 -> listOf(2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14) // Ring zones (C + D)
                    8 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14) // All zones
                    else -> emptyList()
                }
            }
            
            Common.is23111() || Common.is23113() -> { // Nothing Phone 2a/2a+ - Logical zones
                when (channelIndex) {
                    1 -> listOf(25) // A zone
                    2 -> listOf(24) // B zone
                    3 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11) // C ring left half (C1-C12)
                    4 -> listOf(12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23) // C ring right half (C13-C24)
                    5 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23) // Full C ring
                    6 -> listOf(24, 25) // Top zones (A + B)
                    7 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25) // All zones
                    8 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25) // All zones (duplicate for 8 buttons)
                    else -> emptyList()
                }
            }
            
            Common.is24111() -> { // Nothing Phone 3a/3a Pro - Logical zones
                when (channelIndex) {
                    1 -> listOf(20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30) // A ring (all A segments)
                    2 -> listOf(0, 1, 2, 3, 4) // B zone (all B segments)
                    3 -> listOf(20, 21, 22, 23, 24) // A ring left half (A1-A5)
                    4 -> listOf(25, 26, 27, 28, 29, 30) // A ring right half (A6-A11)
                    5 -> listOf(0, 1, 2) // B zone left (B1-B3)
                    6 -> listOf(3, 4) // B zone right (B4-B5)
                    7 -> listOf(0, 1, 2, 3, 4, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30) // All zones
                    8 -> listOf(0, 1, 2, 3, 4, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30) // All zones (duplicate for 8 buttons)
                    else -> emptyList()
                }
            }
            
            else -> { // Default/unknown phone - fallback to basic mapping
                when (channelIndex) {
                    in 1..7 -> listOf(channelIndex - 1) // Direct mapping (UI 1-7 -> hardware 0-6)
                    8 -> (0..15).toList() // All available channels
                    else -> emptyList()
                }
            }
        }
    }

    /**
     * Test individual C1 LED segment
     * Phone 1: @param c1Index The C1 segment index (1-4 for UI, internally mapped to hardware channels 2-5)
     * Phone 2: @param c1Index The C1 segment index (1-16 for UI, internally mapped to hardware channels 3-18)
     * @param bypassServiceCheck Whether to bypass service state check for direct testing
     */
    suspend fun testC1Segment(c1Index: Int, bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testC1Segment called with index: $c1Index")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - C1 segment test will not run")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        // Map UI C1 index (1-16) to actual hardware channel
        val hardwareChannel = mapC1IndexToHardwareChannel(c1Index)
        if (hardwareChannel == -1) {
            Log.w(TAG, "Invalid C1 index: $c1Index")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Testing C1 segment $c1Index (hardware channel: $hardwareChannel)")
            
            // Ensure all glyphs are off before starting
            glyphManager.mGM?.turnOff()
            delay(200)

            // Flash the specific C1 segment 3 times
            repeat(3) {
                if (!isAnimationRunning) return@repeat

                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return

                    // Light up the specific C1 segment
                    builder.buildChannel(hardwareChannel, maxBrightness)

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                    delay(300)

                    // Explicitly turn off after each flash
                    glyphManager.mGM?.turnOff()
                    delay(200)
                } catch (e: Exception) {
                    Log.e(TAG, "Error testing C1 segment $c1Index: ${e.message}")
                    // Ensure cleanup on error
                    glyphManager.mGM?.turnOff()
                    delay(500)
                }
            }
        } finally {
            isAnimationRunning = false
            // Final cleanup - ensure all glyphs are definitely off
            glyphManager.mGM?.turnOff()
            delay(100)
            Log.d(TAG, "C1 segment $c1Index test completed with cleanup")
        }
    }

    /**
     * Map UI C1 index to actual hardware channel number
     * @param c1Index UI C1 index (1-16)
     * @return Hardware channel number (3-18) or -1 if invalid
     */
    private fun mapC1IndexToHardwareChannel(c1Index: Int): Int {
        return when {
            Common.is20111() -> { // Nothing Phone 1 - C1 segments are channels 2-5 (C1-C4)
                if (c1Index in 1..4) {
                    c1Index + 1 // Convert 1-based UI index (1-4) to hardware channels (2-5)
                } else {
                    -1 // Invalid index
                }
            }
            Common.is22111() -> { // Nothing Phone 2 - C1 segments are channels 3-18
                if (c1Index in 1..16) {
                    c1Segments[c1Index - 1] // Convert 1-based UI index to 0-based array index
                } else {
                    -1 // Invalid index
                }
            }
            else -> {
                Log.w(TAG, "C1 individual testing only supported on Nothing Phone (1) and (2)")
                -1
            }
        }
    }

    /**
     * Run a C1 sequential animation that lights up LEDs from c1_1 to c1_16 over 4 seconds,
     * pauses, and then reverses the animation. Other channels change their brightness to match.
     * 
     * Adapted for Nothing Phone 1: Uses C1-C4 segments (channels 2-5) instead of the 16 C1 segments on Phone 2
     */
    suspend fun runC1SequentialAnimation() {
        Log.d(TAG, "runC1SequentialAnimation called")
        Log.d(TAG, "isNothingPhone: ${glyphManager.isNothingPhone()}")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - animation will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting C1 sequential animation")
            resetGlyphs()

            when {
                Common.is20111() -> runPhone1C1SequentialAnimation()
                Common.is22111() -> runPhone2C1SequentialAnimation()
                else -> {
                    Log.d(TAG, "C1 sequential animation not supported on this device model")
                }
            }

        } finally {
            ensureCleanup()
        }
    }

    /**
     * C1 Sequential animation for Nothing Phone 1
     * Uses C1-C4 segments (channels 2-5) with supporting segments
     */
    private suspend fun runPhone1C1SequentialAnimation() {
        Log.d(TAG, "Running Phone 1 C1 sequential animation")
        
        val phone1C1Segments = listOf(2, 3, 4, 5) // C1-C4 for Phone 1
        val phone1SupportingSegments = listOf(0, 1, 6, 7, 8, 9, 10, 11, 12, 13, 14) // A, B, E, D1-D8
        val stepDuration = (1000L / animationSpeed).toLong() // 1 second per step for 4 segments

        // Forward animation - C1 to C4
        Log.d(TAG, "Phone 1 C1 animation: forward phase")
        for (i in phone1C1Segments.indices) {
            if (!isAnimationRunning) break

            withContext(Dispatchers.Default) {
                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@withContext

                    // Light up all previous C1 segments that we've reached
                    for (j in 0..i) {
                        builder.buildChannel(phone1C1Segments[j], maxBrightness)
                    }

                    // Also light up supporting segments with matching brightness
                    val brightness = (maxBrightness * ((i + 1) / phone1C1Segments.size.toFloat())).toInt()

                    // Add supporting segments with progressive brightness
                    phone1SupportingSegments.forEach { segment ->
                        builder.buildChannel(segment, brightness)
                    }

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                } catch (e: Exception) {
                    Log.e(TAG, "Error in Phone 1 C1 animation step: ${e.message}")
                }
            }
            delay(stepDuration)
        }

        // Pause at full brightness
        Log.d(TAG, "Phone 1 C1 animation: pause at full brightness")
        delay(1000)

        // Reverse animation - C4 back to C1
        Log.d(TAG, "Phone 1 C1 animation: reverse phase")
        for (i in phone1C1Segments.indices.reversed()) {
            if (!isAnimationRunning) break

            withContext(Dispatchers.Default) {
                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@withContext

                    // Light up all segments up to this point
                    for (j in 0..i) {
                        builder.buildChannel(phone1C1Segments[j], maxBrightness)
                    }

                    val brightness = (maxBrightness * ((i + 1) / phone1C1Segments.size.toFloat())).toInt()

                    // Add supporting segments
                    phone1SupportingSegments.forEach { segment ->
                        builder.buildChannel(segment, brightness)
                    }

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                } catch (e: Exception) {
                    Log.e(TAG, "Error in Phone 1 C1 reverse animation: ${e.message}")
                }
            }
            delay(stepDuration)
        }

        // Turn off all LEDs
        glyphManager.turnOffAll()
        Log.d(TAG, "Phone 1 C1 sequential animation completed")
    }

    /**
     * C1 Sequential animation for Nothing Phone 2 (original implementation)
     * Uses C1_1 to C1_16 segments (channels 3-18)
     */
    private suspend fun runPhone2C1SequentialAnimation() {
        Log.d(TAG, "Running Phone 2 C1 sequential animation")
        
        val stepDuration = (250L / animationSpeed).toLong()

        // Forward animation - c1_1 to c1_16
        Log.d(TAG, "C1 animation: forward phase")
        for (i in c1Segments.indices) {
            if (!isAnimationRunning) break

            withContext(Dispatchers.Default) {
                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@withContext

                    // Light up all previous C1 segments that we've reached
                    for (j in 0..i) {
                        builder.buildChannel(c1Segments[j], maxBrightness)
                    }

                    // Also light up other segments with matching brightness
                    val brightness = (maxBrightness * ((i + 1) / c1Segments.size.toFloat())).toInt()

                    // Add segments with optimized batch processing
                    val segments = mapOf(
                        aSegments to brightness,
                        bSegments to brightness,
                        cOtherSegments to brightness,
                        dSegments to brightness,
                        eSegments to brightness
                    )

                    segments.forEach { (segmentList, segmentBrightness) ->
                        segmentList.forEach { segment ->
                            builder.buildChannel(segment, segmentBrightness)
                        }
                    }

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                } catch (e: Exception) {
                    Log.e(TAG, "Error in animation step: ${e.message}")
                }
            }
            delay(stepDuration)
        }

        // Pause at full brightness
        Log.d(TAG, "C1 animation: pause at full brightness")
        delay(1000)

        // Reverse animation - c1_16 back to c1_1
        Log.d(TAG, "C1 animation: reverse phase")
        for (i in c1Segments.indices.reversed()) {
            if (!isAnimationRunning) break

            withContext(Dispatchers.Default) {
                try {
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@withContext

                    // Light up all segments up to this point
                    for (j in 0..i) {
                        builder.buildChannel(c1Segments[j], maxBrightness)
                    }

                    val brightness = (maxBrightness * ((i + 1) / c1Segments.size.toFloat())).toInt()

                    // Add other segments
                    aSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
                    bSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
                    cOtherSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
                    dSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
                    eSegments.forEach { segment -> builder.buildChannel(segment, brightness) }

                    val frame = builder.build()
                    glyphManager.mGM?.toggle(frame)
                } catch (e: Exception) {
                    Log.e(TAG, "Error in animation step: ${e.message}")
                }
            }
            delay(stepDuration)
        }

        // Turn off all LEDs
        glyphManager.turnOffAll()
        Log.d(TAG, "Phone 2 C1 sequential animation completed")
    }

    /**
     * Clean up resources when the manager is no longer needed
     */
    fun cleanup() {
        isAnimationRunning = false
        animationScope.cancel()
    }

    /**
     * Test all glyph zones sequentially
     */
    suspend fun testAllZones(bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testAllZones called")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - test all zones will not run")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting test all zones")
            resetGlyphs()

            when {
                Common.is20111() -> {
                    // Phone 1 - Test each zone
                    val zones = listOf(
                        listOf(0) to "A Zone",
                        listOf(1) to "B Zone", 
                        listOf(2, 3, 4, 5) to "C Zone",
                        listOf(6) to "E Zone",
                        listOf(7, 8, 9, 10, 11, 12, 13, 14) to "D Zone"
                    )
                    
                    for ((channels, zoneName) in zones) {
                        if (!isAnimationRunning) break
                        Log.d(TAG, "Testing $zoneName")
                        
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                        channels.forEach { channel ->
                            builder.buildChannel(channel, maxBrightness)
                        }
                        
                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(1000)
                        
                        glyphManager.turnOffAll()
                        delay(500)
                    }
                }
                
                Common.is22111() -> {
                    // Phone 2 - Test each zone
                    val zones = listOf(
                        aSegments to "A Zone",
                        bSegments to "B Zone",
                        c1Segments to "C1 Zone",
                        cOtherSegments to "C Other Zone",
                        eSegments to "E Zone",
                        dSegments to "D Zone"
                    )
                    
                    for ((channels, zoneName) in zones) {
                        if (!isAnimationRunning) break
                        Log.d(TAG, "Testing $zoneName")
                        
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
                        channels.forEach { channel ->
                            builder.buildChannel(channel, maxBrightness)
                        }
                        
                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(1000)
                        
                        glyphManager.turnOffAll()
                        delay(500)
                    }
                }
            }
        } finally {
            ensureCleanup()
        }
    }

    /**
     * Test a custom pattern of channels
     */
    suspend fun testCustomPattern(bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testCustomPattern called")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - custom pattern test will not run")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting custom pattern test")
            resetGlyphs()

            // Custom pattern - alternating segments
            when {
                Common.is20111() -> {
                    val pattern1 = listOf(0, 2, 4, 6, 8, 10, 12, 14) // Even channels
                    val pattern2 = listOf(1, 3, 5, 7, 9, 11, 13) // Odd channels
                    
                    repeat(3) {
                        if (!isAnimationRunning) return@repeat
                        
                        // Pattern 1
                        val builder1 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                        pattern1.forEach { channel ->
                            builder1.buildChannel(channel, maxBrightness)
                        }
                        glyphManager.mGM?.toggle(builder1.build())
                        delay(500)
                        
                        glyphManager.turnOffAll()
                        delay(200)
                        
                        // Pattern 2
                        val builder2 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                        pattern2.forEach { channel ->
                            builder2.buildChannel(channel, maxBrightness)
                        }
                        glyphManager.mGM?.toggle(builder2.build())
                        delay(500)
                        
                        glyphManager.turnOffAll()
                        delay(200)
                    }
                }
                
                Common.is22111() -> {
                    // Alternating C1 segments
                    val pattern1 = c1Segments.filterIndexed { index, _ -> index % 2 == 0 }
                    val pattern2 = c1Segments.filterIndexed { index, _ -> index % 2 == 1 }
                    
                    repeat(3) {
                        if (!isAnimationRunning) return@repeat
                        
                        // Pattern 1
                        val builder1 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                        pattern1.forEach { channel ->
                            builder1.buildChannel(channel, maxBrightness)
                        }
                        glyphManager.mGM?.toggle(builder1.build())
                        delay(500)
                        
                        glyphManager.turnOffAll()
                        delay(200)
                        
                        // Pattern 2
                        val builder2 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat
                        pattern2.forEach { channel ->
                            builder2.buildChannel(channel, maxBrightness)
                        }
                        glyphManager.mGM?.toggle(builder2.build())
                        delay(500)
                        
                        glyphManager.turnOffAll()
                        delay(200)
                    }
                }
            }
        } finally {
            ensureCleanup()
        }
    }

    /**
     * Run C1 sequential animation with breathing timing
     */
    suspend fun runC1SequentialWithBreathingTiming(is478Pattern: Boolean, cycles: Int) {
        // TIMING DIAGNOSTICS FOR SEQUENTIAL BREATHING
        val animationStartTime = System.currentTimeMillis()
        val patternName = if (is478Pattern) "4-7-8" else "Box"
        
        // Expected timing calculations
        val expectedInhale = 4000L
        val expectedHold = if (is478Pattern) 7000L else 4000L
        val expectedExhale = if (is478Pattern) 8000L else 4000L
        val expectedSecondHold = if (is478Pattern) 0L else 4000L
        val expectedCycleDuration = expectedInhale + expectedHold + expectedExhale + expectedSecondHold
        
        android.util.Log.e("SEQUENTIAL_TIMING", "🔥🔥🔥 SEQUENTIAL BREATHING STARTED 🔥🔥🔥")
        android.util.Log.i("SEQUENTIAL_TIMING", "🫁 SEQUENTIAL TIMING - Pattern: $patternName | Cycles: $cycles")
        android.util.Log.i("SEQUENTIAL_TIMING", "📊 Expected per cycle: Inhale=${expectedInhale}ms | Hold=${expectedHold}ms | Exhale=${expectedExhale}ms | 2ndHold=${expectedSecondHold}ms")
        android.util.Log.i("SEQUENTIAL_TIMING", "⏰ Expected cycle duration: ${expectedCycleDuration}ms (${expectedCycleDuration/1000f}s)")
        android.util.Log.i("SEQUENTIAL_TIMING", "⏰ Animation started at: ${animationStartTime}")
        
        Log.d(TAG, "runC1SequentialWithBreathingTiming called - is478Pattern: $is478Pattern, cycles: $cycles")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - C1 sequential with breathing timing will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting C1 sequential with breathing timing")
            resetGlyphs()

            // Start ambient audio for breathing session
            startAmbientAudio()

            repeat(cycles) { cycle ->
                if (!isAnimationRunning) return@repeat
                
                val cycleStartTime = System.currentTimeMillis()
                val elapsedSinceStart = cycleStartTime - animationStartTime
                android.util.Log.i("SEQUENTIAL_TIMING", "🔄 SEQUENTIAL Cycle ${cycle + 1}/$cycles | Elapsed: ${elapsedSinceStart}ms")
                
                Log.d(TAG, "C1 sequential breathing cycle ${cycle + 1}/$cycles")

                // Start fade-out during the last cycle
                val isLastCycle = cycle == cycles - 1

                when {
                    Common.is20111() -> {
                        android.util.Log.i("SEQUENTIAL_TIMING", "📱 Running NP1 sequential breathing")
                        runPhone1C1SequentialWithBreathingTiming(is478Pattern, cycleStartTime, isLastCycle)
                    }
                    Common.is22111() -> {
                        android.util.Log.i("SEQUENTIAL_TIMING", "📱 Running NP2 sequential breathing")
                        runPhone2C1SequentialWithBreathingTiming(is478Pattern, cycleStartTime, isLastCycle)
                    }
                    Common.is23111() || Common.is23113() -> {
                        android.util.Log.i("SEQUENTIAL_TIMING", "📱 Running NP2a/2a+ sequential breathing")
                        runPhone2aSequentialWithBreathingTiming(is478Pattern, cycleStartTime, isLastCycle)
                    }
                    Common.is24111() -> {
                        android.util.Log.i("SEQUENTIAL_TIMING", "📱 Running NP3a/3a Pro sequential breathing")
                        runPhone3aSequentialWithBreathingTiming(is478Pattern, cycleStartTime, isLastCycle)
                    }
                    else -> {
                        android.util.Log.w("SEQUENTIAL_TIMING", "❌ Sequential breathing not supported on this device")
                        Log.d(TAG, "C1 sequential with breathing timing not supported on this device model")
                    }
                }
                
                val cycleEndTime = System.currentTimeMillis()
                val actualCycleDuration = cycleEndTime - cycleStartTime
                android.util.Log.i("SEQUENTIAL_TIMING", "✅ SEQUENTIAL Cycle ${cycle + 1} complete - Duration: ${actualCycleDuration}ms")
            }
            
            val animationEndTime = System.currentTimeMillis()
            val totalDuration = animationEndTime - animationStartTime
            val expectedTotalDuration = expectedCycleDuration * cycles
            val totalDrift = totalDuration - expectedTotalDuration
            
            android.util.Log.e("SEQUENTIAL_TIMING", "🏁 SEQUENTIAL ANIMATION COMPLETE")
            android.util.Log.i("SEQUENTIAL_TIMING", "📈 Expected total: ${expectedTotalDuration}ms (${expectedTotalDuration/1000f}s)")
            android.util.Log.i("SEQUENTIAL_TIMING", "📈 Actual total: ${totalDuration}ms (${totalDuration/1000f}s)")
            android.util.Log.i("SEQUENTIAL_TIMING", "📈 Total drift: ${totalDrift}ms (${totalDrift/1000f}s)")
            android.util.Log.i("SEQUENTIAL_TIMING", "📈 Average per cycle: ${totalDuration/cycles}ms (expected: ${expectedCycleDuration}ms)")
            
            // Play completion sound after animation finishes
            delay(100) // Small delay to ensure audio system is ready
            playCompletionSound()
            
            ensureCleanup()
        } catch (e: Exception) {
            Log.e(TAG, "Error in sequential breathing animation: ${e.message}")
        } finally {
            // Stop all audio when animation ends (either completed or cancelled)
            audioManager.stopAllAudio()
            ensureCleanup()
        }
    }

    private suspend fun runPhone1C1SequentialWithBreathingTiming(is478Pattern: Boolean, cycleStartTime: Long, isLastCycle: Boolean) {
        val phone1C1Segments = listOf(2, 3, 4, 5) // C1-C4 for Phone 1
        val phone1SupportingSegments = listOf(0, 1, 6, 7, 8, 9, 10, 11, 12, 13, 14)
        val stepDuration = 1000L // 1 second per step (4 seconds total for inhale)

        val patternName = if (is478Pattern) "4-7-8" else "Box"
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP1 INHALE START - Pattern: $patternName | Steps: ${phone1C1Segments.size} | Step duration: ${stepDuration}ms")

        // Inhale phase - progressive activation
        val inhaleStartTime = System.currentTimeMillis()
        for (i in phone1C1Segments.indices) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            // Light up segments progressively
            for (j in 0..i) {
                builder.buildChannel(phone1C1Segments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / phone1C1Segments.size.toFloat())).toInt()
            phone1SupportingSegments.forEach { segment ->
                builder.buildChannel(segment, brightness)
            }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        val inhaleEndTime = System.currentTimeMillis()
        val actualInhaleDuration = inhaleEndTime - inhaleStartTime
        val expectedInhaleDuration = stepDuration * phone1C1Segments.size
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP1 INHALE END - Expected: ${expectedInhaleDuration}ms | Actual: ${actualInhaleDuration}ms | Drift: ${actualInhaleDuration - expectedInhaleDuration}ms")

        // Hold phase
        val holdDuration = if (is478Pattern) 7000L else 4000L
        val holdStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP1 HOLD START - Duration: ${holdDuration}ms")
        delay(holdDuration)
        
        val holdEndTime = System.currentTimeMillis()
        val actualHoldDuration = holdEndTime - holdStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP1 HOLD END - Expected: ${holdDuration}ms | Actual: ${actualHoldDuration}ms | Drift: ${actualHoldDuration - holdDuration}ms")

        // Exhale phase - pattern-specific timing
        val exhaleDuration = if (is478Pattern) 8000L else 4000L // 8 seconds for 4-7-8, 4 seconds for box
        val exhaleStepDuration = exhaleDuration / phone1C1Segments.size // Calculate proper step duration
        val exhaleStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP1 EXHALE START - Total: ${exhaleDuration}ms | Steps: ${phone1C1Segments.size} | Step duration: ${exhaleStepDuration}ms")
        
        // Start fade-out during the last cycle's exhale phase
        if (isLastCycle) {
            val fadeOutStartStep = phone1C1Segments.size / 2
            Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
        }
        
        for (i in phone1C1Segments.indices.reversed()) {
            if (!isAnimationRunning) break

            // Start fade-out during the last cycle's exhale phase
            if (isLastCycle && i == phone1C1Segments.size / 2) {
                Log.d(TAG, "Starting early fade-out during last exhale phase")
                startEarlyFadeOut()
            }

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(phone1C1Segments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / phone1C1Segments.size.toFloat())).toInt()
            phone1SupportingSegments.forEach { segment ->
                builder.buildChannel(segment, brightness)
            }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(exhaleStepDuration)
        }

        val exhaleEndTime = System.currentTimeMillis()
        val actualExhaleDuration = exhaleEndTime - exhaleStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP1 EXHALE END - Expected: ${exhaleDuration}ms | Actual: ${actualExhaleDuration}ms | Drift: ${actualExhaleDuration - exhaleDuration}ms")

        // Second hold for box breathing
        if (!is478Pattern) {
            val secondHoldStartTime = System.currentTimeMillis()
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP1 SECOND HOLD START - Duration: 4000ms")
            delay(4000L)
            
            val secondHoldEndTime = System.currentTimeMillis()
            val actualSecondHoldDuration = secondHoldEndTime - secondHoldStartTime
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP1 SECOND HOLD END - Expected: 4000ms | Actual: ${actualSecondHoldDuration}ms | Drift: ${actualSecondHoldDuration - 4000L}ms")
        }

        glyphManager.turnOffAll()
    }

    private suspend fun runPhone2C1SequentialWithBreathingTiming(is478Pattern: Boolean, cycleStartTime: Long, isLastCycle: Boolean) {
        val stepDuration = 250L // 4 seconds total for 16 segments

        val patternName = if (is478Pattern) "4-7-8" else "Box"
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP2 INHALE START - Pattern: $patternName | Steps: ${c1Segments.size} | Step duration: ${stepDuration}ms")

        // Inhale phase - progressive C1 activation
        val inhaleStartTime = System.currentTimeMillis()
        for (i in c1Segments.indices) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(c1Segments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / c1Segments.size.toFloat())).toInt()
            aSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            bSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            cOtherSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            dSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            eSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        val inhaleEndTime = System.currentTimeMillis()
        val actualInhaleDuration = inhaleEndTime - inhaleStartTime
        val expectedInhaleDuration = stepDuration * c1Segments.size
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP2 INHALE END - Expected: ${expectedInhaleDuration}ms | Actual: ${actualInhaleDuration}ms | Drift: ${actualInhaleDuration - expectedInhaleDuration}ms")

        // Hold phase
        val holdDuration = if (is478Pattern) 7000L else 4000L
        val holdStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP2 HOLD START - Duration: ${holdDuration}ms")
        delay(holdDuration)
        
        val holdEndTime = System.currentTimeMillis()
        val actualHoldDuration = holdEndTime - holdStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP2 HOLD END - Expected: ${holdDuration}ms | Actual: ${actualHoldDuration}ms | Drift: ${actualHoldDuration - holdDuration}ms")

        // Exhale phase - pattern-specific timing
        val exhaleDuration = if (is478Pattern) 8000L else 4000L // 8 seconds for 4-7-8, 4 seconds for box
        val exhaleStepDuration = exhaleDuration / c1Segments.size // Calculate proper step duration
        val exhaleStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP2 EXHALE START - Total: ${exhaleDuration}ms | Steps: ${c1Segments.size} | Step duration: ${exhaleStepDuration}ms")
        
        // Start fade-out during the last cycle's exhale phase
        if (isLastCycle) {
            val fadeOutStartStep = c1Segments.size / 2
            Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
        }
        
        for (i in c1Segments.indices.reversed()) {
            if (!isAnimationRunning) break

            // Start fade-out during the last cycle's exhale phase
            if (isLastCycle && i == c1Segments.size / 2) {
                Log.d(TAG, "Starting early fade-out during last exhale phase")
                startEarlyFadeOut()
            }

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(c1Segments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / c1Segments.size.toFloat())).toInt()
            aSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            bSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            cOtherSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            dSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            eSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(exhaleStepDuration)
        }

        val exhaleEndTime = System.currentTimeMillis()
        val actualExhaleDuration = exhaleEndTime - exhaleStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP2 EXHALE END - Expected: ${exhaleDuration}ms | Actual: ${actualExhaleDuration}ms | Drift: ${actualExhaleDuration - exhaleDuration}ms")

        // Second hold for box breathing
        if (!is478Pattern) {
            val secondHoldStartTime = System.currentTimeMillis()
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP2 SECOND HOLD START - Duration: 4000ms")
            delay(4000L)
            
            val secondHoldEndTime = System.currentTimeMillis()
            val actualSecondHoldDuration = secondHoldEndTime - secondHoldStartTime
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP2 SECOND HOLD END - Expected: 4000ms | Actual: ${actualSecondHoldDuration}ms | Drift: ${actualSecondHoldDuration - 4000L}ms")
        }

        glyphManager.turnOffAll()
    }

    private suspend fun runPhone2aSequentialWithBreathingTiming(is478Pattern: Boolean, cycleStartTime: Long, isLastCycle: Boolean) {
        // Phone 2a has 24 C segments (0-23), plus B (24) and A (25)
        val phone2aCSegments = (0..23).toList()
        val phone2aBSegment = 24
        val phone2aASegment = 25
        val stepDuration = 167L // ~4 seconds total for 24 segments (4000ms / 24 = 167ms)

        val patternName = if (is478Pattern) "4-7-8" else "Box"
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP2a INHALE START - Pattern: $patternName | Steps: ${phone2aCSegments.size} | Step duration: ${stepDuration}ms")

        // Inhale phase - progressive C segment activation
        val inhaleStartTime = System.currentTimeMillis()
        for (i in phone2aCSegments.indices) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

            // Light up C segments progressively
            for (j in 0..i) {
                builder.buildChannel(phone2aCSegments[j], maxBrightness)
            }

            // Fade in A and B segments proportionally
            val brightness = (maxBrightness * ((i + 1) / phone2aCSegments.size.toFloat())).toInt()
            builder.buildChannel(phone2aBSegment, brightness)
            builder.buildChannel(phone2aASegment, brightness)

            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        val inhaleEndTime = System.currentTimeMillis()
        val actualInhaleDuration = inhaleEndTime - inhaleStartTime
        val expectedInhaleDuration = stepDuration * phone2aCSegments.size
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP2a INHALE END - Expected: ${expectedInhaleDuration}ms | Actual: ${actualInhaleDuration}ms | Drift: ${actualInhaleDuration - expectedInhaleDuration}ms")

        // Hold phase
        val holdDuration = if (is478Pattern) 7000L else 4000L
        val holdStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP2a HOLD START - Duration: ${holdDuration}ms")
        delay(holdDuration)

        val holdEndTime = System.currentTimeMillis()
        val actualHoldDuration = holdEndTime - holdStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP2a HOLD END - Expected: ${holdDuration}ms | Actual: ${actualHoldDuration}ms | Drift: ${actualHoldDuration - holdDuration}ms")

        // Exhale phase
        val exhaleDuration = if (is478Pattern) 8000L else 4000L
        val exhaleStepDuration = exhaleDuration / phone2aCSegments.size
        val exhaleStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP2a EXHALE START - Total: ${exhaleDuration}ms | Steps: ${phone2aCSegments.size} | Step duration: ${exhaleStepDuration}ms")

        if (isLastCycle) {
            val fadeOutStartStep = phone2aCSegments.size / 2
            Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
        }

        for (i in phone2aCSegments.indices.reversed()) {
            if (!isAnimationRunning) break

            if (isLastCycle && i == phone2aCSegments.size / 2) {
                Log.d(TAG, "Starting early fade-out during last exhale phase")
                startEarlyFadeOut()
            }

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

            // Light up C segments progressively (from start to current)
            for (j in 0..i) {
                builder.buildChannel(phone2aCSegments[j], maxBrightness)
            }

            // Fade out A and B segments proportionally
            val brightness = (maxBrightness * ((i + 1) / phone2aCSegments.size.toFloat())).toInt()
            builder.buildChannel(phone2aBSegment, brightness)
            builder.buildChannel(phone2aASegment, brightness)

            glyphManager.mGM?.toggle(builder.build())
            delay(exhaleStepDuration)
        }

        val exhaleEndTime = System.currentTimeMillis()
        val actualExhaleDuration = exhaleEndTime - exhaleStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP2a EXHALE END - Expected: ${exhaleDuration}ms | Actual: ${actualExhaleDuration}ms | Drift: ${actualExhaleDuration - exhaleDuration}ms")

        // Second hold for box breathing
        if (!is478Pattern) {
            val secondHoldStartTime = System.currentTimeMillis()
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP2a SECOND HOLD START - Duration: 4000ms")
            delay(4000L)

            val secondHoldEndTime = System.currentTimeMillis()
            val actualSecondHoldDuration = secondHoldEndTime - secondHoldStartTime
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP2a SECOND HOLD END - Expected: 4000ms | Actual: ${actualSecondHoldDuration}ms | Drift: ${actualSecondHoldDuration - 4000L}ms")
        }

        glyphManager.turnOffAll()
    }

    private suspend fun runPhone3aSequentialWithBreathingTiming(is478Pattern: Boolean, cycleStartTime: Long, isLastCycle: Boolean) {
        // Phone 3a has B segments (0-4) and A segments (20-30)
        val phone3aASegments = (20..30).toList() // 11 A segments - use these for sequential
        val phone3aBSegments = (0..4).toList() // 5 B segments - use these as supporting
        val stepDuration = 364L // ~4 seconds total for 11 segments (4000ms / 11 = 364ms)

        val patternName = if (is478Pattern) "4-7-8" else "Box"
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP3a INHALE START - Pattern: $patternName | Steps: ${phone3aASegments.size} | Step duration: ${stepDuration}ms")

        // Inhale phase - progressive A segment activation
        val inhaleStartTime = System.currentTimeMillis()
        for (i in phone3aASegments.indices) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

            // Light up A segments progressively
            for (j in 0..i) {
                builder.buildChannel(phone3aASegments[j], maxBrightness)
            }

            // Fade in B segments proportionally
            val brightness = (maxBrightness * ((i + 1) / phone3aASegments.size.toFloat())).toInt()
            for (segment in phone3aBSegments) {
                builder.buildChannel(segment, brightness)
            }

            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        val inhaleEndTime = System.currentTimeMillis()
        val actualInhaleDuration = inhaleEndTime - inhaleStartTime
        val expectedInhaleDuration = stepDuration * phone3aASegments.size
        android.util.Log.i("SEQUENTIAL_TIMING", "🔵 NP3a INHALE END - Expected: ${expectedInhaleDuration}ms | Actual: ${actualInhaleDuration}ms | Drift: ${actualInhaleDuration - expectedInhaleDuration}ms")

        // Hold phase
        val holdDuration = if (is478Pattern) 7000L else 4000L
        val holdStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP3a HOLD START - Duration: ${holdDuration}ms")
        delay(holdDuration)

        val holdEndTime = System.currentTimeMillis()
        val actualHoldDuration = holdEndTime - holdStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🟡 NP3a HOLD END - Expected: ${holdDuration}ms | Actual: ${actualHoldDuration}ms | Drift: ${actualHoldDuration - holdDuration}ms")

        // Exhale phase
        val exhaleDuration = if (is478Pattern) 8000L else 4000L
        val exhaleStepDuration = exhaleDuration / phone3aASegments.size
        val exhaleStartTime = System.currentTimeMillis()
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP3a EXHALE START - Total: ${exhaleDuration}ms | Steps: ${phone3aASegments.size} | Step duration: ${exhaleStepDuration}ms")

        if (isLastCycle) {
            val fadeOutStartStep = phone3aASegments.size / 2
            Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
        }

        for (i in phone3aASegments.indices.reversed()) {
            if (!isAnimationRunning) break

            if (isLastCycle && i == phone3aASegments.size / 2) {
                Log.d(TAG, "Starting early fade-out during last exhale phase")
                startEarlyFadeOut()
            }

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

            // Light up A segments progressively (from start to current)
            for (j in 0..i) {
                builder.buildChannel(phone3aASegments[j], maxBrightness)
            }

            // Fade out B segments proportionally
            val brightness = (maxBrightness * ((i + 1) / phone3aASegments.size.toFloat())).toInt()
            for (segment in phone3aBSegments) {
                builder.buildChannel(segment, brightness)
            }

            glyphManager.mGM?.toggle(builder.build())
            delay(exhaleStepDuration)
        }

        val exhaleEndTime = System.currentTimeMillis()
        val actualExhaleDuration = exhaleEndTime - exhaleStartTime
        android.util.Log.i("SEQUENTIAL_TIMING", "🔴 NP3a EXHALE END - Expected: ${exhaleDuration}ms | Actual: ${actualExhaleDuration}ms | Drift: ${actualExhaleDuration - exhaleDuration}ms")

        // Second hold for box breathing
        if (!is478Pattern) {
            val secondHoldStartTime = System.currentTimeMillis()
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP3a SECOND HOLD START - Duration: 4000ms")
            delay(4000L)

            val secondHoldEndTime = System.currentTimeMillis()
            val actualSecondHoldDuration = secondHoldEndTime - secondHoldStartTime
            android.util.Log.i("SEQUENTIAL_TIMING", "🟣 NP3a SECOND HOLD END - Expected: 4000ms | Actual: ${actualSecondHoldDuration}ms | Drift: ${actualSecondHoldDuration - 4000L}ms")
        }

        glyphManager.turnOffAll()
    }

    /**
     * Test C14 and C15 specifically
     */
    suspend fun testC14AndC15Specifically(bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testC14AndC15Specifically called")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - C14/C15 test will not run")
            return
        }

        if (!Common.is22111()) {
            Log.d(TAG, "C14/C15 test only available on Nothing Phone 2")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Testing C14 and C15 specifically")
            resetGlyphs()

            // Test C14 (channel 16)
            Log.d(TAG, "Testing C14 (channel 16)")
            val builder1 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
            builder1.buildChannel(16, maxBrightness)
            glyphManager.mGM?.toggle(builder1.build())
            delay(2000)
            
            glyphManager.turnOffAll()
            delay(500)

            // Test C15 (channel 17)
            Log.d(TAG, "Testing C15 (channel 17)")
            val builder2 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
            builder2.buildChannel(17, maxBrightness)
            glyphManager.mGM?.toggle(builder2.build())
            delay(2000)
            
            glyphManager.turnOffAll()
            delay(500)

            // Test both together
            Log.d(TAG, "Testing C14 and C15 together")
            val builder3 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
            builder3.buildChannel(16, maxBrightness)
            builder3.buildChannel(17, maxBrightness)
            glyphManager.mGM?.toggle(builder3.build())
            delay(2000)
            
        } finally {
            ensureCleanup()
        }
    }

    /**
     * Test final state before turnoff
     */
    suspend fun testFinalStateBeforeTurnoff(bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testFinalStateBeforeTurnoff called")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - final state test will not run")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Testing final state before turnoff")
            resetGlyphs()

            when {
                Common.is20111() -> {
                    // Phone 1 - Final state: only C1 (channel 2) active
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
                    builder.buildChannel(2, maxBrightness) // C1
                    
                    // Supporting segments at minimum brightness
                    val minBrightness = maxBrightness / 4
                    listOf(0, 1, 6, 7, 8, 9, 10, 11, 12, 13, 14).forEach { segment ->
                        builder.buildChannel(segment, minBrightness)
                    }
                    
                    glyphManager.mGM?.toggle(builder.build())
                    delay(3000)
                }
                
                Common.is22111() -> {
                    // Phone 2 - Final state: only C1_1 (channel 3) active
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
                    builder.buildChannel(3, maxBrightness) // C1_1
                    
                    // Supporting segments at minimum brightness
                    val minBrightness = maxBrightness / 16
                    (aSegments + bSegments + cOtherSegments + dSegments + eSegments).forEach { segment ->
                        builder.buildChannel(segment, minBrightness)
                    }
                    
                    glyphManager.mGM?.toggle(builder.build())
                    delay(3000)
                }
            }
        } finally {
            ensureCleanup()
        }
    }

    /**
     * Test only C14 and C15 isolated
     */
    suspend fun testOnlyC14AndC15Isolated(bypassServiceCheck: Boolean = false) {
        Log.d(TAG, "testOnlyC14AndC15Isolated called")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - C14/C15 isolated test will not run")
            return
        }

        if (!Common.is22111()) {
            Log.d(TAG, "C14/C15 isolated test only available on Nothing Phone 2")
            return
        }

        if (!bypassServiceCheck && !glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Testing C14 and C15 in complete isolation")
            resetGlyphs()

            // Ensure all other channels are explicitly off
            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
            
            // Turn off all channels first
            for (i in 0..32) {
                if (i != 16 && i != 17) { // Skip C14 and C15
                    builder.buildChannel(i, 0)
                }
            }
            
            // Only light up C14 and C15
            builder.buildChannel(16, maxBrightness) // C14
            builder.buildChannel(17, maxBrightness) // C15
            
            glyphManager.mGM?.toggle(builder.build())
            delay(5000) // Hold for 5 seconds
            
        } finally {
            ensureCleanup()
        }
    }

    /**
     * Run D1 sequential animation
     */
    suspend fun runD1SequentialAnimation() {
        Log.d(TAG, "runD1SequentialAnimation called")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - D1 sequential animation will not run")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting D1 sequential animation")
            resetGlyphs()

            when {
                Common.is20111() -> runPhone1D1SequentialAnimation()
                Common.is22111() -> runPhone2D1SequentialAnimation()
                else -> {
                    Log.d(TAG, "D1 sequential animation not supported on this device model")
                }
            }
        } finally {
            ensureCleanup()
        }
    }

    private suspend fun runPhone1D1SequentialAnimation() {
        val d1Segments = listOf(7, 8, 9, 10, 11, 12, 13, 14) // D1_1 to D1_8
        val supportingSegments = listOf(0, 1, 2, 3, 4, 5, 6)
        val stepDuration = 500L

        // Forward animation
        for (i in d1Segments.indices) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(d1Segments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / d1Segments.size.toFloat())).toInt()
            supportingSegments.forEach { segment ->
                builder.buildChannel(segment, brightness)
            }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        delay(1000) // Pause

        // Reverse animation
        for (i in d1Segments.indices.reversed()) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(d1Segments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / d1Segments.size.toFloat())).toInt()
            supportingSegments.forEach { segment ->
                builder.buildChannel(segment, brightness)
            }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        glyphManager.turnOffAll()
    }

    private suspend fun runPhone2D1SequentialAnimation() {
        val stepDuration = 250L

        // Forward animation
        for (i in dSegments.indices) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(dSegments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / dSegments.size.toFloat())).toInt()
            aSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            bSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            c1Segments.forEach { segment -> builder.buildChannel(segment, brightness) }
            cOtherSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            eSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        delay(1000) // Pause

        // Reverse animation
        for (i in dSegments.indices.reversed()) {
            if (!isAnimationRunning) break

            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break
            
            for (j in 0..i) {
                builder.buildChannel(dSegments[j], maxBrightness)
            }
            
            val brightness = (maxBrightness * ((i + 1) / dSegments.size.toFloat())).toInt()
            aSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            bSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            c1Segments.forEach { segment -> builder.buildChannel(segment, brightness) }
            cOtherSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            eSegments.forEach { segment -> builder.buildChannel(segment, brightness) }
            
            glyphManager.mGM?.toggle(builder.build())
            delay(stepDuration)
        }

        glyphManager.turnOffAll()
    }

    /**
     * Run D1 sequential animation with progress tracking
     */
    suspend fun runD1SequentialAnimationWithProgress(onProgressUpdate: (Float) -> Unit) {
        Log.d(TAG, "runD1SequentialAnimationWithProgress called")
        // For now, just call the regular D1 sequential animation
        runD1SequentialAnimation()
    }

    /**
     * Run C1 sequential animation with progress tracking
     */
    suspend fun runC1SequentialAnimationWithProgress(onProgressUpdate: (Float) -> Unit) {
        Log.d(TAG, "runC1SequentialAnimationWithProgress called")
        // For now, just call the regular C1 sequential animation
        runC1SequentialAnimation()
    }

    /**
     * Test all zones with progress tracking
     */
    suspend fun testAllZonesWithProgress(bypassServiceCheck: Boolean = false, onProgressUpdate: (Float) -> Unit) {
        Log.d(TAG, "testAllZonesWithProgress called")
        // For now, just call the regular test all zones
        testAllZones(bypassServiceCheck)
    }

    /**
     * Test custom pattern with progress tracking
     */
    suspend fun testCustomPatternWithProgress(bypassServiceCheck: Boolean = false, onProgressUpdate: (Float) -> Unit) {
        Log.d(TAG, "testCustomPatternWithProgress called")
        // For now, just call the regular custom pattern test
        testCustomPattern(bypassServiceCheck)
    }

    /**
     * Test the new smooth SDK-based animations for comparison
     * This function demonstrates the improvements in transition smoothness
     */
    suspend fun testSmoothAnimations() {
        Log.d(TAG, "testSmoothAnimations called - demonstrating SDK animate() improvements")
        
        if (!glyphManager.isNothingPhone()) {
            Log.d(TAG, "Not a Nothing phone - smooth animation test will not run")
            return
        }

        if (!glyphManager.canPerformOperation()) {
            Log.d(TAG, "Cannot perform operation - service check failed")
            return
        }

        isAnimationRunning = true

        try {
            Log.d(TAG, "Starting smooth animation test sequence")
            resetGlyphs()

            when {
                Common.is20111() -> {
                    // Phone 1 - Test smooth transitions with SDK animate()
                    Log.d(TAG, "Phone 1: Testing smooth SDK animations")
                    
                    // Test 1: Quick pulse
                    val builder1 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
                    builder1.buildChannel(Phone1.A)
                    builder1.buildChannel(Phone1.B)
                    builder1.buildChannel(Phone1.E)
                    builder1.buildPeriod(1500) // 1.5 second quick pulse
                    builder1.buildCycles(2)
                    builder1.buildInterval(300)
                    
                    glyphManager.mGM?.animate(builder1.build())
                    delay(4200) // Wait for completion
                    
                    // Test 2: Breathing on C zone
                    val builder2 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
                    for (i in 0..3) builder2.buildChannel(Phone1.C_START + i)
                    builder2.buildPeriod(2500) // 2.5 second breathing
                    builder2.buildCycles(1)
                    builder2.buildInterval(0)
                    
                    glyphManager.mGM?.animate(builder2.build())
                    delay(2500)
                    
                    // Test 3: D ring breathing
                    val builder3 = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
                    for (i in 0..7) builder3.buildChannel(Phone1.D_START + i)
                    builder3.buildPeriod(3000) // 3 second D ring breathing
                    builder3.buildCycles(1)
                    builder3.buildInterval(0)
                    
                    glyphManager.mGM?.animate(builder3.build())
                    delay(3000)
                }
                
                Common.is22111() -> {
                    // Phone 2 - Test smooth C1 ring
                    Log.d(TAG, "Phone 2: Testing smooth SDK animations")
                    
                    val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return
                    for (segment in c1Segments) builder.buildChannel(segment)
                    builder.buildPeriod(2000)
                    builder.buildCycles(2)
                    builder.buildInterval(400)
                    
                    glyphManager.mGM?.animate(builder.build())
                    delay(4800)
                }
                
                else -> {
                    Log.d(TAG, "Smooth animation test available for Phone 1 and Phone 2")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in smooth animation test: ${e.message}")
        } finally {
            ensureCleanup()
            Log.d(TAG, "Smooth animation test completed")
        }
    }

    /**
     * Phone 2a/2a+ breathing animation with smooth transitions
     * Uses available segments for inhale/exhale
     */
    private suspend fun runPhone2aBreathingAnimation(is478Pattern: Boolean, cycles: Int) {
        Log.d(TAG, "Running Phone 2a/2a+ breathing animation using optimized toggle() method")

        // Phone 2a/2a+ segment mappings - C1-C24 (0-23), B (24), A (25)
        val phone2aCSegments = (0..23).toList() // C1-C24 segments
        val phone2aBSegment = 24 // B segment
        val phone2aASegment = 25 // A segment

        // Breathing timing configuration
        val inhaleDuration = 4000L // 4 seconds inhale
        val holdDuration = if (is478Pattern) 7000L else 4000L // 7 seconds for 4-7-8, 4 seconds for box
        val exhaleDuration = if (is478Pattern) 8000L else 4000L // 8 seconds for 4-7-8, 4 seconds for box
        val secondHoldDuration = if (is478Pattern) 0L else 4000L // 0 for 4-7-8, 4 seconds for box

        try {
            // Define minimum breathing brightness once for consistency
            val minBreathingBrightness = (maxBrightness * 0.15f).toInt() // 15% minimum brightness - never go completely dark

            for (cycle in 0 until cycles) {
                if (!isAnimationRunning) break

                Log.d(TAG, "2a/2a+ breathing cycle ${cycle + 1}/$cycles - Pattern: ${if (is478Pattern) "4-7-8" else "Box"}")

                // PHASE 1: INHALE - Precise 4-second timing
                val frameRate = 50L // 50ms per frame = 20fps for smooth animation
                val inhaleSteps = (inhaleDuration / frameRate).toInt() // Exact steps for precise timing
                val inhaleStepDelay = frameRate // Fixed 50ms delay

                for (step in 0..inhaleSteps) {
                    if (!isAnimationRunning) break

                    val progress = step.toFloat() / inhaleSteps
                    val easedProgress = easeInOutQuad(progress)

                    // For subsequent cycles, start from minimum brightness to avoid blink
                    val brightness = if (cycle == 0) {
                        // First cycle: start from 0 as normal
                        (easedProgress * maxBrightness).toInt()
                    } else {
                        // Subsequent cycles: blend from minimum to max to eliminate blink
                        val brightnessRange = maxBrightness - minBreathingBrightness
                        minBreathingBrightness + (easedProgress * brightnessRange).toInt()
                    }

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments breathe together with smooth progression
                        // Phone 2a has: C segments (0-23), B segment (24), A segment (25)
                        for (segment in phone2aCSegments) {
                            builder.buildChannel(segment, brightness)
                        }
                        builder.buildChannel(phone2aBSegment, brightness)
                        builder.buildChannel(phone2aASegment, brightness)

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(inhaleStepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in inhale step $step: ${e.message}")
                        delay(inhaleStepDelay)
                    }
                }

                // PHASE 2: HOLD - Maintain full brightness with precise timing
                Log.d(TAG, "2a/2a+ breathing: hold phase")
                val holdSteps = (holdDuration / frameRate).toInt() // Exact steps for precise timing
                val holdStepDelay = frameRate // Fixed 50ms delay

                repeat(holdSteps) {
                    if (!isAnimationRunning) return@repeat

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                        // Maintain all segments at full brightness
                        for (segment in phone2aCSegments) {
                            builder.buildChannel(segment, maxBrightness)
                        }
                        builder.buildChannel(phone2aBSegment, maxBrightness)
                        builder.buildChannel(phone2aASegment, maxBrightness)

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(holdStepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in hold phase: ${e.message}")
                        delay(holdStepDelay)
                    }
                }

                // PHASE 3: EXHALE - Precise timing based on pattern duration
                Log.d(TAG, "2a/2a+ breathing: exhale phase")
                val exhaleSteps = (exhaleDuration / frameRate).toInt() // Exact steps for precise timing
                val exhaleStepDelay = frameRate // Fixed 50ms delay

                // Start early fade-out during the last cycle's exhale phase
                if (cycle == cycles - 1) {
                    val fadeOutStartStep = exhaleSteps / 2
                    Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
                }

                for (step in exhaleSteps downTo 1) { // Stop at 1 instead of 0 to maintain minimum brightness
                    if (!isAnimationRunning) break

                    // Start fade-out during the last cycle's exhale phase
                    if (cycle == cycles - 1 && step == exhaleSteps / 2) {
                        Log.d(TAG, "Starting early fade-out during last exhale phase")
                        startEarlyFadeOut()
                    }

                    val progress = step.toFloat() / exhaleSteps
                    val easedProgress = easeInOutQuad(progress)
                    // Ensure brightness never goes below minimum breathing level
                    val brightness = maxOf(minBreathingBrightness, (easedProgress * maxBrightness).toInt())

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments fade out together but maintain minimum brightness
                        for (segment in phone2aCSegments) {
                            builder.buildChannel(segment, brightness)
                        }
                        builder.buildChannel(phone2aBSegment, brightness)
                        builder.buildChannel(phone2aASegment, brightness)

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(exhaleStepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in exhale step $step: ${e.message}")
                        delay(exhaleStepDelay)
                    }
                }

                // PHASE 4: SECOND HOLD (Box breathing only)
                if (!is478Pattern && secondHoldDuration > 0) {
                    Log.d(TAG, "2a/2a+ breathing: second hold phase (Box breathing)")

                    val secondHoldSteps = (secondHoldDuration / frameRate).toInt() // Exact steps for precise timing
                    val secondHoldStepDelay = frameRate // Fixed 50ms delay

                    repeat(secondHoldSteps) {
                        if (!isAnimationRunning) return@repeat

                        try {
                            // Maintain steady minimum breathing brightness during second hold
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                            for (segment in phone2aCSegments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            builder.buildChannel(phone2aBSegment, minBreathingBrightness)
                            builder.buildChannel(phone2aASegment, minBreathingBrightness)
                            
                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            delay(secondHoldStepDelay)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in second hold phase: ${e.message}")
                            delay(secondHoldStepDelay)
                        }
                    }
                }

                // Smooth transition between cycles - maintain minimum brightness instead of pause
                if (cycle < cycles - 1) {
                    Log.d(TAG, "Transition to next breathing cycle - maintaining minimum glow")
                    // Brief smooth transition maintaining minimum brightness instead of complete pause
                    repeat(10) { // Very short transition
                        if (!isAnimationRunning) return@repeat

                        try {
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                            for (segment in phone2aCSegments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            builder.buildChannel(phone2aBSegment, minBreathingBrightness)
                            builder.buildChannel(phone2aASegment, minBreathingBrightness)

                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            delay(100) // 1 second total (10 * 100ms) but maintaining glow
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in cycle transition: ${e.message}")
                            delay(100)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in Phone 2a/2a+ breathing animation: ${e.message}")
        } finally {
            // Play completion sound after animation finishes
            delay(100) // Small delay to ensure audio system is ready
            playCompletionSound()
            
            glyphManager.turnOffAll()
            Log.d(TAG, "Phone 2a/2a+ breathing animation completed")
        }
    }

    /**
     * Phone 3a/3a Pro breathing animation with smooth transitions
     * Uses available segments for inhale/exhale
     */
    private suspend fun runPhone3aBreathingAnimation(is478Pattern: Boolean, cycles: Int) {
        Log.d(TAG, "Running Phone 3a/3a Pro breathing animation using optimized toggle() method")

        // Phone 3a/3a Pro segment mappings - B1-B5 (0-4), A1-A11 (20-30)
        val phone3aBSegments = (0..4).toList() // B1-B5 segments
        val phone3aASegments = (20..30).toList() // A1-A11 segments

        // Breathing timing configuration
        val inhaleDuration = 4000L // 4 seconds inhale
        val holdDuration = if (is478Pattern) 7000L else 4000L // 7 seconds for 4-7-8, 4 seconds for box
        val exhaleDuration = if (is478Pattern) 8000L else 4000L // 8 seconds for 4-7-8, 4 seconds for box
        val secondHoldDuration = if (is478Pattern) 0L else 4000L // 0 for 4-7-8, 4 seconds for box

        try {
            // Define minimum breathing brightness once for consistency
            val minBreathingBrightness = (maxBrightness * 0.15f).toInt() // 15% minimum brightness - never go completely dark

            for (cycle in 0 until cycles) {
                if (!isAnimationRunning) break

                Log.d(TAG, "3a/3a Pro breathing cycle ${cycle + 1}/$cycles - Pattern: ${if (is478Pattern) "4-7-8" else "Box"}")

                // PHASE 1: INHALE - Precise 4-second timing
                val frameRate = 50L // 50ms per frame = 20fps for smooth animation
                val inhaleSteps = (inhaleDuration / frameRate).toInt() // Exact steps for precise timing
                val inhaleStepDelay = frameRate // Fixed 50ms delay

                for (step in 0..inhaleSteps) {
                    if (!isAnimationRunning) break

                    val progress = step.toFloat() / inhaleSteps
                    val easedProgress = easeInOutQuad(progress)

                    // For subsequent cycles, start from minimum brightness to avoid blink
                    val brightness = if (cycle == 0) {
                        // First cycle: start from 0 as normal
                        (easedProgress * maxBrightness).toInt()
                    } else {
                        // Subsequent cycles: blend from minimum to max to eliminate blink
                        val brightnessRange = maxBrightness - minBreathingBrightness
                        minBreathingBrightness + (easedProgress * brightnessRange).toInt()
                    }

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments breathe together with smooth progression
                        // Phone 3a has: B segments (0-4), A segments (20-30)
                        for (segment in phone3aBSegments) {
                            builder.buildChannel(segment, brightness)
                        }
                        for (segment in phone3aASegments) {
                            builder.buildChannel(segment, brightness)
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(inhaleStepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in inhale step $step: ${e.message}")
                        delay(inhaleStepDelay)
                    }
                }

                // PHASE 2: HOLD - Maintain full brightness with precise timing
                Log.d(TAG, "3a/3a Pro breathing: hold phase")
                val holdSteps = (holdDuration / frameRate).toInt() // Exact steps for precise timing
                val holdStepDelay = frameRate // Fixed 50ms delay

                repeat(holdSteps) {
                    if (!isAnimationRunning) return@repeat

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                        // Maintain all segments at full brightness
                        for (segment in phone3aBSegments) {
                            builder.buildChannel(segment, maxBrightness)
                        }
                        for (segment in phone3aASegments) {
                            builder.buildChannel(segment, maxBrightness)
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(holdStepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in hold phase: ${e.message}")
                        delay(holdStepDelay)
                    }
                }

                // PHASE 3: EXHALE - Precise timing based on pattern duration
                Log.d(TAG, "3a/3a Pro breathing: exhale phase")
                val exhaleSteps = (exhaleDuration / frameRate).toInt() // Exact steps for precise timing
                val exhaleStepDelay = frameRate // Fixed 50ms delay

                // Start early fade-out during the last cycle's exhale phase
                if (cycle == cycles - 1) {
                    val fadeOutStartStep = exhaleSteps / 2
                    Log.d(TAG, "Last cycle detected - will start fade-out at step $fadeOutStartStep")
                }

                for (step in exhaleSteps downTo 1) { // Stop at 1 instead of 0 to maintain minimum brightness
                    if (!isAnimationRunning) break

                    // Start fade-out during the last cycle's exhale phase
                    if (cycle == cycles - 1 && step == exhaleSteps / 2) {
                        Log.d(TAG, "Starting early fade-out during last exhale phase")
                        startEarlyFadeOut()
                    }

                    val progress = step.toFloat() / exhaleSteps
                    val easedProgress = easeInOutQuad(progress)
                    // Ensure brightness never goes below minimum breathing level
                    val brightness = maxOf(minBreathingBrightness, (easedProgress * maxBrightness).toInt())

                    try {
                        val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: break

                        // All segments fade out together but maintain minimum brightness
                        for (segment in phone3aBSegments) {
                            builder.buildChannel(segment, brightness)
                        }
                        for (segment in phone3aASegments) {
                            builder.buildChannel(segment, brightness)
                        }

                        val frame = builder.build()
                        glyphManager.mGM?.toggle(frame)
                        delay(exhaleStepDelay)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in exhale step $step: ${e.message}")
                        delay(exhaleStepDelay)
                    }
                }

                // PHASE 4: SECOND HOLD (Box breathing only)
                if (!is478Pattern && secondHoldDuration > 0) {
                    Log.d(TAG, "3a/3a Pro breathing: second hold phase (Box breathing)")

                    val secondHoldSteps = (secondHoldDuration / frameRate).toInt() // Exact steps for precise timing
                    val secondHoldStepDelay = frameRate // Fixed 50ms delay

                    repeat(secondHoldSteps) {
                        if (!isAnimationRunning) return@repeat

                        try {
                            // Maintain steady minimum breathing brightness during second hold
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                            for (segment in phone3aBSegments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            for (segment in phone3aASegments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            
                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            delay(secondHoldStepDelay)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in second hold phase: ${e.message}")
                            delay(secondHoldStepDelay)
                        }
                    }
                }

                // Smooth transition between cycles - maintain minimum brightness instead of pause
                if (cycle < cycles - 1) {
                    Log.d(TAG, "Transition to next breathing cycle - maintaining minimum glow")
                    // Brief smooth transition maintaining minimum brightness instead of complete pause
                    repeat(10) { // Very short transition
                        if (!isAnimationRunning) return@repeat

                        try {
                            val builder = glyphManager.mGM?.getGlyphFrameBuilder() ?: return@repeat

                            for (segment in phone3aBSegments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }
                            for (segment in phone3aASegments) {
                                builder.buildChannel(segment, minBreathingBrightness)
                            }

                            val frame = builder.build()
                            glyphManager.mGM?.toggle(frame)
                            delay(100) // 1 second total (10 * 100ms) but maintaining glow
                        } catch (e: Exception) {
                            Log.e(TAG, "Error in cycle transition: ${e.message}")
                            delay(100)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in Phone 3a/3a Pro breathing animation: ${e.message}")
        } finally {
            // Play completion sound after animation finishes
            delay(100) // Small delay to ensure audio system is ready
            playCompletionSound()
            
            glyphManager.turnOffAll()
            Log.d(TAG, "Phone 3a/3a Pro breathing animation completed")
        }
    }
} 