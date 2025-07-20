package com.bleelblep.glyphzenredesign.glyph

import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphException
import com.nothing.ketchum.GlyphFrame
import com.bleelblep.glyphzenredesign.utils.LoggingManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicReference

/**
 * Manager class for interacting with the Nothing Glyph Interface.
 * This class wraps the Nothing Glyph SDK functionality and provides
 * a simpler interface for the GlyphZen app.
 */
@Singleton
class GlyphManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val TAG = "GlyphManager"
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Make mGM accessible to GlyphAnimationManager
    var mGM: com.nothing.ketchum.GlyphManager? = null
        private set

    private var isInitialized = false
    private var isSessionActive = false
    private var isServiceConnected = false

    // Use atomic references for thread safety
    private val _sessionState = AtomicReference<Boolean>(false)
    val sessionState: Boolean get() = _sessionState.get()

    // Callback for session state changes
    var onSessionStateChanged: ((Boolean) -> Unit)? = null

    private val mCallback = object : com.nothing.ketchum.GlyphManager.Callback {
        override fun onServiceConnected(componentName: ComponentName) {
            Log.d(TAG, "Glyph Service Connected")
            LoggingManager.logSessionState("SERVICE_CONNECTED", "Component: ${componentName.className}")
            isServiceConnected = true

            try {
                // Log device detection
                val deviceInfo = when {
                    Common.is20111() -> {
                        LoggingManager.logSDKOperation("DEVICE_DETECTION", "Nothing Phone (1) detected")
                        mGM?.register(Glyph.DEVICE_20111)
                        "Phone (1)"
                    }
                    Common.is22111() -> {
                        LoggingManager.logSDKOperation("DEVICE_DETECTION", "Nothing Phone (2) detected")
                        mGM?.register(Glyph.DEVICE_22111)
                        "Phone (2)"
                    }
                    Common.is23111() -> {
                        LoggingManager.logSDKOperation("DEVICE_DETECTION", "Nothing Phone (2a) detected")
                        mGM?.register(Glyph.DEVICE_23111)
                        "Phone (2a)"
                    }
                    Common.is23113() -> {
                        LoggingManager.logSDKOperation("DEVICE_DETECTION", "Nothing Phone (2a) Plus detected")
                        mGM?.register(Glyph.DEVICE_23113)
                        "Phone (2a) Plus"
                    }
                    Common.is24111() -> {
                        LoggingManager.logSDKOperation("DEVICE_DETECTION", "Nothing Phone (3a/3a Pro) detected")
                        mGM?.register(Glyph.DEVICE_24111)
                        "Phone (3a/3a Pro)"
                    }
                    else -> {
                        LoggingManager.logSDKOperation("DEVICE_DETECTION", "Unknown device - using default registration")
                        mGM?.register() // Default registration
                        "Unknown"
                    }
                }

                Log.d(TAG, "Glyph device registered: $deviceInfo")
                LoggingManager.logSDKOperation("DEVICE_REGISTRATION", "Successfully registered $deviceInfo")

                // Don't automatically open session - let user control it
                // Session will be opened when user enables the service
            } catch (e: GlyphException) {
                Log.e(TAG, "Error in Glyph service connection: ${e.message}")
                LoggingManager.logHardwareResponse("SERVICE_CONNECTION", false, e.message)
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error: ${e.message}")
                LoggingManager.logHardwareResponse("SERVICE_CONNECTION", false, "Unexpected error: ${e.message}")
            }
        }

        override fun onServiceDisconnected(componentName: ComponentName) {
            Log.d(TAG, "Glyph Service Disconnected")
            LoggingManager.logSessionState("SERVICE_DISCONNECTED", "Component: ${componentName.className}")
            isServiceConnected = false
            isSessionActive = false
            onSessionStateChanged?.invoke(false)

            try {
                mGM?.closeSession()
                Log.d(TAG, "Glyph session closed")
                LoggingManager.logSessionState("SESSION_CLOSED", "Due to service disconnection")
            } catch (e: Exception) {
                Log.e(TAG, "Error closing session: ${e.message}")
                LoggingManager.logHardwareResponse("SESSION_CLOSE", false, e.message)
            }
        }
    }

    private var activeAnimations = mutableSetOf<Job>()
    private var lastError: String? = null
    private var retryCount = 0
    private val maxRetries = 3

    init {
        initializeGlyphManager()
    }

    private fun initializeGlyphManager() {
        try {
            mGM = com.nothing.ketchum.GlyphManager.getInstance(context)
            mGM?.init(mCallback)
            isInitialized = true
            retryCount = 0
            lastError = null
            Log.d(TAG, "Glyph Manager initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize GlyphManager: ${e.message}")
            lastError = e.message
            handleInitializationError()
        }
    }

    private fun handleInitializationError() {
        if (retryCount < maxRetries) {
            retryCount++
            scope.launch {
                delay(1000L * retryCount) // Exponential backoff
                initializeGlyphManager()
            }
        }
    }

    /**
     * Initialize the Glyph Manager
     */
    fun initialize() {
        if (isInitialized) return

        scope.launch {
            try {
                mGM = com.nothing.ketchum.GlyphManager.getInstance(context)
                isInitialized = true
                Log.d(TAG, "Glyph Manager initialized")
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing Glyph Manager: ${e.message}")
            }
        }
    }

    /**
     * Connect to the Glyph service
     */
    fun connectService() {
        if (!isInitialized || isServiceConnected) return

        scope.launch {
            try {
                mGM?.init(mCallback)
                isServiceConnected = true
                Log.d(TAG, "Service connected")
            } catch (e: Exception) {
                Log.e(TAG, "Error connecting to service: ${e.message}")
            }
        }
    }

    /**
     * Open a session with the Glyph service
     */
    fun openSession() {
        if (!isServiceConnected || isSessionActive) return

        scope.launch {
            try {
                mGM?.openSession()
                isSessionActive = true
                _sessionState.set(true)
                onSessionStateChanged?.invoke(true)
                Log.d(TAG, "Glyph service enabled - session opened")
            } catch (e: Exception) {
                Log.e(TAG, "Error opening session: ${e.message}")
            }
        }
    }

    /**
     * Close the current session
     */
    fun closeSession() {
        if (!isSessionActive) return

        scope.launch {
            try {
                mGM?.closeSession()
                isSessionActive = false
                _sessionState.set(false)
                onSessionStateChanged?.invoke(false)
                Log.d(TAG, "Session closed")
            } catch (e: Exception) {
                Log.e(TAG, "Error closing session: ${e.message}")
            }
        }
    }

    /**
     * Clean up resources
     */
    fun cleanup() {
        scope.launch {
            try {
                if (isSessionActive) {
                    closeSession()
                }
                if (isServiceConnected) {
                    mGM?.closeSession()
                    isServiceConnected = false
                }
                scope.cancel()
            } catch (e: Exception) {
                Log.e(TAG, "Error during cleanup: ${e.message}")
            }
        }
    }

    /**
     * Check if the Glyph session is currently active
     */
    fun isSessionActive(): Boolean = isSessionActive

    /**
     * Check if the Glyph service is connected
     */
    fun isServiceConnected(): Boolean = isServiceConnected

    /**
     * Toggle the Glyph service state
     * Returns the new state (true = enabled, false = disabled)
     */
    fun toggleGlyphService(): Boolean {
        return if (isSessionActive) {
            closeSession()
            false
        } else {
            openSession()
            true
        }
    }

    /**
     * Force ensure a session is active for bypass scenarios (like LED calibration)
     * Returns true if session is now active, false otherwise
     */
    fun forceEnsureSession(): Boolean {
        if (!isServiceConnected) {
            Log.w(TAG, "Cannot ensure session - service not connected")
            return false
        }

        if (isSessionActive) {
            Log.d(TAG, "Session already active")
            return true
        }

        return try {
            openSession()
            Log.d(TAG, "Temporary session opened for bypass operation")
            true
        } catch (e: GlyphException) {
            Log.e(TAG, "Error opening temporary session: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error opening temporary session: ${e.message}")
            false
        }
    }

    /**
     * Check if operations can be performed with optional bypass
     */
    fun canPerformOperation(bypassServiceCheck: Boolean = false): Boolean {
        if (bypassServiceCheck) {
            // For bypass scenarios, try to ensure session is active
            return forceEnsureSession()
        }
        
        if (!isSessionActive) {
            Log.w(TAG, "Cannot perform Glyph operation - session not active")
            return false
        }
        return true
    }

    /**
     * Toggle the Channel A glyph
     */
    fun toggleGlyphA() {
        if (!canPerformOperation()) return

        try {
            val builder = mGM?.getGlyphFrameBuilder() ?: return
            val frame = builder.buildChannelA().build()
            mGM?.toggle(frame)
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling Glyph A: ${e.message}")
        }
    }

    /**
     * Toggle the Channel B glyph
     */
    fun toggleGlyphB() {
        if (!canPerformOperation()) return

        try {
            val builder = mGM?.getGlyphFrameBuilder() ?: return
            val frame = builder.buildChannelB().build()
            mGM?.toggle(frame)
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling Glyph B: ${e.message}")
        }
    }

    /**
     * Toggle the Channel C glyph
     */
    fun toggleGlyphC() {
        if (!canPerformOperation()) return

        try {
            val builder = mGM?.getGlyphFrameBuilder() ?: return
            val frame = builder.buildChannelC().build()
            mGM?.toggle(frame)
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling Glyph C: ${e.message}")
        }
    }

    /**
     * Toggle the Channel D glyph
     */
    fun toggleGlyphD() {
        if (!canPerformOperation()) return

        try {
            val builder = mGM?.getGlyphFrameBuilder() ?: return
            val frame = builder.buildChannelD().build()
            mGM?.toggle(frame)
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling Glyph D: ${e.message}")
        }
    }

    /**
     * Toggle the Channel E glyph
     */
    fun toggleGlyphE() {
        if (!canPerformOperation()) return

        try {
            val builder = mGM?.getGlyphFrameBuilder() ?: return
            val frame = builder.buildChannelE().build()
            mGM?.toggle(frame)
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling Glyph E: ${e.message}")
        }
    }

    /**
     * Animate breathing effect on Channel B
     */
    fun animateBreathingB(period: Int = 3000, cycles: Int = 2, interval: Int = 10) {
        if (!canPerformOperation()) return

        try {
            val builder = mGM?.getGlyphFrameBuilder() ?: return
            val frame = builder.buildChannelB()
                .buildInterval(interval)
                .buildCycles(cycles)
                .buildPeriod(period)
                .build()
            mGM?.animate(frame)
        } catch (e: Exception) {
            Log.e(TAG, "Error animating Glyph B: ${e.message}")
        }
    }

    /**
     * Turn off all glyphs
     */
    fun turnOffAll() {
        if (!canPerformOperation()) return

        try {
            mGM?.turnOff()
        } catch (e: Exception) {
            Log.e(TAG, "Error turning off all glyphs: ${e.message}")
        }
    }

    /**
     * Check if the device is a Nothing phone
     */
    fun isNothingPhone(): Boolean {
        return try {
            Common.is20111() || Common.is22111() || Common.is23111() || Common.is23113() || Common.is24111()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking device type: ${e.message}")
            false
        }
    }

    // Optimized animation handling with proper resource management
    fun animateGlyph(
        animation: suspend CoroutineScope.() -> Unit,
        onComplete: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        if (!canPerformOperation()) {
            onError?.invoke("Cannot perform glyph operation")
            return
        }

        val job = scope.launch {
            try {
                animation()
                onComplete?.invoke()
            } catch (e: Exception) {
                Log.e(TAG, "Animation error: ${e.message}")
                onError?.invoke(e.message ?: "Unknown error")
            }
        }
        
        // Handle job completion and cleanup
        job.invokeOnCompletion {
            activeAnimations.remove(job)
        }
        
        activeAnimations.add(job)
    }

    // Get the last error that occurred
    fun getLastError(): String? = lastError

    // Check if there are any active animations
    fun hasActiveAnimations(): Boolean = activeAnimations.isNotEmpty()

    // Cancel all active animations
    fun cancelAllAnimations() {
        activeAnimations.forEach { it.cancel() }
        activeAnimations.clear()
    }

    // Get the GlyphManager instance (for internal use)
    internal fun getGlyphManager(): com.nothing.ketchum.GlyphManager? = mGM

    /**
     * Disconnect from the Glyph service
     */
    fun disconnectService() {
        if (!isServiceConnected) return

        scope.launch {
            try {
                mGM?.closeSession()
                isServiceConnected = false
                Log.d(TAG, "Service disconnected")
            } catch (e: Exception) {
                Log.e(TAG, "Error disconnecting from service: ${e.message}")
            }
        }
    }

    /**
     * Get phone model information
     */
    fun getPhoneModel(): String {
        return try {
            when {
                Common.is20111() -> "Phone (1)"
                Common.is22111() -> "Phone (2)"
                Common.is23111() -> "Phone (2a)"
                Common.is23113() -> "Phone (2a+)"
                Common.is24111() -> "Phone (3a/3a Pro)"
                else -> "Unknown"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting phone model: ${e.message}")
            "Unknown"
        }
    }
} 