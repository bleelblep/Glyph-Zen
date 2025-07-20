package com.bleelblep.glyphzenredesign

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bleelblep.glyphzenredesign.glyph.GlyphAnimationManager
import com.bleelblep.glyphzenredesign.glyph.GlyphManager
import com.bleelblep.glyphzenredesign.ui.screens.SettingsScreen
import com.bleelblep.glyphzenredesign.ui.screens.ThemeSettingsScreen
import com.bleelblep.glyphzenredesign.ui.screens.HardwareDiagnosticsScreen
import com.bleelblep.glyphzenredesign.ui.screens.VibrationSettingsScreen
import com.bleelblep.glyphzenredesign.ui.theme.FontState
import com.bleelblep.glyphzenredesign.ui.theme.GlyphZenTheme
import com.bleelblep.glyphzenredesign.ui.theme.ThemeState
import com.bleelblep.glyphzenredesign.ui.theme.SettingsRepository
import com.bleelblep.glyphzenredesign.ui.components.*
import com.bleelblep.glyphzenredesign.utils.AudioManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import android.view.WindowManager
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.material3.lightColorScheme
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.rememberLazyListState
import com.bleelblep.glyphzenredesign.ui.components.CardExamplesScreen
import com.bleelblep.glyphzenredesign.ui.components.HiddenSettingsScreen
import com.bleelblep.glyphzenredesign.ui.components.LEDCalibrationScreen
import kotlinx.coroutines.delay
import com.nothing.ketchum.Common

// Constants for animation timing and configuration
private object AnimationConfig {
    const val DEMO_DELAY = 100L
    const val ANIMATION_DURATION = 1000L
    const val PULSE_DURATION = 500L
    const val BREATHING_DURATION = 2000L
    const val BOX_BREATHING_DURATION = 4000L
    const val NOTIFICATION_DURATION = 1000L
    const val WAVE_DURATION = 1000L
    const val WAVE_DELAY = 100L
    const val WAVE_STEPS = 10
    const val PULSE_STEPS = 5
    const val BREATHING_STEPS = 10
    const val BOX_BREATHING_STEPS = 4
    const val NOTIFICATION_STEPS = 3
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var fontState: FontState

    @Inject
    lateinit var themeState: ThemeState

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var glyphManager: GlyphManager

    @Inject
    lateinit var glyphAnimationManager: GlyphAnimationManager

    @Inject
    lateinit var audioManager: AudioManager

    // Track current animation job to allow cancellation
    private var animJob: Job? = null

    // Track current animation index for glyph demo
    private var currentDemoAnimationIndex = 0

    // Flag to track if demo is running
    private var isGlyphDemoRunning = false

    // State for glyph service
    private var _glyphServiceState = mutableStateOf(false)
    val glyphServiceState: State<Boolean> = _glyphServiceState

    // Track if service was enabled before going to background
    private var wasServiceEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureWindow()
        initializeGlyphService()
        setupUI()
    }

    private fun configureWindow() {
        // Enable edge-to-edge display
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Configure window transparency
        configureWindowTransparency()

        // Configure window performance
        configureWindowPerformance()

        // Configure system UI appearance
        configureSystemUI()
    }

    private fun configureWindowTransparency() {
        window.apply {
            statusBarColor = android.graphics.Color.TRANSPARENT
            navigationBarColor = android.graphics.Color.TRANSPARENT

            try {
                navigationBarColor = 0x00000000 // Fully transparent
            } catch (e: Exception) {
                navigationBarColor = android.graphics.Color.TRANSPARENT
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                isNavigationBarContrastEnforced = false
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                setDecorFitsSystemWindows(false)
            }
        }
    }

    private fun configureWindowPerformance() {
        window.apply {
            addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                attributes.preferredDisplayModeId = 0 // Use highest available refresh rate
            }
        }
    }

    private fun configureSystemUI() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
    }

    private fun initializeGlyphService() {
        glyphManager.initialize()

        glyphManager.onSessionStateChanged = { isActive ->
            _glyphServiceState.value = isActive
            settingsRepository.saveGlyphServiceEnabled(isActive)
        }

        val savedGlyphServiceState = settingsRepository.getGlyphServiceEnabled()

        if (savedGlyphServiceState && glyphManager.isNothingPhone()) {
            lifecycleScope.launch {
                delay(AnimationConfig.DEMO_DELAY)
                toggleGlyphService(true)
            }
        } else {
            _glyphServiceState.value = glyphManager.isSessionActive()
        }
    }

    /**
     * Test the completion sound functionality
     */
    fun testCompletionSound() {
        try {
            Log.d("MainActivity", "=== TESTING COMPLETION SOUND ===")
            Log.d("MainActivity", "Audio file exists: ${audioManager.hasAudioFile()}")
            Log.d("MainActivity", "Audio manager ready: ${audioManager.isReady()}")
            Log.d("MainActivity", "Settings enabled: ${settingsRepository.getCompletionSoundEnabled()}")
            
            if (settingsRepository.getCompletionSoundEnabled()) {
                Log.d("MainActivity", "Playing test completion sound...")
                audioManager.playCompletionSound()
                Toast.makeText(this, "Playing completion sound test", Toast.LENGTH_SHORT).show()
            } else {
                Log.d("MainActivity", "Completion sound disabled in settings")
                Toast.makeText(this, "Completion sound is disabled in settings", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error testing completion sound: ${e.message}")
            Toast.makeText(this, "Error testing sound: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Test ambient audio (babbling brook sound)
     */
    fun testAmbientAudio() {
        try {
            Log.d("MainActivity", "=== TESTING AMBIENT AUDIO ===")
            Log.d("MainActivity", "Ambient audio file exists: ${audioManager.hasAmbientAudioFile()}")
            Log.d("MainActivity", "Audio manager ready: ${audioManager.isReady()}")
            
            Log.d("MainActivity", "Playing test ambient audio...")
            audioManager.testAmbientAudio()
            Toast.makeText(this, "Playing ambient audio test", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error testing ambient audio: ${e.message}")
            Toast.makeText(this, "Error testing ambient audio: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupUI() {
        setContent {
            GlyphZenTheme(
                themeState = themeState,
                fontState = fontState
            ) {
                val backgroundColorMain = MaterialTheme.colorScheme.background

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = backgroundColorMain
                ) {
                    MainScreen(
                        isNothingPhone = glyphManager.isNothingPhone(),
                        glyphServiceEnabled = glyphServiceState.value,
                        onGlyphServiceToggle = ::toggleGlyphService,
                        onLaunchGlyphDemo = { runGlyphDemo() },
                        onTestAllZones = { bypassServiceCheck -> testAllZones(bypassServiceCheck) },
                        onTestCustomPattern = { bypassServiceCheck -> testCustomPattern(bypassServiceCheck) },
                        onRunWaveAnimation = { runWaveAnimation() },
                        onRunPulseEffect = { runPulseEffect() },
                        onRunBreathingAnimation = { runBreathingAnimation() },
                        onRunBoxBreathing = { runBoxBreathing() },
                        onRunNotificationEffect = { runNotificationEffect() },
                        onTestGlyphChannel = { channelIndex -> testGlyphChannel(channelIndex) },
                        onTestC1Segment = { c1Index -> testC1Segment(c1Index) },
                        onTestFinalState = { testFinalStateBeforeTurnoff() },
                        onTestC14C15Isolated = { testC14AndC15Isolated() },
                        backgroundColorMain = backgroundColorMain,
                        settingsRepository = settingsRepository
                    )
                }
            }
        }
    }

    /**
     * Toggle the Glyph service state (enable/disable)
     */
    fun toggleGlyphService(enabled: Boolean) {
        try {
            if (!enabled) {
                cancelRunningAnimations()
            }

            val success = if (enabled) {
                glyphManager.toggleGlyphService()
            } else {
                !glyphManager.toggleGlyphService()
            }

            handleGlyphServiceToggleResult(success, enabled)
        } catch (e: Exception) {
            handleGlyphServiceError(e)
        }
    }

    private fun cancelRunningAnimations() {
        animJob?.cancel()
        isGlyphDemoRunning = false
        // Stop all audio immediately
        audioManager.stopAllAudio()
        // Stop glyph animations
        glyphAnimationManager.stopAnimations()
        Log.d("MainActivity", "Cancelled all running glyph animations and audio")
    }

    private fun handleGlyphServiceToggleResult(success: Boolean, enabled: Boolean) {
        if (success) {
            _glyphServiceState.value = enabled
            settingsRepository.saveGlyphServiceEnabled(enabled)
            showToast(if (enabled) "Glyph service enabled" else "Glyph service disabled")
        } else {
            _glyphServiceState.value = glyphManager.isSessionActive()
            showToast("Failed to ${if (enabled) "enable" else "disable"} glyph service")
        }
    }

    private fun handleGlyphServiceError(e: Exception) {
        Log.e("MainActivity", "Error toggling glyph service", e)
        _glyphServiceState.value = glyphManager.isSessionActive()
        showToast("Error: ${e.message}")
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /**
     * Check if glyph operations can be performed
     */
    private fun canPerformGlyphOperation(bypassServiceCheck: Boolean = false): Boolean {
        if (!glyphManager.isNothingPhone()) {
            Toast.makeText(
                this,
                "Glyph animations only work on Nothing phones",
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        if (!bypassServiceCheck && !glyphManager.isSessionActive()) {
            Toast.makeText(
                this,
                "Please enable the Glyph service first",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        return true
    }

    /**
     * Run glyph demo animations directly in MainActivity
     */
    fun runGlyphDemo() {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) return

        // If animation is already running, cancel it
        if (animJob?.isActive == true) {
            animJob?.cancel()
            isGlyphDemoRunning = false
            Toast.makeText(this, "C1 Sequential Animation stopped", Toast.LENGTH_SHORT).show()
            return
        }

        // Otherwise, start a new animation
        isGlyphDemoRunning = true
        Toast.makeText(this, "Starting C1 Sequential Animation", Toast.LENGTH_SHORT).show()

        // Run the demo in a coroutine
        animJob = lifecycleScope.launch {
            try {
                runC1SequentialAnimation()
                // Animation has completed naturally
                isGlyphDemoRunning = false
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running glyph demo: ${e.message}")
                isGlyphDemoRunning = false
            }
        }
    }

    /**
     * Run the C1 Sequential animation just once
     */
    private suspend fun runC1SequentialAnimation() {
        Log.d("MainActivity", "Running C1 Sequential Animation (one cycle)")

        try {
            // Run the C1 Sequential animation for just one cycle
            glyphAnimationManager.runC1SequentialAnimation()

            // Animation completed successfully
            Log.d("MainActivity", "C1 Sequential Animation completed")
            Toast.makeText(
                this@MainActivity,
                "C1 Sequential Animation completed",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in C1 sequential animation: ${e.message}")
            Toast.makeText(
                this@MainActivity,
                "Animation error: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Test all zones one by one, similar to HiddenMenuFragment implementation
     */
    fun testAllZones(bypassServiceCheck: Boolean = false) {
        // Check if operations can be performed
        if (!canPerformGlyphOperation(bypassServiceCheck)) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Testing all zones...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testAllZones(bypassServiceCheck)
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing all zones: ${e.message}")
            }
        }
    }

    /**
     * Test a custom pattern animation, similar to HiddenMenuFragment implementation
     */
    fun testCustomPattern(bypassServiceCheck: Boolean = false) {
        // Check if operations can be performed
        if (!canPerformGlyphOperation(bypassServiceCheck)) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running custom pattern...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testCustomPattern(bypassServiceCheck)
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing custom pattern: ${e.message}")
            }
        }
    }

    /**
     * Run wave animation
     */
    fun runWaveAnimation() {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running wave animation...", Toast.LENGTH_SHORT).show()

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.runWaveAnimation()
                Toast.makeText(
                    this@MainActivity,
                    "Wave animation completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running wave animation: ${e.message}")
            }
        }
    }

    /**
     * Run pulse effect
     */
    fun runPulseEffect() {
        Log.d("MainActivity", "=== PULSE EFFECT DEBUG START ===")
        Log.d("MainActivity", "Device model: ${glyphManager.getPhoneModel()}")
        Log.d("MainActivity", "Is Nothing Phone: ${glyphManager.isNothingPhone()}")
        Log.d("MainActivity", "Service connected: ${glyphManager.isServiceConnected()}")
        Log.d("MainActivity", "Session active: ${glyphManager.isSessionActive()}")
        
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) {
            Log.e("MainActivity", "Cannot perform glyph operation - stopping")
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running pulse effect...", Toast.LENGTH_SHORT).show()
        Log.d("MainActivity", "Starting pulse effect animation...")

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                Log.d("MainActivity", "Calling glyphAnimationManager.runPulseEffect(3)")
                glyphAnimationManager.runPulseEffect(3) // 3 cycles
                Log.d("MainActivity", "Pulse effect completed successfully")
                Toast.makeText(
                    this@MainActivity,
                    "Pulse effect completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running pulse effect: ${e.message}")
                Log.e("MainActivity", "Exception stack trace:", e)
                Toast.makeText(
                    this@MainActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        Log.d("MainActivity", "=== PULSE EFFECT DEBUG END ===")
    }

    /**
     * Run breathing animation
     */
    fun runBreathingAnimation() {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running breathing animation...", Toast.LENGTH_SHORT).show()

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                // Use C1 sequential timing for Nothing Phone (2), regular breathing for others
                if (Common.is22111()) {
                    glyphAnimationManager.runC1SequentialWithBreathingTiming(true, 2) // 4-7-8 pattern, 2 cycles
                } else {
                    glyphAnimationManager.runBreathingAnimation(true, 2) // 4-7-8 pattern, 2 cycles
                }
                Toast.makeText(
                    this@MainActivity,
                    "Breathing animation completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running breathing animation: ${e.message}")
            }
        }
    }

    /**
     * Run box breathing animation
     */
    fun runBoxBreathing() {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running box breathing animation...", Toast.LENGTH_SHORT).show()

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                // Use C1 sequential timing for Nothing Phone (2), regular breathing for others
                if (Common.is22111()) {
                    glyphAnimationManager.runC1SequentialWithBreathingTiming(false, 3) // Box breathing (4-4-4-4), 3 cycles
                } else {
                    glyphAnimationManager.runBreathingAnimation(false, 3) // Box breathing (4-4-4-4), 3 cycles
                }
                Toast.makeText(
                    this@MainActivity,
                    "Box breathing animation completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running box breathing animation: ${e.message}")
            }
        }
    }

    /**
     * Run notification effect
     */
    fun runNotificationEffect() {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running notification effect...", Toast.LENGTH_SHORT).show()

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.runNotificationEffect()
                Toast.makeText(
                    this@MainActivity,
                    "Notification effect completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running notification effect: ${e.message}")
            }
        }
    }

    /**
     * Test individual Glyph channel
     */
    fun testGlyphChannel(channelIndex: Int) {
        // Check if operations can be performed (bypass service check for direct hardware access)
        if (!glyphManager.isNothingPhone()) {
            Toast.makeText(
                this,
                "Glyph channel testing only works on Nothing phones",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Testing Glyph Channel $channelIndex...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testGlyphChannel(channelIndex, true) // Bypass service check for direct testing
                Toast.makeText(
                    this@MainActivity,
                    "Channel $channelIndex test completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing Glyph channel $channelIndex: ${e.message}")
                Toast.makeText(
                    this@MainActivity,
                    "Error testing channel $channelIndex: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Test individual C1 segment
     */
    fun testC1Segment(c1Index: Int) {
        // Check if operations can be performed (bypass service check for direct hardware access)
        if (!glyphManager.isNothingPhone()) {
            Toast.makeText(
                this,
                "C1 segment testing only works on Nothing phones",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Testing C1 Segment $c1Index...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testC1Segment(c1Index, true) // Bypass service check for direct testing
                Toast.makeText(
                    this@MainActivity,
                    "C1 segment $c1Index test completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing C1 segment $c1Index: ${e.message}")
                Toast.makeText(
                    this@MainActivity,
                    "Error testing C1 segment $c1Index: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Test C14 and C15 specifically for debugging dim state issues
     */
    fun testC14AndC15() {
        // Check if operations can be performed (bypass service check for direct hardware access)
        if (!glyphManager.isNothingPhone()) {
            Toast.makeText(
                this,
                "C14/C15 testing only works on Nothing phones",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Testing C14 and C15 specifically...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testC14AndC15Specifically(true) // Bypass service check for direct testing
                Toast.makeText(
                    this@MainActivity,
                    "C14 and C15 test completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing C14 and C15: ${e.message}")
                Toast.makeText(
                    this@MainActivity,
                    "Error testing C14/C15: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Test the final state before turnoff to debug C14/C15 issue
     */
    fun testFinalStateBeforeTurnoff() {
        // Check if operations can be performed (bypass service check for direct hardware access)
        if (!glyphManager.isNothingPhone()) {
            Toast.makeText(
                this,
                "Final state testing only works on Nothing phones",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Testing final state before turnoff...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testFinalStateBeforeTurnoff(true) // Bypass service check for direct testing
                Toast.makeText(
                    this@MainActivity,
                    "Final state test completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing final state: ${e.message}")
                Toast.makeText(
                    this@MainActivity,
                    "Error testing final state: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Test C14 and C15 in complete isolation
     */
    fun testC14AndC15Isolated() {
        // Check if operations can be performed (bypass service check for direct hardware access)
        if (!glyphManager.isNothingPhone()) {
            Toast.makeText(
                this,
                "C14/C15 isolation testing only works on Nothing phones",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Testing C14 and C15 in isolation...", Toast.LENGTH_SHORT).show()

        // Run the test in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.testOnlyC14AndC15Isolated(true) // Bypass service check for direct testing
                Toast.makeText(
                    this@MainActivity,
                    "C14/C15 isolation test completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error testing C14/C15 isolation: ${e.message}")
                Toast.makeText(
                    this@MainActivity,
                    "Error testing C14/C15 isolation: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Run D1 sequential animation
     */
    fun runD1SequentialAnimation() {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) return

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Show toast notification
        Toast.makeText(this, "Running D1 sequential animation...", Toast.LENGTH_SHORT).show()

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.runD1SequentialAnimation()
                Toast.makeText(
                    this@MainActivity,
                    "D1 sequential animation completed",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running D1 sequential animation: ${e.message}")
            }
        }
    }

    /**
     * Run D1 sequential animation with progress tracking
     */
    fun runD1SequentialAnimationWithProgress(onProgressUpdate: (Float) -> Unit) {
        // Check if operations can be performed
        if (!canPerformGlyphOperation()) {
            onProgressUpdate(1.0f)
            return
        }

        // Cancel any previous animation job
        animJob?.cancel()
        isGlyphDemoRunning = false

        // Run the animation in a coroutine
        animJob = lifecycleScope.launch {
            try {
                glyphAnimationManager.runD1SequentialAnimationWithProgress(onProgressUpdate)
            } catch (e: Exception) {
                Log.e("MainActivity", "Error running D1 sequential animation with progress: ${e.message}")
                onProgressUpdate(1.0f)
            }
        }
    }

    /**
     * Run animation with progress tracking
     */
    private suspend fun runAnimationWithProgress(
        animationType: String,
        bypassServiceCheck: Boolean = false,
        onProgressUpdate: (Float) -> Unit
    ) {
        try {
            onProgressUpdate(0.0f)
            
            when (animationType.lowercase()) {
                "c1 sequential" -> {
                    // Run C1 animation with progress tracking
                    onProgressUpdate(0.1f)
                    glyphAnimationManager.runC1SequentialAnimationWithProgress(onProgressUpdate)
                }
                "d1 sequential" -> {
                    // Run D1 animation with progress tracking
                    onProgressUpdate(0.1f)
                    glyphAnimationManager.runD1SequentialAnimationWithProgress(onProgressUpdate)
                }
                "zone test" -> {
                    onProgressUpdate(0.1f)
                    glyphAnimationManager.testAllZonesWithProgress(bypassServiceCheck, onProgressUpdate)
                }
                "pattern test" -> {
                    onProgressUpdate(0.1f)
                    glyphAnimationManager.testCustomPatternWithProgress(bypassServiceCheck, onProgressUpdate)
                }
                else -> {
                    // Default fallback
                    for (i in 0..100) {
                        onProgressUpdate(i / 100f)
                        delay(30)
                    }
                }
            }
            
            onProgressUpdate(1.0f)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error running animation with progress: ${e.message}")
            onProgressUpdate(1.0f)
        }
    }

    override fun onStop() {
        super.onStop()
        // Store current service state
        wasServiceEnabled = glyphServiceState.value
        // Cancel any running animations and stop audio
        animJob?.cancel()
        isGlyphDemoRunning = false
        // Stop all audio immediately
        audioManager.stopAllAudio()
        // Stop glyph animations
        glyphManager.cancelAllAnimations()
        glyphAnimationManager.stopAnimations()
        // Temporarily disable service if it was enabled
        if (wasServiceEnabled) {
            glyphManager.closeSession()
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-enable service if it was enabled before
        if (wasServiceEnabled) {
            glyphManager.openSession()
        }
    }

    override fun onDestroy() {
        // Clean up glyph resources
        glyphManager.cleanup()

        // Cancel any running animations and stop audio
        animJob?.cancel()
        isGlyphDemoRunning = false
        // Stop all audio and clean up audio resources
        audioManager.stopAllAudio()
        audioManager.cleanup()

        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    isNothingPhone: Boolean,
    glyphServiceEnabled: Boolean,
    onGlyphServiceToggle: (Boolean) -> Unit,
    onLaunchGlyphDemo: () -> Unit,
    onTestAllZones: (Boolean) -> Unit,
    onTestCustomPattern: (Boolean) -> Unit,
    onRunWaveAnimation: () -> Unit,
    onRunPulseEffect: () -> Unit,
    onRunBreathingAnimation: () -> Unit,
    onRunBoxBreathing: () -> Unit,
    onRunNotificationEffect: () -> Unit,
    onTestGlyphChannel: (Int) -> Unit,
    onTestC1Segment: (Int) -> Unit,
    onTestFinalState: () -> Unit,
    onTestC14C15Isolated: () -> Unit,
    backgroundColorMain: ComposeColor,
    settingsRepository: SettingsRepository
) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current

    NavHost(
        navController = navController,
        startDestination = "home",
        enterTransition = { MaterialSharedAxisZ.enterTransition() },
        exitTransition = { MaterialSharedAxisZ.exitTransition() },
        popEnterTransition = { MaterialSharedAxisZ.popEnterTransition() },
        popExitTransition = { MaterialSharedAxisZ.popExitTransition() }
    ) {
        composable("home") {
            // Create scroll state for the LazyColumn
            val scrollState = rememberLazyListState()

            // Simple and precise scroll detection - transparent ONLY when exactly at original position
            val isScrolled by remember {
                derivedStateOf {
                    scrollState.firstVisibleItemIndex > 0 || scrollState.firstVisibleItemScrollOffset > 0
                }
            }

            // Instant app bar background color change instead of animated transition
            val appBarBackgroundColor = if (isScrolled) {
                MaterialTheme.colorScheme.surface // Solid surface when scrolled
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.0f) // Fully transparent when at top
            }

            // Remove empty back handler to allow system back gesture
            Scaffold(
                topBar = {
                    LargeTopAppBar(
                        title = {
                            Text(
                                text = "Glyph Zen",
                                style = MaterialTheme.typography.headlineLarge
                            )
                        },
                        colors = TopAppBarDefaults.largeTopAppBarColors(
                            containerColor = appBarBackgroundColor
                        ),
                        actions = {
                            IconButton(onClick = {
                                navController.navigate("settings")
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings"
                                )
                            }
                        },
                        windowInsets = WindowInsets.statusBars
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
                    // Main Glyph Lights toggle using GlyphControlCard template
                    item {
                        GlyphControlCard(
                            enabled = glyphServiceEnabled,
                            onEnabledChange = onGlyphServiceToggle,
                            illustrationRes = R.drawable.su
                        )
                    }

                    // Features Section Header
                    item {
                        HomeSectionHeader(
                            title = "Features",
                            modifier = Modifier.padding(start = 0.dp)
                        )
                    }

                    // Feature Cards Grid
                    item {
                        FeatureGrid {
                            // Box Breathing Card
                            SquareFeatureCard(
                                title = "Box Breathing",
                                description = "4-4-4-4 breathing pattern",
                                icon = painterResource(id = R.drawable._44),
                                onClick = { 
                                    if (glyphServiceEnabled) {
                                        onRunBoxBreathing()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Please enable the Glyph service first",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                iconSize = 40,
                                isServiceActive = glyphServiceEnabled,
                                breathingPattern = BreathingPattern.BoxBreathing
                            )

                            // 4-7-8 Breathing Card
                            SquareFeatureCard(
                                title = "4-7-8 Breathing",
                                description = "Calming pattern",
                                icon = painterResource(id = R.drawable._78),
                                onClick = { 
                                    if (glyphServiceEnabled) {
                                        onRunBreathingAnimation()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Please enable the Glyph service first",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                iconSize = 32,
                                isServiceActive = glyphServiceEnabled,
                                breathingPattern = BreathingPattern.Breathing478
                            )
                        }
                    }

                    // Pattern Test Card (Wide)
                    item {
                        WideFeatureCard(
                            title = "Breathing Techniques",
                            description = "Learn more about the steps, techniques and benefits",
                            icon = painterResource(id = R.drawable.resource__),
                            onClick = { },
                            height = 140,
                            iconSize = 32,
                            isServiceActive = true
                        )
                    }
                }
            }
        }
        composable("settings") {
            Box(modifier = Modifier.fillMaxSize()) {
                SettingsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onHiddenSettingsAccess = {
                        navController.navigate("hidden_settings")
                    },
                    onThemeSettingsClick = {
                        navController.navigate("theme_settings")
                    },
                    onVibrationSettingsClick = {
                        navController.navigate("vibration_settings")
                    },
                    settingsRepository = settingsRepository
                )
            }
        }
        composable("theme_settings") {
            Box(modifier = Modifier.fillMaxSize()) {
                ThemeSettingsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
        composable("card_examples") {
            Box(modifier = Modifier.fillMaxSize()) {
                CardExamplesScreen(
                    paddingValues = PaddingValues(0.dp)
                )
            }
        }
        composable("hidden_settings") {
            Box(modifier = Modifier.fillMaxSize()) {
                HiddenSettingsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onLEDCalibrationClick = {
                        navController.navigate("led_calibration")
                    },
                    onCardExamplesClick = {
                        navController.navigate("card_examples")
                    },
                    onHardwareDiagnosticsClick = {
                        navController.navigate("hardware_diagnostics")
                    },
                    settingsRepository = settingsRepository
                )
            }
        }
        composable("hardware_diagnostics") {
            Box(modifier = Modifier.fillMaxSize()) {
                HardwareDiagnosticsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
        composable("led_calibration") {
            Box(modifier = Modifier.fillMaxSize()) {
                LEDCalibrationScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onTestAllZones = { onTestAllZones(true) },
                    onTestCustomPattern = { onTestCustomPattern(true) },
                    onTestChannel = { channelIndex -> onTestGlyphChannel(channelIndex) },
                    onTestC1Segment = { c1Index -> onTestC1Segment(c1Index) },
                    onTestFinalState = { onTestFinalState() },
                    onTestC14C15Isolated = { onTestC14C15Isolated() },
                    onTestD1Sequential = { 
                        val mainActivity = context as? MainActivity
                        mainActivity?.runD1SequentialAnimation()
                    }
                )
            }
        }
        composable("vibration_settings") {
            Box(modifier = Modifier.fillMaxSize()) {
                VibrationSettingsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    settingsRepository = settingsRepository
                )
            }
        }
    }
}

// Material Design shared axis transition utility function - Z axis
// Optimized for hardware acceleration and smooth performance at 120Hz
object MaterialSharedAxisZ {
    // Ultra-optimized durations for 120Hz displays
    private const val ENTER_DURATION = 200  // Faster for 120Hz responsiveness
    private const val EXIT_DURATION = 120   // Very fast exit for snappy feel

    // Minimal scale factors for ultra-smooth transitions
    private const val SCALE_FACTOR_ENTER = 0.98f  // Minimal scale for smoothness
    private const val SCALE_FACTOR_EXIT = 1.02f   // Minimal scale change

    fun enterTransition(): EnterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = ENTER_DURATION,
            easing = FastOutSlowInEasing  // Hardware-optimized easing
        )
    ) + scaleIn(
        animationSpec = tween(
            durationMillis = ENTER_DURATION,
            easing = FastOutSlowInEasing
        ),
        initialScale = SCALE_FACTOR_ENTER  // Minimal scale from 98% to 100%
    )

    fun exitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = EXIT_DURATION,
            easing = EaseOut  // Faster, more responsive easing
        )
    ) + scaleOut(
        animationSpec = tween(
            durationMillis = EXIT_DURATION,
            easing = EaseOut
        ),
        targetScale = SCALE_FACTOR_EXIT  // Minimal scale to 102%
    )

    fun popEnterTransition(): EnterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = ENTER_DURATION,
            easing = FastOutSlowInEasing  // Consistent smooth entering
        )
    ) + scaleIn(
        animationSpec = tween(
            durationMillis = ENTER_DURATION,
            easing = FastOutSlowInEasing
        ),
        initialScale = SCALE_FACTOR_EXIT  // Return from 102% to 100%
    )

    fun popExitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = EXIT_DURATION,
            easing = EaseOut  // Fast, responsive back navigation
        )
    ) + scaleOut(
        animationSpec = tween(
            durationMillis = EXIT_DURATION,
            easing = EaseOut
        ),
        targetScale = SCALE_FACTOR_ENTER  // Scale down to 98%
    )
} 