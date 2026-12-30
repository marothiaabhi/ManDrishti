package com.mandrishti.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.mandrishti.app.ui.screens.HistoryScreen
import com.mandrishti.app.ui.screens.ListenScreen
import com.mandrishti.app.ui.screens.ReportScreen
import com.mandrishti.app.ui.screens.SettingsScreen
import com.mandrishti.app.ui.theme.AppColors

@Composable
fun ManDrishtiApp(
    viewModel: MainViewModel,
    onRequestMicAndListen: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = AppColors.Background,
        bottomBar = {
            NavigationBar(containerColor = AppColors.Surface) {
                val navItems: List<Triple<AppTab, ImageVector, String>> = listOf(
                    Triple(AppTab.LISTEN, Icons.Rounded.Mic, AppTab.LISTEN.labelHi),
                    Triple(AppTab.REPORT, Icons.Rounded.Psychology, AppTab.REPORT.labelHi),
                    Triple(AppTab.HISTORY, Icons.Rounded.History, AppTab.HISTORY.labelHi),
                    Triple(AppTab.SETTINGS, Icons.Rounded.Settings, AppTab.SETTINGS.labelHi)
                )
                navItems.forEach { (tab, icon, label) ->
                    NavigationBarItem(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AppColors.Teal,
                            selectedTextColor = AppColors.Teal,
                            unselectedIconColor = AppColors.TextMuted,
                            unselectedTextColor = AppColors.TextMuted,
                            indicatorColor = AppColors.TealSoft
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
                    onLanguageSelected = viewModel::selectLanguage,
                    onCaptureModeSelected = viewModel::selectCaptureMode,
                    onToggleMultiSpeaker = viewModel::toggleMultiSpeakerMode,
                    onSelectSpeaker = viewModel::selectActiveSpeaker,
                    onToggleMic = {
                        if (state.isListening || state.isRecordingAudio) viewModel.stopCapture()
                        else onRequestMicAndListen()
                    },
                    onTranscriptChanged = viewModel::onTranscriptEdited,
                    onClearTranscript = viewModel::clearTranscript,
                    onAnalyzeOffline = { viewModel.analyzeNow(preferGemini = false) },
                    onAnalyzeGemini = { viewModel.analyzeNow(preferGemini = true) },
                    onSampleSelected = viewModel::loadSample,
                    onOpenLiveReport = { viewModel.selectTab(AppTab.REPORT) }
                )

                AppTab.REPORT -> ReportScreen(
                    report = state.currentReport,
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
                    onShareText = viewModel::shareCurrentReportText,
                    onExportPdf = viewModel::exportCurrentReportPdf,
                    onGoToListen = { viewModel.selectTab(AppTab.LISTEN) }
                )

                AppTab.HISTORY -> HistoryScreen(
                    history = state.history,
                    onOpenReport = viewModel::openHistoryReport,
                    onDeleteItem = viewModel::deleteHistoryItem,
                    onClearAll = viewModel::clearAllHistory
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = state.settings,
                    isTestingKey = state.isTestingKey,
                    keyTestStatus = state.keyTestStatus,
                    onSaveSettings = viewModel::updateSettings,
                    onTestApiKey = viewModel::testGeminiKey
                )
            }
        }
    }
}
