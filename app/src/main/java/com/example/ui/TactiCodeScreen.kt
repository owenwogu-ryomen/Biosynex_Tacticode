package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.ComposePanel
import com.example.ui.components.HapticsSettingsDialog
import com.example.ui.components.LearnPanel
import com.example.ui.components.TactiCodeLogo
import com.example.ui.components.TransmitPanel

@Composable
fun TactiCodeScreen(
    uiState: TactiCodeUiState,
    viewModel: TactiCodeViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshHapticsStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = uiState.activeNavTab != TactiCodeNavTab.HOME) {
        viewModel.selectNavTab(TactiCodeNavTab.HOME)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TactiCodeHeader(
                    onOpenSettings = { viewModel.openHapticsPromptDialog() },
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    TactiCodeBottomBar(
                        activeTab = uiState.activeNavTab,
                        onSelectTab = viewModel::selectNavTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TactiCodeNavTab.entries.forEach { tab ->
                            val selected = uiState.activeNavTab == tab
                            val icon = when (tab) {
                                TactiCodeNavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                TactiCodeNavTab.LEARN -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectNavTab(tab) },
                                icon = { Icon(imageVector = icon, contentDescription = null) },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)

                    when (uiState.activeNavTab) {
                        TactiCodeNavTab.HOME -> {
                            Column(
                                modifier = contentModifier.fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SendReceivePillSwitcher(
                                    selectedMode = uiState.communicationMode,
                                    onSelectMode = viewModel::selectCommunicationMode,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )

                                when (uiState.communicationMode) {
                                    CommunicationMode.SEND -> ComposePanel(
                                        uiState = uiState,
                                        onTouchDown = viewModel::onTouchPadPressDown,
                                        onTouchUp = viewModel::onTouchPadRelease,
                                        onTouchCancel = viewModel::onTouchPadCancel,
                                        onCommitLetter = viewModel::commitCurrentBufferOrSpace,
                                        onInsertWordBreak = viewModel::insertWordSeparator,
                                        onBackspace = viewModel::backspaceCompose,
                                        onClear = viewModel::clearCompose,
                                        onToggleRawEdit = viewModel::toggleRawEditMode,
                                        onRawMorseChanged = viewModel::onRawMorseChanged,
                                        onToggleSpeak = viewModel::toggleSpeakDecodedText,
                                        onToggleFeelPattern = viewModel::toggleFeelComposedMorse,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    CommunicationMode.RECEIVE -> TransmitPanel(
                                        uiState = uiState,
                                        onInputTextChanged = viewModel::onInputTextChanged,
                                        onSelectSpeed = viewModel::selectSpeed,
                                        onToggleHapticsFeature = viewModel::setHapticsFeatureEnabled,
                                        onOpenHapticsSettings = viewModel::openHapticsPromptDialog,
                                        onToggleTransmission = viewModel::toggleVibrationTransmission,
                                        onClear = viewModel::clearTransmit,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        TactiCodeNavTab.LEARN -> LearnPanel(
                            onPreviewCode = viewModel::previewLearnCharacter,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (uiState.showHapticsPromptDialog) {
        HapticsSettingsDialog(
            uiState = uiState,
            onToggleHapticsFeature = viewModel::setHapticsFeatureEnabled,
            onSelectThemeMode = viewModel::setThemeMode,
            onTestVibration = viewModel::triggerTestVibration,
            onOpenAppSettings = { openAppSettings(context) },
            onOpenSoundHapticsSettings = { openSoundHapticsSettings(context) },
            onEnableAndContinue = {
                viewModel.dismissHapticsPromptDialog(enableHaptics = true)
            },
            onVisualOnly = {
                viewModel.dismissHapticsPromptDialog(enableHaptics = false)
            }
        )
    }
}

@Composable
private fun TactiCodeHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactiCodeLogo(
                modifier = Modifier.size(width = 62.dp, height = 28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .testTag("top_haptics_settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.action_settings),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun SendReceivePillSwitcher(
    selectedMode: CommunicationMode,
    onSelectMode: (CommunicationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CommunicationMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                val icon = when (mode) {
                    CommunicationMode.SEND -> Icons.Outlined.Keyboard
                    CommunicationMode.RECEIVE -> Icons.Outlined.MoveToInbox
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectMode(mode) }
                        .testTag("mode_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(mode.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TactiCodeBottomBar(
    activeTab: TactiCodeNavTab,
    onSelectTab: (TactiCodeNavTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TactiCodeNavTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val icon = when (tab) {
                        TactiCodeNavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                        TactiCodeNavTab.LEARN -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun openSoundHapticsSettings(context: Context) {
    val soundIntent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(soundIntent)
    } catch (_: Exception) {
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
    }
}

private fun openAppSettings(context: Context) {
    val appIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(appIntent)
    } catch (_: Exception) {
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
    }
}
