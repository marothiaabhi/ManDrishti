package com.mindpulse.ai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mindpulse.ai.BuildConfig
import com.mindpulse.ai.analyzer.GeminiPsychologyClient
import com.mindpulse.ai.model.AppSettings
import com.mindpulse.ai.model.SpeechLanguage
import com.mindpulse.ai.ui.theme.AppColors
import com.mindpulse.ai.util.DiagnosticItem

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isTestingKey: Boolean,
    keyTestStatus: String?,
    diagnostics: List<DiagnosticItem>,
    onSaveSettings: (AppSettings) -> Unit,
    onTestApiKey: (String) -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onClearCrashLog: () -> Unit
) {
    val context = LocalContext.current
    var apiKeyInput by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshDiagnostics()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("सेटिंग्स", style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary)
            Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
        }

        // Gemini AI Key card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Violet.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AppColors.Violet, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini AI सेटअप (वॉइस AI + ऑडियो टोन)", style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "मॉडल: ${GeminiPsychologyClient.MODEL_NAME} • ऑफ़लाइन विश्लेषण बिना Key के चलता है। दुनिया के हर सवाल का स्मार्ट जवाब और ऑडियो टोन विश्लेषण पाने के लिए Google AI Studio से फ़्री API Key जोड़ें:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AppColors.Sky.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = AppColors.Sky, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Google AI Studio से फ़्री API Key लें", style = MaterialTheme.typography.labelMedium, color = AppColors.Sky)
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        savedBanner = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Gemini API Key") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Key दिखाएँ/छुपाएँ"
                            )
                        }
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Violet,
                        unfocusedBorderColor = AppColors.SurfaceBorder,
                        focusedLabelColor = AppColors.Violet,
                        unfocusedLabelColor = AppColors.TextSecondary,
                        focusedTextColor = AppColors.TextPrimary,
                        unfocusedTextColor = AppColors.TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onSaveSettings(settings.copy(geminiApiKey = apiKeyInput.trim()))
                            savedBanner = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Violet, contentColor = Color(0xFF1E1B4B))
                    ) {
                        Text("सेव करें", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onTestApiKey(apiKeyInput.trim()) },
                        enabled = apiKeyInput.isNotBlank() && !isTestingKey,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Teal)
                    ) {
                        if (isTestingKey) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.Teal)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Key जाँचें")
                    }
                }

                if (savedBanner) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("✓ API Key आपके फ़ोन में सुरक्षित रूप से सेव हो गई।", style = MaterialTheme.typography.labelMedium, color = AppColors.Teal)
                }

                if (keyTestStatus != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        keyTestStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (keyTestStatus.startsWith("✓")) AppColors.Teal else AppColors.Coral
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                ToggleSettingRow(
                    title = "हमेशा Gemini AI से विश्लेषण करें",
                    subtitle = "चालू रखने पर 'तुरंत समझें' दबाते ही AI विश्लेषण चलेगा",
                    checked = settings.autoAnalyzeWithGemini,
                    onCheckedChange = { onSaveSettings(settings.copy(autoAnalyzeWithGemini = it)) }
                )
            }
        }

        // Live Phone Health Diagnostics
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = AppColors.Teal, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("फ़ोन स्वास्थ्य जाँच (Diagnostics)", style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                    }
                    IconButton(onClick = onRefreshDiagnostics, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "दोबारा जाँचें", tint = AppColors.Sky)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                diagnostics.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (item.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (item.ok) AppColors.Teal else AppColors.Amber,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary)
                                Text(
                                    item.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.ok) AppColors.Teal else AppColors.Amber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (!item.hint.isNullOrBlank()) {
                                Text(item.hint, style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
                            }
                        }
                    }
                }
                if (diagnostics.any { it.title == "पिछला क्रैश लॉग" }) {
                    TextButton(onClick = onClearCrashLog) {
                        Text("क्रैश लॉग हटाएँ", color = AppColors.Coral)
                    }
                }
            }
        }

        // Default Language
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("डिफ़ॉल्ट सुनने की भाषा", style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpeechLanguage.entries.forEach { lang ->
                        val selected = settings.defaultLanguage == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onSaveSettings(settings.copy(defaultLanguage = lang)) },
                            label = { Text(lang.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.TealSoft,
                                selectedLabelColor = AppColors.Teal,
                                containerColor = AppColors.Background,
                                labelColor = AppColors.TextSecondary
                            )
                        )
                    }
                }
            }
        }

        // Consent & privacy
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ToggleSettingRow(
                    title = "सहमति सूचना बैनर दिखाएँ",
                    subtitle = "सुनने की स्क्रीन पर नैतिक उपयोग का रिमाइंडर दिखाएगा",
                    checked = settings.showConsentBanner,
                    onCheckedChange = { onSaveSettings(settings.copy(showConsentBanner = it)) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = AppColors.Teal, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "गोपनीयता: ऑफ़लाइन विश्लेषण में आपका ऑडियो या टेक्स्ट किसी सर्वर पर नहीं जाता। जब आप स्वयं Gemini AI बटन दबाते हैं, केवल तभी लिखा हुआ टेक्स्ट सीधे Google Gemini API को भेजा जाता है।",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = AppColors.TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF042F2E),
                checkedTrackColor = AppColors.Teal,
                uncheckedThumbColor = AppColors.TextSecondary,
                uncheckedTrackColor = AppColors.Background
            )
        )
    }
}
