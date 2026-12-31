package com.mindpulse.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.mindpulse.ai.speech.SpeechOwner
import com.mindpulse.ai.ui.MainViewModel
import com.mindpulse.ai.ui.MindPulseApp
import com.mindpulse.ai.ui.theme.MindPulseTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var pendingDialogOwner: SpeechOwner = SpeechOwner.LISTEN

    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startCapture()
        } else {
            Toast.makeText(
                this,
                "आवाज़ सुनने के लिए माइक्रोफ़ोन की अनुमति आवश्यक है। नीचे वॉइस पॉपअप या टाइप करके भी उपयोग कर सकते हैं।",
                Toast.LENGTH_LONG
            ).show()
            viewModel.refreshDiagnostics(this)
        }
    }

    private val voiceDialogLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (text.isNotEmpty()) {
                viewModel.handleVoiceDialogResult(text, pendingDialogOwner)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MindPulseTheme {
                MindPulseApp(
                    viewModel = viewModel,
                    onRequestMicAndListen = ::ensureMicPermissionAndStart,
                    onLaunchVoiceDialog = ::launchGoogleVoiceDialog,
                    onShareText = { viewModel.shareCurrentReportText(this) },
                    onExportPdf = { viewModel.exportCurrentReportPdf(this) },
                    onCopyReport = { viewModel.copyCurrentReport(this) },
                    onRefreshDiagnostics = { viewModel.refreshDiagnostics(this) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDiagnostics(this)
    }

    private fun ensureMicPermissionAndStart() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.startCapture()
        } else {
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchGoogleVoiceDialog(owner: SpeechOwner) {
        pendingDialogOwner = owner
        val lang = viewModel.uiState.value.selectedLanguage
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.bcp47)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (owner == SpeechOwner.ASSISTANT) "अपना सवाल बोलें…" else "बातचीत बोलें…"
            )
        }
        runCatching {
            voiceDialogLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(
                this,
                "इस फ़ोन पर Google Voice Dialog उपलब्ध नहीं है — कृपया Google app इंस्टॉल/अपडेट करें या टेक्स्ट टाइप करें।",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
