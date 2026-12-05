package com.example.tactile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.morse.MorseEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Manages hardware vibration output for Morse transmission and tactile keyer feedback,
 * system haptic/permission/power-save state checks, and synchronized pulse step tracking.
 *
 * Uses step-by-step VibrationEffect.createOneShot pulses with USAGE_ALARM attributes so
 * dots, dashes, and silent gaps are reproduced accurately across OEM vibrator HALs and
 * remain audible/tactile even when ringer or touch-click settings are muted.
 */
class TactileController(context: Context) {

    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = run {
        val managerVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            null
        }
        if (managerVibrator != null && managerVibrator.hasVibrator()) {
            managerVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val powerManager: PowerManager? =
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager

    val hasVibrator: Boolean
        get() = vibrator?.hasVibrator() == true

    val hasVibratePermission: Boolean
        get() = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.VIBRATE
        ) == PackageManager.PERMISSION_GRANTED

    val isSystemHapticsEnabled: Boolean
        get() = try {
            Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            ) == 1
        } catch (_: Exception) {
            true
        }

    val isPowerSaveMode: Boolean
        get() = powerManager?.isPowerSaveMode == true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var transmissionJob: Job? = null

    private val _isTransmitting = MutableStateFlow(false)
    val isTransmitting: StateFlow<Boolean> = _isTransmitting.asStateFlow()

    private val _currentStep = MutableStateFlow<MorseEngine.VibrationStep?>(null)
    val currentStep: StateFlow<MorseEngine.VibrationStep?> = _currentStep.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    /**
     * Transmits [morseCode] step-by-step so the physical vibrator motor and visual signal
     * monitor stay strictly synchronized with clean motor stop between pulses.
     */
    fun transmitMorse(morseCode: String, unitMs: Long, enableHardwareVibration: Boolean = true) {
        stopTransmission()
        val steps = MorseEngine.buildVibrationSteps(morseCode, unitMs)
        if (steps.isEmpty()) return

        val totalDurationMs = steps.sumOf { it.durationMs }.coerceAtLeast(1L)
        val canVibrate = enableHardwareVibration && hasVibrator && hasVibratePermission
        val fullAmplitude = resolveAmplitude(target = 255)

        _isTransmitting.value = true
        _progress.value = 0f

        transmissionJob = scope.launch {
            try {
                val sequenceStartMs = SystemClock.elapsedRealtime()
                for (step in steps) {
                    if (!isActive) break
                    _currentStep.value = step

                    if (canVibrate) {
                        if (step.isVibrating) {
                            vibrateSinglePulse(step.durationMs, fullAmplitude)
                        } else {
                            cancelHardwareVibrator()
                        }
                    }

                    val stepStartMs = SystemClock.elapsedRealtime()
                    while (isActive) {
                        val stepElapsed = SystemClock.elapsedRealtime() - stepStartMs
                        if (stepElapsed >= step.durationMs) break
                        val totalElapsed = SystemClock.elapsedRealtime() - sequenceStartMs
                        _progress.value = (totalElapsed.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                        val remaining = step.durationMs - stepElapsed
                        delay(minOf(20L, remaining))
                    }
                }
            } finally {
                if (canVibrate) {
                    cancelHardwareVibrator()
                }
                _isTransmitting.value = false
                _currentStep.value = null
                _progress.value = 0f
            }
        }
    }

    fun stopTransmission() {
        transmissionJob?.cancel()
        transmissionJob = null
        cancelHardwareVibrator()
        _isTransmitting.value = false
        _currentStep.value = null
        _progress.value = 0f
    }

    /**
     * Triggers a crisp tactile pulse for touchscreen keyer feedback (press-down & dash lock-in).
     */
    fun triggerPulse(durationMs: Long, amplitude: Int = 240, enableHardwareHaptics: Boolean = true) {
        if (!enableHardwareHaptics || !hasVibrator || !hasVibratePermission || _isTransmitting.value) return
        vibrateSinglePulse(durationMs, resolveAmplitude(amplitude))
    }

    /**
     * Triggers a standalone diagnostic pulse regardless of the in-app haptics toggle.
     */
    fun triggerTestPulse(durationMs: Long = 260L) {
        if (!hasVibrator || !hasVibratePermission) return
        stopTransmission()
        vibrateSinglePulse(durationMs, resolveAmplitude(255))
    }

    /**
     * Plays a diagnostic dot-dash (• —) pattern so the user can verify motor response
     * and clear distinction between dot, intra-character gap, and dash.
     */
    fun triggerTestPattern(unitMs: Long = 200L) {
        if (!hasVibrator || !hasVibratePermission) return
        transmitMorse(".-", unitMs, enableHardwareVibration = true)
    }

    private fun resolveAmplitude(target: Int): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            vibrator?.hasAmplitudeControl() == true
        ) {
            target.coerceIn(1, 255)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.DEFAULT_AMPLITUDE
        } else {
            0
        }
    }

    private fun vibrateSinglePulse(durationMs: Long, amplitude: Int) {
        val safeDuration = durationMs.coerceAtLeast(10L)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val effect = VibrationEffect.createOneShot(safeDuration, amplitude)
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator?.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(safeDuration, amplitude)
                val audioAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                @Suppress("DEPRECATION")
                vibrator?.vibrate(effect, audioAttrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(safeDuration)
            }
        } catch (_: Exception) {
            // Defensive fallback if an OEM restricts attributes
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(VibrationEffect.createOneShot(safeDuration, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(safeDuration)
                }
            } catch (_: Exception) {
                // Ignore if hardware vibrator cannot be triggered
            }
        }
    }

    private fun cancelHardwareVibrator() {
        try {
            if (hasVibrator) {
                vibrator?.cancel()
            }
        } catch (_: Exception) {
            // Ignore hardware cancel errors
        }
    }

    fun release() {
        stopTransmission()
        scope.cancel()
    }
}
