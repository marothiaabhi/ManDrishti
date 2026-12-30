package com.mandrishti.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mandrishti.app.analyzer.GeminiPsychologyClient
import com.mandrishti.app.analyzer.OnDevicePsychologyAnalyzer
import com.mandrishti.app.data.SessionRepository
import com.mandrishti.app.model.AppSettings
import com.mandrishti.app.model.PsychologyReport
import com.mandrishti.app.model.SampleConversation
import com.mandrishti.app.model.SpeechLanguage
import com.mandrishti.app.speech.ContinuousSpeechController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val labelHi: String) {
    LISTEN("सुनें"),
    REPORT("रिपोर्ट"),
    HISTORY("इतिहास"),
    SETTINGS("सेटिंग्स")
}

data class UiState(
    val selectedTab: AppTab = AppTab.LISTEN,
    val selectedLanguage: SpeechLanguage = SpeechLanguage.HINDI,
    val isListening: Boolean = false,
    val rmsLevel: Float = 0f,
    val statusMessage: String = "माइक दबाकर सुनना शुरू करें या टेक्स्ट लिखें",
    val transcript: String = "",
    val partialTranscript: String = "",
    val isAnalyzing: Boolean = false,
    val analysisError: String? = null,
    val currentReport: PsychologyReport? = null,
    val history: List<PsychologyReport> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val keyTestStatus: String? = null,
    val isTestingKey: Boolean = false,
    val speechStartTimeMs: Long? = null,
    val elapsedListeningMs: Long = 0L
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SessionRepository(application)
    private val initialSettings = repository.loadSettings()
    private val initialHistory = repository.loadHistory()

    private val _uiState = MutableStateFlow(
        UiState(
            selectedLanguage = initialSettings.defaultLanguage,
            settings = initialSettings,
            history = initialHistory,
            currentReport = initialHistory.firstOrNull()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val speechController = ContinuousSpeechController(
        context = application,
        onPartialResult = { partial ->
            _uiState.update { it.copy(partialTranscript = partial) }
        },
        onFinalSegment = { segment ->
            _uiState.update { state ->
                val updated = if (state.transcript.isBlank()) segment else "${state.transcript.trim()} $segment"
                val liveReport = OnDevicePsychologyAnalyzer.analyze(
                    rawTranscript = updated,
                    language = state.selectedLanguage.bcp47,
                    wordsPerMinute = computeWpm(updated, state.elapsedListeningMs, state.speechStartTimeMs)
                )
                state.copy(
                    transcript = updated,
                    partialTranscript = "",
                    currentReport = liveReport
                )
            }
        },
        onRmsChanged = { level ->
            _uiState.update { it.copy(rmsLevel = level) }
        },
        onStateChanged = { listening, msg ->
            _uiState.update { state ->
                val now = System.currentTimeMillis()
                val newStart = when {
                    listening && state.speechStartTimeMs == null -> now
                    !listening -> null
                    else -> state.speechStartTimeMs
                }
                val newElapsed = if (!listening && state.speechStartTimeMs != null) {
                    state.elapsedListeningMs + (now - state.speechStartTimeMs)
                } else {
                    state.elapsedListeningMs
                }
                state.copy(
                    isListening = listening,
                    statusMessage = msg,
                    speechStartTimeMs = newStart,
                    elapsedListeningMs = newElapsed
                )
            }
        }
    )

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectLanguage(language: SpeechLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
        speechController.updateLanguage(language)
    }

    fun startListening() {
        _uiState.update { it.copy(analysisError = null) }
        speechController.start(_uiState.value.selectedLanguage)
    }

    fun stopListening() {
        speechController.stop()
    }

    fun onTranscriptEdited(newText: String) {
        _uiState.update { it.copy(transcript = newText, analysisError = null) }
    }

    fun clearTranscript() {
        if (_uiState.value.isListening) {
            speechController.stop()
        }
        _uiState.update {
            it.copy(
                transcript = "",
                partialTranscript = "",
                elapsedListeningMs = 0L,
                speechStartTimeMs = null,
                analysisError = null,
                statusMessage = "नया संवाद शुरू करने के लिए तैयार"
            )
        }
    }

    fun loadSample(sample: SampleConversation) {
        if (_uiState.value.isListening) {
            speechController.stop()
        }
        _uiState.update {
            it.copy(
                selectedLanguage = sample.language,
                transcript = sample.transcript,
                partialTranscript = "",
                elapsedListeningMs = 0L,
                speechStartTimeMs = null,
                analysisError = null,
                statusMessage = "उदाहरण लोड हो गया: ${sample.title}"
            )
        }
        analyzeNow(preferGemini = false, navigateToReport = true)
    }

    fun analyzeNow(preferGemini: Boolean, navigateToReport: Boolean = true) {
        val state = _uiState.value
        val fullText = buildString {
            append(state.transcript.trim())
            if (state.partialTranscript.isNotBlank()) {
                if (isNotEmpty()) append(" ")
                append(state.partialTranscript.trim())
            }
        }.trim()

        if (fullText.isBlank()) {
            _uiState.update {
                it.copy(analysisError = "कृपया पहले कुछ बोलें, उदाहरण चुनें, या टेक्स्ट लिखें।")
            }
            return
        }

        if (state.isListening) {
            speechController.stop()
        }

        val wpm = computeWpm(fullText, state.elapsedListeningMs, state.speechStartTimeMs)
        val shouldUseGemini = (preferGemini || state.settings.autoAnalyzeWithGemini) &&
            state.settings.geminiApiKey.isNotBlank()

        if (shouldUseGemini) {
            _uiState.update { it.copy(isAnalyzing = true, analysisError = null) }
            viewModelScope.launch {
                val result = GeminiPsychologyClient.analyze(
                    apiKey = state.settings.geminiApiKey,
                    transcript = fullText,
                    language = state.selectedLanguage.bcp47,
                    wordsPerMinute = wpm
                )
                result.onSuccess { report ->
                    saveAndShowReport(report, navigateToReport)
                }.onFailure { err ->
                    val fallback = OnDevicePsychologyAnalyzer.analyze(
                        rawTranscript = fullText,
                        language = state.selectedLanguage.bcp47,
                        wordsPerMinute = wpm
                    )
                    saveAndShowReport(
                        report = fallback,
                        navigateToReport = navigateToReport,
                        errorNote = "Gemini उपलब्ध नहीं (${err.localizedMessage ?: "त्रुटि"}) — ऑफ़लाइन विश्लेषण दिखाया गया।"
                    )
                }
            }
        } else {
            val report = OnDevicePsychologyAnalyzer.analyze(
                rawTranscript = fullText,
                language = state.selectedLanguage.bcp47,
                wordsPerMinute = wpm
            )
            saveAndShowReport(
                report = report,
                navigateToReport = navigateToReport,
                errorNote = if (preferGemini && state.settings.geminiApiKey.isBlank()) {
                    "Gemini AI के लिए सेटिंग्स में API Key जोड़ें — अभी ऑफ़लाइन विश्लेषण दिखाया गया।"
                } else {
                    null
                }
            )
        }
    }

    private fun saveAndShowReport(
        report: PsychologyReport,
        navigateToReport: Boolean,
        errorNote: String? = null
    ) {
        val updatedHistory = listOf(report) + _uiState.value.history.filterNot { it.id == report.id }
        repository.saveHistory(updatedHistory)
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                currentReport = report,
                history = updatedHistory,
                analysisError = errorNote,
                selectedTab = if (navigateToReport) AppTab.REPORT else it.selectedTab
            )
        }
    }

    fun openHistoryReport(report: PsychologyReport) {
        _uiState.update {
            it.copy(
                currentReport = report,
                transcript = report.transcript,
                selectedTab = AppTab.REPORT,
                analysisError = null
            )
        }
    }

    fun deleteHistoryItem(reportId: String) {
        val updated = _uiState.value.history.filterNot { it.id == reportId }
        repository.saveHistory(updated)
        _uiState.update { state ->
            state.copy(
                history = updated,
                currentReport = if (state.currentReport?.id == reportId) updated.firstOrNull() else state.currentReport
            )
        }
    }

    fun clearAllHistory() {
        repository.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList(), currentReport = null) }
    }

    fun updateSettings(newSettings: AppSettings) {
        repository.saveSettings(newSettings)
        _uiState.update {
            it.copy(
                settings = newSettings,
                selectedLanguage = newSettings.defaultLanguage,
                keyTestStatus = null
            )
        }
    }

    fun testGeminiKey(apiKey: String) {
        _uiState.update { it.copy(isTestingKey = true, keyTestStatus = null) }
        viewModelScope.launch {
            val result = GeminiPsychologyClient.verifyApiKey(apiKey)
            result.onSuccess { msg ->
                _uiState.update { it.copy(isTestingKey = false, keyTestStatus = "✓ $msg") }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isTestingKey = false,
                        keyTestStatus = "✗ ${err.localizedMessage ?: "कनेक्शन विफल"}"
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(analysisError = null) }
    }

    private fun computeWpm(text: String, elapsedMs: Long, startMs: Long?): Int? {
        val totalMs = elapsedMs + if (startMs != null) (System.currentTimeMillis() - startMs) else 0L
        if (totalMs < 4_000L) return null
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        if (words < 6) return null
        val minutes = totalMs / 60_000.0
        return (words / minutes).toInt().coerceIn(30, 260)
    }

    override fun onCleared() {
        super.onCleared()
        speechController.destroy()
    }
}
