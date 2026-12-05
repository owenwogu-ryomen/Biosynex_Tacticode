package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.morse.MorseEngine
import com.example.ui.SignalSpeed
import com.example.ui.TactiCodeUiState
import com.example.ui.theme.MorseMonoFontFamily

@Composable
fun TransmitPanel(
    uiState: TactiCodeUiState,
    onInputTextChanged: (String) -> Unit,
    onSelectSpeed: (SignalSpeed) -> Unit,
    onToggleHapticsFeature: (Boolean) -> Unit,
    onOpenHapticsSettings: () -> Unit,
    onToggleTransmission: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val hasMorse = uiState.encodeResult.morseCode.isNotEmpty()
    val unsupported = uiState.encodeResult.unsupportedChars

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Plain Text Input
        OutlinedTextField(
            value = uiState.inputText,
            onValueChange = onInputTextChanged,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transmit_text_input"),
            label = { Text(stringResource(R.string.transmit_input_label)) },
            placeholder = { Text(stringResource(R.string.transmit_input_placeholder)) },
            minLines = 2,
            maxLines = 4,
            trailingIcon = {
                if (uiState.inputText.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("transmit_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.action_clear)
                        )
                    }
                }
            },
            shape = RoundedCornerShape(18.dp)
        )

        // Encoded Morse Output + Validation
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        text = stringResource(R.string.transmit_morse_output_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasMorse && unsupported.isEmpty()) {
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

                if (hasMorse) {
                    Text(
                        text = MorseEngine.toDisplaySymbols(uiState.encodeResult.morseCode),
                        fontFamily = MorseMonoFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transmit_morse_output")
                    )
                } else {
                    Text(
                        text = stringResource(R.string.transmit_morse_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (unsupported.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.validation_unsupported_chars_prefix)} ${unsupported.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Real-Time Visual Signal Monitor
        val signalElements = remember(uiState.encodeResult.morseCode) {
            MorseEngine.extractSignalElements(uiState.encodeResult.morseCode)
        }
        val activeStep = uiState.currentVibrationStep
        val isPulseActive = uiState.isTransmitting && activeStep?.isVibrating == true
        val monitorStatus = when {
            uiState.isTransmitting -> when {
                activeStep?.isVibrating == true && activeStep.symbol == MorseEngine.DOT ->
                    stringResource(R.string.signal_monitor_live_dot)
                activeStep?.isVibrating == true && activeStep.symbol == MorseEngine.DASH ->
                    stringResource(R.string.signal_monitor_live_dash)
                activeStep?.symbol == '/' ->
                    stringResource(R.string.signal_monitor_word_gap)
                else -> stringResource(R.string.signal_monitor_gap)
            }
            hasMorse -> stringResource(R.string.signal_monitor_ready)
            else -> stringResource(R.string.signal_monitor_idle)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VisualSignalMonitor(
                elements = signalElements,
                statusText = monitorStatus,
                isSignalActive = isPulseActive,
                isTransmitting = uiState.isTransmitting,
                activeSignalIndex = activeStep?.signalIndex ?: -1,
                completedCount = activeStep?.completedCount ?: 0
            )

            if (uiState.isTransmitting) {
                LinearProgressIndicator(
                    progress = { uiState.transmissionProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            if (!uiState.hasVibrator) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.transmit_no_vibrator),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (uiState.isPowerSaveMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable(onClick = onOpenHapticsSettings)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.transmit_power_save_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Two-Pill Row: Speed Selector + Tactile Haptics Toggle (matching reference aesthetic)
        val hapticsReady = uiState.isHapticsFeatureEnabled &&
            uiState.hasVibratePermission &&
            uiState.hasVibrator

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val speedShortRes = when (uiState.signalSpeed) {
                SignalSpeed.SLOW -> R.string.speed_short_slow
                SignalSpeed.STANDARD -> R.string.speed_short_standard
                SignalSpeed.FAST -> R.string.speed_short_fast
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !uiState.isTransmitting) {
                        val next = when (uiState.signalSpeed) {
                            SignalSpeed.SLOW -> SignalSpeed.STANDARD
                            SignalSpeed.STANDARD -> SignalSpeed.FAST
                            SignalSpeed.FAST -> SignalSpeed.SLOW
                        }
                        onSelectSpeed(next)
                    }
                    .testTag("speed_cycle_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(speedShortRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hapticsReady) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    }
                ),
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (!uiState.hasVibratePermission || !uiState.hasVibrator) {
                            onOpenHapticsSettings()
                        } else {
                            onToggleHapticsFeature(!uiState.isHapticsFeatureEnabled)
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = if (hapticsReady) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                if (uiState.isHapticsFeatureEnabled) {
                                    R.string.haptics_pill_on
                                } else {
                                    R.string.haptics_pill_off
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hapticsReady) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            maxLines = 1
                        )
                    }
                    Switch(
                        checked = uiState.isHapticsFeatureEnabled,
                        onCheckedChange = onToggleHapticsFeature,
                        modifier = Modifier.testTag("transmit_haptics_switch")
                    )
                }
            }
        }

        // Primary Transmit / Stop Button
        Button(
            onClick = onToggleTransmission,
            enabled = hasMorse || uiState.isTransmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("transmit_vibrate_button"),
            shape = RoundedCornerShape(16.dp),
            colors = if (uiState.isTransmitting) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            } else {
                ButtonDefaults.buttonColors()
            }
        ) {
            Icon(
                imageVector = if (uiState.isTransmitting) Icons.Rounded.Stop else Icons.Rounded.Vibration,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (uiState.isTransmitting) R.string.action_stop_vibrate else R.string.action_vibrate
                ),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
