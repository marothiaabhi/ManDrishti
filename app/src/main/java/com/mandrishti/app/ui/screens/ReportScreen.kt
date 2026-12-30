package com.mandrishti.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mandrishti.app.model.AnalysisEngine
import com.mandrishti.app.model.PsychologyReport
import com.mandrishti.app.model.SignalScore
import com.mandrishti.app.ui.theme.AppColors

@Composable
fun ReportScreen(
    report: PsychologyReport?,
    isAnalyzing: Boolean,
    errorNote: String?,
    hasGeminiKey: Boolean,
    onUpgradeToGemini: () -> Unit,
    onGoToListen: () -> Unit
) {
    if (report == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = AppColors.Violet,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "अभी कोई रिपोर्ट नहीं है",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "‘सुनें’ टैब में जाकर किसी की बात रिकॉर्ड करें, टेक्स्ट लिखें, या उदाहरण चुनें।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onGoToListen,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Teal,
                        contentColor = Color(0xFF042F2E)
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("सुनें टैब पर जाएँ", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top row badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "मनोविज्ञान रिपोर्ट",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (report.engine == AnalysisEngine.GEMINI_AI) AppColors.VioletSoft else AppColors.TealSoft,
                border = BorderStroke(
                    1.dp,
                    if (report.engine == AnalysisEngine.GEMINI_AI) AppColors.Violet else AppColors.Teal
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (report.engine == AnalysisEngine.GEMINI_AI) Icons.Rounded.AutoAwesome else Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = if (report.engine == AnalysisEngine.GEMINI_AI) AppColors.Violet else AppColors.Teal,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = report.engine.labelHi,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (report.engine == AnalysisEngine.GEMINI_AI) AppColors.Violet else AppColors.Teal
                    )
                }
            }
        }

        if (errorNote != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.AmberSoft,
                border = BorderStroke(1.dp, AppColors.Amber.copy(alpha = 0.4f))
            ) {
                Text(
                    text = errorNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.Amber,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Hero Mentality Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, AppColors.Violet.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF231942), Color(0xFF132238))
                        )
                    )
                    .padding(18.dp)
            ) {
                Text(
                    text = "संभावित मानसिकता (Mentality)",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.Violet
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = report.mentalityArchetype,
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = report.mentalitySummary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.TextPrimary.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "अभी क्या सोच रहा है: ${report.currentMindset}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextPrimary.copy(alpha = 0.9f),
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "विश्वसनीयता: ${report.confidenceNote} • ${report.wordCount} शब्द",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextSecondary
                )
            }
        }

        // Upgrade to Gemini deep analysis CTA when showing offline report
        if (report.engine == AnalysisEngine.ON_DEVICE) {
            Button(
                onClick = onUpgradeToGemini,
                enabled = !isAnalyzing,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.VioletSoft,
                    contentColor = AppColors.Violet
                ),
                border = BorderStroke(1.dp, AppColors.Violet.copy(alpha = 0.5f))
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = AppColors.Violet, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasGeminiKey) "Gemini AI से और गहरा विश्लेषण करें" else "सेटिंग्स में Gemini Key जोड़ें (AI डीप विश्लेषण)",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.Violet
                )
            }
        }

        // Wants vs Avoids
        SectionCard(
            title = "क्या करना चाहता है (Wants / Intent)",
            icon = Icons.Rounded.CheckCircle,
            accentColor = AppColors.Teal,
            containerTint = AppColors.TealSoft.copy(alpha = 0.45f)
        ) {
            report.wantsToDo.forEach { item ->
                BulletRow(text = item, dotColor = AppColors.Teal)
            }
        }

        SectionCard(
            title = "क्या नहीं करना चाहता / हिचकिचाहट (Avoids)",
            icon = Icons.Rounded.Block,
            accentColor = AppColors.Coral,
            containerTint = AppColors.CoralSoft.copy(alpha = 0.45f)
        ) {
            report.doesNotWantToDo.forEach { item ->
                BulletRow(text = item, dotColor = AppColors.Coral)
            }
        }

        // Emotional Signals
        if (report.emotionalSignals.isNotEmpty()) {
            SectionCard(
                title = "भावनात्मक संकेत (Emotional Signals)",
                icon = Icons.Rounded.Forum,
                accentColor = AppColors.Sky
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.emotionalSignals.forEach { sig ->
                        SignalBar(signal = sig)
                    }
                }
            }
        }

        // Communication style
        SectionCard(
            title = "बात करने का तरीका (Communication Style)",
            icon = Icons.Rounded.RecordVoiceOver,
            accentColor = AppColors.Sky
        ) {
            Text(
                text = "टोन: ${report.communication.primaryTone}",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Sky
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = report.communication.speakingStyleNote,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextPrimary.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill(label = "स्पष्टवादिता", value = "${report.communication.directness}%", color = AppColors.Teal, modifier = Modifier.weight(1f))
                MetricPill(label = "शालीनता", value = "${report.communication.politeness}%", color = AppColors.Sky, modifier = Modifier.weight(1f))
                MetricPill(label = "दृढ़ता", value = "${report.communication.certainty}%", color = AppColors.Violet, modifier = Modifier.weight(1f))
            }
        }

        // Thinking profile
        SectionCard(
            title = "सोचने का तरीका (Thinking Style)",
            icon = Icons.Rounded.Psychology,
            accentColor = AppColors.Amber
        ) {
            ProfileAttribute("तर्क बनाम भावना", report.thinking.logicalVsEmotional)
            ProfileAttribute("समय का झुकाव", report.thinking.focusOrientation)
            ProfileAttribute("दृष्टिकोण केंद्र", report.thinking.selfVsOtherFocus)
            ProfileAttribute("जोखिम रवैया", report.thinking.riskAppetite)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = report.thinking.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary
            )
        }

        // Unspoken cues
        if (report.unspokenCues.isNotEmpty()) {
            SectionCard(
                title = "अनकहे संकेत (Subtext / Between the Lines)",
                icon = Icons.Rounded.Visibility,
                accentColor = AppColors.Violet
            ) {
                report.unspokenCues.forEach { cue ->
                    BulletRow(text = cue, dotColor = AppColors.Violet)
                }
            }
        }

        // Suggested responses
        if (report.suggestedResponses.isNotEmpty()) {
            SectionCard(
                title = "जवाब कैसे दें (Actionable Tips)",
                icon = Icons.Rounded.Lightbulb,
                accentColor = AppColors.Amber
            ) {
                report.suggestedResponses.forEach { tip ->
                    BulletRow(text = tip, dotColor = AppColors.Amber)
                }
            }
        }

        // Follow-up questions
        if (report.followUpQuestions.isNotEmpty()) {
            SectionCard(
                title = "पूछने लायक स्मार्ट सवाल",
                icon = Icons.Rounded.HelpOutline,
                accentColor = AppColors.Teal
            ) {
                report.followUpQuestions.forEach { q ->
                    BulletRow(text = q, dotColor = AppColors.Teal)
                }
            }
        }

        // Source transcript collapsible-style card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "विश्लेषित बातचीत",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "“${report.transcript}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary
                )
            }
        }

        // Honest disclaimer
        Text(
            text = "नोट: यह विश्लेषण केवल कही गई बातों के भाषाई पैटर्न पर आधारित संभावित संकेत देता है। इसे किसी व्यक्ति के मन का 100% निश्चित प्रमाण न मानें।",
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    containerTint: Color = AppColors.Surface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerTint,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun BulletRow(text: String, dotColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextPrimary.copy(alpha = 0.92f)
        )
    }
}

@Composable
private fun SignalBar(signal: SignalScore) {
    val barColor = when {
        signal.labelEn.contains("Anxiety", true) || signal.labelEn.contains("Hesitation", true) -> AppColors.Amber
        signal.labelEn.contains("Frustration", true) || signal.labelEn.contains("Anger", true) -> AppColors.Coral
        signal.labelEn.contains("Confidence", true) || signal.labelEn.contains("Positive", true) -> AppColors.Teal
        else -> AppColors.Violet
    }
    val progress by animateFloatAsState(
        targetValue = (signal.score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "signal_${signal.labelEn}"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${signal.labelHi} (${signal.labelEn})",
                style = MaterialTheme.typography.labelMedium,
                color = AppColors.TextPrimary
            )
            Text(
                text = "${signal.score}%",
                style = MaterialTheme.typography.labelMedium,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(AppColors.Background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Background,
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary
            )
        }
    }
}

@Composable
private fun ProfileAttribute(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary, fontWeight = FontWeight.Medium)
    }
}
