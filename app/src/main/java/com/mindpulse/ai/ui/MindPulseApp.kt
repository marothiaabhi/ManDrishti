package com.mindpulse.ai.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.mindpulse.ai.speech.SpeechOwner
import com.mindpulse.ai.ui.i18n.AppStrings
import com.mindpulse.ai.ui.screens.AssistantScreen
import com.mindpulse.ai.ui.screens.HistoryScreen
import com.mindpulse.ai.ui.screens.ListenScreen
import com.mindpulse.ai.ui.screens.ReportScreen
import com.mindpulse.ai.ui.screens.SettingsScreen
import com.mindpulse.ai.ui.theme.AppColors

@Composable
fun MindPulseApp(
    viewModel: MainViewModel,
    onRequestMicAndListen: () -> Unit,
    onLaunchVoiceDialog: (SpeechOwner) -> Unit,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit,
    onCopyReport: () -> Unit,
    onRefreshDiagnostics: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val strings = remember(state.settings.appLanguage) {
        AppStrings.forLanguage(state.settings.appLanguage)
    }

    LaunchedEffect(state.voiceDialogRequest) {
        val owner = state.voiceDialogRequest ?: return@LaunchedEffect
        viewModel.consumeVoiceDialogRequest()
        onLaunchVoiceDialog(owner)
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = AppColors.Background,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.navigationBarsPadding(),
                containerColor = AppColors.Surface
            ) {
                val navItems: List<Triple<AppTab, ImageVector, String>> = listOf(
                    Triple(AppTab.LISTEN, Icons.Rounded.Mic, strings.tabListen),
                    Triple(AppTab.ASSISTANT, Icons.Rounded.AutoAwesome, strings.tabAssistant),
                    Triple(AppTab.REPORT, Icons.Rounded.Psychology, strings.tabReport),
                    Triple(AppTab.HISTORY, Icons.Rounded.History, strings.tabHistory),
                    Triple(AppTab.SETTINGS, Icons.Rounded.Settings, strings.tabSettings)
                )
                navItems.forEach { (tab, icon, label) ->
                    NavigationBarItem(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = if (tab == AppTab.ASSISTANT) AppColors.Violet else AppColors.Teal,
                            selectedTextColor = if (tab == AppTab.ASSISTANT) AppColors.Violet else AppColors.Teal,
                            unselectedIconColor = AppColors.TextMuted,
                            unselectedTextColor = AppColors.TextMuted,
                            indicatorColor = if (tab == AppTab.ASSISTANT) AppColors.VioletSoft else AppColors.TealSoft
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.selectedTab) {
                AppTab.LISTEN -> ListenScreen(
                    state = state,
                    strings = strings,
                    onCycleAppLanguage = viewModel::cycleAppLanguage,
                    onLanguageSelected = viewModel::selectLanguage,
                    onCaptureModeSelected = viewModel::selectCaptureMode,
                    onToggleMultiSpeaker = viewModel::toggleMultiSpeakerMode,
                    onSelectSpeaker = viewModel::selectActiveSpeaker,
                    onToggleMic = {
                        if (state.isListening || state.isRecordingAudio) viewModel.stopCapture()
                        else onRequestMicAndListen()
                    },
                    onOpenVoicePopup = { onLaunchVoiceDialog(SpeechOwner.LISTEN) },
                    onDismissGuide = viewModel::dismissQuickStartGuide,
                    onTranscriptChanged = viewModel::onTranscriptEdited,
                    onClearTranscript = viewModel::clearTranscript,
                    onAnalyzeOffline = { viewModel.analyzeNow(preferGemini = false) },
                    onAnalyzeGemini = { viewModel.analyzeNow(preferGemini = true) },
                    onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                    onSampleSelected = viewModel::loadSample,
                    onOpenLiveReport = { viewModel.selectTab(AppTab.REPORT) }
                )

                AppTab.ASSISTANT -> AssistantScreen(
                    state = state,
                    strings = strings,
                    onToggleVoiceOrb = {
                        if (state.isAssistantListening || state.isAssistantSpeaking) {
                            viewModel.stopCapture()
                        } else {
                            onRequestMicAndListen()
                        }
                    },
                    onOpenVoicePopup = { onLaunchVoiceDialog(SpeechOwner.ASSISTANT) },
                    onAskText = viewModel::askAssistant,
                    onReplayMessage = viewModel::replayMessage,
                    onToggleHandsFree = viewModel::toggleHandsFreeAutoLoop,
                    onToggleSpeakReplies = viewModel::toggleSpeakRepliesAloud,
                    onResetChat = viewModel::resetAssistantChat
                )

                AppTab.REPORT -> ReportScreen(
                    report = state.currentReport,
                    strings = strings,
                    isAnalyzing = state.isAnalyzing,
                    errorNote = state.analysisError,
                    hasGeminiKey = state.settings.geminiApiKey.isNotBlank(),
                    onUpgradeToGemini = {
                        if (state.settings.geminiApiKey.isNotBlank()) {
                            viewModel.analyzeNow(preferGemini = true)
                        } else {
                            viewModel.selectTab(AppTab.SETTINGS)
                        }
                    },
                    onShareText = onShareText,
                    onExportPdf = onExportPdf,
                    onCopyReport = onCopyReport,
                    onGoToListen = { viewModel.selectTab(AppTab.LISTEN) }
                )

                AppTab.HISTORY -> HistoryScreen(
                    history = state.history,
                    strings = strings,
                    onOpenReport = viewModel::openHistoryReport,
                    onDeleteItem = viewModel::deleteHistoryItem,
                    onClearAll = viewModel::clearAllHistory
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = state.settings,
                    strings = strings,
                    isTestingKey = state.isTestingKey,
                    keyTestStatus = state.keyTestStatus,
                    diagnostics = state.diagnostics,
                    onAppLanguageSelected = viewModel::setAppLanguage,
                    onSaveSettings = {
                        viewModel.updateSettings(it)
                        onRefreshDiagnostics()
                    },
                    onTestApiKey = viewModel::testGeminiKey,
                    onRefreshDiagnostics = onRefreshDiagnostics,
                    onClearCrashLog = { viewModel.clearCrashLog(context) }
                )
            }
        }
    }
}
