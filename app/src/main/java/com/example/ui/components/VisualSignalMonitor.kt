package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.MorseMonoFontFamily

private data class SignalTokenGroup(
    val tokenIndex: Int,
    val characterLabel: String,
    val isTokenValid: Boolean,
    val isWordGap: Boolean,
    val elements: List<MorseEngine.SignalElement>
)

@Composable
fun VisualSignalMonitor(
    elements: List<MorseEngine.SignalElement>,
    statusText: String,
    isSignalActive: Boolean,
    isTransmitting: Boolean = false,
    activeSignalIndex: Int = -1,
    completedCount: Int = 0,
    liveInputActive: Boolean = false,
    liveInputIsDash: Boolean = false,
    modifier: Modifier = Modifier
) {
    val groups = remember(elements) {
        if (elements.isEmpty()) {
            emptyList()
        } else {
            val grouped = mutableListOf<SignalTokenGroup>()
            var currentToken = elements.first().tokenIndex
            var currentItems = mutableListOf<MorseEngine.SignalElement>()

            for (el in elements) {
                if (el.tokenIndex != currentToken) {
                    val first = currentItems.first()
                    grouped.add(
                        SignalTokenGroup(
                            tokenIndex = first.tokenIndex,
                            characterLabel = first.characterLabel ?: "?",
                            isTokenValid = first.isTokenValid,
                            isWordGap = first.type == MorseEngine.SignalElementType.WORD_GAP,
                            elements = currentItems.toList()
                        )
                    )
                    currentToken = el.tokenIndex
                    currentItems = mutableListOf()
                }
                currentItems.add(el)
            }
            if (currentItems.isNotEmpty()) {
                val first = currentItems.first()
                grouped.add(
                    SignalTokenGroup(
                        tokenIndex = first.tokenIndex,
                        characterLabel = first.characterLabel ?: "?",
                        isTokenValid = first.isTokenValid,
                        isWordGap = first.type == MorseEngine.SignalElementType.WORD_GAP,
                        elements = currentItems.toList()
                    )
                )
            }
            grouped
        }
    }

    val listState = rememberLazyListState()

    // Auto-scroll to active transmitting symbol or latest keyed input
    LaunchedEffect(isTransmitting, activeSignalIndex, completedCount, groups.size, liveInputActive) {
        val totalItems = groups.size + if (liveInputActive) 1 else 0
        if (totalItems == 0) return@LaunchedEffect

        if (isTransmitting) {
            val targetElementIdx = if (activeSignalIndex >= 0) activeSignalIndex else completedCount
            val groupIdx = groups.indexOfFirst { grp ->
                grp.elements.any { it.index >= targetElementIdx }
            }.let { if (it >= 0) it else (groups.lastIndex).coerceAtLeast(0) }
            listState.animateScrollToItem(groupIdx)
        } else {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val statusDotColor by animateColorAsState(
        targetValue = if (isSignalActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 80),
        label = "monitorStatusDot"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_signal_monitor"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSignalActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.signal_monitor_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSignalActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSignalActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusText,
                            fontFamily = MorseMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSignalActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.testTag("signal_monitor_status")
                        )
                    }
                }
            }

            if (groups.isEmpty() && !liveInputActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = stringResource(R.string.signal_monitor_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(
                        items = groups,
                        key = { _, group -> "${group.tokenIndex}_${group.elements.first().index}" }
                    ) { _, group ->
                        if (group.isWordGap) {
                            val gapEl = group.elements.first()
                            val isActiveGap = isTransmitting && activeSignalIndex == gapEl.index
                            val isPassedGap = isTransmitting && gapEl.index < completedCount && !isActiveGap
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    isActiveGap -> MaterialTheme.colorScheme.primaryContainer
                                    isPassedGap -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isActiveGap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = "/",
                                    fontFamily = MorseMonoFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActiveGap) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            SignalGroupView(
                                group = group,
                                isTransmitting = isTransmitting,
                                activeSignalIndex = activeSignalIndex,
                                completedCount = completedCount
                            )
                        }
                    }

                    if (liveInputActive) {
                        item(key = "live_input_pulse") {
                            LiveInputPulseView(isDash = liveInputIsDash)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalGroupView(
    group: SignalTokenGroup,
    isTransmitting: Boolean,
    activeSignalIndex: Int,
    completedCount: Int
) {
    val hasActiveElement = isTransmitting && group.elements.any { it.index == activeSignalIndex }
    val containerColor = when {
        !group.isTokenValid -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        hasActiveElement -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        !group.isTokenValid -> MaterialTheme.colorScheme.error
        hasActiveElement -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                group.elements.forEach { el ->
                    val isActive = isTransmitting && el.index == activeSignalIndex
                    val isCompleted = isTransmitting && el.index < completedCount && !isActive
                    SignalPulseBar(
                        isDash = el.type == MorseEngine.SignalElementType.DASH,
                        isActive = isActive,
                        isCompleted = isCompleted,
                        isError = !group.isTokenValid
                    )
                }
            }
            Text(
                text = group.characterLabel,
                fontFamily = MorseMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    !group.isTokenValid -> MaterialTheme.colorScheme.error
                    hasActiveElement -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun SignalPulseBar(
    isDash: Boolean,
    isActive: Boolean,
    isCompleted: Boolean,
    isError: Boolean
) {
    val width = if (isDash) 28.dp else 10.dp
    val height = if (isActive) 12.dp else 10.dp

    val fillColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            isActive -> MaterialTheme.colorScheme.primary
            isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
        },
        animationSpec = tween(durationMillis = 60),
        label = "pulseBarColor"
    )

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(percent = 50))
            .background(fillColor)
    )
}

@Composable
private fun LiveInputPulseView(isDash: Boolean) {
    val barWidth by animateDpAsState(
        targetValue = if (isDash) 34.dp else 12.dp,
        animationSpec = tween(durationMillis = 90),
        label = "liveInputWidth"
    )

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(12.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = if (isDash) "—" else "•",
                fontFamily = MorseMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
