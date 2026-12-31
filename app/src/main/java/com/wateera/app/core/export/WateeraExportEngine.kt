package com.wateera.app.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class ExportFormat(val ext: String, val mime: String, val labelEn: String, val labelAr: String) {
    PDF("pdf", "application/pdf", "PDF Document (.pdf)", "ملف PDF (.pdf)"),
    MARKDOWN("md", "text/markdown", "Markdown (.md)", "ماركداون (.md)"),
    HTML("html", "text/html", "Styled Web Page (.html)", "صفحة ويب منسّقة (.html)"),
    TXT("txt", "text/plain", "Plain Text (.txt)", "نص عادي (.txt)"),
    CSV("csv", "text/csv", "Spreadsheet (.csv)", "جدول بيانات (.csv)"),
    JSON("json", "application/json", "Structured Backup (.json)", "نسخة بيانات (.json)")
}

/**
 * Zero-dependency native Android multi-format exporter (PDF via PdfDocument, MD, HTML, TXT, CSV, JSON)
 * sharing cleanly via FileProvider.
 */
object WateeraExportEngine {

    private fun safeFileName(raw: String, ext: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-\\u0600-\\u06FF]+"), "_").trim('_').ifBlank { "wateera_export" }.take(40)
        return "${clean}_${System.currentTimeMillis() % 10000}.$ext"
    }

    suspend fun exportToFile(
        context: Context,
        baseName: String,
        title: String,
        bodyContent: String,
        format: ExportFormat,
        csvContent: String? = null,
        jsonContent: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, safeFileName(baseName, format.ext))
            when (format) {
                ExportFormat.PDF -> writePdf(outFile, title, bodyContent)
                ExportFormat.MARKDOWN -> {
                    val md = "# $title\n\n$bodyContent\n\n---\n*Exported from Wateera (وتيرة)*\n"
                    outFile.writeText(md, Charsets.UTF_8)
                }
                ExportFormat.TXT -> {
                    val divider = "=".repeat(32)
                    val txt = "$title\n$divider\n\n$bodyContent\n\n— Wateera (وتيرة)\n"
                    outFile.writeText(txt, Charsets.UTF_8)
                }
                ExportFormat.HTML -> {
                    val escapedTitle = escapeHtml(title)
                    val escapedBody = escapeHtml(bodyContent).replace("\n", "<br/>")
                    val html = buildString {
                        appendLine("<!DOCTYPE html>")
                        appendLine("<html dir=\"auto\" lang=\"ar\">")
                        appendLine("<head>")
                        appendLine("<meta charset=\"UTF-8\"/>")
                        appendLine("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"/>")
                        appendLine("<title>$escapedTitle — Wateera</title>")
                        appendLine("<style>")
                        appendLine("body{font-family:system-ui,-apple-system,sans-serif;background:#F4F7F6;color:#182422;margin:0;padding:24px;}")
                        appendLine(".sheet{max-width:720px;margin:0 auto;background:#FFFDF7;border:2px solid #182422;border-radius:18px;box-shadow:0 4px 0 #182422;padding:28px;line-height:1.8;}")
                        appendLine(".badge{display:inline-block;background:#0D7A6E;color:#fff;padding:4px 12px;border-radius:99px;font-size:12px;font-weight:700;margin-bottom:12px;}")
                        appendLine("h1{margin:0 0 16px;color:#0D7A6E;font-size:24px;}")
                        appendLine(".body{font-size:15px;}")
                        appendLine(".foot{margin-top:24px;padding-top:12px;border-top:1px dashed #B8C9C4;font-size:12px;color:#526662;}")
                        appendLine("</style>")
                        appendLine("</head>")
                        appendLine("<body>")
                        appendLine("<div class=\"sheet\">")
                        appendLine("<div class=\"badge\">Wateera · وتيرة</div>")
                        appendLine("<h1>$escapedTitle</h1>")
                        appendLine("<div class=\"body\">$escapedBody</div>")
                        appendLine("<div class=\"foot\">Exported locally from Wateera Personal Life OS</div>")
                        appendLine("</div></body></html>")
                    }
                    outFile.writeText(html, Charsets.UTF_8)
                }
                ExportFormat.CSV -> {
                    val data = csvContent ?: buildString {
                        appendLine("Title,Content")
                        val safeT = title.replace("\"", "\"\"")
                        val safeB = bodyContent.replace("\"", "\"\"").replace("\n", " ")
                        appendLine("\"$safeT\",\"$safeB\"")
                    }
                    FileOutputStream(outFile).use { fos ->
                        fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        fos.write(data.toByteArray(Charsets.UTF_8))
                    }
                }
                ExportFormat.JSON -> {
                    val payload = jsonContent ?: JSONObject()
                        .put("title", title)
                        .put("content", bodyContent)
                        .toString(2)
                    outFile.writeText(payload, Charsets.UTF_8)
                }
            }
            outFile
        }
    }

    fun shareExportedFile(context: Context, file: File, format: ExportFormat, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun writePdf(outFile: File, title: String, body: String) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 44
        val contentWidth = pageWidth - margin * 2

        val headerBg = Paint().apply { color = Color.parseColor("#0D7A6E") }
        val paperBg = Paint().apply { color = Color.parseColor("#FFFDF7") }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#182422")
            textSize = 12.5f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#526662")
            textSize = 9.5f
        }

        val fullLayout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.18f)
            .build()

        var lineIdx = 0
        var pageNum = 1
        while (lineIdx < fullLayout.lineCount || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), paperBg)

            var yCursor = margin.toFloat()
            if (pageNum == 1) {
                canvas.drawRoundRect(margin.toFloat(), yCursor, (pageWidth - margin).toFloat(), yCursor + 54f, 12f, 12f, headerBg)
                canvas.drawText(title.take(48), margin + 16f, yCursor + 34f, titlePaint)
                yCursor += 74f
            }

            val bottomLimit = pageHeight - margin - 26f
            while (lineIdx < fullLayout.lineCount) {
                val lineHeight = (fullLayout.getLineBottom(lineIdx) - fullLayout.getLineTop(lineIdx)).toFloat()
                if (yCursor + lineHeight > bottomLimit) break
                val start = fullLayout.getLineStart(lineIdx)
                val end = fullLayout.getLineEnd(lineIdx)
                val lineText = body.substring(start, end).trimEnd('\n')
                canvas.drawText(lineText, margin.toFloat(), yCursor + lineHeight - 4f, bodyPaint)
                yCursor += lineHeight
                lineIdx++
            }

            canvas.drawText("Wateera (وتيرة) · Page $pageNum", margin.toFloat(), (pageHeight - 22).toFloat(), footerPaint)
            doc.finishPage(page)
            pageNum++
            if (lineIdx >= fullLayout.lineCount) break
        }

        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
    }
}
