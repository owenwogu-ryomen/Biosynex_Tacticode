package com.example.tactile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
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
 * system haptic/permission state checks, and synchronized pulse step tracking for the UI.
 */
class TactileController(context: Context) {

    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var transmissionJob: Job? = null

    private val _isTransmitting = MutableStateFlow(false)
    val isTransmitting: StateFlow<Boolean> = _isTransmitting.asStateFlow()

    private val _currentStep = MutableStateFlow<MorseEngine.VibrationStep?>(null)
    val currentStep: StateFlow<MorseEngine.VibrationStep?> = _currentStep.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    /**
     * Transmits [morseCode] via device vibration using [unitMs] as the base dot duration.
     * Runs a synchronized visual step timeline even if hardware vibration is disabled or absent.
     */
    fun transmitMorse(morseCode: String, unitMs: Long, enableHardwareVibration: Boolean = true) {
        stopTransmission()
        val steps = MorseEngine.buildVibrationSteps(morseCode, unitMs)
        if (steps.isEmpty()) return

        val totalDurationMs = steps.sumOf { it.durationMs }.coerceAtLeast(1L)

        // Build Android waveform pattern: [initialDelay=0, on1, off1, on2, off2, ...]
        if (enableHardwareVibration && hasVibrator && hasVibratePermission) {
            val maxAmplitude = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                vibrator?.hasAmplitudeControl() == true
            ) {
                255
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.DEFAULT_AMPLITUDE
            } else {
                0
            }

            val timings = LongArray(steps.size + 1)
            val amplitudes = IntArray(steps.size + 1)
            timings[0] = 0L
            amplitudes[0] = 0
            steps.forEachIndexed { index, step ->
                timings[index + 1] = step.durationMs
                amplitudes[index + 1] = if (step.isVibrating) maxAmplitude else 0
            }

            vibrateWaveform(timings, amplitudes)
        }

        _isTransmitting.value = true
        _progress.value = 0f

        transmissionJob = scope.launch {
            try {
                var elapsedMs = 0L
                for (step in steps) {
                    if (!isActive) break
                    _currentStep.value = step
                    val sliceMs = 25L
                    var remaining = step.durationMs
                    while (remaining > 0L && isActive) {
                        val wait = minOf(sliceMs, remaining)
                        delay(wait)
                        remaining -= wait
                        elapsedMs += wait
                        _progress.value = (elapsedMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                    }
                }
            } finally {
                _isTransmitting.value = false
                _currentStep.value = null
                _progress.value = 0f
            }
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ACCESSIBILITY)
                .build()
            vibrator?.vibrate(effect, attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            val audioAttrs = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .build()
            @Suppress("DEPRECATION")
            vibrator?.vibrate(effect, audioAttrs)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(timings, -1)
        }
    }

    fun stopTransmission() {
        transmissionJob?.cancel()
        transmissionJob = null
        if (hasVibrator) {
            vibrator?.cancel()
        }
        _isTransmitting.value = false
        _currentStep.value = null
        _progress.value = 0f
    }

    /**
     * Triggers a short, crisp haptic pulse for touchscreen keyer feedback.
     */
    fun triggerPulse(durationMs: Long, enableHardwareHaptics: Boolean = true) {
        if (!enableHardwareHaptics || !hasVibrator || !hasVibratePermission || _isTransmitting.value) return

        val amplitude = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            vibrator?.hasAmplitudeControl() == true
        ) {
            220
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.DEFAULT_AMPLITUDE
        } else {
            0
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val effect = VibrationEffect.createOneShot(durationMs, amplitude)
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
            vibrator?.vibrate(effect, attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createOneShot(durationMs, amplitude)
            val audioAttrs = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vibrator?.vibrate(effect, audioAttrs)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(durationMs)
        }
    }

    fun release() {
        stopTransmission()
        scope.cancel()
    }
}
