package com.bleelblep.glyphzenredesign.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.Color
import javax.inject.Inject
import javax.inject.Singleton
import androidx.compose.material3.Typography as Material3Typography
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository

/**
 * Available theme styles for the app
 */
enum class AppThemeStyle {
    CLASSIC, // Stock theme for reset functionality
    Y2K,
    NEON,
    AMOLED,
    PASTEL
}

/**
 * Theme state management for the app
 * Handles dark/light theme switching and theme style selection
 */
@Singleton
class ThemeState @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    private var _isDarkTheme by mutableStateOf(settingsRepository.getTheme())
    val isDarkTheme: Boolean get() = _isDarkTheme
    
    private var _themeStyle by mutableStateOf(settingsRepository.getThemeStyle())
    val themeStyle: AppThemeStyle get() = _themeStyle

    fun toggleTheme() {
        _isDarkTheme = !_isDarkTheme
        // Save the new theme preference to persistent storage
        settingsRepository.saveTheme(_isDarkTheme)
    }
    
    fun setDarkTheme(darkMode: Boolean) {
        _isDarkTheme = darkMode
        // Save the new theme preference to persistent storage
        settingsRepository.saveTheme(_isDarkTheme)
    }
    
    fun setThemeStyle(style: AppThemeStyle) {
        _themeStyle = style
        // Save the new theme style to persistent storage
        settingsRepository.saveThemeStyle(style)
    }
}

// Light and dark background colors for Classic theme (stock)
private val ClassicLightBackgroundColor = Color(0xFFD9D0E0)
private val ClassicDarkBackgroundColor = Color(0xFF1A1A1A)

// Light and dark background colors for Y2K theme
private val Y2KLightBackgroundColor = Color(0xFFE3F2FD) // Light cyber blue
private val Y2KDarkBackgroundColor = Color(0xFF0D1B2A) // Deep space blue

// CLASSIC THEME (Stock/Default theme for reset)
private val ClassicDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB8C6DB), // Metallic silver-blue for better visibility
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF4A3D77), // Darker purple for containers
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFE3DCEC), // Light purple for accents
    onSecondary = Color.Black,
    background = Color(0xFF121212), // Material 3 dark background
    surface = Color(0xFF1E1E1E), // Slightly lighter than background
    onSurface = Color(0xFFE0E0E0), // Softer white for text
    surfaceVariant = Color(0xFF2D2D2D), // For elevated surfaces
    onSurfaceVariant = Color(0xFFB0B0B0), // Secondary text
    outline = Color(0xFF938F99),
    inverseOnSurface = Color(0xFF313033),
    inverseSurface = Color(0xFFE6E1E5),
    error = Color(0xFFFF5252), // Brighter red for better visibility
    onError = Color.White,
    errorContainer = Color(0xFF8B0000), // Darker red for containers
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceTint = Color(0xFF1E1E1E)
)

private val ClassicLightColorScheme = lightColorScheme(
    primary = Color(0xFF0066CC), // Chrome blue for better visibility
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    background = ClassicLightBackgroundColor,
    surface = Color.White,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF49454F),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Color(0xFF79747E),
    inverseOnSurface = Color.White,
    inverseSurface = Color(0xFF313033),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceTint = Color.White
)

// Y2K THEME (Chrome, cyber, and futuristic colors)
private val Y2KDarkColorScheme = darkColorScheme(
    primary = Color(0xFF00BFFF), // Deep sky blue
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1A2B3D), // Deep chrome blue
    onPrimaryContainer = Color(0xFFE2FFFF),
    secondary = Color(0xFFFF00FF), // Pure magenta
    onSecondary = Color.White,
    background = Color(0xFF000814), // Deeper space blue
    surface = Color(0xFF0A1A2A),    // Chrome blue-gray
    onSurface = Color(0xFF00FFFF),  // Cyan text
    surfaceVariant = Color(0xFF1C2733),
    onSurfaceVariant = Color(0xFF00BFFF), // Deep sky blue
    outline = Color(0xFF00FFFF), // Cyan outline
    inverseOnSurface = Color(0xFF000814),
    inverseSurface = Color(0xFF00FFFF),
    error = Color(0xFFFF0066), // Cyber red-pink
    onError = Color.White,
    errorContainer = Color(0xFFB0003A),
    onErrorContainer = Color(0xFFFFDDE0),
    surfaceTint = Color(0xFF0A1A2A)
)

private val Y2KLightColorScheme = lightColorScheme(
    primary = Color(0xFF0066CC), // Chrome blue
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F3FF), // Light chrome blue
    onPrimaryContainer = Color(0xFF001E2E),
    secondary = Color(0xFFFF00FF), // Pure magenta
    onSecondary = Color.White,
    background = Color(0xFFF0F8FF), // Alice blue with chrome tint
    surface = Color(0xFFFFFFFF),    // Pure white
    onSurface = Color(0xFF001D3D), // Deep navy
    surfaceVariant = Color(0xFFE6F3FF), // Light chrome blue
    onSurfaceVariant = Color(0xFF004D71),
    outline = Color(0xFF00BFFF), // Deep sky blue
    inverseOnSurface = Color.White,
    inverseSurface = Color(0xFF001D3D),
    error = Color(0xFFFF1744), // Neon red
    onError = Color.White,
    errorContainer = Color(0xFFFFD5DD),
    onErrorContainer = Color(0xFF7F1D1D),
    surfaceTint = Color(0xFFE6F3FF)
)

// NEON THEME (More dramatic with electric colors)
private val NeonDarkColorScheme = darkColorScheme(
    primary = Color(0xFF39FF14), // Neon green for better visibility
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF00CC11),
    onPrimaryContainer = Color(0xFFB8FFB8),
    secondary = Color(0xFFFF073A), // Electric red
    onSecondary = Color.White,
    background = Color(0xFF000000), // Pure black background
    surface = Color(0xFF0F0F0F),    // Dark gray cards for contrast
    onSurface = Color(0xFF39FF14),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF39FF14),
    outline = Color(0xFF00FF00),
    inverseOnSurface = Color(0xFF000000),
    inverseSurface = Color(0xFF39FF14),
    error = Color(0xFFFF0080),
    onError = Color.White,
    errorContainer = Color(0xFFCC0066),
    onErrorContainer = Color(0xFFFFE0EE),
    surfaceTint = Color(0xFF0F0F0F)
)

private val NeonLightColorScheme = lightColorScheme(
    primary = Color(0xFF00CC00), // Neon green for better visibility
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8FFE8),
    onPrimaryContainer = Color(0xFF003300),
    secondary = Color(0xFFFF1744), // Bright red
    onSecondary = Color.White,
    background = Color(0xFFD4F5D4), // Deeper neon green background
    surface = Color(0xFFFFFFFF),    // Pure white cards
    onSurface = Color(0xFF003300),
    surfaceVariant = Color(0xFFF1F8F1),
    onSurfaceVariant = Color(0xFF006600),
    outline = Color(0xFF00CC00),
    inverseOnSurface = Color.White,
    inverseSurface = Color(0xFF003300),
    error = Color(0xFFCC0000),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E5),
    onErrorContainer = Color(0xFF800000),
    surfaceTint = Color.White
)

// AMOLED THEME (Nothing Red inspired with minimal aesthetic)
private val AmoledDarkColorScheme = darkColorScheme(
    primary = Color(0xFFD71921), // Nothing Red for drawables
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1B1D1F),
    onPrimaryContainer = Color(0xFFFFEDEE),
    secondary = Color(0xFFAAAAAA), // Light gray for accent/secondary
    onSecondary = Color.Black,
    background = Color.Black,       // True black background
    surface = Color(0xFF1B1D1F),    // Default card surface
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0A0A0A), // Darker variant
    onSurfaceVariant = Color(0xFFE0E0E0),
    outline = Color(0xFF444444), // Soft gray dividers
    inverseOnSurface = Color.Black,
    inverseSurface = Color.White,
    error = Color(0xFFD71921), // Nothing Red for errors
    onError = Color.White,
    errorContainer = Color(0xFF8B0000),
    onErrorContainer = Color(0xFFFFD5D5),
    surfaceTint = Color(0xFF1B1D1F)
)

private val AmoledLightColorScheme = lightColorScheme(
    primary = Color(0xFFD71921), // Nothing Red for drawables
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0E0),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFF8A8A8A), // Neutralized gray
    onSecondary = Color.White,
    background = Color(0xFFF4F4F4), // Light gray
    surface = Color.White, // Pure white cards
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF333333),
    outline = Color(0xFFCCCCCC),
    inverseOnSurface = Color.White,
    inverseSurface = Color.Black,
    error = Color(0xFFD71921), // Nothing Red for errors
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E5),
    onErrorContainer = Color(0xFF800000),
    surfaceTint = Color.White
)

// PASTEL THEME (More dramatic with saturated pastels)
private val PastelDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE0E0E0), // Light gray for dark mode
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFFBA55D3),
    onPrimaryContainer = Color(0xFFF8E8FF),
    secondary = Color(0xFFFFB6C1), // Bright light pink
    onSecondary = Color(0xFF4A1A2E),
    background = Color(0xFF1A0F26), // Deeper purple background
    surface = Color(0xFF2F1F3D),    // Contrasting purple-gray cards
    onSurface = Color(0xFFF8E8FF),
    surfaceVariant = Color(0xFF3D2F4A),
    onSurfaceVariant = Color(0xFFE6CCFF),
    outline = Color(0xFF9966CC),
    inverseOnSurface = Color(0xFF1A0F26),
    inverseSurface = Color(0xFFF8E8FF),
    error = Color(0xFFFF69B4),
    onError = Color(0xFF3D1A1A),
    errorContainer = Color(0xFFFF1493),
    onErrorContainer = Color(0xFFFFE4E1),
    surfaceTint = Color(0xFF2F1F3D)
)

private val PastelLightColorScheme = lightColorScheme(
    primary = Color(0xFF1B1D1F), // Dark gray for light mode
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF8E8FF),
    onPrimaryContainer = Color(0xFF4B0082),
    secondary = Color(0xFFFFB6C1), // Light pink
    onSecondary = Color(0xFF4B0082),
    background = Color(0xFFF5D5E8), // Deeper pastel pink background
    surface = Color(0xFFFFFAFF),    // Ghost white cards
    onSurface = Color(0xFF4B0082),
    surfaceVariant = Color(0xFFFFF0F5),
    onSurfaceVariant = Color(0xFF8B008B),
    outline = Color(0xFFDA70D6),
    inverseOnSurface = Color(0xFFF5D5E8),
    inverseSurface = Color(0xFF4B0082),
    error = Color(0xFFFF1493),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E1),
    onErrorContainer = Color(0xFF8B008B),
    surfaceTint = Color(0xFFFFFAFF)
)

/**
 * Get the appropriate color scheme based on theme style and dark mode
 */
private fun getColorScheme(themeStyle: AppThemeStyle, isDark: Boolean) = when (themeStyle) {
    AppThemeStyle.CLASSIC -> if (isDark) ClassicDarkColorScheme else ClassicLightColorScheme
    AppThemeStyle.Y2K -> if (isDark) Y2KDarkColorScheme else Y2KLightColorScheme
    AppThemeStyle.NEON -> if (isDark) NeonDarkColorScheme else NeonLightColorScheme
    AppThemeStyle.AMOLED -> if (isDark) AmoledDarkColorScheme else AmoledLightColorScheme
    AppThemeStyle.PASTEL -> if (isDark) PastelDarkColorScheme else PastelLightColorScheme
}

// Legacy color schemes for backward compatibility
private val DarkColorScheme = ClassicDarkColorScheme
private val LightColorScheme = ClassicLightColorScheme

// Create placeholder instances for CompositionLocal defaults
// These will be replaced by actual injected instances in MainActivity
private fun createPlaceholderFontState(): FontState {
    // This is a placeholder that should never be used in practice
    // Real instances are injected via Hilt in MainActivity
    throw IllegalStateException("FontState should be provided via dependency injection")
}

private fun createPlaceholderThemeState(): ThemeState {
    // This is a placeholder that should never be used in practice
    // Real instances are injected via Hilt in MainActivity
    throw IllegalStateException("ThemeState should be provided via dependency injection")
}

val LocalFontState = staticCompositionLocalOf { createPlaceholderFontState() }
val LocalThemeState = staticCompositionLocalOf { createPlaceholderThemeState() }

/**
 * Modular theme composable that supports multiple theme styles
 * with both light and dark variants
 */
@Composable
fun AppTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.CLASSIC,
    darkModeEnabled: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkModeEnabled) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> getColorScheme(themeStyle, darkModeEnabled)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Only set system bar icon colors, keep bars transparent
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkModeEnabled
                isAppearanceLightNavigationBars = !darkModeEnabled
            }
        }
    }

    // Use default Material3 Typography since we don't have FontState here
    val typography = Material3Typography()

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = Shapes,
        content = content
    )
}

/**
 * Legacy theme composable for backward compatibility
 * Uses the existing ThemeState and FontState system
 */
@Composable
fun GlyphZenTheme(
    themeState: ThemeState,
    fontState: FontState,
    dynamicColor: Boolean = false, // Disable dynamic color to ensure our custom surface colors are used
    content: @Composable () -> Unit
) {
    val darkTheme = themeState.isDarkTheme
    val themeStyle = themeState.themeStyle

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> getColorScheme(themeStyle, darkTheme)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Only set system bar icon colors, keep bars transparent
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val typography = createTypography(
        titleFont = fontState.getTitleFont(),
        bodyFont = fontState.getBodyFont()
    )

    CompositionLocalProvider(
        LocalFontState provides fontState,
        LocalThemeState provides themeState
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = Shapes,
            content = content
        )
    }
} 