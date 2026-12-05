package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.morse.MorseEngine
import com.example.speech.SpeechController
import com.example.tactile.TactileController
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TactiCodeNavTab(@StringRes val labelRes: Int) {
    HOME(R.string.nav_home),
    LEARN(R.string.nav_learn)
}

enum class CommunicationMode(@StringRes val labelRes: Int) {
    SEND(R.string.mode_send),
    RECEIVE(R.string.mode_receive)
}

enum class SignalSpeed(val unitMs: Long, @StringRes val labelRes: Int) {
    SLOW(280L, R.string.speed_slow),
    STANDARD(200L, R.string.speed_standard),
    FAST(130L, R.string.speed_fast)
}

data class TactiCodeUiState(
    val activeNavTab: TactiCodeNavTab = TactiCodeNavTab.HOME,
    val communicationMode: CommunicationMode = CommunicationMode.SEND,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showReferenceDialog: Boolean = false,

    // Transmit (Text -> Morse -> Vibration)
    val inputText: String = "",
    val encodeResult: MorseEngine.EncodeResult = MorseEngine.encode(""),
    val signalSpeed: SignalSpeed = SignalSpeed.STANDARD,
    val isTransmitting: Boolean = false,
    val currentVibrationStep: MorseEngine.VibrationStep? = null,
    val transmissionProgress: Float = 0f,
    val hasVibrator: Boolean = true,
    val hasVibratePermission: Boolean = true,
    val isSystemHapticsEnabled: Boolean = true,
    val isPowerSaveMode: Boolean = false,
    val isHapticsFeatureEnabled: Boolean = true,
    val showHapticsPromptDialog: Boolean = false,
    val pendingTransmitAfterHapticsPrompt: Boolean = false,

    // Compose (Touchscreen -> Morse -> Text / Speech)
    val morseSequence: String = "",
    val currentSymbolBuffer: String = "",
    val isTouchPressed: Boolean = false,
    val activeHoldDurationMs: Long = 0L,
    val dashThresholdMs: Long = 220L,
    val autoCommitProgress: Float = 0f,
    val isRawEditMode: Boolean = false,
    val decodeResult: MorseEngine.DecodeResult = MorseEngine.decode(""),
    val isSpeechReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val isSpeechAvailable: Boolean = true
) {
    val bufferCandidateChar: Char?
        get() = if (currentSymbolBuffer.isEmpty()) null else MorseEngine.lookupCharacter(currentSymbolBuffer)

    val isBufferValidPrefix: Boolean
        get() = MorseEngine.isValidPrefix(currentSymbolBuffer)
}

class TactiCodeViewModel(application: Application) : AndroidViewModel(application) {

    private val tactileController = TactileController(application)
    private val speechController = SpeechController(application)

    private val _uiState = MutableStateFlow(
        TactiCodeUiState(
            hasVibrator = tactileController.hasVibrator,
            hasVibratePermission = tactileController.hasVibratePermission,
            isSystemHapticsEnabled = tactileController.isSystemHapticsEnabled,
            isPowerSaveMode = tactileController.isPowerSaveMode
        )
    )
    val uiState: StateFlow<TactiCodeUiState> = _uiState.asStateFlow()

    private var holdTimerJob: Job? = null
    private var autoCommitJob: Job? = null
    private var pressStartTimeMs: Long = 0L

    companion object {
        private const val LETTER_COMMIT_DELAY_MS = 800L
        private const val WORD_BREAK_EXTRA_DELAY_MS = 1000L
        private const val KEY_PRESS_HAPTIC_MS = 28L
        private const val KEY_PRESS_AMPLITUDE = 200
        private const val DASH_THRESHOLD_HAPTIC_MS = 75L
        private const val DASH_THRESHOLD_AMPLITUDE = 255
    }

    init {
        viewModelScope.launch {
            combine(
                tactileController.isTransmitting,
                tactileController.currentStep,
                tactileController.progress
            ) { transmitting, step, progress ->
                Triple(transmitting, step, progress)
            }.collect { (transmitting, step, progress) ->
                _uiState.update {
                    it.copy(
                        isTransmitting = transmitting,
                        currentVibrationStep = step,
                        transmissionProgress = progress
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                speechController.isReady,
                speechController.isSpeaking,
                speechController.isAvailable
            ) { ready, speaking, available ->
                Triple(ready, speaking, available)
            }.collect { (ready, speaking, available) ->
                _uiState.update {
                    it.copy(
                        isSpeechReady = ready,
                        isSpeaking = speaking,
                        isSpeechAvailable = available
                    )
                }
            }
        }
    }

    fun selectNavTab(tab: TactiCodeNavTab) {
        if (_uiState.value.activeNavTab == tab) return
        tactileController.stopTransmission()
        if (tab != TactiCodeNavTab.HOME) {
            speechController.stop()
        }
        _uiState.update { it.copy(activeNavTab = tab) }
    }

    fun selectCommunicationMode(mode: CommunicationMode) {
        if (_uiState.value.communicationMode == mode) return
        tactileController.stopTransmission()
        if (mode != CommunicationMode.SEND) {
            speechController.stop()
        }
        _uiState.update { it.copy(communicationMode = mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setReferenceDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showReferenceDialog = visible) }
    }

    fun previewLearnCharacter(code: String) {
        val state = _uiState.value
        tactileController.transmitMorse(
            morseCode = code,
            unitMs = state.signalSpeed.unitMs,
            enableHardwareVibration = state.isHapticsFeatureEnabled
        )
    }

    fun refreshHapticsStatus() {
        _uiState.update {
            it.copy(
                hasVibrator = tactileController.hasVibrator,
                hasVibratePermission = tactileController.hasVibratePermission,
                isSystemHapticsEnabled = tactileController.isSystemHapticsEnabled,
                isPowerSaveMode = tactileController.isPowerSaveMode
            )
        }
    }

    fun setHapticsFeatureEnabled(enabled: Boolean) {
        if (!enabled && _uiState.value.isTransmitting) {
            tactileController.stopTransmission()
        }
        _uiState.update { it.copy(isHapticsFeatureEnabled = enabled) }
    }

    fun openHapticsPromptDialog() {
        refreshHapticsStatus()
        _uiState.update {
            it.copy(
                showHapticsPromptDialog = true,
                pendingTransmitAfterHapticsPrompt = false
            )
        }
    }

    fun dismissHapticsPromptDialog(enableHaptics: Boolean? = null) {
        val current = _uiState.value
        val shouldStartTransmit = current.pendingTransmitAfterHapticsPrompt &&
            current.encodeResult.morseCode.isNotEmpty()
        val finalHaptics = enableHaptics ?: current.isHapticsFeatureEnabled

        _uiState.update { state ->
            state.copy(
                isHapticsFeatureEnabled = finalHaptics,
                showHapticsPromptDialog = false,
                pendingTransmitAfterHapticsPrompt = false
            )
        }

        if (shouldStartTransmit) {
            val updated = _uiState.value
            tactileController.transmitMorse(
                morseCode = updated.encodeResult.morseCode,
                unitMs = updated.signalSpeed.unitMs,
                enableHardwareVibration = finalHaptics
            )
        }
    }

    fun triggerTestVibration() {
        refreshHapticsStatus()
        tactileController.triggerTestPattern(_uiState.value.signalSpeed.unitMs)
    }

    // --- Transmit Mode ---

    fun onInputTextChanged(newText: String) {
        if (_uiState.value.isTransmitting) {
            tactileController.stopTransmission()
        }
        val encoded = MorseEngine.encode(newText)
        _uiState.update {
            it.copy(
                inputText = newText,
                encodeResult = encoded
            )
        }
    }

    fun selectSpeed(speed: SignalSpeed) {
        _uiState.update { it.copy(signalSpeed = speed) }
    }

    fun toggleVibrationTransmission() {
        val state = _uiState.value
        if (state.isTransmitting) {
            tactileController.stopTransmission()
            return
        }
        refreshHapticsStatus()
        val refreshed = _uiState.value
        if (!refreshed.hasVibratePermission) {
            _uiState.update {
                it.copy(
                    showHapticsPromptDialog = true,
                    pendingTransmitAfterHapticsPrompt = true
                )
            }
            return
        }
        val morse = refreshed.encodeResult.morseCode
        if (morse.isNotEmpty()) {
            tactileController.transmitMorse(
                morseCode = morse,
                unitMs = refreshed.signalSpeed.unitMs,
                enableHardwareVibration = refreshed.isHapticsFeatureEnabled
            )
        }
    }

    fun transmitVisualOnlyOrCurrent() {
        val state = _uiState.value
        val morse = state.encodeResult.morseCode
        _uiState.update { it.copy(showHapticsPromptDialog = false) }
        if (morse.isNotEmpty()) {
            tactileController.transmitMorse(
                morseCode = morse,
                unitMs = state.signalSpeed.unitMs,
                enableHardwareVibration = state.isHapticsFeatureEnabled
            )
        }
    }

    fun clearTransmit() {
        tactileController.stopTransmission()
        _uiState.update {
            it.copy(
                inputText = "",
                encodeResult = MorseEngine.encode("")
            )
        }
    }

    // --- Compose Mode ---

    fun onTouchPadPressDown() {
        tactileController.stopTransmission()
        autoCommitJob?.cancel()
        autoCommitJob = null
        holdTimerJob?.cancel()

        pressStartTimeMs = SystemClock.elapsedRealtime()
        val hapticsEnabled = _uiState.value.isHapticsFeatureEnabled
        tactileController.triggerPulse(
            durationMs = KEY_PRESS_HAPTIC_MS,
            amplitude = KEY_PRESS_AMPLITUDE,
            enableHardwareHaptics = hapticsEnabled
        )

        _uiState.update {
            it.copy(
                isTouchPressed = true,
                activeHoldDurationMs = 0L,
                autoCommitProgress = 0f
            )
        }

        val threshold = _uiState.value.dashThresholdMs
        var dashFeedbackFired = false

        holdTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(16L)
                val elapsed = SystemClock.elapsedRealtime() - pressStartTimeMs
                if (!dashFeedbackFired && elapsed >= threshold) {
                    dashFeedbackFired = true
                    tactileController.triggerPulse(
                        durationMs = DASH_THRESHOLD_HAPTIC_MS,
                        amplitude = DASH_THRESHOLD_AMPLITUDE,
                        enableHardwareHaptics = _uiState.value.isHapticsFeatureEnabled
                    )
                }
                _uiState.update { it.copy(activeHoldDurationMs = elapsed) }
            }
        }
    }

    fun onTouchPadRelease() {
        if (!_uiState.value.isTouchPressed) return
        holdTimerJob?.cancel()
        holdTimerJob = null

        val durationMs = (SystemClock.elapsedRealtime() - pressStartTimeMs).coerceAtLeast(1L)
        val threshold = _uiState.value.dashThresholdMs
        val symbol = if (durationMs >= threshold) MorseEngine.DASH else MorseEngine.DOT

        _uiState.update { state ->
            val updatedBuffer = state.currentSymbolBuffer + symbol
            val previewSequence = buildCombinedSequence(state.morseSequence, updatedBuffer)
            state.copy(
                isTouchPressed = false,
                activeHoldDurationMs = 0L,
                currentSymbolBuffer = updatedBuffer,
                decodeResult = MorseEngine.decode(previewSequence)
            )
        }

        startAutoCommitTimer()
    }

    fun onTouchPadCancel() {
        holdTimerJob?.cancel()
        holdTimerJob = null
        _uiState.update {
            it.copy(
                isTouchPressed = false,
                activeHoldDurationMs = 0L
            )
        }
    }

    private fun startAutoCommitTimer() {
        autoCommitJob?.cancel()
        autoCommitJob = viewModelScope.launch {
            val stepMs = 25L
            var elapsed = 0L
            while (elapsed < LETTER_COMMIT_DELAY_MS && isActive) {
                val remainingRatio = 1f - (elapsed.toFloat() / LETTER_COMMIT_DELAY_MS.toFloat())
                _uiState.update { it.copy(autoCommitProgress = remainingRatio.coerceIn(0f, 1f)) }
                delay(stepMs)
                elapsed += stepMs
            }
            if (!isActive) return@launch

            commitBufferInternal()

            delay(WORD_BREAK_EXTRA_DELAY_MS)
            if (!isActive) return@launch

            appendWordSeparatorIfNeeded()
        }
    }

    fun commitCurrentBufferOrSpace() {
        autoCommitJob?.cancel()
        autoCommitJob = null
        if (_uiState.value.currentSymbolBuffer.isNotEmpty()) {
            commitBufferInternal()
        } else {
            appendWordSeparatorIfNeeded()
        }
    }

    fun insertWordSeparator() {
        autoCommitJob?.cancel()
        autoCommitJob = null
        if (_uiState.value.currentSymbolBuffer.isNotEmpty()) {
            commitBufferInternal()
        }
        appendWordSeparatorIfNeeded()
    }

    private fun commitBufferInternal() {
        _uiState.update { state ->
            val buffer = state.currentSymbolBuffer
            if (buffer.isEmpty()) {
                return@update state.copy(autoCommitProgress = 0f)
            }
            val updatedSeq = buildCombinedSequence(state.morseSequence, buffer)
            state.copy(
                morseSequence = updatedSeq,
                currentSymbolBuffer = "",
                autoCommitProgress = 0f,
                decodeResult = MorseEngine.decode(updatedSeq)
            )
        }
    }

    private fun appendWordSeparatorIfNeeded() {
        _uiState.update { state ->
            val trimmed = state.morseSequence.trimEnd()
            if (trimmed.isEmpty() || trimmed.endsWith(MorseEngine.WORD_SEPARATOR)) {
                return@update state
            }
            val updatedSeq = "$trimmed ${MorseEngine.WORD_SEPARATOR}"
            state.copy(
                morseSequence = updatedSeq,
                decodeResult = MorseEngine.decode(updatedSeq)
            )
        }
    }

    fun backspaceCompose() {
        autoCommitJob?.cancel()
        autoCommitJob = null
        _uiState.update { state ->
            if (state.currentSymbolBuffer.isNotEmpty()) {
                val updatedBuffer = state.currentSymbolBuffer.dropLast(1)
                val preview = buildCombinedSequence(state.morseSequence, updatedBuffer)
                state.copy(
                    currentSymbolBuffer = updatedBuffer,
                    autoCommitProgress = 0f,
                    decodeResult = MorseEngine.decode(preview)
                )
            } else if (state.morseSequence.isNotEmpty()) {
                val trimmed = state.morseSequence.trimEnd()
                val updatedSeq = if (trimmed.endsWith(MorseEngine.WORD_SEPARATOR)) {
                    trimmed.dropLast(1).trimEnd()
                } else {
                    trimmed.dropLast(1).trimEnd()
                }
                state.copy(
                    morseSequence = updatedSeq,
                    autoCommitProgress = 0f,
                    decodeResult = MorseEngine.decode(updatedSeq)
                )
            } else {
                state
            }
        }
    }

    fun toggleRawEditMode() {
        autoCommitJob?.cancel()
        autoCommitJob = null
        if (_uiState.value.currentSymbolBuffer.isNotEmpty()) {
            commitBufferInternal()
        }
        _uiState.update { it.copy(isRawEditMode = !it.isRawEditMode) }
    }

    fun onRawMorseChanged(rawMorse: String) {
        autoCommitJob?.cancel()
        autoCommitJob = null
        _uiState.update { state ->
            state.copy(
                morseSequence = rawMorse,
                currentSymbolBuffer = "",
                autoCommitProgress = 0f,
                decodeResult = MorseEngine.decode(rawMorse)
            )
        }
    }

    fun clearCompose() {
        holdTimerJob?.cancel()
        autoCommitJob?.cancel()
        speechController.stop()
        _uiState.update {
            it.copy(
                morseSequence = "",
                currentSymbolBuffer = "",
                isTouchPressed = false,
                activeHoldDurationMs = 0L,
                autoCommitProgress = 0f,
                decodeResult = MorseEngine.decode("")
            )
        }
    }

    fun toggleSpeakDecodedText() {
        val state = _uiState.value
        if (state.isSpeaking) {
            speechController.stop()
            return
        }
        if (state.currentSymbolBuffer.isNotEmpty()) {
            commitBufferInternal()
        }
        val textToSpeak = _uiState.value.decodeResult.decodedText
            .replace("?", " unknown ")
            .trim()
        if (textToSpeak.isNotEmpty()) {
            speechController.speak(textToSpeak)
        }
    }

    fun toggleFeelComposedMorse() {
        val state = _uiState.value
        if (state.isTransmitting) {
            tactileController.stopTransmission()
            return
        }
        autoCommitJob?.cancel()
        autoCommitJob = null
        if (state.currentSymbolBuffer.isNotEmpty()) {
            commitBufferInternal()
        }
        refreshHapticsStatus()
        val updated = _uiState.value
        val morse = updated.morseSequence.trim()
        if (morse.isNotEmpty()) {
            tactileController.transmitMorse(
                morseCode = morse,
                unitMs = updated.signalSpeed.unitMs,
                enableHardwareVibration = updated.isHapticsFeatureEnabled
            )
        }
    }

    private fun buildCombinedSequence(committed: String, buffer: String): String {
        val cleanCommitted = committed.trimEnd()
        return when {
            buffer.isEmpty() -> cleanCommitted
            cleanCommitted.isEmpty() -> buffer
            else -> "$cleanCommitted $buffer"
        }
    }

    override fun onCleared() {
        super.onCleared()
        holdTimerJob?.cancel()
        autoCommitJob?.cancel()
        tactileController.release()
        speechController.release()
    }
}
