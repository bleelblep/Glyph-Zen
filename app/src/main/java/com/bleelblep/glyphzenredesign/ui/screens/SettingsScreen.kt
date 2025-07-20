package com.bleelblep.glyphzenredesign.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import com.bleelblep.glyphzenredesign.ui.theme.FontVariant
import com.bleelblep.glyphzenredesign.ui.theme.FontState
import com.bleelblep.glyphzenredesign.ui.theme.LocalFontState
import com.bleelblep.glyphzenredesign.ui.theme.ThemeState
import com.bleelblep.glyphzenredesign.ui.theme.LocalThemeState
import com.bleelblep.glyphzenredesign.ui.theme.AppThemeStyle
import com.bleelblep.glyphzenredesign.ui.theme.NothingRed
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import androidx.activity.compose.BackHandler
import com.bleelblep.glyphzenredesign.ui.components.*
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.lerp
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import com.bleelblep.glyphzenredesign.ui.utils.HapticUtils
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.util.Log

/**
 * Settings screen for the GlyphZen app.
 * Allows users to modify app preferences and view app information.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onHiddenSettingsAccess: (() -> Unit)? = null,
    onThemeSettingsClick: () -> Unit = {},
    onVibrationSettingsClick: () -> Unit = {},
    settingsRepository: SettingsRepository
) {
    val fontState = LocalFontState.current
    val themeState = LocalThemeState.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val backgroundColorMain = MaterialTheme.colorScheme.background

    val versionInfo = remember {
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            "${packageInfo.versionName} (${packageInfo.longVersionCode})"
        } catch (e: Exception) {
            "Unknown Version"
        }
    }

    // Create scroll state for the LazyColumn
    val scrollState = rememberLazyListState()

    // Simple and precise scroll detection - transparent ONLY when exactly at original position
    val isScrolled by remember {
        derivedStateOf {
            scrollState.firstVisibleItemIndex > 0 || scrollState.firstVisibleItemScrollOffset > 0
        }
    }
    
    val appBarBackgroundColor = if (isScrolled) {
        MaterialTheme.colorScheme.surface // Solid when any scroll at all
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.0f) // Transparent only when exactly at original position
    }

    // Handle back press
    BackHandler {
        onBackClick()
    }

    // Handle font toggle with haptic feedback
    val handleFontToggle = {
        try {
            HapticUtils.triggerLightFeedback(haptic, context)
            fontState.toggleFontVariant()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Handle theme toggle with haptic feedback
    val handleThemeToggle = {
        try {
            HapticUtils.triggerLightFeedback(haptic, context)
            themeState.toggleTheme()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Scaffold(
        topBar = {
            TransparentTopAppBar(
                title = "Settings",
                onBackClick = onBackClick,
                scrollState = scrollState
            )
        },
        containerColor = backgroundColorMain,
        contentWindowInsets = WindowInsets(0.dp)
    ) { paddingValues ->
        LazyColumn(
            state = scrollState, // Use the scroll state
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColorMain),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 16.dp,
                bottom = paddingValues.calculateBottomPadding() + WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            // Optimize for smooth scrolling
            userScrollEnabled = true
        ) {
            // Typography Settings Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Typography",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (fontState.currentVariant == FontVariant.HEADLINE)
                                    "NType Headline"
                                else
                                    "NDot 57 Caps",
                                style = MaterialTheme.typography.bodyMedium,
                                letterSpacing = 0.5.sp
                            )
                        }

                        MorphingToggleButton(
                            checked = fontState.currentVariant == FontVariant.NDOT,
                            onCheckedChange = {
                                HapticUtils.triggerLightFeedback(haptic, context)
                                fontState.toggleFontVariant()
                            },
                            enabledIcon = {
                                Text(
                                    text = "N",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            disabledIcon = {
                                Text(
                                    text = "T",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.surface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }
            }

            // Theme Settings Card  
            item {
                var offsetX by remember { mutableStateOf(0f) }
                val configuration = LocalConfiguration.current
                val density = LocalDensity.current
                
                // Calculate half screen width as threshold
                val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
                val dragThreshold = screenWidthPx / 2f

                // Track if threshold was met
                var thresholdMet by remember { mutableStateOf(false) }

                // Animate the offset back to center when released
                val animatedOffsetX by animateFloatAsState(
                    targetValue = offsetX,
                    animationSpec = if (thresholdMet) {
                        // Fast, non-bouncy animation when threshold is met
                        tween(
                            durationMillis = 200,
                            easing = FastOutLinearInEasing
                        )
                    } else {
                        // Spring animation when threshold is not met
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    },
                    label = "themeDragOffset",
                    finishedListener = { finalValue ->
                        // Only trigger navigation after animation completes and we're at center
                        if (thresholdMet && finalValue == 0f) {
                            HapticUtils.triggerMediumFeedback(haptic, context)
                            onThemeSettingsClick()
                            thresholdMet = false
                        }
                    }
                )

                // Calculate progress based on drag distance (half screen width)
                val dragProgress = (kotlin.math.abs(animatedOffsetX) / dragThreshold).coerceIn(0f, 1f)

                // Animate background color
                val backgroundColor by animateColorAsState(
                    targetValue = lerp(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer,
                        dragProgress
                    ),
                    animationSpec = tween(300),
                    label = "themeBackgroundColor"
                )

                // Animate elevation
                val animatedElevation by animateDpAsState(
                    targetValue = (1 + dragProgress * 8).dp,
                    animationSpec = tween(300),
                    label = "themeElevation"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { _ ->
                                    // Light feedback on drag start
                                    HapticUtils.triggerLightFeedback(haptic, context)
                                },
                                onDragEnd = {
                                    // Check if threshold was met
                                    thresholdMet = kotlin.math.abs(offsetX) >= dragThreshold
                                    // Always snap back to center
                                    offsetX = 0f
                                }
                            ) { _, dragAmount ->
                                offsetX += dragAmount.x
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = backgroundColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = animatedElevation),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Theme",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (themeState.isDarkTheme) "Dark Mode" else "Light Mode",
                                style = MaterialTheme.typography.bodyMedium,
                                letterSpacing = 0.5.sp
                            )
                        }

                        MorphingToggleButton(
                            checked = themeState.isDarkTheme,
                            onCheckedChange = {
                                HapticUtils.triggerLightFeedback(haptic, context)
                                themeState.toggleTheme()
                            },
                            enabledIcon = {
                                Text(
                                    text = "🌕",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            disabledIcon = {
                                Text(
                                    text = "☀️",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        )
                    }
                }
            }

            // Vibration Settings Card
            /*
            item {
                var offsetX by remember { mutableStateOf(0f) }
                val configuration = LocalConfiguration.current
                val density = LocalDensity.current
                
                // Calculate half screen width as threshold
                val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
                val dragThreshold = screenWidthPx / 2f

                // Track if threshold was met
                var thresholdMet by remember { mutableStateOf(false) }

                // Animate the offset back to center when released
                val animatedOffsetX by animateFloatAsState(
                    targetValue = offsetX,
                    animationSpec = if (thresholdMet) {
                        // Fast, non-bouncy animation when threshold is met
                        tween(
                            durationMillis = 200,
                            easing = FastOutLinearInEasing
                        )
                    } else {
                        // Spring animation when threshold is not met
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    },
                    label = "vibrationDragOffset",
                    finishedListener = { finalValue ->
                        // Only trigger navigation after animation completes and we're at center
                        if (thresholdMet && finalValue == 0f) {
                            HapticUtils.triggerMediumFeedback(haptic, context)
                            onVibrationSettingsClick()
                            thresholdMet = false
                        }
                    }
                )

                // Calculate progress based on drag distance (half screen width)
                val dragProgress = (kotlin.math.abs(animatedOffsetX) / dragThreshold).coerceIn(0f, 1f)

                // Animate background color
                val backgroundColor by animateColorAsState(
                    targetValue = lerp(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer,
                        dragProgress
                    ),
                    animationSpec = tween(300),
                    label = "vibrationBackgroundColor"
                )

                // Animate elevation
                val animatedElevation by animateDpAsState(
                    targetValue = (1 + dragProgress * 8).dp,
                    animationSpec = tween(300),
                    label = "vibrationElevation"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { _ ->
                                    // Light feedback on drag start
                                    HapticUtils.triggerLightFeedback(haptic, context)
                                },
                                onDragEnd = {
                                    // Check if threshold was met
                                    thresholdMet = kotlin.math.abs(offsetX) >= dragThreshold
                                    // Always snap back to center
                                    offsetX = 0f
                                }
                            ) { _, dragAmount ->
                                offsetX += dragAmount.x
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = backgroundColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = animatedElevation),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Vibration",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Customize haptic feedback",
                                style = MaterialTheme.typography.bodyMedium,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = when (themeState.themeStyle) {
                                AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                                AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                                AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            */

            // Completion Sound Settings Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Completion Sound",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Play sound when breathing cycle ends",
                                style = MaterialTheme.typography.bodyMedium,
                                letterSpacing = 0.5.sp
                            )
                        }

                        var completionSoundEnabled by remember { 
                            mutableStateOf(settingsRepository.getCompletionSoundEnabled()) 
                        }
                        
                        // Update state when settings change
                        LaunchedEffect(Unit) {
                            completionSoundEnabled = settingsRepository.getCompletionSoundEnabled()
                        }
                        
                        MorphingToggleButton(
                            checked = completionSoundEnabled,
                            onCheckedChange = { enabled ->
                                HapticUtils.triggerLightFeedback(haptic, context)
                                settingsRepository.saveCompletionSoundEnabled(enabled)
                                completionSoundEnabled = enabled
                            },
                            enabledIcon = {
                                Text(
                                    text = "🔊",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            disabledIcon = {
                                Text(
                                    text = "🔇",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        )
                    }
                }
            }

            // Ambient Sound Settings Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Ambient Sound",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Play babbling brook during breathing sessions",
                                style = MaterialTheme.typography.bodyMedium,
                                letterSpacing = 0.5.sp
                            )
                        }

                        var ambientSoundEnabled by remember { 
                            mutableStateOf(settingsRepository.getAmbientSoundEnabled()) 
                        }
                        
                        // Update state when settings change
                        LaunchedEffect(Unit) {
                            ambientSoundEnabled = settingsRepository.getAmbientSoundEnabled()
                        }
                        
                        MorphingToggleButton(
                            checked = ambientSoundEnabled,
                            onCheckedChange = { enabled ->
                                HapticUtils.triggerLightFeedback(haptic, context)
                                settingsRepository.saveAmbientSoundEnabled(enabled)
                                ambientSoundEnabled = enabled
                            },
                            enabledIcon = {
                                Text(
                                    text = "🌊",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            disabledIcon = {
                                Text(
                                    text = "🔇",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        )
                    }
                }
            }

            // App Info Section Header
            item {
                HomeSectionHeader(
                    title = "App Information",
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                )
            }

            // App Info Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = when (themeState.themeStyle) {
                                    AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                                    AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                                    AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(24.dp)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = "GlyphZen",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "v$versionInfo (BETA)",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "This release is currently in beta and has not yet been tested on Nothing Phone (2a) and (3a) models.",
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Requires Android 14+",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // About Card with Hidden Settings Access
            item {
                HiddenSettingsDragCard(
                    onHiddenSettingsAccess = onHiddenSettingsAccess
                )
            }

            // Attribution Section Header
            item {
                HomeSectionHeader(
                    title = "Attribution",
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                )
            }

            // Attribution Card
            item {
                AttributionCard()
            }
        }
    }
}

/**
 * About card with hidden drag interaction for accessing developer settings
 * Requires horizontal drag with specific distance to trigger hidden menu
 */
@Composable
private fun HiddenSettingsDragCard(
    onHiddenSettingsAccess: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val themeState = LocalThemeState.current
    
    // Calculate half screen width as threshold
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val dragThreshold = screenWidthPx / 2f

    // Track if threshold was met
    var thresholdMet by remember { mutableStateOf(false) }

    // Animate the offset back to center when released
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = if (thresholdMet) {
            // Fast, non-bouncy animation when threshold is met
            tween(
                durationMillis = 200,
                easing = FastOutLinearInEasing
            )
        } else {
            // Spring animation when threshold is not met
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        },
        label = "hiddenDragOffset",
        finishedListener = { finalValue ->
            // Only trigger callback after animation completes and we're at center
            if (thresholdMet && finalValue == 0f && onHiddenSettingsAccess != null) {
                HapticUtils.triggerMediumFeedback(haptic, context)
                onHiddenSettingsAccess()
                thresholdMet = false
            }
        }
    )

    // Calculate progress based on drag distance (half screen width)
    val dragProgress = (kotlin.math.abs(animatedOffsetX) / dragThreshold).coerceIn(0f, 1f)

    // Animate background color
    val backgroundColor by animateColorAsState(
        targetValue = lerp(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.primaryContainer,
            dragProgress
        ),
        animationSpec = tween(300),
        label = "backgroundColor"
    )

    // Animate elevation
    val animatedElevation by animateDpAsState(
        targetValue = (1 + dragProgress * 8).dp,
        animationSpec = tween(300),
        label = "elevation"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { _ ->
                        // Light feedback on drag start
                        HapticUtils.triggerLightFeedback(haptic, context)
                    },
                    onDragEnd = {
                        // Check if threshold was met
                        thresholdMet = kotlin.math.abs(offsetX) >= dragThreshold
                        // Always snap back to center
                        offsetX = 0f
                    }
                ) { _, dragAmount ->
                    offsetX += dragAmount.x
                }
            },
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = animatedElevation),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = when (themeState.themeStyle) {
                        AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                        AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                        AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                // Show drag progress
                if (dragProgress > 0.3f) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(dragProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Transform your Nothing phone's Glyph lights into a calming guide for mindful breathing. Glyph Zen uses the unique Glyph interface to lead you through soothing breathing exercises—helping you relax, refocus, and find your zen.",
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 20.sp
            )
        }
    }
}

/**
 * Attribution card displaying credits for third-party resources
 */
@Composable
private fun AttributionCard(
    modifier: Modifier = Modifier
) {
    val themeState = LocalThemeState.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Audio: p_waveB_m11.aiff by hanstimm -- https://freesound.org/s/18368/ -- License: Attribution NonCommercial 4.0\n\nAudio: babbling-brook_a-minute-of-VT-Zen.ogg by ibisradio -- https://freesound.org/s/339711/ -- License: Creative Commons 0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                lineHeight = 16.sp
            )
        }
    }
} 