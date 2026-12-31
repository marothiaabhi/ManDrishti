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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mindpulse.ai.model.ChatMessage
import com.mindpulse.ai.ui.UiState
import com.mindpulse.ai.ui.i18n.AppStrings
import com.mindpulse.ai.ui.theme.AppColors

@Composable
fun AssistantScreen(
    state: UiState,
    strings: AppStrings,
    onToggleVoiceOrb: () -> Unit,
    onOpenVoicePopup: () -> Unit,
    onAskText: (String) -> Unit,
    onReplayMessage: (ChatMessage) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleSpeakReplies: (Boolean) -> Unit,
    onResetChat: () -> Unit
) {
    var typedQuestion by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = remember(state.currentReport != null, strings.lang) {
        if (state.currentReport != null) strings.quickPromptsWithReport else strings.quickPromptsGeneral
    }

    LaunchedEffect(state.chatMessages.size, state.isAssistantThinking) {
        val targetIndex = state.chatMessages.size - 1
        if (targetIndex >= 0) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.assistantTitle, style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary)
                Text(
                    if (state.settings.geminiApiKey.isNotBlank()) strings.assistantSubAi else strings.assistantSubOffline,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextSecondary
                )
            }
            IconButton(onClick = onResetChat) {
                Icon(Icons.Rounded.Refresh, contentDescription = strings.newChat, tint = AppColors.TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.handsFreeAutoLoop,
                onClick = { onToggleHandsFree(!state.handsFreeAutoLoop) },
                leadingIcon = { Icon(Icons.Rounded.Loop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(strings.handsFreeLoop) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppColors.TealSoft,
                    selectedLabelColor = AppColors.Teal,
                    selectedLeadingIconColor = AppColors.Teal,
                    containerColor = AppColors.Surface,
                    labelColor = AppColors.TextSecondary
                )
            )
            FilterChip(
                selected = state.speakRepliesAloud,
                onClick = { onToggleSpeakReplies(!state.speakRepliesAloud) },
                leadingIcon = {
                    Icon(
                        if (state.speakRepliesAloud) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (state.speakRepliesAloud) strings.voiceOn else strings.muted) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppColors.VioletSoft,
                    selectedLabelColor = AppColors.Violet,
                    selectedLeadingIconColor = AppColors.Violet,
                    containerColor = AppColors.Surface,
                    labelColor = AppColors.TextSecondary
                )
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.SurfaceBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AppColors.Teal, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.assistantEmptyTitle, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(strings.assistantEmptyBody, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondary)
                            if (state.currentReport != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "${strings.linkedReportPrefix} “${state.currentReport.mentalityArchetype}”",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppColors.Violet
                                )
                            }
                        }
                    }
                }
            }

            items(state.chatMessages, key = { it.id }) { msg ->
                ChatBubble(message = msg, replayLabel = strings.replayBtn, onReplay = { onReplayMessage(msg) })
            }

            if (state.isAssistantThinking) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.Violet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.thinkingText, style = MaterialTheme.typography.bodyMedium, color = AppColors.Violet)
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            items(quickPrompts) { prompt ->
                Surface(
                    modifier = Modifier.clickable(enabled = !state.isAssistantThinking) { onAskText(prompt) },
                    shape = RoundedCornerShape(18.dp),
                    color = AppColors.SurfaceElevated,
                    border = BorderStroke(1.dp, AppColors.SurfaceBorder)
                ) {
                    Text(prompt, style = MaterialTheme.typography.labelMedium, color = AppColors.TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            VoiceAssistantOrb(
                isListening = state.isAssistantListening,
                isThinking = state.isAssistantThinking,
                isSpeaking = state.isAssistantSpeaking,
                rmsLevel = state.rmsLevel,
                onClick = onToggleVoiceOrb
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                val heading = when {
                    state.isAssistantSpeaking -> strings.orbSpeaking
                    state.isAssistantThinking -> strings.orbThinking
                    state.isAssistantListening -> strings.orbListening
                    else -> strings.orbIdle
                }
                val accent = when {
                    state.isAssistantSpeaking -> AppColors.Sky
                    state.isAssistantThinking -> AppColors.Violet
                    state.isAssistantListening -> AppColors.Coral
                    else -> AppColors.Teal
                }
                Text(heading, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.SemiBold)
                if (state.isAssistantListening && state.assistantPartialText.isNotBlank()) {
                    Text("“${state.assistantPartialText}”", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary, maxLines = 2)
                } else {
                    Text(if (state.handsFreeAutoLoop) strings.orbLoopHint else strings.orbSingleHint, style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
                }
            }
            if (!state.isAssistantListening && !state.isAssistantSpeaking && !state.isAssistantThinking) {
                IconButton(onClick = onOpenVoicePopup) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = strings.backupVoicePopup, tint = AppColors.Sky)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = typedQuestion,
                onValueChange = { typedQuestion = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(strings.typeQuestionHint, color = AppColors.TextMuted) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val q = typedQuestion.trim()
                    if (q.isNotEmpty() && !state.isAssistantThinking) {
                        typedQuestion = ""
                        onAskText(q)
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Teal,
                    unfocusedBorderColor = AppColors.SurfaceBorder,
                    focusedContainerColor = AppColors.Surface,
                    unfocusedContainerColor = AppColors.Surface,
                    focusedTextColor = AppColors.TextPrimary,
                    unfocusedTextColor = AppColors.TextPrimary
                ),
                shape = RoundedCornerShape(14.dp)
            )
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = typedQuestion.isNotBlank() && !state.isAssistantThinking) {
                        val q = typedQuestion.trim()
                        typedQuestion = ""
                        onAskText(q)
                    },
                shape = CircleShape,
                color = if (typedQuestion.isNotBlank() && !state.isAssistantThinking) AppColors.Teal else AppColors.SurfaceElevated
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (typedQuestion.isNotBlank()) Color(0xFF042F2E) else AppColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, replayLabel: String, onReplay: () -> Unit) {
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bgColor = if (message.isUser) AppColors.TealSoft else AppColors.SurfaceElevated
    val borderColor = if (message.isUser) AppColors.Teal.copy(alpha = 0.4f) else AppColors.SurfaceBorder

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
            ),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge, color = AppColors.TextPrimary)
                if (!message.isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!message.badge.isNullOrBlank()) {
                            Text(
                                message.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.badge.contains("Gemini")) AppColors.Violet else AppColors.Teal
                            )
                        }
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onReplay).padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = replayLabel, tint = AppColors.Sky, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(replayLabel, style = MaterialTheme.typography.labelSmall, color = AppColors.Sky)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceAssistantOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "assistantOrb")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking || isThinking) 1.14f else 1.05f,
        animationSpec = infiniteRepeatable(animation = tween(if (isSpeaking) 650 else 1200, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "orbPulse"
    )
    val scale = if (isListening) 1.06f + rmsLevel * 0.25f else pulse
    val color by animateColorAsState(
        targetValue = when {
            isSpeaking -> AppColors.Sky
            isThinking -> AppColors.Violet
            isListening -> AppColors.Coral
            else -> AppColors.Teal
        },
        animationSpec = tween(220),
        label = "orbColor"
    )

    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(68.dp).scale(scale).clip(CircleShape).background(Brush.radialGradient(listOf(color.copy(alpha = 0.38f), Color.Transparent))))
        Surface(modifier = Modifier.size(56.dp).clip(CircleShape).clickable(onClick = onClick), shape = CircleShape, color = color, shadowElevation = 6.dp) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    isThinking -> CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFF0B0F17), strokeWidth = 2.5.dp)
                    isSpeaking -> Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = Color(0xFF0B0F17), modifier = Modifier.size(26.dp))
                    isListening -> Icon(Icons.Rounded.GraphicEq, contentDescription = "Stop listening", tint = Color(0xFF0B0F17), modifier = Modifier.size(26.dp))
                    else -> Icon(Icons.Rounded.Mic, contentDescription = "Speak", tint = Color(0xFF0B0F17), modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}
