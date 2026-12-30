package com.mandrishti.app.ui.screens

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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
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
import com.mandrishti.app.analyzer.SampleConversations
import com.mandrishti.app.model.SampleConversation
import com.mandrishti.app.model.SpeechLanguage
import com.mandrishti.app.ui.UiState
import com.mandrishti.app.ui.theme.AppColors

@Composable
fun ListenScreen(
    state: UiState,
    onLanguageSelected: (SpeechLanguage) -> Unit,
    onToggleMic: () -> Unit,
    onTranscriptChanged: (String) -> Unit,
    onClearTranscript: () -> Unit,
    onAnalyzeOffline: () -> Unit,
    onAnalyzeGemini: () -> Unit,
    onSampleSelected: (SampleConversation) -> Unit,
    onOpenLiveReport: () -> Unit
) {
    val scrollState = rememberScrollState()
    val hasText = state.transcript.isNotBlank() || state.partialTranscript.isNotBlank()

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
                    text = "मनदृष्टि",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "आवाज़ सुनकर सोच, इरादा और मानसिकता समझें",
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
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.AmberSoft.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AppColors.Amber.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AppColors.Amber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "सामने वाले की जानकारी और सहमति से ही बातचीत सुनें। यह ऐप भाषाई संकेतों से अनुमान लगाता है।",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.TextPrimary.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Language selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            SpeechLanguage.entries.forEach { lang ->
                val selected = state.selectedLanguage == lang
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageSelected(lang) },
                    label = { Text(lang.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.TealSoft,
                        selectedLabelColor = AppColors.Teal,
                        containerColor = AppColors.Surface,
                        labelColor = AppColors.TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = AppColors.SurfaceBorder,
                        selectedBorderColor = AppColors.Teal
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Animated Mic Orb
        PulsingMicButton(
            isListening = state.isListening,
            rmsLevel = state.rmsLevel,
            onClick = onToggleMic
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.isListening) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = AppColors.Coral,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isListening) AppColors.Coral else AppColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Live preview chip while speaking
        if (state.isListening && state.currentReport != null && state.transcript.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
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
                    Text(
                        text = "देखें →",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.Teal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                        IconButton(
                            onClick = onClearTranscript,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "साफ़ करें",
                                tint = AppColors.TextMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.transcript,
                    onValueChange = onTranscriptChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = {
                        Text(
                            text = "ऊपर माइक दबाएँ ताकि व्यक्ति की बात अपने आप यहाँ लिखी जाए — या किसी चैट/बातचीत को यहाँ पेस्ट करें…",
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
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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
                    .height(50.dp),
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
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (hasText && !state.isAnalyzing) AppColors.Violet else AppColors.SurfaceBorder
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppColors.Violet,
                    disabledContentColor = AppColors.TextMuted
                )
            ) {
                if (state.isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = AppColors.Violet,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (state.isAnalyzing) "विश्लेषण…" else "AI डीप", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Sample conversations for 1-tap demo
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                        .width(210.dp)
                        .clickable { onSampleSelected(sample) },
                    shape = RoundedCornerShape(14.dp),
                    color = AppColors.SurfaceElevated,
                    border = BorderStroke(1.dp, AppColors.SurfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = sample.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.Teal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = sample.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.TextPrimary
                        )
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

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PulsingMicButton(
    isListening: Boolean,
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

    val outerScale = if (isListening) 1.08f + (rmsLevel * 0.28f) else idlePulse
    val midScale = if (isListening) 1.04f + (rmsLevel * 0.16f) else 1f
    val buttonColor by animateColorAsState(
        targetValue = if (isListening) AppColors.Coral else AppColors.Teal,
        animationSpec = tween(250),
        label = "micColor"
    )

    Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow ring
        Box(
            modifier = Modifier
                .size(144.dp)
                .scale(outerScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            buttonColor.copy(alpha = if (isListening) 0.35f else 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
        // Middle ring
        Box(
            modifier = Modifier
                .size(116.dp)
                .scale(midScale)
                .clip(CircleShape)
                .background(buttonColor.copy(alpha = 0.18f))
        )
        // Main button
        Surface(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = buttonColor,
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "रोकें" else "सुनना शुरू करें",
                    tint = Color(0xFF0B0F17),
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}
