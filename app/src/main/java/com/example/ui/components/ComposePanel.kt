package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.morse.MorseEngine
import com.example.ui.TactiCodeUiState
import com.example.ui.theme.MorseMonoFontFamily

@Composable
fun ComposePanel(
    uiState: TactiCodeUiState,
    onTouchDown: () -> Unit,
    onTouchUp: () -> Unit,
    onTouchCancel: () -> Unit,
    onCommitLetter: () -> Unit,
    onInsertWordBreak: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onToggleRawEdit: () -> Unit,
    onRawMorseChanged: (String) -> Unit,
    onToggleSpeak: () -> Unit,
    onToggleFeelPattern: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isDashHold = uiState.isTouchPressed && uiState.activeHoldDurationMs >= uiState.dashThresholdMs
    val decode = uiState.decodeResult
    val hasDecodedContent = decode.decodedText.isNotEmpty()
    val hasValidationIssues = decode.hasUnsupportedSymbols || decode.invalidTokens.isNotEmpty()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Large Rounded Tactile Telegraph Touch Pad (matching reference mockup)
        val padContainerColor by animateColorAsState(
            targetValue = when {
                isDashHold -> MaterialTheme.colorScheme.primaryContainer
                uiState.isTouchPressed -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            },
            label = "padContainerColor"
        )
        val padContentColor by animateColorAsState(
            targetValue = if (uiState.isTouchPressed) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            label = "padContentColor"
        )
        val padBorderColor by animateColorAsState(
            targetValue = if (uiState.isTouchPressed) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
            label = "padBorderColor"
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 216.dp)
                .testTag("morse_touch_pad")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        onTouchDown()
                        try {
                            var activePointerId = down.id
                            var finished = false
                            while (!finished) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == activePointerId }
                                    ?: event.changes.firstOrNull()
                                if (change == null) {
                                    onTouchCancel()
                                    finished = true
                                } else {
                                    activePointerId = change.id
                                    if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                        change.consume()
                                        onTouchUp()
                                        finished = true
                                    } else {
                                        change.consume()
                                    }
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            onTouchCancel()
                            throw cancelled
                        }
                    }
                },
            shape = RoundedCornerShape(28.dp),
            color = padContainerColor,
            contentColor = padContentColor,
            border = BorderStroke(if (uiState.isTouchPressed) 2.dp else 1.5.dp, padBorderColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isTouchPressed) Icons.Rounded.GraphicEq else Icons.Rounded.TouchApp,
                        contentDescription = stringResource(R.string.touch_pad_idle),
                        modifier = Modifier.size(48.dp)
                    )

                    if (uiState.isTouchPressed) {
                        Text(
                            text = stringResource(
                                if (isDashHold) R.string.touch_pad_dash else R.string.touch_pad_dot
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.activeHoldDurationMs} ms",
                            fontFamily = MorseMonoFontFamily,
                            fontSize = 13.sp
                        )
                        val holdRatio = (uiState.activeHoldDurationMs.toFloat() / uiState.dashThresholdMs.toFloat())
                            .coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { holdRatio },
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = padContentColor,
                            trackColor = padContentColor.copy(alpha = 0.25f)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.touch_pad_idle),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.touch_pad_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Two-Pill Status & TTS Control Row (matching reference mockup bottom pills)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Pill: Tap/Hold legend when idle, or live current character buffer + countdown
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1.55f)
                    .heightIn(min = 48.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val buffer = uiState.currentSymbolBuffer
                    if (buffer.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.touch_pad_hint_compact),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        val candidate = uiState.bufferCandidateChar
                        val validPrefix = uiState.isBufferValidPrefix
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = MorseEngine.toDisplaySymbols(buffer),
                                fontFamily = MorseMonoFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (validPrefix) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.testTag("current_symbol_buffer")
                            )
                            Text(
                                text = when {
                                    candidate != null -> "→ $candidate"
                                    !validPrefix -> "?"
                                    else -> "…"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (!validPrefix) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        if (uiState.autoCommitProgress > 0f) {
                            LinearProgressIndicator(
                                progress = { uiState.autoCommitProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }

            // Right Pill: Speak / Stop TTS button
            val speakEnabled = (hasDecodedContent && uiState.isSpeechReady && uiState.isSpeechAvailable) || uiState.isSpeaking
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (uiState.isSpeaking) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (uiState.isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(0.95f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = speakEnabled, onClick = onToggleSpeak)
                    .testTag("speak_tts_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (uiState.isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = when {
                            uiState.isSpeaking -> MaterialTheme.colorScheme.onErrorContainer
                            speakEnabled -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            when {
                                !uiState.isSpeechAvailable -> R.string.audio_tts_off
                                uiState.isSpeaking -> R.string.audio_tts_stop
                                else -> R.string.audio_tts_speak
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = when {
                            uiState.isSpeaking -> MaterialTheme.colorScheme.onErrorContainer
                            speakEnabled -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        maxLines = 1
                    )
                }
            }
        }

        // Real-Time Visual Signal Monitor
        val combinedMorseForMonitor = remember(uiState.morseSequence, uiState.currentSymbolBuffer) {
            buildString {
                append(uiState.morseSequence)
                if (uiState.currentSymbolBuffer.isNotEmpty()) {
                    if (isNotEmpty() && !endsWith(" ")) append(" ")
                    append(uiState.currentSymbolBuffer)
                }
            }
        }
        val composeElements = remember(combinedMorseForMonitor) {
            MorseEngine.extractSignalElements(combinedMorseForMonitor)
        }
        val activePlaybackStep = if (uiState.isTransmitting && !uiState.isTouchPressed) {
            uiState.currentVibrationStep
        } else {
            null
        }
        val isPlaybackPulseActive = activePlaybackStep?.isVibrating == true
        val composeMonitorStatus = when {
            uiState.isTouchPressed && isDashHold -> stringResource(R.string.signal_monitor_holding_dash)
            uiState.isTouchPressed -> stringResource(R.string.signal_monitor_holding_dot)
            uiState.isTransmitting -> when {
                activePlaybackStep?.isVibrating == true && activePlaybackStep.symbol == MorseEngine.DOT ->
                    stringResource(R.string.signal_monitor_live_dot)
                activePlaybackStep?.isVibrating == true && activePlaybackStep.symbol == MorseEngine.DASH ->
                    stringResource(R.string.signal_monitor_live_dash)
                activePlaybackStep?.symbol == '/' ->
                    stringResource(R.string.signal_monitor_word_gap)
                else -> stringResource(R.string.signal_monitor_gap)
            }
            composeElements.isNotEmpty() -> when (composeElements.last().type) {
                MorseEngine.SignalElementType.DOT -> stringResource(R.string.signal_monitor_holding_dot)
                MorseEngine.SignalElementType.DASH -> stringResource(R.string.signal_monitor_holding_dash)
                MorseEngine.SignalElementType.WORD_GAP -> stringResource(R.string.signal_monitor_word_gap)
            }
            else -> stringResource(R.string.signal_monitor_idle)
        }

        VisualSignalMonitor(
            elements = composeElements,
            statusText = composeMonitorStatus,
            isSignalActive = uiState.isTouchPressed || isPlaybackPulseActive,
            isTransmitting = uiState.isTransmitting && !uiState.isTouchPressed,
            activeSignalIndex = activePlaybackStep?.signalIndex ?: -1,
            completedCount = activePlaybackStep?.completedCount ?: 0,
            liveInputActive = uiState.isTouchPressed,
            liveInputIsDash = isDashHold
        )

        // Quick Keyer Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onCommitLetter,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("commit_letter_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_commit_letter),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onInsertWordBreak,
                modifier = Modifier
                    .weight(0.75f)
                    .heightIn(min = 48.dp)
                    .testTag("word_space_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SpaceBar,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "/",
                    fontFamily = MorseMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onBackspace,
                enabled = uiState.currentSymbolBuffer.isNotEmpty() || uiState.morseSequence.isNotEmpty(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("compose_backspace_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = stringResource(R.string.action_backspace)
                )
            }
            IconButton(
                onClick = onToggleRawEdit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_raw_edit_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.morse_edit_toggle),
                    tint = if (uiState.isRawEditMode) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            IconButton(
                onClick = onClear,
                enabled = uiState.currentSymbolBuffer.isNotEmpty() || uiState.morseSequence.isNotEmpty(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("compose_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.action_clear)
                )
            }
        }

        // Optional Raw Morse Sequence Editor
        if (uiState.isRawEditMode) {
            OutlinedTextField(
                value = uiState.morseSequence,
                onValueChange = onRawMorseChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("raw_morse_input"),
                label = { Text(stringResource(R.string.morse_sequence_label)) },
                placeholder = { Text(stringResource(R.string.morse_sequence_placeholder)) },
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = MorseMonoFontFamily,
                    fontSize = 16.sp
                ),
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Decoded Text Output + Validation
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (hasValidationIssues) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.decoded_text_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasDecodedContent && !hasValidationIssues) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.validation_valid),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text(
                    text = if (hasDecodedContent) {
                        decode.decodedText
                    } else {
                        stringResource(R.string.decoded_text_empty)
                    },
                    style = if (hasDecodedContent) {
                        MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp)
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = if (hasDecodedContent) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decoded_text_output")
                )

                if (hasValidationIssues) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_validation_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (decode.hasUnsupportedSymbols) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.validation_invalid_symbol_chars),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                            if (decode.invalidTokens.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${stringResource(R.string.validation_invalid_morse_prefix)} ${decode.invalidTokens.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
                if (combinedMorseForMonitor.isNotEmpty() || uiState.isTransmitting) {
                    OutlinedButton(
                        onClick = onToggleFeelPattern,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("compose_feel_pattern_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isTransmitting) Icons.Rounded.Stop else Icons.Rounded.Vibration,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (uiState.isTransmitting) {
                                    R.string.action_stop_vibrate
                                } else {
                                    R.string.action_feel_pattern
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
