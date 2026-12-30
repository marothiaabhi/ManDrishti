package com.mindpulse.ai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindpulse.ai.analyzer.SampleConversations
import com.mindpulse.ai.model.CaptureMode
import com.mindpulse.ai.model.SampleConversation
import com.mindpulse.ai.model.SpeechLanguage
import com.mindpulse.ai.ui.UiState
import com.mindpulse.ai.ui.theme.AppColors

@Composable
fun ListenScreen(
    state: UiState,
    onLanguageSelected: (SpeechLanguage) -> Unit,
    onCaptureModeSelected: (CaptureMode) -> Unit,
    onToggleMultiSpeaker: (Boolean) -> Unit,
    onSelectSpeaker: (String) -> Unit,
    onToggleMic: () -> Unit,
    onOpenVoicePopup: () -> Unit,
    onDismissGuide: () -> Unit,
    onTranscriptChanged: (String) -> Unit,
    onClearTranscript: () -> Unit,
    onAnalyzeOffline: () -> Unit,
    onAnalyzeGemini: () -> Unit,
    onOpenSettings: () -> Unit,
    onSampleSelected: (SampleConversation) -> Unit,
    onOpenLiveReport: () -> Unit
) {
    val scrollState = rememberScrollState()
    val hasText = state.transcript.isNotBlank() || state.partialTranscript.isNotBlank()
    val isActiveCapture = state.isListening || state.isRecordingAudio

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MindPulse AI",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "आवाज़ और शब्दों से सोच, इरादा व मानसिकता समझें",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (state.settings.geminiApiKey.isNotBlank()) AppColors.VioletSoft else AppColors.TealSoft,
                border = BorderStroke(
                    1.dp,
                    if (state.settings.geminiApiKey.isNotBlank()) AppColors.Violet.copy(alpha = 0.45f)
                    else AppColors.Teal.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = if (state.settings.geminiApiKey.isNotBlank()) "AI + ऑफ़लाइन" else "ऑफ़लाइन मोड",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.settings.geminiApiKey.isNotBlank()) AppColors.Violet else AppColors.Teal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (state.settings.showConsentBanner) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.AmberSoft.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AppColors.Amber.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = AppColors.Amber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "सामने वाले की जानकारी और सहमति से ही बातचीत सुनें। यह ऐप भाषाई/स्वर संकेतों से अनुमान लगाता है।",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.TextPrimary.copy(alpha = 0.9f)
                    )
                }
            }
        }

        if (state.showQuickStartGuide) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = AppColors.VioletSoft.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, AppColors.Violet.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("शुरू कैसे करें — 3 आसान कदम", style = MaterialTheme.typography.titleMedium, color = AppColors.Violet)
                        Text(
                            "छुपाएँ",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextMuted,
                            modifier = Modifier.clickable { onDismissGuide() }.padding(4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("1. नीचे माइक दबाकर किसी की बात सुनें (या चैट पेस्ट करें)।", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary)
                    Text("2. ‘तुरंत समझें’ दबाएँ — बिना इंटरनेट मानसिकता, क्या करें और क्या न करें दिखेगा।", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary)
                    Text("3. ‘वॉइस AI’ टैब में बोलकर कुछ भी पूछें और जवाब आवाज़ में सुनें।", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onSampleSelected(SampleConversations.items.first()) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Teal, contentColor = Color(0xFF042F2E))
                    ) {
                        Text("▶ एक उदाहरण तुरंत चलाकर देखें", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Capture mode switch (Live Transcript vs Direct Audio Emotion AI)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.SurfaceBorder)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CaptureMode.entries.forEach { mode ->
                    val selected = state.captureMode == mode
                    val bg = if (selected) {
                        if (mode == CaptureMode.AUDIO_TONE) AppColors.VioletSoft else AppColors.TealSoft
                    } else Color.Transparent
                    val fg = if (selected) {
                        if (mode == CaptureMode.AUDIO_TONE) AppColors.Violet else AppColors.Teal
                    } else AppColors.TextSecondary

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onCaptureModeSelected(mode) },
                        shape = RoundedCornerShape(10.dp),
                        color = bg
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (mode == CaptureMode.AUDIO_TONE) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(mode.labelHi, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Language + Multi-speaker chips (LazyRow prevents overflow on 360dp phones)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(SpeechLanguage.entries) { lang ->
                val selected = state.selectedLanguage == lang
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageSelected(lang) },
                    label = { Text(lang.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.TealSoft,
                        selectedLabelColor = AppColors.Teal,
                        containerColor = AppColors.Surface,
                        labelColor = AppColors.TextSecondary
                    )
                )
            }
            item {
                FilterChip(
                    selected = state.multiSpeakerMode,
                    onClick = { onToggleMultiSpeaker(!state.multiSpeakerMode) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (state.multiSpeakerMode) Icons.Rounded.Group else Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (state.multiSpeakerMode) "2+ वक्ता" else "1 वक्ता", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.VioletSoft,
                        selectedLabelColor = AppColors.Violet,
                        selectedLeadingIconColor = AppColors.Violet,
                        containerColor = AppColors.Surface,
                        labelColor = AppColors.TextSecondary
                    )
                )
            }
        }

        // Speaker switcher when live multi-speaker dictation is active
        if (state.multiSpeakerMode && state.captureMode == CaptureMode.LIVE_TEXT) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("अभी बोल रहे:", style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
                listOf("वक्ता A", "वक्ता B").forEach { sp ->
                    val sel = state.activeSpeakerLabel == sp
                    FilterChip(
                        selected = sel,
                        onClick = { onSelectSpeaker(sp) },
                        label = { Text(sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.VioletSoft,
                            selectedLabelColor = AppColors.Violet
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Animated Mic Orb
        PulsingMicButton(
            isActive = isActiveCapture,
            isAudioToneMode = state.captureMode == CaptureMode.AUDIO_TONE,
            rmsLevel = state.rmsLevel,
            onClick = onToggleMic
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isActiveCapture || state.isAnalyzing) {
                if (state.isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = AppColors.Violet)
                } else {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = AppColors.Coral, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isActiveCapture -> AppColors.Coral
                    state.isAnalyzing -> AppColors.Violet
                    else -> AppColors.TextSecondary
                },
                textAlign = TextAlign.Center
            )
        }

        if (state.captureMode == CaptureMode.LIVE_TEXT && !isActiveCapture) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenVoicePopup,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AppColors.SurfaceBorder),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = AppColors.Sky, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Google वॉइस पॉपअप (बैकअप माइक)", style = MaterialTheme.typography.labelSmall, color = AppColors.Sky)
            }
        }

        // Live preview chip while speaking
        if (state.isListening && state.currentReport != null && state.transcript.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLiveReport() },
                shape = RoundedCornerShape(14.dp),
                color = AppColors.VioletSoft,
                border = BorderStroke(1.dp, AppColors.Violet.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "लाइव संकेत: ${state.currentReport.mentalityArchetype}",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.Violet
                        )
                        Text(
                            text = "टोन: ${state.currentReport.communication.primaryTone}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.TextSecondary
                        )
                    }
                    Text("देखें →", style = MaterialTheme.typography.labelMedium, color = AppColors.Teal)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Transcript input / live display card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "सुनी गई बातचीत / टेक्स्ट लिखें",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary
                    )
                    if (hasText) {
                        IconButton(onClick = onClearTranscript, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "साफ़ करें", tint = AppColors.TextMuted)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.transcript,
                    onValueChange = onTranscriptChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    placeholder = {
                        Text(
                            text = if (state.captureMode == CaptureMode.AUDIO_TONE) {
                                "ऑडियो टोन AI मोड में रिकॉर्डिंग बंद होते ही Gemini पूरा ट्रांसक्रिप्ट और आवाज़ विश्लेषण तैयार कर देगा…"
                            } else {
                                "ऊपर माइक दबाएँ ताकि बात अपने आप लिखी जाए — या किसी चैट को यहाँ पेस्ट करें (2 वक्ता के लिए 'वक्ता A:' / 'वक्ता B:' लिख सकते हैं)…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Teal,
                        unfocusedBorderColor = AppColors.SurfaceBorder,
                        focusedContainerColor = AppColors.Background,
                        unfocusedContainerColor = AppColors.Background,
                        focusedTextColor = AppColors.TextPrimary,
                        unfocusedTextColor = AppColors.TextPrimary,
                        cursorColor = AppColors.Teal
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                if (state.partialTranscript.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "… ${state.partialTranscript}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Teal.copy(alpha = 0.85f)
                    )
                }

                if (state.analysisError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.analysisError,
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.Coral
                    )
                    if (state.analysisError.contains("API Key", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "सेटिंग्स खोलकर Gemini Key जोड़ें →",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.Violet,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onOpenSettings() }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onAnalyzeOffline,
                enabled = hasText && !state.isAnalyzing,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Teal,
                    contentColor = Color(0xFF042F2E),
                    disabledContainerColor = AppColors.SurfaceElevated,
                    disabledContentColor = AppColors.TextMuted
                )
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("तुरंत समझें", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onAnalyzeGemini,
                enabled = hasText && !state.isAnalyzing,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (hasText && !state.isAnalyzing) AppColors.Violet else AppColors.SurfaceBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppColors.Violet,
                    disabledContentColor = AppColors.TextMuted
                )
            ) {
                if (state.isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = AppColors.Violet, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (state.isAnalyzing) "विश्लेषण…" else "AI डीप", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "उदाहरण बातचीत से आज़माएँ",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(SampleConversations.items, key = { it.id }) { sample ->
                Surface(
                    modifier = Modifier
                        .width(215.dp)
                        .clickable { onSampleSelected(sample) },
                    shape = RoundedCornerShape(14.dp),
                    color = AppColors.SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (sample.isMultiSpeaker) AppColors.Violet.copy(alpha = 0.45f) else AppColors.SurfaceBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = sample.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sample.isMultiSpeaker) AppColors.Violet else AppColors.Teal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = sample.title, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = sample.transcript,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextSecondary,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
    }
}

@Composable
private fun PulsingMicButton(
    isActive: Boolean,
    isAudioToneMode: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idleScale"
    )

    val outerScale = if (isActive) 1.08f + (rmsLevel * 0.28f) else idlePulse
    val midScale = if (isActive) 1.04f + (rmsLevel * 0.16f) else 1f
    val buttonColor by animateColorAsState(
        targetValue = when {
            isActive -> AppColors.Coral
            isAudioToneMode -> AppColors.Violet
            else -> AppColors.Teal
        },
        animationSpec = tween(250),
        label = "micColor"
    )

    Box(modifier = Modifier.size(152.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .scale(outerScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(buttonColor.copy(alpha = if (isActive) 0.35f else 0.18f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(108.dp)
                .scale(midScale)
                .clip(CircleShape)
                .background(buttonColor.copy(alpha = 0.18f))
        )
        Surface(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = buttonColor,
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        isActive -> Icons.Rounded.Stop
                        isAudioToneMode -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = if (isActive) "रोकें" else "सुनना शुरू करें",
                    tint = Color(0xFF0B0F17),
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}
