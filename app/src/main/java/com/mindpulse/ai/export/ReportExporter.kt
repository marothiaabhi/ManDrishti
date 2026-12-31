package com.mindpulse.ai.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.mindpulse.ai.model.PsychologyReport
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports psychology analysis reports as formatted Hindi text (WhatsApp / share sheet)
 * or as a styled multi-page A4 PDF shared securely through FileProvider.
 */
object ReportExporter {

    fun buildShareText(report: PsychologyReport): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("hi", "IN"))
            .format(Date(report.timestampMs))

        return buildString {
            appendLine("🔮 *MindPulse AI — मनोविज्ञान रिपोर्ट*")
            appendLine("📅 $dateStr | इंजन: ${report.engine.labelHi}")
            appendLine("────────────────────────")
            appendLine("🧠 *संभावित मानसिकता:* ${report.mentalityArchetype}")
            appendLine(report.mentalitySummary)
            appendLine()
            appendLine("💭 *अभी क्या सोच रहा है:*")
            appendLine(report.currentMindset)
            appendLine()

            if (report.voiceTone != null) {
                appendLine("🎙️ *आवाज़ व स्वर विश्लेषण:*")
                appendLine("• ऊर्जा: ${report.voiceTone.vocalEnergy} | गति: ${report.voiceTone.speechPace}")
                appendLine("• विराम पैटर्न: ${report.voiceTone.pausePattern}")
                appendLine("• शब्द बनाम आवाज़: ${report.voiceTone.emotionalMatch}")
                appendLine(report.voiceTone.voiceSummary)
                appendLine()
            }

            appendLine("✅ *क्या करना चाहता है:*")
            report.wantsToDo.forEach { appendLine("• $it") }
            appendLine()

            appendLine("⛔ *क्या नहीं करना चाहता / हिचकिचाहट:*")
            report.doesNotWantToDo.forEach { appendLine("• $it") }
            appendLine()

            if (report.doActions.isNotEmpty() || report.dontActions.isNotEmpty()) {
                appendLine("🎯 *प्रतिबद्धता स्कोर:* ${report.commitmentScore}%")
                appendLine("✔️ *अब आपको क्या करना चाहिए:*")
                report.doActions.forEach { appendLine("• $it") }
                appendLine("✖️ *क्या बिल्कुल न करें:*")
                report.dontActions.forEach { appendLine("• $it") }
                appendLine()
            }

            appendLine("🗣️ *बात करने का तरीका:* ${report.communication.primaryTone}")
            appendLine("स्पष्टता: ${report.communication.directness}% | शालीनता: ${report.communication.politeness}% | दृढ़ता: ${report.communication.certainty}%")
            appendLine(report.communication.speakingStyleNote)
            appendLine()

            if (report.emotionalSignals.isNotEmpty()) {
                appendLine("📊 *भावनात्मक संकेत:*")
                report.emotionalSignals.forEach { appendLine("• ${it.labelHi}: ${it.score}%") }
                appendLine()
            }

            if (report.speakers.isNotEmpty()) {
                appendLine("👥 *वक्ता-वार विश्लेषण:*")
                report.speakers.forEach { sp ->
                    appendLine("• *${sp.speakerLabel}* (${sp.speakingSharePct}% समय | ${sp.roleGuess})")
                    appendLine("  टोन: ${sp.primaryTone} — ${sp.mentalitySummary}")
                }
                appendLine()
            }

            if (report.unspokenCues.isNotEmpty()) {
                appendLine("👁️ *अनकहे संकेत (Subtext):*")
                report.unspokenCues.forEach { appendLine("• $it") }
                appendLine()
            }

            if (report.suggestedResponses.isNotEmpty()) {
                appendLine("💡 *जवाब कैसे दें:*")
                report.suggestedResponses.forEach { appendLine("• $it") }
                appendLine()
            }

            if (report.followUpQuestions.isNotEmpty()) {
                appendLine("❓ *पूछने लायक स्मार्ट सवाल:*")
                report.followUpQuestions.forEach { appendLine("• $it") }
                appendLine()
            }

            appendLine("────────────────────────")
            appendLine("नोट: यह विश्लेषण भाषाई/ध्वनि संकेतों पर आधारित अनुमान है।")
        }.trim()
    }

    fun shareText(context: Context, report: PsychologyReport) {
        val text = buildShareText(report)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MindPulse AI रिपोर्ट: ${report.mentalityArchetype}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "रिपोर्ट शेयर करें (WhatsApp / अन्य)")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun copyReportToClipboard(context: Context, report: PsychologyReport, toastMessage: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("MindPulse AI Report", buildShareText(report)))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun exportAndSharePdf(context: Context, report: PsychologyReport): Result<File> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeId = report.id.take(8).ifBlank { System.currentTimeMillis().toString() }
        val pdfFile = File(reportsDir, "MindPulseAI_Report_$safeId.pdf")

        val pageWidth = 595   // A4 points
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        val headerBgPaint = Paint().apply { color = Color.parseColor("#131926") }
        val accentPaint = Paint().apply { color = Color.parseColor("#2DD4BF") }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 10.5f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4C1D95")
            textSize = 12.5f
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        fun drawWrapped(text: String, paint: TextPaint, extraSpace: Float = 8f) {
            if (text.isBlank()) return
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()
            ensureSpace(layout.height + extraSpace)
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + extraSpace
        }

        fun drawSection(heading: String, lines: List<String>) {
            if (lines.isEmpty()) return
            ensureSpace(46f)
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 10f
            drawWrapped(heading, sectionPaint, extraSpace = 4f)
            lines.forEach { drawWrapped("• $it", bodyPaint, extraSpace = 4f) }
            y += 6f
        }

        // Top dark header banner (StaticLayout ensures proper Devanagari conjunct shaping)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 76f, 12f, 12f, headerBgPaint)
        canvas.drawRect(margin, y + 70f, pageWidth - margin, y + 76f, accentPaint)
        val headerTitle = "MindPulse AI — मनोविज्ञान रिपोर्ट"
        val headerLayout = StaticLayout.Builder.obtain(headerTitle, 0, headerTitle.length, titlePaint, contentWidth - 32)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(margin + 16f, y + 14f)
        headerLayout.draw(canvas)
        canvas.restore()
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("hi", "IN"))
            .format(Date(report.timestampMs))
        val subText = "$dateStr  |  ${report.engine.labelHi}  |  ${report.wordCount} शब्द"
        val subLayout = StaticLayout.Builder.obtain(subText, 0, subText.length, subHeaderPaint, contentWidth - 32)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(margin + 16f, y + 46f)
        subLayout.draw(canvas)
        canvas.restore()
        y += 94f

        drawWrapped("संभावित मानसिकता: ${report.mentalityArchetype}", sectionPaint, 4f)
        drawWrapped(report.mentalitySummary, bodyPaint, 6f)
        drawWrapped("अभी क्या सोच रहा है: ${report.currentMindset}", bodyPaint, 10f)

        report.voiceTone?.let { vt ->
            drawSection(
                "आवाज़ व स्वर विश्लेषण (Voice Tone)",
                listOf(
                    "ऊर्जा: ${vt.vocalEnergy} | गति: ${vt.speechPace}",
                    "विराम पैटर्न: ${vt.pausePattern}",
                    "शब्द बनाम स्वर: ${vt.emotionalMatch}",
                    vt.voiceSummary
                )
            )
        }

        drawSection("क्या करना चाहता है (Wants / Intent)", report.wantsToDo)
        drawSection("क्या नहीं करना चाहता / हिचकिचाहट (Avoids)", report.doesNotWantToDo)

        drawSection(
            "बात करने और सोचने का तरीका",
            listOf(
                "टोन: ${report.communication.primaryTone}",
                "स्पष्टवादिता: ${report.communication.directness}% | शालीनता: ${report.communication.politeness}% | दृढ़ता: ${report.communication.certainty}%",
                report.communication.speakingStyleNote,
                "तर्क बनाम भावना: ${report.thinking.logicalVsEmotional}",
                "समय का झुकाव: ${report.thinking.focusOrientation} | जोखिम रवैया: ${report.thinking.riskAppetite}"
            )
        )

        if (report.emotionalSignals.isNotEmpty()) {
            drawSection(
                "भावनात्मक संकेत (Emotional Signals)",
                report.emotionalSignals.map { "${it.labelHi} (${it.labelEn}): ${it.score}%" }
            )
        }

        if (report.speakers.isNotEmpty()) {
            drawSection(
                "वक्ता-वार विश्लेषण (Multi-Speaker)",
                report.speakers.map { sp ->
                    "${sp.speakerLabel} (${sp.speakingSharePct}% समय, ${sp.roleGuess}) — टोन: ${sp.primaryTone}। ${sp.mentalitySummary}"
                }
            )
        }

        drawSection("अनकहे संकेत (Subtext)", report.unspokenCues)
        drawSection("जवाब कैसे दें (Actionable Tips)", report.suggestedResponses)
        drawSection("पूछने लायक स्मार्ट सवाल", report.followUpQuestions)
        drawSection("विश्लेषित बातचीत", listOf(report.transcript))

        drawWrapped(
            "नोट: यह रिपोर्ट कही गई बातों के भाषाई/ध्वनि संकेतों पर आधारित अनुमान है; इसे 100% निश्चित मानसिक दावा न मानें।",
            subHeaderPaint,
            0f
        )

        pdf.finishPage(page)
        FileOutputStream(pdfFile).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "MindPulse AI रिपोर्ट: ${report.mentalityArchetype}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "PDF रिपोर्ट शेयर / सेव करें")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)

        pdfFile
    }
}
