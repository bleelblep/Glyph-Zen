package com.bleelblep.glyphzenredesign.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import kotlinx.coroutines.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Audio manager for playing breathing completion sounds and ambient audio
 * Uses SoundPool for completion sounds and MediaPlayer for ambient audio
 */
@Singleton
class AudioManager @Inject constructor(
    private val context: Context
) {
    private val TAG = "AudioManager"
    
    private var soundPool: SoundPool? = null
    private var mediaPlayer: MediaPlayer? = null
    private var completionSoundId: Int = 0
    private var isInitialized = false
    private var isAmbientPlaying = false
    private val fadeOutJob = Job()
    private val fadeOutScope = CoroutineScope(Dispatchers.IO + fadeOutJob)
    
    companion object {
        private const val MAX_STREAMS = 1 // Only for completion sounds now
        private const val SOUND_QUALITY = 0 // Default quality
    }
    
    init {
        Log.d(TAG, "AudioManager initialized")
        initialize()
    }
    
    /**
     * Initialize the SoundPool and MediaPlayer
     */
    private fun initialize() {
        try {
            // Configure audio attributes for meditation app
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            
            // Create SoundPool for completion sounds
            soundPool = SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(audioAttributes)
                .build()
            
            // Create MediaPlayer for ambient audio
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setVolume(0.3f, 0.3f) // Set initial volume for ambient
            }
            
            // Load the completion sound
            try {
                val completionResourceId = context.resources.getIdentifier("breathing_complete", "raw", context.packageName)
                if (completionResourceId != 0) {
                    Log.d(TAG, "Loading completion sound with resource ID: $completionResourceId")
                    soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            completionSoundId = sampleId
                            isInitialized = true
                            Log.d(TAG, "Completion sound loaded successfully with ID: $completionSoundId")
                        } else {
                            Log.e(TAG, "Failed to load completion sound, status: $status")
                        }
                    }
                    soundPool?.load(context, completionResourceId, 1)
                } else {
                    Log.w(TAG, "Audio file breathing_complete.aiff not found in res/raw/")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading completion sound: ${e.message}")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing AudioManager: ${e.message}")
        }
    }

    /**
     * Reinitialize audio components if they were released
     */
    private fun ensureInitialized() {
        if (soundPool == null || mediaPlayer == null || !isInitialized) {
            Log.d(TAG, "Reinitializing audio components")
            initialize()
        }
    }
    
    /**
     * Play the breathing completion sound
     * @param volume Volume level (0.0f to 1.0f, default 0.5f for meditation app)
     */
    fun playCompletionSound(volume: Float = 0.5f) {
        Log.d(TAG, "Attempting to play completion sound - isInitialized: $isInitialized, completionSoundId: $completionSoundId")
        
        // Ensure audio components are initialized
        ensureInitialized()
        
        // If not initialized, try to initialize and play immediately
        if (!isInitialized || completionSoundId == 0) {
            Log.w(TAG, "Audio not ready, attempting immediate initialization and playback")
            
            // Try to load and play immediately
            try {
                val resourceId = context.resources.getIdentifier("breathing_complete", "raw", context.packageName)
                if (resourceId != 0) {
                    Log.d(TAG, "Loading audio file immediately with resource ID: $resourceId")
                    val immediateSoundId = soundPool?.load(context, resourceId, 1)
                    
                    // Set up a listener for immediate playback
                    soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            Log.d(TAG, "Audio loaded immediately, playing now with ID: $sampleId")
                            soundPool?.play(
                                sampleId,
                                volume, // Left volume
                                volume, // Right volume
                                1, // Priority
                                0, // Loop (0 = no loop)
                                1.0f // Rate (1.0f = normal speed)
                            )
                        } else {
                            Log.e(TAG, "Failed to load audio immediately, status: $status")
                        }
                    }
                } else {
                    Log.w(TAG, "Audio file breathing_complete.aiff not found in res/raw/")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in immediate audio loading: ${e.message}")
            }
            return
        }
        
        try {
            val streamId = soundPool?.play(
                completionSoundId,
                volume, // Left volume
                volume, // Right volume
                1, // Priority
                0, // Loop (0 = no loop)
                1.0f // Rate (1.0f = normal speed)
            )
            
            if (streamId != null && streamId > 0) {
                Log.d(TAG, "Playing completion sound with stream ID: $streamId")
            } else {
                Log.w(TAG, "Failed to play completion sound")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing completion sound: ${e.message}")
        }
    }
    
    /**
     * Clean up resources
     */
    fun cleanup() {
        try {
            fadeOutJob.cancel()
            stopAmbientAudio()
            soundPool?.release()
            soundPool = null
            mediaPlayer?.release()
            mediaPlayer = null
            isInitialized = false
            Log.d(TAG, "AudioManager cleaned up")
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up AudioManager: ${e.message}")
        }
    }
    
    /**
     * Check if audio is ready to play
     */
    fun isReady(): Boolean {
        ensureInitialized()
        return isInitialized && completionSoundId > 0
    }

    /**
     * Check if the audio file exists in resources
     */
    fun hasAudioFile(): Boolean {
        return try {
            val resourceId = context.resources.getIdentifier("breathing_complete", "raw", context.packageName)
            resourceId != 0
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Check if the ambient audio file exists in resources
     */
    fun hasAmbientAudioFile(): Boolean {
        return try {
            val resourceId = context.resources.getIdentifier("babbling", "raw", context.packageName)
            resourceId != 0
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Play ambient audio (babbling brook sound) using MediaPlayer
     * @param volume Volume level (0.0f to 1.0f, default 0.3f for ambient)
     */
    fun playAmbientAudio(volume: Float = 0.3f) {
        Log.d(TAG, "=== AMBIENT AUDIO DEBUG ===")
        Log.d(TAG, "mediaPlayer: ${mediaPlayer != null}")
        Log.d(TAG, "hasAmbientAudioFile: ${hasAmbientAudioFile()}")
        
        // Ensure audio components are initialized
        ensureInitialized()
        
        if (mediaPlayer == null) {
            Log.w(TAG, "MediaPlayer not initialized")
            return
        }
        
        try {
            // Stop any existing ambient audio
            stopAmbientAudio()
            
            // Create new MediaPlayer instance for this playback
            val newMediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setVolume(volume, volume)
                isLooping = true // Enable looping for ambient audio
            }
            
            // Set up the data source
            val resourceId = context.resources.getIdentifier("babbling", "raw", context.packageName)
            if (resourceId != 0) {
                Log.d(TAG, "Loading ambient audio with resource ID: $resourceId")
                
                // Set up error listener
                newMediaPlayer.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    false
                }
                
                // Set up completion listener (for debugging)
                newMediaPlayer.setOnCompletionListener {
                    Log.d(TAG, "Ambient audio completed (should not happen with looping)")
                }
                
                // Set up prepared listener
                newMediaPlayer.setOnPreparedListener {
                    Log.d(TAG, "Ambient audio prepared, starting playback")
                    newMediaPlayer.start()
                    mediaPlayer = newMediaPlayer
                    isAmbientPlaying = true
                }
                
                // Set the data source and prepare
                newMediaPlayer.setDataSource(context.resources.openRawResourceFd(resourceId))
                newMediaPlayer.prepareAsync()
                
            } else {
                Log.w(TAG, "Ambient audio file babbling.ogg not found in res/raw/")
                newMediaPlayer.release()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error playing ambient audio: ${e.message}")
        }
    }

    /**
     * Fade out ambient audio over specified duration
     * @param fadeDuration Duration of fade-out in milliseconds (default 2000ms)
     */
    fun fadeOutAmbientAudio(fadeDuration: Long = 2000L) {
        Log.d(TAG, "Starting ambient audio fade-out over ${fadeDuration}ms")
        
        if (!isAmbientPlaying || mediaPlayer == null) {
            Log.w(TAG, "No ambient audio playing to fade out")
            return
        }
        
        // Cancel any existing fade-out job
        fadeOutJob.cancel()
        
        fadeOutScope.launch {
            try {
                val fadeSteps = 20
                val stepDuration = fadeDuration / fadeSteps
                val initialVolume = 0.3f
                val volumeStep = initialVolume / fadeSteps
                
                for (i in 0 until fadeSteps) {
                    if (!isActive) break // Check if coroutine was cancelled
                    
                    val remainingVolume = initialVolume - (i * volumeStep)
                    mediaPlayer?.setVolume(remainingVolume, remainingVolume)
                    delay(stepDuration)
                }
                
                stopAmbientAudio()
                Log.d(TAG, "Ambient audio fade-out completed")
            } catch (e: Exception) {
                Log.e(TAG, "Error during ambient audio fade-out: ${e.message}")
                stopAmbientAudio()
            }
        }
    }

    /**
     * Stop ambient audio immediately
     */
    fun stopAmbientAudio() {
        if (isAmbientPlaying && mediaPlayer != null) {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null
                isAmbientPlaying = false
                Log.d(TAG, "Ambient audio stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping ambient audio: ${e.message}")
            }
        }
    }

    /**
     * Stop all audio immediately (ambient and completion sounds)
     */
    fun stopAllAudio() {
        try {
            Log.d(TAG, "Stopping all audio")
            fadeOutJob.cancel() // Cancel any ongoing fade-out
            stopAmbientAudio() // Stop ambient audio
            // Note: Completion sounds are one-shot and don't need to be stopped
            Log.d(TAG, "All audio stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping all audio: ${e.message}")
        }
    }

    /**
     * Check if ambient audio is currently playing
     */
    fun isAmbientAudioPlaying(): Boolean {
        return isAmbientPlaying
    }

    /**
     * Test method to play ambient audio directly
     */
    fun testAmbientAudio() {
        Log.d(TAG, "=== TESTING AMBIENT AUDIO ===")
        playAmbientAudio(0.5f) // Higher volume for testing
    }
} 