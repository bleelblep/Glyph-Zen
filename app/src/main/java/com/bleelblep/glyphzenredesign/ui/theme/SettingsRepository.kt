package com.bleelblep.glyphzenredesign.ui.theme

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for persisting app settings using SharedPreferences
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "glyphzen_settings",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_FONT_VARIANT = "font_variant"
        private const val KEY_IS_DARK_THEME = "is_dark_theme"
        private const val KEY_THEME_STYLE = "theme_style"
        private const val KEY_GLYPH_SERVICE_ENABLED = "glyph_service_enabled"
        private const val KEY_VIBRATION_INTENSITY = "vibration_intensity"
        private const val KEY_COMPLETION_SOUND_ENABLED = "completion_sound_enabled"
        private const val KEY_AMBIENT_SOUND_ENABLED = "ambient_sound_enabled"
        private const val DEFAULT_VIBRATION_INTENSITY = 128f // Medium intensity (half of 255)
    }

    // Font settings
    fun saveFontVariant(variant: FontVariant) {
        prefs.edit()
            .putString(KEY_FONT_VARIANT, variant.name)
            .apply()
    }

    fun getFontVariant(): FontVariant {
        val variantName = prefs.getString(KEY_FONT_VARIANT, FontVariant.HEADLINE.name)
        return try {
            FontVariant.valueOf(variantName ?: FontVariant.HEADLINE.name)
        } catch (e: IllegalArgumentException) {
            FontVariant.HEADLINE
        }
    }

    // Theme settings
    fun saveTheme(isDarkTheme: Boolean) {
        prefs.edit()
            .putBoolean(KEY_IS_DARK_THEME, isDarkTheme)
            .apply()
    }

    fun getTheme(): Boolean {
        return prefs.getBoolean(KEY_IS_DARK_THEME, false) // Light theme by default
    }

    // Theme style settings
    fun saveThemeStyle(themeStyle: AppThemeStyle) {
        prefs.edit()
            .putString(KEY_THEME_STYLE, themeStyle.name)
            .apply()
    }

    fun getThemeStyle(): AppThemeStyle {
        val styleName = prefs.getString(KEY_THEME_STYLE, AppThemeStyle.CLASSIC.name)
        return try {
            AppThemeStyle.valueOf(styleName ?: AppThemeStyle.CLASSIC.name)
        } catch (e: IllegalArgumentException) {
            AppThemeStyle.CLASSIC
        }
    }

    // Glyph service settings
    fun saveGlyphServiceEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_GLYPH_SERVICE_ENABLED, enabled)
            .apply()
    }

    fun getGlyphServiceEnabled(): Boolean {
        return prefs.getBoolean(KEY_GLYPH_SERVICE_ENABLED, true) // Enabled by default
    }

    fun saveVibrationIntensity(intensity: Float) {
        prefs.edit().putFloat(KEY_VIBRATION_INTENSITY, intensity).apply()
    }

    fun getVibrationIntensity(): Float {
        val storedValue = prefs.getFloat(KEY_VIBRATION_INTENSITY, DEFAULT_VIBRATION_INTENSITY)
        
        // Migration: If the stored value is in the old range (0-1), convert it to new range (1-255)
        return if (storedValue <= 1.0f && storedValue != DEFAULT_VIBRATION_INTENSITY) {
            // Convert from 0-1 scale to 1-255 scale
            val convertedValue = (storedValue * 254f) + 1f
            // Save the converted value for future use
            saveVibrationIntensity(convertedValue)
            convertedValue
        } else {
            storedValue
        }
    }

    // Completion sound settings
    fun saveCompletionSoundEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_COMPLETION_SOUND_ENABLED, enabled)
            .apply()
    }

    fun getCompletionSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_COMPLETION_SOUND_ENABLED, true) // Enabled by default
    }

    // Ambient sound settings
    fun saveAmbientSoundEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AMBIENT_SOUND_ENABLED, enabled)
            .apply()
    }

    fun getAmbientSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_AMBIENT_SOUND_ENABLED, true) // Enabled by default
    }
} 