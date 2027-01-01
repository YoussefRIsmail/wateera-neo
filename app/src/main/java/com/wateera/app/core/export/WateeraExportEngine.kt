package com.wateera.app.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class ExportFormat(val ext: String, val mime: String, val labelEn: String, val labelAr: String) {
    PDF("pdf", "application/pdf", "Executive PDF (.pdf)", "تقرير PDF احترافي (.pdf)"),
    MARKDOWN("md", "text/markdown", "Obsidian / Notion (.md)", "ماركداون منظم (.md)"),
    HTML("html", "text/html", "Printable Web Report (.html)", "صفحة ويب للطباعة (.html)"),
    TXT("txt", "text/plain", "Formatted Text (.txt)", "نص منسق (.txt)"),
    CSV("csv", "text/csv", "Excel Spreadsheet (.csv)", "جدول Excel (.csv)"),
    JSON("json", "application/json", "Full Backup (.json)", "نسخة استرجاع (.json)")
}

internal data class ExportItem(
    val category: String,
    val title: String,
    val status: String,
    val priority: String = "",
    val meta: String = "",
    val details: String = "",
    val done: Boolean = false
)

internal data class ParsedBackup(
    val tasks: List<ExportItem> = emptyList(),
    val subtasks: List<ExportItem> = emptyList(),
    val habits: List<ExportItem> = emptyList(),
    val habitLogs: List<ExportItem> = emptyList(),
    val notes: List<ExportItem> = emptyList(),
    val events: List<ExportItem> = emptyList(),
    val projects: List<ExportItem> = emptyList(),
    val goals: List<ExportItem> = emptyList(),
    val routines: List<ExportItem> = emptyList(),
    val resources: List<ExportItem> = emptyList(),
    val finance: List<ExportItem> = emptyList()
)

/**
 * Tailor-made native Android multi-format exporter.
 * Every format renders structured human-ready output suited to its medium
 * (executive multi-page PDF, Obsidian/Notion Markdown with YAML frontmatter,
 * print-friendly RTL/LTR HTML, clean TXT, UTF-8 BOM Excel CSV, pretty JSON).
 */
object WateeraExportEngine {

    private fun safeFileName(raw: String, ext: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-\\u0600-\\u06FF]+"), "_").trim('_').ifBlank { "wateera_export" }.take(40)
        return "${clean}_${System.currentTimeMillis() % 10000}.$ext"
    }

    internal fun parseBackup(jsonContent: String?): ParsedBackup {
        if (jsonContent.isNullOrBlank()) return ParsedBackup()
        return runCatching {
            val root = JSONObject(jsonContent)
            fun arr(key: String) = root.optJSONArray(key) ?: JSONArray()
            val taskTitleById = mutableMapOf<String, String>()
            val habitTitleById = mutableMapOf<String, String>()
            val tasks = buildList {
                val a = arr("tasks")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val id = o.optString("id", "")
                    val title = o.optString("title", "Untitled")
                    if (id.isNotBlank()) taskTitleById[id] = title
                    val done = o.optBoolean("isCompleted", false)
                    val due = o.optLong("dueEpochDay", -1L)
                    val dateStr = if (due > 0) runCatching { LocalDate.ofEpochDay(due).toString() }.getOrDefault("") else ""
                    add(
                        ExportItem(
                            category = "Task",
                            title = title,
                            status = if (done) "Completed" else o.optString("status", "NEXT"),
                            priority = o.optString("priority", "MEDIUM"),
                            meta = listOf(o.optString("lifeArea", ""), dateStr).filter { it.isNotBlank() }.joinToString(" · "),
                            details = o.optString("notes", "").take(240),
                            done = done
                        )
                    )
                }
            }
            val habits = buildList {
                val a = arr("habits")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val id = o.optString("id", "")
                    val title = o.optString("title", "Habit")
                    if (id.isNotBlank()) habitTitleById[id] = title
                    add(
                        ExportItem(
                            category = "Habit",
                            title = title,
                            status = "Active",
                            priority = "${o.optInt("weeklyTargetDays", 5)}d/wk",
                            meta = o.optString("category", ""),
                            details = "Target: ${o.optInt("targetDays", 21)} days"
                        )
                    )
                }
            }
            val notes = buildList {
                val a = arr("notes")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    add(
                        ExportItem(
                            category = "Note",
                            title = o.optString("title", "Note"),
                            status = o.optString("folder", o.optString("lifeArea", "General")),
                            meta = o.optString("backlinksCsv", o.optString("tags", "")),
                            details = o.optString("content", "").replace("\n", " ").take(320)
                        )
                    )
                }
            }
            val events = buildList {
                val a = arr("events")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val day = o.optLong("epochDay", -1L)
                    val dateStr = if (day > 0) runCatching { LocalDate.ofEpochDay(day).toString() }.getOrDefault("") else ""
                    add(
                        ExportItem(
                            category = "Event",
                            title = o.optString("title", "Event"),
                            status = o.optString("timeDisplay", ""),
                            meta = listOf(dateStr, o.optString("location", "")).filter { it.isNotBlank() }.joinToString(" · "),
                            details = o.optString("moduleLabel", "")
                        )
                    )
                }
            }
            val projects = buildList {
                val a = arr("projects")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val pct = o.optInt("manualProgressPercent", 0)
                    add(
                        ExportItem(
                            category = "Project",
                            title = o.optString("name", o.optString("title", "Project")),
                            status = "$pct%",
                            meta = o.optString("lifeArea", ""),
                            details = o.optString("description", "").take(200)
                        )
                    )
                }
            }
            val goals = buildList {
                val a = arr("goals")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    add(
                        ExportItem(
                            category = "Goal",
                            title = o.optString("title", "Goal"),
                            status = "${o.optInt("currentValue", 0)}/${o.optInt("targetValue", 100)} ${o.optString("unitLabel", o.optString("unit", ""))}".trim(),
                            meta = o.optString("lifeArea", "")
                        )
                    )
                }
            }
            val subtasks = buildList {
                val a = arr("subtasks")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val done = o.optBoolean("isCompleted", false)
                    val parentId = o.optString("parentTaskId", o.optString("taskId", ""))
                    add(
                        ExportItem(
                            category = "Subtask",
                            title = o.optString("title", "Subtask"),
                            status = if (done) "Completed" else "Pending",
                            meta = taskTitleById[parentId] ?: parentId,
                            details = o.optString("subtitle", ""),
                            done = done
                        )
                    )
                }
            }
            val habitLogs = buildList {
                val a = arr("habitLogs")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val day = o.optLong("epochDay", -1L)
                    val dateStr = if (day > 0) runCatching { LocalDate.ofEpochDay(day).toString() }.getOrDefault("") else ""
                    val habId = o.optString("habitId", "")
                    val done = if (o.has("isCompleted")) o.optBoolean("isCompleted", true) else true
                    add(
                        ExportItem(
                            category = "HabitLog",
                            title = habitTitleById[habId] ?: habId.ifBlank { "Habit" },
                            status = if (done) "Done" else "Skipped",
                            meta = dateStr,
                            details = o.optString("note", ""),
                            done = done
                        )
                    )
                }
            }
            val routines = buildList {
                val a = arr("routines")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val rawSteps = o.optString("stepsJson", o.optString("stepsCsv", ""))
                    val cleanSteps = rawSteps.replace("|", " · ").replace(",", " · ").take(240)
                    add(
                        ExportItem(
                            category = "Routine",
                            title = o.optString("title", "Routine"),
                            status = o.optString("scheduleHint", o.optString("windowLabel", o.optString("timeOfDay", "Daily"))),
                            meta = o.optString("lifeArea", ""),
                            details = cleanSteps
                        )
                    )
                }
            }
            val resources = buildList {
                val a = arr("resources")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    add(
                        ExportItem(
                            category = "Resource",
                            title = o.optString("title", "Resource"),
                            status = o.optString("status", "TO_READ"),
                            meta = o.optString("type", "ARTICLE"),
                            details = o.optString("url", "")
                        )
                    )
                }
            }
            val finance = buildList {
                val a = arr("finance")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val minor = if (o.has("amountMinorUnits")) o.optLong("amountMinorUnits", 0L) else o.optLong("amountMinor", 0L)
                    val isIncome = if (o.has("isIncome")) o.optBoolean("isIncome", false) else o.optString("type", "EXPENSE").equals("INCOME", ignoreCase = true)
                    val currency = o.optString("currencyCode", o.optString("currency", "EGP"))
                    val sign = if (isIncome) "+" else "-"
                    val amountStr = String.format(java.util.Locale.US, "%s%.2f %s", sign, minor / 100.0, currency)
                    val day = o.optLong("epochDay", -1L)
                    val dateStr = if (day > 0) runCatching { LocalDate.ofEpochDay(day).toString() }.getOrDefault("") else ""
                    add(
                        ExportItem(
                            category = "Finance",
                            title = o.optString("title", "Transaction"),
                            status = if (isIncome) "INCOME" else "EXPENSE",
                            priority = amountStr,
                            meta = listOf(o.optString("category", ""), dateStr).filter { it.isNotBlank() }.joinToString(" · "),
                            details = o.optString("notes", "").take(160)
                        )
                    )
                }
            }
            ParsedBackup(tasks, subtasks, habits, habitLogs, notes, events, projects, goals, routines, resources, finance)
        }.getOrDefault(ParsedBackup())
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
            val parsed = parseBackup(jsonContent)
            val hasStructured = !jsonContent.isNullOrBlank() && (
                parsed.tasks.isNotEmpty() || parsed.subtasks.isNotEmpty() ||
                    parsed.habits.isNotEmpty() || parsed.habitLogs.isNotEmpty() ||
                    parsed.notes.isNotEmpty() || parsed.events.isNotEmpty() ||
                    parsed.projects.isNotEmpty() || parsed.goals.isNotEmpty() ||
                    parsed.routines.isNotEmpty() || parsed.resources.isNotEmpty() ||
                    parsed.finance.isNotEmpty()
                )
            val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

            when (format) {
                ExportFormat.PDF -> writeExecutivePdf(outFile, title, bodyContent, todayStr, parsed, hasStructured)
                ExportFormat.MARKDOWN -> outFile.writeText(buildMarkdown(title, bodyContent, todayStr, parsed, hasStructured), Charsets.UTF_8)
                ExportFormat.TXT -> outFile.writeText(buildPlainText(title, bodyContent, todayStr, parsed, hasStructured), Charsets.UTF_8)
                ExportFormat.HTML -> outFile.writeText(buildHtml(title, bodyContent, todayStr, parsed, hasStructured), Charsets.UTF_8)
                ExportFormat.CSV -> {
                    val data = if (hasStructured) buildCsv(parsed) else (csvContent ?: buildFallbackCsv(title, bodyContent))
                    FileOutputStream(outFile).use { fos ->
                        fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        fos.write(data.toByteArray(Charsets.UTF_8))
                    }
                }
                ExportFormat.JSON -> {
                    val payload = if (!jsonContent.isNullOrBlank()) {
                        runCatching { JSONObject(jsonContent).toString(2) }.getOrDefault(jsonContent)
                    } else {
                        JSONObject().put("title", title).put("date", todayStr).put("content", bodyContent).toString(2)
                    }
                    outFile.writeText(payload, Charsets.UTF_8)
                }
            }
            outFile
        }
    }

    private fun buildMarkdown(title: String, body: String, dateStr: String, p: ParsedBackup, structured: Boolean): String = buildString {
        appendLine("---")
        appendLine("title: \"${title.replace("\"", "'")}\"")
        appendLine("app: Wateera (وَتيرة)")
        appendLine("exported: $dateStr")
        if (structured) {
            appendLine("tasks: ${p.tasks.size}")
            appendLine("habits: ${p.habits.size}")
            appendLine("notes: ${p.notes.size}")
            appendLine("events: ${p.events.size}")
        }
        appendLine("tags: [wateera, export, life-os]")
        appendLine("---")
        appendLine()
        appendLine("# $title")
        appendLine()
        if (!structured) {
            appendLine(body)
        } else {
            appendLine("| Metric | Count |")
            appendLine("| :--- | :---: |")
            appendLine("| Tasks | ${p.tasks.size} |")
            appendLine("| Habits | ${p.habits.size} |")
            appendLine("| Notes | ${p.notes.size} |")
            appendLine("| Events | ${p.events.size} |")
            appendLine("| Projects | ${p.projects.size} |")
            appendLine("| Goals | ${p.goals.size} |")
            if (p.tasks.isNotEmpty()) {
                appendLine("\n## Tasks")
                p.tasks.forEach { t ->
                    val box = if (t.done) "x" else " "
                    val meta = listOf(t.priority, t.meta).filter { it.isNotBlank() }.joinToString(" · ")
                    appendLine("- [$box] **${t.title}**" + if (meta.isNotBlank()) " _($meta)_" else "")
                    if (t.details.isNotBlank()) appendLine("  > ${t.details.replace("\n", " ")}")
                }
            }
            if (p.habits.isNotEmpty()) {
                appendLine("\n## Habits")
                p.habits.forEach { h -> appendLine("- **${h.title}** — `${h.priority}` · ${h.meta}") }
            }
            if (p.events.isNotEmpty()) {
                appendLine("\n## Calendar Events")
                p.events.forEach { e -> appendLine("- **${e.title}** — ${e.status} (${e.meta})") }
            }
            if (p.notes.isNotEmpty()) {
                appendLine("\n## Notes")
                p.notes.forEach { n ->
                    appendLine("\n### ${n.title}")
                    if (n.status.isNotBlank()) appendLine("*Folder: ${n.status}*")
                    if (n.details.isNotBlank()) appendLine("\n${n.details}")
                }
            }
            if (p.projects.isNotEmpty()) {
                appendLine("\n## Projects")
                p.projects.forEach { pr -> appendLine("- **${pr.title}** (`${pr.status}`) ${pr.details}") }
            }
            if (p.goals.isNotEmpty()) {
                appendLine("\n## Goals")
                p.goals.forEach { g -> appendLine("- **${g.title}** — `${g.status}`") }
            }
            if (p.subtasks.isNotEmpty()) {
                appendLine("\n## Subtasks")
                p.subtasks.forEach { s ->
                    val box = if (s.done) "x" else " "
                    appendLine("- [$box] ${s.title}")
                }
            }
            if (p.habitLogs.isNotEmpty()) {
                appendLine("\n## Habit Logs")
                appendLine("- Total logged check-ins: ${p.habitLogs.size}")
            }
            if (p.routines.isNotEmpty()) {
                appendLine("\n## Routines")
                p.routines.forEach { r -> appendLine("- **${r.title}** (${r.status}) ${r.details}") }
            }
            if (p.resources.isNotEmpty()) {
                appendLine("\n## Resources")
                p.resources.forEach { r -> appendLine("- **${r.title}** — `${r.status}` ${r.details}") }
            }
            if (p.finance.isNotEmpty()) {
                appendLine("\n## Finance")
                p.finance.forEach { f -> appendLine("- **${f.title}** — `${f.status}` ${f.priority} (${f.meta})") }
            }
        }
        appendLine("\n---\n*Generated locally by Wateera (وَتيرة) · $dateStr*")
    }

    private fun buildPlainText(title: String, body: String, dateStr: String, p: ParsedBackup, structured: Boolean): String = buildString {
        val bar = "═".repeat(44)
        val sep = "─".repeat(44)
        appendLine(bar)
        appendLine("  $title")
        appendLine("  Wateera (وَتيرة) · Exported: $dateStr")
        appendLine(bar)
        appendLine()
        if (!structured) {
            appendLine(body)
        } else {
            appendLine("SUMMARY: Tasks=${p.tasks.size} | Habits=${p.habits.size} | Notes=${p.notes.size} | Events=${p.events.size}")
            if (p.tasks.isNotEmpty()) {
                appendLine("\nTASKS\n$sep")
                p.tasks.forEach { t -> appendLine("[${if (t.done) "✓" else " "}] ${t.title}  (${t.priority} · ${t.meta})") }
            }
            if (p.subtasks.isNotEmpty()) {
                appendLine("\nSUBTASKS\n$sep")
                p.subtasks.forEach { s -> appendLine("[${if (s.done) "✓" else " "}] ${s.title}  (${s.meta})") }
            }
            if (p.habits.isNotEmpty()) {
                appendLine("\nHABITS\n$sep")
                p.habits.forEach { h -> appendLine("• ${h.title} — ${h.priority} (${h.meta})") }
            }
            if (p.habitLogs.isNotEmpty()) {
                appendLine("\nHABIT LOGS\n$sep")
                p.habitLogs.forEach { l -> appendLine("• ${l.title} — ${l.meta} ${l.details}".trim()) }
            }
            if (p.events.isNotEmpty()) {
                appendLine("\nCALENDAR EVENTS\n$sep")
                p.events.forEach { e -> appendLine("• ${e.title} — ${e.status} · ${e.meta}") }
            }
            if (p.projects.isNotEmpty()) {
                appendLine("\nPROJECTS\n$sep")
                p.projects.forEach { pr -> appendLine("• ${pr.title} [${pr.status}] (${pr.meta}) ${pr.details}".trim()) }
            }
            if (p.goals.isNotEmpty()) {
                appendLine("\nGOALS\n$sep")
                p.goals.forEach { g -> appendLine("• ${g.title} — ${g.status}") }
            }
            if (p.routines.isNotEmpty()) {
                appendLine("\nROUTINES\n$sep")
                p.routines.forEach { r -> appendLine("• ${r.title} (${r.status}): ${r.details}") }
            }
            if (p.notes.isNotEmpty()) {
                appendLine("\nNOTES\n$sep")
                p.notes.forEach { n ->
                    appendLine("▸ ${n.title} [${n.status}]")
                    if (n.details.isNotBlank()) appendLine("  ${n.details}")
                }
            }
            if (p.resources.isNotEmpty()) {
                appendLine("\nRESOURCES\n$sep")
                p.resources.forEach { res -> appendLine("• ${res.title} [${res.status} · ${res.meta}] ${res.details}".trim()) }
            }
            if (p.finance.isNotEmpty()) {
                appendLine("\nFINANCE\n$sep")
                p.finance.forEach { f -> appendLine("• ${f.title} — ${f.priority} [${f.status}] (${f.meta})") }
            }
        }
        appendLine("\n$bar\nEnd of Report — Wateera Personal Life OS")
    }

    private fun buildHtml(title: String, body: String, dateStr: String, p: ParsedBackup, structured: Boolean): String = buildString {
        appendLine("<!DOCTYPE html><html dir=\"auto\" lang=\"ar\"><head><meta charset=\"UTF-8\"/>")
        appendLine("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"/>")
        appendLine("<title>${escapeHtml(title)} — Wateera</title>")
        appendLine("<style>")
        appendLine("body{font-family:system-ui,-apple-system,'Segoe UI',sans-serif;background:#F7F8FC;color:#1A152E;margin:0;padding:24px;line-height:1.65;}")
        appendLine(".wrap{max-width:860px;margin:0 auto;}")
        appendLine(".hero{background:linear-gradient(135deg,#633DF0,#7C5CFA);color:#fff;border-radius:22px;padding:28px 32px;margin-bottom:20px;}")
        appendLine(".hero h1{margin:6px 0 4px;font-size:26px;}.hero p{margin:0;opacity:.88;font-size:13px;}")
        appendLine(".kpis{display:grid;grid-template-columns:repeat(auto-fit,minmax(120px,1fr));gap:12px;margin-bottom:22px;}")
        appendLine(".kpi{background:#fff;border:1px solid #E5E3F1;border-radius:16px;padding:14px 16px;text-align:center;}")
        appendLine(".kpi .n{font-size:24px;font-weight:800;color:#633DF0;}.kpi .l{font-size:12px;color:#64617A;}")
        appendLine(".sec{background:#fff;border:1px solid #E5E3F1;border-radius:18px;padding:18px 22px;margin-bottom:16px;}")
        appendLine(".sec h2{margin:0 0 12px;font-size:16px;color:#1A152E;border-inline-start:4px solid #633DF0;padding-inline-start:10px;}")
        appendLine("table{width:100%;border-collapse:collapse;font-size:13px;}th,td{text-align:start;padding:9px 10px;border-bottom:1px solid #F0EEF8;}")
        appendLine("th{color:#64617A;font-size:11px;text-transform:uppercase;background:#F7F8FC;}")
        appendLine(".badge{display:inline-block;padding:2px 9px;border-radius:99px;font-size:11px;font-weight:700;background:#F1ECFF;color:#3B2885;}")
        appendLine(".foot{text-align:center;color:#64617A;font-size:12px;margin-top:24px;}")
        appendLine("@media print{body{background:#fff;padding:0;}.sec,.kpi{box-shadow:none;break-inside:avoid;}}")
        appendLine("</style></head><body><div class=\"wrap\">")
        appendLine("<div class=\"hero\"><span class=\"badge\" style=\"background:#FBBF24;color:#1A152E;\">Wateera · وَتيرة</span>")
        appendLine("<h1>${escapeHtml(title)}</h1><p>Exported on $dateStr · Offline Personal Life OS</p></div>")
        if (!structured) {
            appendLine("<div class=\"sec\">${escapeHtml(body).replace("\n", "<br/>")}</div>")
        } else {
            appendLine("<div class=\"kpis\">")
            listOf(
                "Tasks" to p.tasks.size,
                "Habits" to p.habits.size,
                "Events" to p.events.size,
                "Projects" to p.projects.size,
                "Notes" to p.notes.size,
                "Finance" to p.finance.size
            ).forEach { (l, c) ->
                appendLine("<div class=\"kpi\"><div class=\"n\">$c</div><div class=\"l\">$l</div></div>")
            }
            appendLine("</div>")
            if (p.tasks.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Tasks</h2><table><tr><th>Status</th><th>Title</th><th>Priority</th><th>Details</th></tr>")
                p.tasks.forEach { t ->
                    appendLine("<tr><td><span class=\"badge\">${escapeHtml(t.status)}</span></td><td>${escapeHtml(t.title)}</td><td>${escapeHtml(t.priority)}</td><td>${escapeHtml(t.meta)}</td></tr>")
                }
                appendLine("</table></div>")
            }
            if (p.subtasks.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Subtasks</h2><table><tr><th>Status</th><th>Subtask</th><th>Parent Task</th></tr>")
                p.subtasks.forEach { s -> appendLine("<tr><td><span class=\"badge\">${escapeHtml(s.status)}</span></td><td>${escapeHtml(s.title)}</td><td>${escapeHtml(s.meta)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.habits.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Habits</h2><table><tr><th>Habit</th><th>Goal</th><th>Area</th></tr>")
                p.habits.forEach { h -> appendLine("<tr><td>${escapeHtml(h.title)}</td><td>${escapeHtml(h.priority)}</td><td>${escapeHtml(h.meta)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.habitLogs.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Habit Logs</h2><table><tr><th>Habit</th><th>Date</th><th>Note</th></tr>")
                p.habitLogs.forEach { l -> appendLine("<tr><td>${escapeHtml(l.title)}</td><td>${escapeHtml(l.meta)}</td><td>${escapeHtml(l.details)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.events.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Calendar Events</h2><table><tr><th>Event</th><th>Time</th><th>Date / Location</th></tr>")
                p.events.forEach { e -> appendLine("<tr><td>${escapeHtml(e.title)}</td><td>${escapeHtml(e.status)}</td><td>${escapeHtml(e.meta)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.projects.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Projects</h2><table><tr><th>Project</th><th>Progress</th><th>Area</th><th>Description</th></tr>")
                p.projects.forEach { pr -> appendLine("<tr><td>${escapeHtml(pr.title)}</td><td><span class=\"badge\">${escapeHtml(pr.status)}</span></td><td>${escapeHtml(pr.meta)}</td><td>${escapeHtml(pr.details)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.goals.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Goals</h2><table><tr><th>Goal</th><th>Progress</th><th>Area</th></tr>")
                p.goals.forEach { g -> appendLine("<tr><td>${escapeHtml(g.title)}</td><td><span class=\"badge\">${escapeHtml(g.status)}</span></td><td>${escapeHtml(g.meta)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.routines.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Routines</h2><table><tr><th>Routine</th><th>Schedule</th><th>Steps</th></tr>")
                p.routines.forEach { r -> appendLine("<tr><td>${escapeHtml(r.title)}</td><td>${escapeHtml(r.status)}</td><td>${escapeHtml(r.details)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.notes.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Notes</h2>")
                p.notes.forEach { n ->
                    appendLine("<div style=\"padding:10px 0;border-bottom:1px solid #F0EEF8;\"><strong>${escapeHtml(n.title)}</strong> <span class=\"badge\">${escapeHtml(n.status)}</span><p style=\"margin:6px 0 0;color:#64617A;font-size:13px;\">${escapeHtml(n.details)}</p></div>")
                }
                appendLine("</div>")
            }
            if (p.resources.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Resources</h2><table><tr><th>Title</th><th>Status</th><th>Type</th><th>URL</th></tr>")
                p.resources.forEach { res -> appendLine("<tr><td>${escapeHtml(res.title)}</td><td><span class=\"badge\">${escapeHtml(res.status)}</span></td><td>${escapeHtml(res.meta)}</td><td>${escapeHtml(res.details)}</td></tr>") }
                appendLine("</table></div>")
            }
            if (p.finance.isNotEmpty()) {
                appendLine("<div class=\"sec\"><h2>Finance</h2><table><tr><th>Title</th><th>Type</th><th>Amount</th><th>Category / Date</th></tr>")
                p.finance.forEach { f -> appendLine("<tr><td>${escapeHtml(f.title)}</td><td><span class=\"badge\">${escapeHtml(f.status)}</span></td><td><strong>${escapeHtml(f.priority)}</strong></td><td>${escapeHtml(f.meta)}</td></tr>") }
                appendLine("</table></div>")
            }
        }
        appendLine("<div class=\"foot\">Proprietary © 2026 Eng. Youssef Reda · Wateera (وَتيرة)</div></div></body></html>")
    }

    private fun csvCell(s: String): String = "\"${s.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ")}\""

    private fun buildCsv(p: ParsedBackup): String = buildString {
        appendLine("Category,Title,Status,Priority,Meta,Details")
        (p.tasks + p.subtasks + p.habits + p.habitLogs + p.events + p.notes + p.projects + p.goals + p.routines + p.resources + p.finance).forEach { i ->
            appendLine(listOf(i.category, i.title, i.status, i.priority, i.meta, i.details).joinToString(",") { csvCell(it) })
        }
    }

    private fun buildFallbackCsv(title: String, body: String): String = buildString {
        appendLine("Title,Content")
        appendLine("${csvCell(title)},${csvCell(body)}")
    }

    fun shareExportedFile(context: Context, file: File, format: ExportFormat, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, chooserTitle)) }
            .onFailure { android.widget.Toast.makeText(context, it.localizedMessage ?: "No app available to share", android.widget.Toast.LENGTH_SHORT).show() }
    }

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun writeExecutivePdf(outFile: File, title: String, body: String, dateStr: String, p: ParsedBackup, structured: Boolean) {
        val doc = PdfDocument()
        val pw = 595
        val ph = 842
        val m = 40f
        val cw = (pw - m * 2).toInt()

        val bgPaint = Paint().apply { color = Color.parseColor("#F7F8FC") }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E3F1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#633DF0") }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") }
        val lavPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1ECFF") }
        val amberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF5E4") }
        val mintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E9FBF3") }

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 18f; isFakeBoldText = true }
        val subTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EDE9FE"); textSize = 10.5f }
        val kpiNumTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A152E"); textSize = 17f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        val kpiLblTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64617A"); textSize = 9.5f; textAlign = Paint.Align.CENTER }
        val secTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B2885"); textSize = 13f; isFakeBoldText = true }
        val bodyTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A152E"); textSize = 10.8f }
        val footTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64617A"); textSize = 9f }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageNum).create())
        var c: Canvas = page.canvas
        c.drawRect(0f, 0f, pw.toFloat(), ph.toFloat(), bgPaint)

        // Hero Banner
        c.drawRoundRect(RectF(m, m, pw - m, m + 78f), 16f, 16f, heroPaint)
        c.drawRoundRect(RectF(m + 18f, m + 16f, m + 104f, m + 32f), 8f, 8f, accentPaint)
        val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A152E"); textSize = 8.5f; isFakeBoldText = true }
        c.drawText("WATEERA · وتيرة", m + 25f, m + 27f, badgeTp)
        c.drawText(title.take(44), m + 18f, m + 52f, titleTp)
        c.drawText("Executive Life OS Report  ·  $dateStr", m + 18f, m + 68f, subTp)

        var y = m + 94f

        if (structured) {
            val kpiW = (cw - 20f) / 3f
            val kpis = listOf(
                Triple("${p.tasks.size}", "Tasks / المهام", lavPaint),
                Triple("${p.habits.size}", "Habits / العادات", amberPaint),
                Triple("${p.notes.size}", "Notes / الملاحظات", mintPaint)
            )
            kpis.forEachIndexed { idx, (num, lbl, fill) ->
                val x = m + idx * (kpiW + 10f)
                c.drawRoundRect(RectF(x, y, x + kpiW, y + 50f), 12f, 12f, fill)
                c.drawText(num, x + kpiW / 2f, y + 25f, kpiNumTp)
                c.drawText(lbl, x + kpiW / 2f, y + 40f, kpiLblTp)
            }
            y += 66f
        }

        fun nextPage() {
            c.drawText("Wateera (وَتيرة) · Page $pageNum · $dateStr", m, ph - 20f, footTp)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageNum).create())
            c = page.canvas
            c.drawRect(0f, 0f, pw.toFloat(), ph.toFloat(), bgPaint)
            y = m
        }

        fun drawTextBlock(text: String, paint: TextPaint, padX: Float = 12f, cardBg: Boolean = false) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, (cw - padX * 2).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3f, 1.15f)
                .build()
            val needed = layout.height + 16f
            if (y + needed > ph - 48f) nextPage()
            if (cardBg) {
                c.drawRoundRect(RectF(m, y, pw - m, y + layout.height + 12f), 10f, 10f, cardPaint)
                c.drawRoundRect(RectF(m, y, pw - m, y + layout.height + 12f), 10f, 10f, borderPaint)
            }
            c.save()
            c.translate(m + padX, y + 6f)
            layout.draw(c)
            c.restore()
            y += needed
        }

        fun drawSection(header: String, items: List<ExportItem>) {
            if (items.isEmpty()) return
            if (y + 52f > ph - 48f) nextPage()
            c.drawRoundRect(RectF(m, y + 2f, m + 4f, y + 18f), 2f, 2f, heroPaint)
            c.drawText(header, m + 12f, y + 15f, secTp)
            y += 24f
            items.forEach { item ->
                val line = buildString {
                    val mark = if (item.done) "✓ " else "• "
                    append("$mark${item.title}")
                    val meta = listOf(item.status, item.priority, item.meta).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotBlank()) append("\n$meta")
                    if (item.details.isNotBlank()) append("\n${item.details.take(180)}")
                }
                drawTextBlock(line, bodyTp, padX = 12f, cardBg = true)
            }
            y += 6f
        }

        if (!structured) {
            drawTextBlock(body, bodyTp, padX = 14f, cardBg = true)
        } else {
            drawSection("Tasks · المهام", p.tasks)
            drawSection("Subtasks · المهام الفرعية", p.subtasks)
            drawSection("Habits · العادات", p.habits)
            drawSection("Habit Logs · سجل العادات", p.habitLogs)
            drawSection("Calendar Events · المواعيد", p.events)
            drawSection("Projects · المشاريع", p.projects)
            drawSection("Goals · الأهداف", p.goals)
            drawSection("Routines · الروتين", p.routines)
            drawSection("Notes · الملاحظات", p.notes)
            drawSection("Resources · المصادر", p.resources)
            drawSection("Finance · المالية", p.finance)
        }

        c.drawText("Wateera (وَتيرة) · Page $pageNum · Proprietary © 2026 Eng. Youssef Reda", m, ph - 20f, footTp)
        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
    }
}
