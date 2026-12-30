package com.mandrishti.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mandrishti.app.model.AnalysisEngine
import com.mandrishti.app.model.PsychologyReport
import com.mandrishti.app.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<PsychologyReport>,
    onOpenReport: (PsychologyReport) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearAll: () -> Unit
) {
    var confirmClearAll by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedEngineFilter by remember { mutableStateOf<AnalysisEngine?>(null) }

    val filteredHistory = remember(history, searchQuery, selectedEngineFilter) {
        val q = searchQuery.trim().lowercase()
        history.filter { report ->
            val engineOk = selectedEngineFilter == null || report.engine == selectedEngineFilter
            val queryOk = q.isEmpty() ||
                report.transcript.lowercase().contains(q) ||
                report.mentalityArchetype.lowercase().contains(q) ||
                report.communication.primaryTone.lowercase().contains(q)
            engineOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("विश्लेषण इतिहास", style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary)
                Text("केवल आपके फ़ोन में निजी रूप से सहेजा गया (${history.size} रिपोर्ट)", style = MaterialTheme.typography.labelMedium, color = AppColors.TextSecondary)
            }
            if (history.isNotEmpty()) {
                IconButton(onClick = { confirmClearAll = true }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "सारा इतिहास हटाएँ", tint = AppColors.Coral)
                }
            }
        }

        if (history.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("खोजें (मानसिकता, शब्द, टोन)…", color = AppColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.TextMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "हटाएँ", tint = AppColors.TextMuted)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Teal,
                    unfocusedBorderColor = AppColors.SurfaceBorder,
                    focusedContainerColor = AppColors.Surface,
                    unfocusedContainerColor = AppColors.Surface,
                    focusedTextColor = AppColors.TextPrimary,
                    unfocusedTextColor = AppColors.TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Engine Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedEngineFilter == null,
                        onClick = { selectedEngineFilter = null },
                        label = { Text("सभी") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.TealSoft,
                            selectedLabelColor = AppColors.Teal
                        )
                    )
                }
                items(AnalysisEngine.entries) { engine ->
                    FilterChip(
                        selected = selectedEngineFilter == engine,
                        onClick = { selectedEngineFilter = if (selectedEngineFilter == engine) null else engine },
                        label = { Text(engine.badgeText) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (engine == AnalysisEngine.ON_DEVICE) AppColors.TealSoft else AppColors.VioletSoft,
                            selectedLabelColor = if (engine == AnalysisEngine.ON_DEVICE) AppColors.Teal else AppColors.Violet
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredHistory.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = AppColors.TextMuted, modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        if (history.isEmpty()) "अभी कोई सेव की गई बातचीत नहीं है" else "खोज के अनुसार कोई रिपोर्ट नहीं मिली",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                if (filteredHistory.size >= 2) {
                    item {
                        EmotionalTrendCard(reports = filteredHistory.take(10).reversed())
                    }
                }
                items(filteredHistory, key = { it.id }) { report ->
                    HistoryCard(
                        report = report,
                        onClick = { onOpenReport(report) },
                        onDelete = { onDeleteItem(report.id) }
                    )
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = AppColors.SurfaceElevated,
            title = { Text("सारा इतिहास हटाएँ?", color = AppColors.TextPrimary) },
            text = { Text("क्या आप सभी सहेजी गई मनोविज्ञान रिपोर्ट्स को स्थायी रूप से हटाना चाहते हैं?", color = AppColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = { confirmClearAll = false; onClearAll() }) {
                    Text("हाँ, हटाएँ", color = AppColors.Coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) {
                    Text("रद्द करें", color = AppColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EmotionalTrendCard(reports: List<PsychologyReport>) {
    fun scoreFor(report: PsychologyReport, key: String): Float {
        return (report.emotionalSignals.firstOrNull {
            it.labelEn.contains(key, ignoreCase = true)
        }?.score ?: 0).coerceIn(0, 100).toFloat()
    }

    val confidence = reports.map { scoreFor(it, "Confidence") }
    val anxiety = reports.map { scoreFor(it, "Anxiety") }
    val positivity = reports.map { scoreFor(it, "Positive") }
    val frustration = reports.map { scoreFor(it, "Frustration") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "भावनात्मक ट्रेंड ग्राफ़ (पिछली ${reports.size} बातचीत)",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot("विश्वास", AppColors.Teal)
                LegendDot("सकारात्मकता", AppColors.Violet)
                LegendDot("तनाव", AppColors.Amber)
                LegendDot("नाराज़गी", AppColors.Coral)
            }
            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val w = size.width
                val h = size.height
                val padX = 12f
                val padY = 10f
                val usableW = (w - padX * 2).coerceAtLeast(1f)
                val usableH = (h - padY * 2).coerceAtLeast(1f)

                // Grid lines at 0, 50, 100
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padY + usableH * frac
                    drawLine(
                        color = AppColors.SurfaceBorder,
                        start = Offset(padX, y),
                        end = Offset(w - padX, y),
                        strokeWidth = 1.5f
                    )
                }

                fun drawSeries(values: List<Float>, color: Color) {
                    if (values.size < 2) return
                    val path = Path()
                    values.forEachIndexed { idx, v ->
                        val x = padX + usableW * (idx.toFloat() / (values.size - 1))
                        val y = padY + usableH * (1f - v / 100f)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = color, radius = 4.5f, center = Offset(x, y))
                    }
                    drawPath(path = path, color = color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                }

                drawSeries(positivity, AppColors.Violet)
                drawSeries(confidence, AppColors.Teal)
                drawSeries(anxiety, AppColors.Amber)
                drawSeries(frustration, AppColors.Coral)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(8.dp)) { drawCircle(color = color) }
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondary)
    }
}

@Composable
private fun HistoryCard(
    report: PsychologyReport,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale("hi", "IN")) }
    val dateStr = remember(report.timestampMs) { dateFormat.format(Date(report.timestampMs)) }
    val isAi = report.engine != AnalysisEngine.ON_DEVICE

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = if (isAi) AppColors.VioletSoft else AppColors.TealSoft) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (report.engine) {
                                    AnalysisEngine.GEMINI_AUDIO -> Icons.Rounded.GraphicEq
                                    AnalysisEngine.GEMINI_AI -> Icons.Rounded.AutoAwesome
                                    AnalysisEngine.ON_DEVICE -> Icons.Rounded.Psychology
                                },
                                contentDescription = null,
                                tint = if (isAi) AppColors.Violet else AppColors.Teal,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(report.engine.badgeText, style = MaterialTheme.typography.labelSmall, color = if (isAi) AppColors.Violet else AppColors.Teal)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(dateStr, style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "हटाएँ", tint = AppColors.TextMuted, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(report.mentalityArchetype, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(report.transcript, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(6.dp))
            Text("टोन: ${report.communication.primaryTone}", style = MaterialTheme.typography.labelSmall, color = AppColors.Sky)
        }
    }
}
