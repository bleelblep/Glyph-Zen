package com.bleelblep.glyphzenredesign.ui.components

import android.content.Context
import android.os.PowerManager
import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.window.DialogProperties
import com.bleelblep.glyphzenredesign.ui.theme.GlyphZenRed
import com.bleelblep.glyphzenredesign.ui.theme.LocalFontState
import com.bleelblep.glyphzenredesign.ui.theme.NothingRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import com.bleelblep.glyphzenredesign.glyph.GlyphAnimationManager
import dagger.hilt.android.EntryPointAccessors
import com.bleelblep.glyphzenredesign.di.GlyphComponent
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import android.util.Log
import androidx.compose.animation.ExperimentalAnimationApi
import com.bleelblep.glyphzenredesign.ui.utils.HapticUtils
import com.bleelblep.glyphzenredesign.ui.theme.LocalThemeState
import com.bleelblep.glyphzenredesign.ui.theme.AppThemeStyle

/**
 * Home-specific card templates for the GlyphZen app
 * These templates are optimized for the main homepage layout and interactions
 */

/**
 * Toggle card template for switches and boolean controls
 */
@Composable
fun ToggleCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    statusText: (Boolean) -> String = { if (it) "Enabled" else "Disabled" },
    customContent: (@Composable ColumnScope.() -> Unit)? = null,
    @DrawableRes illustrationRes: Int? = null
) {
    ContentCard(
        title = title,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp)
    ) {
        // Toggle section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusText(checked),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }

        // Custom content section
        if (customContent != null) {
            Spacer(modifier = Modifier.weight(1f))
            customContent()
        }

        // Illustration section
        if (illustrationRes != null) {
            if (customContent == null) {
                Spacer(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = illustrationRes),
                    contentDescription = "Illustration for $title",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

/**
 * Feature card template for action-based cards with icons
 */
@Composable
fun FeatureCard(
    title: String,
    description: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Int = 32,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    iconTint: Color? = null
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val themeState = LocalThemeState.current
    var isPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy),
        label = "pressScale"
    )

    ContentCard(
        modifier = modifier
            .scale(pressScale),
        onClick = {
            isPressed = true
            HapticUtils.triggerLightFeedback(haptic, context)
            onClick()
            // Reset pressed state after animation
            kotlinx.coroutines.GlobalScope.launch {
                kotlinx.coroutines.delay(150)
                isPressed = false
            }
        },
        contentPadding = contentPadding
    ) {
        Icon(
            painter = icon,
            contentDescription = title,
            tint = iconTint ?: if (title.contains("Breathing", ignoreCase = true) && themeState.themeStyle == AppThemeStyle.CLASSIC) 
                Color(0xFF674FA3) 
            else 
                MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(iconSize.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Square feature card template for grid layouts
 */
@Composable
fun SquareFeatureCard(
    title: String,
    description: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Int = 40,
    isServiceActive: Boolean = true,
    breathingPattern: BreathingPattern = BreathingPattern.BoxBreathing
) {
    var isPressed by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val glyphAnimationManager = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            GlyphComponent::class.java
        ).glyphAnimationManager()
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scale",
        finishedListener = { finalValue ->
            // When scale animation completes and we're pressed down (scale = 0.95f)
            if (finalValue == 0.95f && isPressed && isServiceActive) {
                // Animation finished, add small pause to let user see the press state
                coroutineScope.launch {
                    kotlinx.coroutines.delay(150) // Brief pause after animation completes
                    showDialog = true
                    isPressed = false
                }
            }
        }
    )

    val alpha by animateFloatAsState(
        targetValue = if (isServiceActive) 1f else 0.3f,
        animationSpec = tween(300),
        label = "alpha"
    )

    // Handle press animation and dialog timing
    LaunchedEffect(isPressed) {
        if (isPressed && !isServiceActive) {
            // Brief animation then trigger onClick for toast
            delay(150)
            isPressed = false
            onClick()
        }
    }

    FeatureCard(
        title = title,
        description = description,
        icon = icon,
        onClick = {
            if (!isPressed) { // Prevent multiple rapid clicks
                isPressed = true
            }
        },
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(alpha),
        iconSize = iconSize,
        contentPadding = PaddingValues(16.dp)
    )

    // Multi-stage confirmation dialog
    if (showDialog && isServiceActive) {
        FeatureConfirmationDialog(
            title = title,
            description = description,
            onConfirm = { progressCallback ->
                // Start the animation and handle progress
                coroutineScope.launch {
                    try {
                        // Start with 0 progress
                        progressCallback(0f)
                        
                        // Start the animation
                        onClick.invoke()
                        
                        // Wait for animation to complete
                        // The animation manager will handle the actual completion
                        // We just need to wait for it to finish
                        while (glyphAnimationManager.isAnimationActive()) {
                            delay(100) // Check every 100ms
                        }
                        
                        // Animation is complete
                        progressCallback(1f)
                    } catch (e: Exception) {
                        // Handle any errors
                        showDialog = false
                    }
                }
            },
            onDismiss = { showDialog = false },
            breathingPattern = breathingPattern
        )
    }
}

/**
 * Wide feature card template for full-width actions
 */
@Composable
fun WideFeatureCard(
    title: String,
    description: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Int = 140,
    iconSize: Int = 32,
    isServiceActive: Boolean = true
) {
    var isPressed by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var selectedTechnique by remember { mutableStateOf<BreathingPattern?>(null) }
    val themeState = LocalThemeState.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scale",
        finishedListener = { finalValue ->
            if (finalValue == 0.95f && isPressed && isServiceActive) {
                selectedTechnique = null // Reset selection when dialog opens
                    showDialog = true
                    isPressed = false
            }
        }
    )

    val alpha by animateFloatAsState(
        targetValue = if (isServiceActive) 1f else 0.3f,
        animationSpec = tween(300),
        label = "alpha"
    )

    LaunchedEffect(isPressed) {
        if (isPressed && !isServiceActive) {
            delay(150)
            isPressed = false
            onClick()
        }
    }

    FeatureCard(
        title = title,
        description = description,
        icon = icon,
        onClick = {
            if (!isPressed) {
                isPressed = true
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(alpha),
        iconSize = iconSize,
        contentPadding = PaddingValues(16.dp)
    )

    if (showDialog && isServiceActive) {
        AlertDialog(
            onDismissRequest = { /* Prevent dismissal */ },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),
            title = {
                Text(
                    text = "Breathing Techniques",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (selectedTechnique == null) {
                        Text(
                            text = "Select a breathing technique below to learn more about its steps, benefits, and how to practice it effectively.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = when (selectedTechnique) {
                                    is BreathingPattern.BoxBreathing -> "Box breathing is a technique used by Navy SEALs to maintain calm and focus. The pattern consists of equal duration for inhale, hold, exhale, and hold. This technique helps regulate breathing and reduce stress."
                                    is BreathingPattern.Breathing478 -> "The 4-7-8 breathing technique, developed by Dr. Andrew Weil, helps reduce anxiety and promote sleep. This technique is particularly effective for managing stress and improving sleep quality."
                                    else -> ""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = "Steps:",
                                style = MaterialTheme.typography.titleMedium,
                                color = when (themeState.themeStyle) {
                                    AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.primary
                                    AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                                    AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            when (selectedTechnique) {
                                is BreathingPattern.BoxBreathing -> {
                                    Text(
                                        text = "1. Inhale slowly through your nose for 4 seconds\n" +
                                              "2. Hold your breath for 4 seconds\n" +
                                              "3. Exhale slowly through your mouth for 4 seconds\n" +
                                              "4. Hold your breath for 4 seconds\n" +
                                              "5. Repeat the cycle",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                is BreathingPattern.Breathing478 -> {
                                    Text(
                                        text = "1. Place the tip of your tongue against the roof of your mouth\n" +
                                              "2. Inhale quietly through your nose for 4 seconds\n" +
                                              "3. Hold your breath for 7 seconds\n" +
                                              "4. Exhale completely through your mouth for 8 seconds\n" +
                                              "5. Repeat the cycle",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                else -> {}
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Technique selection buttons in a row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Box Breathing Button
                        Button(
                            onClick = { selectedTechnique = BreathingPattern.BoxBreathing },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedTechnique == BreathingPattern.BoxBreathing) 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.primaryContainer
                                        AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                else 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.Y2K -> MaterialTheme.colorScheme.surfaceVariant
                                        AppThemeStyle.NEON -> MaterialTheme.colorScheme.primaryContainer
                                        AppThemeStyle.CLASSIC -> Color(0xFFE3DCEC)
                                        AppThemeStyle.AMOLED -> Color.Transparent
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                contentColor = if (selectedTechnique == BreathingPattern.BoxBreathing) 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.onPrimaryContainer
                                        AppThemeStyle.CLASSIC -> Color.White
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                else 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.Y2K -> MaterialTheme.colorScheme.onSurfaceVariant
                                        AppThemeStyle.NEON -> MaterialTheme.colorScheme.onPrimaryContainer
                                        AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                        AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                            ),
                            border = if (selectedTechnique == BreathingPattern.BoxBreathing && themeState.themeStyle == AppThemeStyle.AMOLED) 
                                BorderStroke(1.dp, Color.White)
                            else 
                                null
                        ) {
                            Text(
                                text = "Box",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // 4-7-8 Breathing Button
                        Button(
                            onClick = { selectedTechnique = BreathingPattern.Breathing478 },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedTechnique == BreathingPattern.Breathing478) 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.primaryContainer
                                        AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                else 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.Y2K -> MaterialTheme.colorScheme.surfaceVariant
                                        AppThemeStyle.NEON -> MaterialTheme.colorScheme.primaryContainer
                                        AppThemeStyle.CLASSIC -> Color(0xFFE3DCEC)
                                        AppThemeStyle.AMOLED -> Color.Transparent
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                contentColor = if (selectedTechnique == BreathingPattern.Breathing478) 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.onPrimaryContainer
                                        AppThemeStyle.CLASSIC -> Color.White
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                else 
                                    when (themeState.themeStyle) {
                                        AppThemeStyle.Y2K -> MaterialTheme.colorScheme.onSurfaceVariant
                                        AppThemeStyle.NEON -> MaterialTheme.colorScheme.onPrimaryContainer
                                        AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                                        AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                            ),
                            border = if (selectedTechnique == BreathingPattern.Breathing478 && themeState.themeStyle == AppThemeStyle.AMOLED) 
                                BorderStroke(1.dp, Color.White)
                            else 
                                null
                        ) {
                            Text(
                                text = "4-7-8",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Close button
                    Button(
                        onClick = { showDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (themeState.themeStyle) {
                                AppThemeStyle.AMOLED -> Color(0xFF38393B)
                                AppThemeStyle.CLASSIC -> Color(0xFFFFDBD7)
                                AppThemeStyle.NEON -> Color(0xFF00FF00)
                                else -> MaterialTheme.colorScheme.errorContainer
                            },
                            contentColor = when (themeState.themeStyle) {
                                AppThemeStyle.AMOLED -> Color.White
                                AppThemeStyle.CLASSIC -> Color(0xFF000000)
                                AppThemeStyle.NEON -> Color.Black
                                else -> Color(0xFF000000)
                            }
                        )
                    ) {
                        Text("Close")
                    }
                }
            },
            dismissButton = {},
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

/**
 * Section header for grouping cards
 */
@Composable
fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(start = 8.dp, bottom = 8.dp, top = 8.dp)
    )
}

/**
 * Feature grid layout for organizing multiple feature cards
 */
@Composable
fun FeatureGrid(
    modifier: Modifier = Modifier,
    spacing: Int = 16,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.dp),
        content = content
    )
}

/**
 * Main glyph control card template (specialized for the main toggle)
 * Inspired by Nothing OS interface design with Material You theming
 * Features a morphing button with repositioned text elements
 */
@Composable
fun GlyphControlCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null
) {
    // Use Material You colors with proper theme support
    val backgroundColor = MaterialTheme.colorScheme.surface

    val textColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = modifier.height(120.dp),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // Service status text - top left
            Text(
                text = "Service is ${if (enabled) "Active" else "Inactive"}",
                style = MaterialTheme.typography.headlineSmall,
                color = textColor,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopStart)
            )

            // Glyph lights label - bottom left
            Text(
                text = "GLYPH LIGHTS",
                style = MaterialTheme.typography.bodyMedium,
                color = textColor.copy(alpha = 0.8f),
                letterSpacing = 0.5.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomStart)
            )

            // Morphing toggle button - top right
            MorphingToggleButton(
                checked = enabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

/**
 * Reusable morphing toggle button component
 * Features smooth shape transitions and consistent theming
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MorphingToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabledIcon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Enabled",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    },
    disabledIcon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Disabled",
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val width by animateDpAsState(
        targetValue = if (checked) 60.dp else 88.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "width"
    )

    val height by animateDpAsState(
        targetValue = if (checked) 60.dp else 40.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "height"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (checked) 30.dp else 12.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "cornerRadius"
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (checked) {
            NothingRed // Using Nothing Red color
        } else {
            Color(0xFF9E9E9E) // Static gray color
        },
        animationSpec = tween(durationMillis = 300),
        label = "backgroundColor"
    )

    var isPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy),
        label = "pressScale"
    )

    val activeScale by animateFloatAsState(
        targetValue = if (checked) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "activeScale"
    )

    val totalScale = pressScale * activeScale

    Box(
        modifier = modifier
            .size(width, height)
            .scale(totalScale)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                try {
                    isPressed = true
                    HapticUtils.triggerLightFeedback(haptic, context)
                    onCheckedChange(!checked)
                    scope.launch {
                        delay(120)
                        isPressed = false
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = checked,
            transitionSpec = {
                scaleIn(tween(200)) + fadeIn() with fadeOut()
            },
            label = "iconTransition"
        ) { isChecked ->
            if (isChecked) {
                enabledIcon()
            } else {
                disabledIcon()
            }
        }
    }
}

/**
 * Dialog states for the transition system
 */
enum class DialogState {
    CONFIRMATION,
    COUNTDOWN,
    ANIMATION_PROGRESS
}

/**
 * Manages breathing cycle calculations for different breathing patterns
 */
sealed class BreathingPattern {
    abstract val inhaleDuration: Long
    abstract val firstHoldDuration: Long  // Hold after inhale
    abstract val exhaleDuration: Long
    abstract val secondHoldDuration: Long  // Hold after exhale
    
    val totalCycleDuration: Long
        get() = inhaleDuration + firstHoldDuration + exhaleDuration + secondHoldDuration
    
    object BoxBreathing : BreathingPattern() {
        override val inhaleDuration = 4000L      // 4 seconds inhale
        override val firstHoldDuration = 4000L   // 4 seconds hold after inhale
        override val exhaleDuration = 4000L      // 4 seconds exhale
        override val secondHoldDuration = 4000L  // 4 seconds hold after exhale
    }
    
    object Breathing478 : BreathingPattern() {
        override val inhaleDuration = 4000L      // 4 seconds inhale
        override val firstHoldDuration = 7000L   // 7 seconds hold after inhale
        override val exhaleDuration = 8000L      // 8 seconds exhale
        override val secondHoldDuration = 0L     // No hold after exhale for 4-7-8
    }
}

/**
 * Manages breathing cycle state and calculations
 */
class BreathingCycleManager(
    private val pattern: BreathingPattern,
    private val totalCycles: Int,
    private val speedMultiplier: Float = 1f
) {
    /**
     * Calculate cycle information based on elapsed time
     * @param elapsedTime Time elapsed in milliseconds
     * @return Pair of (currentCycle, cycleProgress)
     */
    fun calculateCycleState(elapsedTime: Long): Pair<Int, Float> {
        val cycleDuration = pattern.totalCycleDuration
        val totalDuration = cycleDuration * totalCycles
        
        // Apply speed multiplier to elapsed time
        val adjustedElapsedTime = (elapsedTime * speedMultiplier).toLong()
        
        // Calculate raw cycle number (can be fractional)
        val rawCycle = (adjustedElapsedTime.toFloat() / cycleDuration)
        
        // Calculate current cycle (1-based)
        val currentCycle = (rawCycle + 1).toInt().coerceAtMost(totalCycles)
        
        // Calculate progress within current cycle (0.0 to 1.0)
        val cycleProgress = (rawCycle - (currentCycle - 1)).coerceIn(0f, 1f)
        
        return Pair(currentCycle, cycleProgress)
    }
}

/**
 * State class for managing animation cycles
 */
data class CycleState(
    val totalCycles: Int,
    val currentCycle: Int = 0,
    val cycleProgress: Float = 0f,
    val speedMultiplier: Float = 1f,
    private val breathingPattern: BreathingPattern = BreathingPattern.BoxBreathing
) {
    private val cycleManager = BreathingCycleManager(breathingPattern, totalCycles, speedMultiplier)
    
    /**
     * Updates the cycle state based on elapsed time
     * @param elapsedTime Time elapsed in milliseconds
     * @return Updated CycleState
     */
    fun updateFromElapsedTime(elapsedTime: Long): CycleState {
        val (currentCycle, cycleProgress) = cycleManager.calculateCycleState(elapsedTime)
        return copy(
            currentCycle = currentCycle,
            cycleProgress = cycleProgress
        )
    }

    /**
     * Gets the display text for the current cycle
     */
    fun getCycleText(): String = "Cycle $currentCycle of $totalCycles"
}

/**
 * Multi-stage confirmation dialog with instant state transitions
 * Shows confirmation -> countdown -> animation progress stages
 */
@Composable
fun FeatureConfirmationDialog(
    title: String,
    description: String,
    onConfirm: suspend (onProgressUpdate: (Float) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    initialDialogState: DialogState = DialogState.CONFIRMATION,
    modifier: Modifier = Modifier,
    customButtons: (@Composable () -> Unit)? = null,
    isTestMode: Boolean = false,
    cycleSpeedMultiplier: Float = 1f,
    breathingPattern: BreathingPattern = BreathingPattern.BoxBreathing
) {
    val themeState = LocalThemeState.current
    // Get the appropriate description based on the breathing pattern
    val patternDescription = when (breathingPattern) {
        is BreathingPattern.BoxBreathing -> "Box breathing is a technique used by Navy SEALs to maintain calm and focus."
        is BreathingPattern.Breathing478 -> "The 4-7-8 breathing technique, developed by Dr. Andrew Weil, helps reduce anxiety and promote sleep."
    }

    var dialogState by remember { mutableStateOf(initialDialogState) }
    var countdownValue by remember { mutableStateOf(5) }
    var animationProgress by remember { mutableStateOf(0f) }
    var isAnimationComplete by remember { mutableStateOf(false) }
    var cycleState by remember { 
        mutableStateOf(CycleState(
            totalCycles = 3,
            speedMultiplier = cycleSpeedMultiplier,
            breathingPattern = breathingPattern
        ))
    }
    var startTime by remember { mutableStateOf(0L) }
    
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val glyphAnimationManager = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            GlyphComponent::class.java
        ).glyphAnimationManager()
    }
    
    // Wakelock management
    val wakeLock = remember {
        (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, "GlyphZen:AnimationWakelock")
    }

    // Handle countdown state
    LaunchedEffect(dialogState) {
        if (dialogState == DialogState.COUNTDOWN) {
            // Countdown from 5 to 1
            for (i in 5 downTo 1) {
                countdownValue = i
                delay(1000)
            }
            // Only move to animation progress if not in test mode
            if (!isTestMode) {
                dialogState = DialogState.ANIMATION_PROGRESS
                // Acquire wakelock before starting animation
                try {
                    if (!wakeLock.isHeld) {
                        wakeLock.acquire(10*60*1000L /*10 minutes*/)
                    }
                } catch (e: Exception) {
                    Log.e("FeatureConfirmationDialog", "Failed to acquire wakelock: ${e.message}")
                }
                // Start the animation
                onConfirm { progress ->
                    animationProgress = progress
                    // Update cycle state with the new progress
                    cycleState = cycleState.updateFromElapsedTime(System.currentTimeMillis() - startTime)
                    if (progress >= 1.0f) {
                        isAnimationComplete = true
                        coroutineScope.launch {
                            delay(1500) // Show completion for a moment
                            try {
                                if (wakeLock.isHeld) {
                                    wakeLock.release()
                                }
                            } catch (e: Exception) {
                                // Ignore errors
                            }
                            onDismiss()
                        }
                    }
                    Unit // Explicitly return Unit to fix compilation error
                }
            }
        }
    }

    // Update cycle state based on elapsed time
    LaunchedEffect(dialogState) {
        if (dialogState == DialogState.ANIMATION_PROGRESS) {
            startTime = System.currentTimeMillis()
            while (!isAnimationComplete) {
                val elapsedTime = System.currentTimeMillis() - startTime
                cycleState = cycleState.updateFromElapsedTime(elapsedTime)
                delay(100) // Update every 100ms
            }
        }
    }

    // Single dialog container with crossfading content
    AlertDialog(
        onDismissRequest = {
            // Make all dialog states modal - no dismissal via outside tap or back button
        },
        title = {
            Text(
                text = when (dialogState) {
                    DialogState.CONFIRMATION -> "Start $title?"
                    DialogState.COUNTDOWN -> "Starting $title"
                    DialogState.ANIMATION_PROGRESS -> if (isAnimationComplete) "$title Complete!" else "Running $title"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Crossfade(
                targetState = dialogState,
                animationSpec = tween(200),
                label = "DialogContentTransition"
            ) { state ->
                when (state) {
                    DialogState.CONFIRMATION -> {
                        ConfirmationDialogBody(
                            description = patternDescription,
                            onContinue = {
                                dialogState = DialogState.COUNTDOWN
                            },
                            onCancel = onDismiss
                        )
                    }
                    
                    DialogState.COUNTDOWN -> {
                        CountdownDialogBody(
                            countdownValue = countdownValue
                        )
                    }
                    
                    DialogState.ANIMATION_PROGRESS -> {
                        AnimationProgressDialogBody(
                            progress = animationProgress,
                            isComplete = isAnimationComplete,
                            cycleState = cycleState
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (dialogState) {
                DialogState.CONFIRMATION -> {
                    if (isTestMode && customButtons != null) {
                        customButtons()
                    } else {
                        ConfirmationButtons(
                            onContinue = {
                                dialogState = DialogState.COUNTDOWN
                            },
                            onCancel = onDismiss
                        )
                    }
                }
                DialogState.COUNTDOWN -> {
                    Button(
                        onClick = {
                            try {
                                if (wakeLock.isHeld) {
                                    wakeLock.release()
                                }
                            } catch (e: Exception) {
                                // Ignore errors
                            }
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (themeState.themeStyle) {
                                AppThemeStyle.AMOLED -> Color(0xFF38393B)
                                AppThemeStyle.CLASSIC -> Color(0xFFFFDBD7)
                                AppThemeStyle.NEON -> Color(0xFF00FF00)
                                else -> MaterialTheme.colorScheme.errorContainer
                            },
                            contentColor = when (themeState.themeStyle) {
                                AppThemeStyle.AMOLED -> Color.White
                                AppThemeStyle.CLASSIC -> Color(0xFF000000)
                                AppThemeStyle.NEON -> Color.Black
                                else -> Color(0xFF000000)
                            }
                        )
                    ) {
                        Text("Cancel")
                    }
                }
                DialogState.ANIMATION_PROGRESS -> {
                    if (!isAnimationComplete) {
                        Button(
                            onClick = {
                                // Stop the animation
                                glyphAnimationManager.stopAnimations()
                                
                                try {
                                    if (wakeLock.isHeld) {
                                        wakeLock.release()
                                    }
                                } catch (e: Exception) {
                                    // Ignore errors
                                }
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (themeState.themeStyle) {
                                    AppThemeStyle.AMOLED -> Color(0xFF38393B)
                                    AppThemeStyle.CLASSIC -> Color(0xFFFFDBD7)
                                    AppThemeStyle.NEON -> Color(0xFF00FF00)
                                    else -> MaterialTheme.colorScheme.errorContainer
                                },
                                contentColor = when (themeState.themeStyle) {
                                    AppThemeStyle.AMOLED -> Color.White
                                    AppThemeStyle.CLASSIC -> Color(0xFF000000)
                                    AppThemeStyle.NEON -> Color.Black
                                    else -> Color(0xFF000000)
                                }
                            )
                        ) {
                            Text("Stop Animation")
                        }
                    }
                }
            }
        },
        dismissButton = {},
        containerColor = MaterialTheme.colorScheme.surface
    )

    // Cleanup wakelock on disposal
    DisposableEffect(Unit) {
        onDispose {
            try {
                if (wakeLock.isHeld) {
                    wakeLock.release()
                }
            } catch (e: Exception) {
                // Ignore cleanup errors
            }
        }
    }
}

/**
 * Confirmation dialog body (content only)
 */
@Composable
private fun ConfirmationDialogBody(
    description: String,
    onContinue: () -> Unit,
    onCancel: () -> Unit
) {
    Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Confirmation dialog buttons
 */
@Composable
private fun ConfirmationButtons(
    onContinue: () -> Unit,
    onCancel: () -> Unit
) {
    val themeState = LocalThemeState.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Continue button - full width
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = when (themeState.themeStyle) {
                    AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.primaryContainer
                    AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                contentColor = when (themeState.themeStyle) {
                    AppThemeStyle.AMOLED -> MaterialTheme.colorScheme.onPrimaryContainer
                    AppThemeStyle.CLASSIC -> Color.White
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
            ),
            border = when (themeState.themeStyle) {
                AppThemeStyle.AMOLED -> BorderStroke(1.dp, Color.White)
                else -> null
            }
        ) {
            Text(
                text = "Continue",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        
        // Cancel button - full width
        Button(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = when (themeState.themeStyle) {
                    AppThemeStyle.AMOLED -> Color(0xFF38393B)
                    AppThemeStyle.CLASSIC -> Color(0xFFFFDBD7)
                    AppThemeStyle.NEON -> Color(0xFF00FF00)
                    else -> MaterialTheme.colorScheme.errorContainer
                },
                contentColor = when (themeState.themeStyle) {
                    AppThemeStyle.AMOLED -> Color.White
                    AppThemeStyle.CLASSIC -> Color(0xFF000000)
                    AppThemeStyle.NEON -> Color.Black
                    else -> Color(0xFF000000)
                }
            )
        ) {
            Text("Cancel")
        }
    }
}

/**
 * Countdown dialog body (content only)
 */
@Composable
private fun CountdownDialogBody(
    countdownValue: Int
) {
    val themeState = LocalThemeState.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Animation will begin in:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Large circular progress with timer inside
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(160.dp)
        ) {
            // Calculate progress based on remaining time (5 to 1)
            val progress by animateFloatAsState(
                targetValue = (5 - countdownValue) / 4f,
                animationSpec = tween(
                    durationMillis = 1000,
                    easing = LinearEasing
                ),
                label = "countdownProgress"
            )
            
            // Background circle
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.fillMaxSize(),
                color = when (themeState.themeStyle) {
                    AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primaryContainer
                    AppThemeStyle.NEON -> MaterialTheme.colorScheme.primaryContainer
                    AppThemeStyle.CLASSIC -> Color(0xFFE3DCEC)
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                strokeWidth = 8.dp
            )
            
            // Animated progress circle
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = when (themeState.themeStyle) {
                    AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                    AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                    AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                    else -> MaterialTheme.colorScheme.primary
                },
                strokeWidth = 8.dp
            )
            
            // Timer text inside the circle
            Text(
                text = countdownValue.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = when (themeState.themeStyle) {
                    AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                    AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                    AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                    else -> MaterialTheme.colorScheme.primary
                },
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Keeping device awake",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

/**
 * Animation progress dialog body (content only)
 */
@Composable
private fun AnimationProgressDialogBody(
    progress: Float,
    isComplete: Boolean,
    cycleState: CycleState
) {
    val themeState = LocalThemeState.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isComplete) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Complete",
                    tint = when (themeState.themeStyle) {
                        AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                        AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                        AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(64.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Animation completed successfully",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                // Track previous cycle to detect direction changes
                var previousCycle by remember { mutableStateOf(cycleState.currentCycle) }
                var rotationDirection by remember { mutableStateOf(-1f) } // Start counterclockwise (-1f), then alternate
                
                // Detect cycle changes and alternate rotation direction
                LaunchedEffect(cycleState.currentCycle) {
                    if (cycleState.currentCycle != previousCycle && cycleState.currentCycle > 0) {
                        // Cycle changed, alternate direction
                        rotationDirection *= -1f
                        previousCycle = cycleState.currentCycle
                    }
                }
                
                // Rotating settings gear with smooth direction changes
                val infiniteTransition = rememberInfiniteTransition(label = "gearRotation")
                val rotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f * rotationDirection,
                    animationSpec = infiniteRepeatable(
                        animation = tween(3000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "rotation"
                )
                
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(120.dp)
                ) {
                    // Background circle
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                color = when (themeState.themeStyle) {
                                    AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primaryContainer
                                    AppThemeStyle.NEON -> MaterialTheme.colorScheme.primaryContainer
                                    AppThemeStyle.CLASSIC -> Color(0xFFE3DCEC)
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = CircleShape
                            )
                    )
                    
                    // Rotating icon
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "LED Animation",
                        tint = when (themeState.themeStyle) {
                            AppThemeStyle.Y2K -> MaterialTheme.colorScheme.primary
                            AppThemeStyle.NEON -> MaterialTheme.colorScheme.primary
                            AppThemeStyle.CLASSIC -> Color(0xFF674FA3)
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                rotationZ = rotation
                            }
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "LED animation in progress",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    
                    Text(
                        text = "Keeping device awake",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                    
                    Text(
                        text = cycleState.getCycleText(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
} 