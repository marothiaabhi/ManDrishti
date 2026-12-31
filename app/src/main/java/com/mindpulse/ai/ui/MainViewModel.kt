package com.mindpulse.ai.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mindpulse.ai.MindPulseApplication
import com.mindpulse.ai.analyzer.GeminiPsychologyClient
import com.mindpulse.ai.analyzer.OnDevicePsychologyAnalyzer
import com.mindpulse.ai.analyzer.VoiceAssistantEngine
import com.mindpulse.ai.data.SessionRepository
import com.mindpulse.ai.export.ReportExporter
import com.mindpulse.ai.model.AppLanguage
import com.mindpulse.ai.model.AppSettings
import com.mindpulse.ai.ui.i18n.AppStrings
import com.mindpulse.ai.model.CaptureMode
import com.mindpulse.ai.model.ChatMessage
import com.mindpulse.ai.model.PsychologyReport
import com.mindpulse.ai.model.SampleConversation
import com.mindpulse.ai.model.SpeechLanguage
import com.mindpulse.ai.speech.AudioClipRecorder
import com.mindpulse.ai.speech.ContinuousSpeechController
import com.mindpulse.ai.speech.SpeechOwner
import com.mindpulse.ai.speech.VoiceAssistantSpeaker
import com.mindpulse.ai.util.DiagnosticItem
import com.mindpulse.ai.util.PhoneDiagnostics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab(val labelHi: String) {
    LISTEN("सुनें"),
    ASSISTANT("वॉइस AI"),
    REPORT("रिपोर्ट"),
    HISTORY("इतिहास"),
    SETTINGS("सेटिंग्स")
}

data class UiState(
    val selectedTab: AppTab = AppTab.LISTEN,
    val selectedLanguage: SpeechLanguage = SpeechLanguage.HINDI,
    val captureMode: CaptureMode = CaptureMode.LIVE_TEXT,
    val multiSpeakerMode: Boolean = false,
    val activeSpeakerLabel: String = "वक्ता A",
    val isListening: Boolean = false,
    val isRecordingAudio: Boolean = false,
    val audioDurationSec: Int = 0,
    val rmsLevel: Float = 0f,
    val statusMessage: String = "माइक दबाकर सुनना शुरू करें या उदाहरण चुनें",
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
    val elapsedListeningMs: Long = 0L,
    val showQuickStartGuide: Boolean = true,
    // Hands-free Voice AI Assistant state
    val chatMessages: List<ChatMessage> = emptyList(),
    val isAssistantListening: Boolean = false,
    val isAssistantThinking: Boolean = false,
    val isAssistantSpeaking: Boolean = false,
    val assistantPartialText: String = "",
    val handsFreeAutoLoop: Boolean = true,
    val speakRepliesAloud: Boolean = true,
    // One-shot fallback event to launch Android's universal Google Voice Dialog
    val voiceDialogRequest: SpeechOwner? = null,
    // Live phone health diagnostics
    val diagnostics: List<DiagnosticItem> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SessionRepository(application)
    private val audioRecorder = AudioClipRecorder(application)
    private val initialSettings = repository.loadSettings()
    private val initialHistory = repository.loadHistory()

    private var audioMeterJob: Job? = null
    private var lastInteractionId: String? = null

    private val _uiState = MutableStateFlow(
        UiState(
            selectedLanguage = initialSettings.defaultLanguage,
            settings = initialSettings,
            history = initialHistory,
            currentReport = initialHistory.firstOrNull(),
            showQuickStartGuide = initialHistory.isEmpty()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Lazy, non-blocking, crash-safe TTS speaker
    private val speaker = VoiceAssistantSpeaker(
        context = application,
        onSpeakingStateChanged = { speaking ->
            _uiState.update { it.copy(isAssistantSpeaking = speaking) }
        },
        onUtteranceFinished = {
            val s = _uiState.value
            if (s.handsFreeAutoLoop && s.selectedTab == AppTab.ASSISTANT && !s.isAssistantThinking) {
                startAssistantListening()
            }
        }
    )

    private val speechController = ContinuousSpeechController(
        context = application,
        onPartialResult = { owner, partial ->
            _uiState.update { state ->
                if (owner == SpeechOwner.ASSISTANT) {
                    state.copy(assistantPartialText = partial)
                } else {
                    state.copy(partialTranscript = partial)
                }
            }
        },
        onFinalSegment = { owner, segment ->
            if (owner == SpeechOwner.ASSISTANT) {
                handleSpokenAssistantQuery(segment)
            } else {
                appendListenTranscriptSegment(segment)
            }
        },
        onRmsChanged = { level ->
            _uiState.update { it.copy(rmsLevel = level) }
        },
        onStateChanged = { owner, listening, msg ->
            _uiState.update { state ->
                if (owner == SpeechOwner.ASSISTANT) {
                    state.copy(
                        isAssistantListening = listening,
                        assistantPartialText = if (listening) state.assistantPartialText else ""
                    )
                } else {
                    val now = System.currentTimeMillis()
                    val newStart = when {
                        listening && state.speechStartTimeMs == null -> now
                        !listening -> null
                        else -> state.speechStartTimeMs
                    }
                    val newElapsed = if (!listening && state.speechStartTimeMs != null) {
                        state.elapsedListeningMs + (now - state.speechStartTimeMs)
                    } else state.elapsedListeningMs
                    state.copy(
                        isListening = listening,
                        statusMessage = if (state.isRecordingAudio) state.statusMessage else msg,
                        speechStartTimeMs = newStart,
                        elapsedListeningMs = newElapsed
                    )
                }
            }
        },
        onUnavailableFallback = { owner, _ ->
            _uiState.update { it.copy(voiceDialogRequest = owner) }
        }
    )

    fun consumeVoiceDialogRequest() {
        _uiState.update { it.copy(voiceDialogRequest = null) }
    }

    fun dismissQuickStartGuide() {
        _uiState.update { it.copy(showQuickStartGuide = false) }
    }

    fun refreshDiagnostics(context: Context) {
        val items = PhoneDiagnostics.checkAll(
            context = context,
            ttsStatus = speaker.statusText,
            ttsReady = speaker.isReady,
            hasGeminiKey = _uiState.value.settings.geminiApiKey.isNotBlank()
        )
        _uiState.update { it.copy(diagnostics = items) }
    }

    fun clearCrashLog(context: Context) {
        MindPulseApplication.clearLastCrash(context)
        refreshDiagnostics(context)
    }

    fun setAppLanguage(language: AppLanguage) {
        val current = _uiState.value.settings
        val updated = current.copy(
            appLanguage = language,
            defaultLanguage = language.toSpeechLanguage()
        )
        repository.saveSettings(updated)
        val strings = AppStrings.forLanguage(language)
        speechController.updateLanguage(language.toSpeechLanguage())
        _uiState.update { state ->
            state.copy(
                settings = updated,
                selectedLanguage = language.toSpeechLanguage(),
                statusMessage = if (state.captureMode == CaptureMode.AUDIO_TONE) {
                    strings.statusIdleAudio
                } else {
                    strings.statusIdleListen
                }
            )
        }
    }

    fun cycleAppLanguage() {
        val order = AppLanguage.entries
        val next = order[(order.indexOf(_uiState.value.settings.appLanguage) + 1) % order.size]
        setAppLanguage(next)
    }

    private fun strings(): AppStrings = AppStrings.forLanguage(_uiState.value.settings.appLanguage)

    fun selectTab(tab: AppTab) {
        if (tab == AppTab.ASSISTANT) {
            speaker.ensureInitialized()
            if (_uiState.value.isListening) speechController.stop()
            if (_uiState.value.isRecordingAudio) stopAudioRecording(analyzeAfter = false)
        } else {
            if (_uiState.value.isAssistantListening) stopAssistantListening()
            if (_uiState.value.isAssistantSpeaking) speaker.stop()
        }
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectLanguage(language: SpeechLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
        speechController.updateLanguage(language)
    }

    fun selectCaptureMode(mode: CaptureMode) {
        if (_uiState.value.isListening) speechController.stop()
        if (_uiState.value.isRecordingAudio) stopAudioRecording(analyzeAfter = false)
        val defaultMsg = when (mode) {
            CaptureMode.LIVE_TEXT -> "माइक दबाकर सुनना शुरू करें या टेक्स्ट लिखें"
            CaptureMode.AUDIO_TONE -> "ऑडियो रिकॉर्ड करें — Gemini AI आवाज़ के स्वर, विराम और वक्ता पहचानेगा"
        }
        _uiState.update { it.copy(captureMode = mode, statusMessage = defaultMsg, analysisError = null) }
    }

    fun toggleMultiSpeakerMode(enabled: Boolean) {
        _uiState.update { it.copy(multiSpeakerMode = enabled) }
    }

    fun selectActiveSpeaker(label: String) {
        _uiState.update { it.copy(activeSpeakerLabel = label) }
    }

    fun startCapture() {
        val state = _uiState.value
        _uiState.update { it.copy(analysisError = null) }
        when {
            state.selectedTab == AppTab.ASSISTANT -> startAssistantListening()
            state.captureMode == CaptureMode.AUDIO_TONE -> startAudioRecording()
            else -> speechController.start(state.selectedLanguage, SpeechOwner.LISTEN)
        }
    }

    fun stopCapture() {
        val state = _uiState.value
        when {
            state.isAssistantSpeaking -> speaker.stop()
            state.isAssistantListening -> stopAssistantListening()
            state.isRecordingAudio -> stopAudioRecording(analyzeAfter = true)
            else -> speechController.stop()
        }
    }

    fun handleVoiceDialogResult(text: String, owner: SpeechOwner) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (owner == SpeechOwner.ASSISTANT) {
            askAssistant(clean)
        } else {
            appendListenTranscriptSegment(clean)
        }
    }

    private fun appendListenTranscriptSegment(segment: String) {
        _uiState.update { state ->
            val formattedSegment = if (state.multiSpeakerMode) {
                "${state.activeSpeakerLabel}: $segment"
            } else segment

            val updated = when {
                state.transcript.isBlank() -> formattedSegment
                state.multiSpeakerMode -> "${state.transcript.trim()}\n$formattedSegment"
                else -> "${state.transcript.trim()} $formattedSegment"
            }

            val liveReport = OnDevicePsychologyAnalyzer.analyze(
                rawTranscript = updated,
                language = state.selectedLanguage.bcp47,
                wordsPerMinute = computeWpm(updated, state.elapsedListeningMs, state.speechStartTimeMs)
            )
            state.copy(
                transcript = updated,
                partialTranscript = "",
                currentReport = liveReport,
                showQuickStartGuide = false
            )
        }
    }

    // --- Hands-Free Voice AI Assistant ---

    fun startAssistantListening() {
        speaker.ensureInitialized()
        speaker.stop()
        if (_uiState.value.isRecordingAudio) stopAudioRecording(analyzeAfter = false)
        _uiState.update {
            it.copy(
                isListening = false,
                isAssistantListening = true,
                assistantPartialText = ""
            )
        }
        speechController.start(_uiState.value.selectedLanguage, SpeechOwner.ASSISTANT)
    }

    fun stopAssistantListening() {
        _uiState.update { it.copy(isAssistantListening = false, assistantPartialText = "") }
        speechController.stop()
    }

    fun toggleHandsFreeAutoLoop(enabled: Boolean) {
        _uiState.update { it.copy(handsFreeAutoLoop = enabled) }
    }

    fun toggleSpeakRepliesAloud(enabled: Boolean) {
        if (!enabled) speaker.stop()
        _uiState.update { it.copy(speakRepliesAloud = enabled) }
    }

    fun resetAssistantChat() {
        speaker.stop()
        stopAssistantListening()
        lastInteractionId = null
        _uiState.update { it.copy(chatMessages = emptyList(), isAssistantThinking = false) }
    }

    fun replayMessage(message: ChatMessage) {
        speaker.ensureInitialized()
        speaker.speak(message.text, _uiState.value.selectedLanguage, triggerAutoListenAfter = false)
    }

    private fun handleSpokenAssistantQuery(spokenText: String) {
        _uiState.update { it.copy(isAssistantListening = false, assistantPartialText = "") }
        speechController.stop()
        askAssistant(spokenText)
    }

    fun askAssistant(question: String) {
        val cleanQ = question.trim()
        if (cleanQ.isBlank()) return

        speaker.ensureInitialized()
        speaker.stop()
        val userMsg = ChatMessage(isUser = true, text = cleanQ)
        val state = _uiState.value
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                isAssistantThinking = true,
                isAssistantListening = false,
                assistantPartialText = ""
            )
        }

        val appLang = state.settings.appLanguage
        if (state.settings.geminiApiKey.isNotBlank()) {
            viewModelScope.launch {
                val result = VoiceAssistantEngine.askGemini(
                    apiKey = state.settings.geminiApiKey,
                    question = cleanQ,
                    latestReport = state.currentReport,
                    previousInteractionId = lastInteractionId,
                    appLanguage = appLang,
                    model = state.settings.geminiModel
                )
                result.onSuccess { reply ->
                    lastInteractionId = reply.interactionId ?: lastInteractionId
                    deliverAssistantReply(reply.text, badge = "Gemini AI")
                }.onFailure { err ->
                    val offline = VoiceAssistantEngine.answerOffline(cleanQ, state.currentReport, appLanguage = appLang)
                    val msg = "${offline.text} (${err.localizedMessage ?: "Network error"})"
                    deliverAssistantReply(msg, badge = strings().engineBadge(com.mindpulse.ai.model.AnalysisEngine.ON_DEVICE))
                }
            }
        } else {
            val offline = VoiceAssistantEngine.answerOffline(cleanQ, state.currentReport, appLanguage = appLang)
            deliverAssistantReply(offline.text, badge = strings().engineBadge(com.mindpulse.ai.model.AnalysisEngine.ON_DEVICE))
        }
    }

    private fun deliverAssistantReply(text: String, badge: String) {
        val botMsg = ChatMessage(isUser = false, text = text, badge = badge)
        val state = _uiState.value
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + botMsg,
                isAssistantThinking = false
            )
        }
        if (state.speakRepliesAloud) {
            speaker.speak(
                text = text,
                language = state.selectedLanguage,
                triggerAutoListenAfter = state.handsFreeAutoLoop
            )
        }
    }

    // --- Direct Audio Recording (Voice Tone AI) ---

    private fun startAudioRecording() {
        if (_uiState.value.settings.geminiApiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    analysisError = "ऑडियो टोन AI के लिए सेटिंग्स में Gemini API Key जोड़ें — या ऊपर 'लाइव सुनें' ऑफ़लाइन मोड चुनें।"
                )
            }
            return
        }
        audioRecorder.start().onSuccess {
            _uiState.update {
                it.copy(
                    isRecordingAudio = true,
                    audioDurationSec = 0,
                    statusMessage = "ऑडियो रिकॉर्डिंग चालू… आवाज़ का स्वर कैप्चर हो रहा है"
                )
            }
            audioMeterJob?.cancel()
            audioMeterJob = viewModelScope.launch {
                while (isActive && audioRecorder.isRecording) {
                    val amp = audioRecorder.getAmplitudeNormalized()
                    val sec = audioRecorder.getElapsedSeconds()
                    _uiState.update {
                        it.copy(
                            rmsLevel = amp,
                            audioDurationSec = sec,
                            statusMessage = "ऑडियो रिकॉर्डिंग • ${sec}s (रोकने पर AI विश्लेषण शुरू होगा)"
                        )
                    }
                    delay(120L)
                }
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isRecordingAudio = false,
                    analysisError = "ऑडियो रिकॉर्डिंग शुरू नहीं हो सकी: ${err.localizedMessage ?: "त्रुटि"}"
                )
            }
        }
    }

    private fun stopAudioRecording(analyzeAfter: Boolean) {
        audioMeterJob?.cancel()
        audioMeterJob = null
        val clip = audioRecorder.stop()
        _uiState.update {
            it.copy(
                isRecordingAudio = false,
                rmsLevel = 0f,
                statusMessage = if (analyzeAfter && clip != null) {
                    "Gemini Audio AI आवाज़ और स्वर का विश्लेषण कर रहा है…"
                } else "ऑडियो रिकॉर्डिंग बंद है"
            )
        }

        if (!analyzeAfter) return

        if (clip == null) {
            _uiState.update { it.copy(analysisError = "रिकॉर्डिंग बहुत छोटी थी — कृपया कम से कम 2-3 सेकंड बोलें।") }
            return
        }

        val state = _uiState.value
        _uiState.update { it.copy(isAnalyzing = true, analysisError = null) }
        viewModelScope.launch {
            val result = GeminiPsychologyClient.analyzeAudio(
                apiKey = state.settings.geminiApiKey,
                audioFile = clip.file,
                mimeType = clip.mimeType,
                language = state.selectedLanguage.bcp47,
                appLanguage = state.settings.appLanguage,
                model = state.settings.geminiModel,
                multiSpeakerHint = state.multiSpeakerMode
            )
            runCatching { clip.file.delete() }
            result.onSuccess { report ->
                _uiState.update { it.copy(transcript = report.transcript, showQuickStartGuide = false) }
                lastInteractionId = null
                saveAndShowReport(report, navigateToReport = true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        statusMessage = "ऑडियो विश्लेषण विफल — दोबारा प्रयास करें",
                        analysisError = err.localizedMessage ?: "Gemini Audio त्रुटि"
                    )
                }
            }
        }
    }

    fun onTranscriptEdited(newText: String) {
        _uiState.update { it.copy(transcript = newText, analysisError = null) }
    }

    fun clearTranscript() {
        if (_uiState.value.isListening) speechController.stop()
        if (_uiState.value.isRecordingAudio) stopAudioRecording(analyzeAfter = false)
        _uiState.update {
            it.copy(
                transcript = "",
                partialTranscript = "",
                elapsedListeningMs = 0L,
                speechStartTimeMs = null,
                audioDurationSec = 0,
                analysisError = null,
                statusMessage = "नया संवाद शुरू करने के लिए तैयार"
            )
        }
    }

    fun loadSample(sample: SampleConversation) {
        if (_uiState.value.isListening) speechController.stop()
        if (_uiState.value.isRecordingAudio) stopAudioRecording(analyzeAfter = false)
        _uiState.update {
            it.copy(
                selectedLanguage = sample.language,
                captureMode = CaptureMode.LIVE_TEXT,
                multiSpeakerMode = sample.isMultiSpeaker,
                transcript = sample.transcript,
                partialTranscript = "",
                elapsedListeningMs = 0L,
                speechStartTimeMs = null,
                analysisError = null,
                showQuickStartGuide = false,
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
            _uiState.update { it.copy(analysisError = strings().statusNoTextError) }
            return
        }

        if (state.isListening) speechController.stop()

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
                    appLanguage = state.settings.appLanguage,
                    model = state.settings.geminiModel,
                    wordsPerMinute = wpm,
                    multiSpeakerHint = state.multiSpeakerMode
                )
                result.onSuccess { report ->
                    lastInteractionId = null
                    saveAndShowReport(report, navigateToReport)
                }.onFailure { err ->
                    val fallback = OnDevicePsychologyAnalyzer.analyze(
                        rawTranscript = fullText,
                        language = state.selectedLanguage.bcp47,
                        wordsPerMinute = wpm
                    )
                    lastInteractionId = null
                    saveAndShowReport(
                        report = fallback,
                        navigateToReport = navigateToReport,
                        errorNote = "Gemini unavailable (${err.localizedMessage ?: "error"}) — offline report shown."
                    )
                }
            }
        } else {
            val report = OnDevicePsychologyAnalyzer.analyze(
                rawTranscript = fullText,
                language = state.selectedLanguage.bcp47,
                wordsPerMinute = wpm
            )
            lastInteractionId = null
            saveAndShowReport(
                report = report,
                navigateToReport = navigateToReport,
                errorNote = if (preferGemini && state.settings.geminiApiKey.isBlank()) {
                    strings().statusNeedKeyOfflineFallback
                } else null
            )
        }
    }

    fun copyCurrentReport(activity: Activity) {
        val report = _uiState.value.currentReport ?: return
        runCatching {
            ReportExporter.copyReportToClipboard(activity, report, strings().copiedToast)
        }.onFailure {
            Toast.makeText(activity, "${it.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareCurrentReportText(activity: Activity) {
        val report = _uiState.value.currentReport ?: return
        runCatching {
            ReportExporter.shareText(activity, report)
        }.onFailure {
            Toast.makeText(activity, "${it.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportCurrentReportPdf(activity: Activity) {
        val report = _uiState.value.currentReport ?: return
        ReportExporter.exportAndSharePdf(activity, report).onFailure {
            Toast.makeText(activity, "PDF error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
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
                showQuickStartGuide = false,
                selectedTab = if (navigateToReport) AppTab.REPORT else it.selectedTab
            )
        }
    }

    fun openHistoryReport(report: PsychologyReport) {
        lastInteractionId = null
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
        val model = _uiState.value.settings.geminiModel
        viewModelScope.launch {
            val result = GeminiPsychologyClient.verifyApiKey(apiKey, model)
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
        audioMeterJob?.cancel()
        audioRecorder.release()
        speaker.shutdown()
        speechController.destroy()
    }
}
