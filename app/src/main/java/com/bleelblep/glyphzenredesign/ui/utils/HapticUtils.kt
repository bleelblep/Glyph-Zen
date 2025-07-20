package com.bleelblep.glyphzenredesign.ui.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository
import dagger.hilt.android.EntryPointAccessors

/**
 * Utility class for managing haptic feedback across the app
 * Provides consistent haptic patterns for different interactions
 */
object HapticUtils {

    /**
     * Get the user's preferred vibration intensity from settings
     */
    private fun getUserIntensity(context: Context): Int {
        return try {
            val appContext = context.applicationContext
            val entryPoint = EntryPointAccessors.fromApplication(
                appContext,
                com.bleelblep.glyphzenredesign.di.AppModule.SettingsRepositoryEntryPoint::class.java
            )
            entryPoint.getSettingsRepository().getVibrationIntensity().toInt()
        } catch (e: Exception) {
            // Fallback to medium intensity if unable to get setting
            170
        }
    }



    /**
     * Trigger haptic feedback using user's exact setting
     * All feedback types now use the same amplitude and duration
     */
    fun triggerLightFeedback(haptic: HapticFeedback, context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val userIntensity = getUserIntensity(context)
            vibrator.vibrate(VibrationEffect.createOneShot(40, userIntensity))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(40)
        }
    }

    /**
     * Trigger haptic feedback using user's exact setting
     * All feedback types now use the same amplitude and duration
     */
    fun triggerMediumFeedback(haptic: HapticFeedback, context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val userIntensity = getUserIntensity(context)
            vibrator.vibrate(VibrationEffect.createOneShot(40, userIntensity))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(40)
        }
    }

    /**
     * Trigger haptic feedback using user's exact setting
     * All feedback types now use the same amplitude and duration
     */
    fun triggerStrongFeedback(haptic: HapticFeedback, context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val userIntensity = getUserIntensity(context)
            vibrator.vibrate(VibrationEffect.createOneShot(40, userIntensity))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(40)
        }
    }

    /**
     * Trigger success haptic feedback using user's exact setting
     * Uses user's amplitude with success timing pattern
     */
    fun triggerSuccessFeedback(haptic: HapticFeedback, context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Success pattern: short-short-long with user's exact amplitude
            val userIntensity = getUserIntensity(context)
            val timings = longArrayOf(0, 50, 100, 200)
            val amplitudes = intArrayOf(0, userIntensity, 0, userIntensity)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 50, 100, 200), -1)
        }
    }

    /**
     * Trigger error haptic feedback using user's exact setting
     * Uses user's amplitude with error timing pattern
     */
    fun triggerErrorFeedback(haptic: HapticFeedback, context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Error pattern: long-short-short with user's exact amplitude
            val userIntensity = getUserIntensity(context)
            val timings = longArrayOf(0, 200, 100, 100)
            val amplitudes = intArrayOf(0, userIntensity, 0, userIntensity)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 200, 100, 100), -1)
        }
    }

    /**
     * Test haptic feedback with exact amplitude value
     * Use for: Testing specific amplitude values directly
     * @param amplitude The exact amplitude value (1-255)
     */
    fun testExactAmplitude(haptic: HapticFeedback, context: Context, amplitude: Float) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val exactAmplitude = amplitude.toInt().coerceIn(1, 255)
            // Use longer duration for better perception of amplitude differences
            val duration = when (exactAmplitude) {
                in 1..99 -> 50L     // Light - shorter duration
                in 100..199 -> 60L  // Medium - medium duration
                else -> 70L         // Strong - longer duration
            }
            vibrator.vibrate(VibrationEffect.createOneShot(duration, exactAmplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }

    /**
     * Get the current user's vibration intensity preference
     * Use this for modules that need to know the intensity setting
     */
    fun getCurrentIntensity(context: Context): Int {
        return getUserIntensity(context)
    }

    /**
     * Quick haptic feedback using user's exact setting
     * Same amplitude and duration as other feedback
     */
    fun quickFeedback(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val userIntensity = getUserIntensity(context)
            vibrator.vibrate(VibrationEffect.createOneShot(40, userIntensity))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(40)
        }
    }
} 