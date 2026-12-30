package com.mindpulse.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindpulse.ai.ui.theme.AppColors
import com.mindpulse.ai.ui.theme.MindPulseTheme

/**
 * Shown automatically if an unexpected runtime error occurs so the user sees the exact
 * diagnostic detail and can restart or copy the error rather than experiencing a silent exit.
 */
class CrashRecoveryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val errorText = intent.getStringExtra(EXTRA_ERROR_TEXT)
            ?: MindPulseApplication.readLastCrash(this)
            ?: "अज्ञात त्रुटि हुई।"

        setContent {
            MindPulseTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = AppColors.Background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "MindPulse AI — त्रुटि रिपोर्ट",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AppColors.Coral
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "ऐप अचानक रुक गया था। नीचे दी गई जानकारी कॉपी करके भेजें ताकि समस्या तुरंत ठीक की जा सके।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Coral.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = errorText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = AppColors.TextPrimary,
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("MindPulse Crash", errorText))
                                    Toast.makeText(this@CrashRecoveryActivity, "एरर कॉपी हो गया", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppColors.Amber)
                            ) {
                                Text("एरर कॉपी करें", color = AppColors.Amber)
                            }
                            Button(
                                onClick = {
                                    startActivity(Intent(this@CrashRecoveryActivity, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    })
                                    finish()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.Teal,
                                    contentColor = Color(0xFF042F2E)
                                )
                            ) {
                                Text("ऐप दोबारा खोलें", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_ERROR_TEXT = "extra_error_text"
    }
}
