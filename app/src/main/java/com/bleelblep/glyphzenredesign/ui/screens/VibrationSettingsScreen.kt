package com.bleelblep.glyphzenredesign.ui.screens

import android.content.Context
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bleelblep.glyphzenredesign.ui.components.*
import com.bleelblep.glyphzenredesign.ui.utils.HapticUtils
import com.bleelblep.glyphzenredesign.ui.components.HapticTestCard
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibrationSettingsScreen(
    onBackClick: () -> Unit,
    settingsRepository: SettingsRepository
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var vibrationIntensity by remember { 
        mutableStateOf(settingsRepository.getVibrationIntensity()) 
    }
    val scrollState = rememberLazyListState()

    // Save vibration intensity when it changes
    LaunchedEffect(vibrationIntensity) {
        settingsRepository.saveVibrationIntensity(vibrationIntensity)
    }

    Scaffold(
        topBar = {
            TransparentTopAppBar(
                title = "Vibration Settings",
                onBackClick = onBackClick,
                scrollState = scrollState
            )
        }
    ) { paddingValues ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Vibration Intensity Slider
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Vibration Intensity",
                            style = MaterialTheme.typography.titleMedium
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "Current: ${vibrationIntensity.toInt()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Intensity Selection Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Light Button (85)
                            Button(
                                onClick = {
                                    vibrationIntensity = 85f
                                    HapticUtils.testExactAmplitude(haptic, context, 85f)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (vibrationIntensity.toInt() == 85) 
                                        MaterialTheme.colorScheme.primary 
                                    else 
                                        MaterialTheme.colorScheme.outline,
                                    contentColor = if (vibrationIntensity.toInt() == 85)
                                        MaterialTheme.colorScheme.onPrimary
                                    else
                                        MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Light",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "85",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            
                            // Medium Button (170)
                            Button(
                                onClick = {
                                    vibrationIntensity = 170f
                                    HapticUtils.testExactAmplitude(haptic, context, 170f)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (vibrationIntensity.toInt() == 170) 
                                        MaterialTheme.colorScheme.primary 
                                    else 
                                        MaterialTheme.colorScheme.outline,
                                    contentColor = if (vibrationIntensity.toInt() == 170)
                                        MaterialTheme.colorScheme.onPrimary
                                    else
                                        MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Medium",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "170",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            
                            // Strong Button (255)
                            Button(
                                onClick = {
                                    vibrationIntensity = 255f
                                    HapticUtils.testExactAmplitude(haptic, context, 255f)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (vibrationIntensity.toInt() == 255) 
                                        MaterialTheme.colorScheme.primary 
                                    else 
                                        MaterialTheme.colorScheme.outline,
                                    contentColor = if (vibrationIntensity.toInt() == 255)
                                        MaterialTheme.colorScheme.onPrimary
                                    else
                                        MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Strong",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "255",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Test Cards
            items(
                listOf(
                    Triple("Light Feedback", "Subtle vibration for light interactions", { HapticUtils.triggerLightFeedback(haptic, context) }),
                    Triple("Medium Feedback", "Moderate vibration for significant interactions", { HapticUtils.triggerMediumFeedback(haptic, context) }),
                    Triple("Strong Feedback", "Intense vibration for major interactions", { HapticUtils.triggerStrongFeedback(haptic, context) }),
                    Triple("Success Feedback", "Positive feedback pattern", { HapticUtils.triggerSuccessFeedback(haptic, context) }),
                    Triple("Error Feedback", "Negative feedback pattern", { HapticUtils.triggerErrorFeedback(haptic, context) })
                )
            ) { (title, description, action) ->
                HapticTestCard(
                    title = title,
                    description = description,
                    onClick = action,
                    enabled = true
                )
            }
        }
    }
}

@Composable
private fun HapticTestCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
        onClick = if (enabled) onClick else { {} }
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled)
                    MaterialTheme.colorScheme.onSurface
                else
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled)
                    MaterialTheme.colorScheme.onSurface
                else
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
    }
} 