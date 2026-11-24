package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.CoverLetterDraft
import com.example.data.model.ExportCustomizationOptions
import com.example.data.model.OptimizedBulletPoint
import com.example.data.model.OptimizedResumeTemplate
import com.example.data.model.ParsedResumeData
import com.example.data.model.PdfTemplateStyle
import com.example.data.model.ProjectExperienceItem
import com.example.data.model.ResumeAnalysisResult
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "PdfExportHelper"

object PdfExportHelper {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val BOTTOM_SAFE_Y = 790f

    private class PaginatedPdfWriter(
        private val pdfDocument: PdfDocument,
        private val footerLabel: String,
        private val headerBannerColor: Int = Color.rgb(30, 58, 138),
        private val accentBarHeight: Float = 14f,
        private val baseTypeface: Typeface = Typeface.DEFAULT
    ) {
        var pageNumber = 1
            private set
        var page: PdfDocument.Page = startNewPage(pageNumber)
            private set
        var canvas: Canvas = page.canvas
            private set
        var currentY = 48f

        val contentWidth = PAGE_WIDTH - (MARGIN_X * 2)

        private val mutedTextColor = Color.rgb(100, 116, 139)

        private fun startNewPage(num: Int): PdfDocument.Page {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, num).create()
            val newPage = pdfDocument.startPage(pageInfo)
            val headerPaint = Paint().apply {
                color = headerBannerColor
                style = Paint.Style.FILL
            }
            newPage.canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), accentBarHeight, headerPaint)
            return newPage
        }

        fun ensureSpace(neededHeight: Float) {
            if (currentY + neededHeight > BOTTOM_SAFE_Y) {
                drawFooter()
                pdfDocument.finishPage(page)
                pageNumber++
                page = startNewPage(pageNumber)
                canvas = page.canvas
                currentY = 44f
            }
        }

        fun drawFooter() {
            val footerPaint = Paint().apply {
                color = mutedTextColor
                textSize = 8f
                typeface = baseTypeface
                isAntiAlias = true
            }
            canvas.drawText(footerLabel, MARGIN_X, PAGE_HEIGHT - 24f, footerPaint)
            canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN_X - 36f, PAGE_HEIGHT - 24f, footerPaint)
        }

        fun finish() {
            drawFooter()
            pdfDocument.finishPage(page)
        }

        fun drawSectionHeader(title: String, color: Int = headerBannerColor) {
            ensureSpace(32f)
            val paint = Paint().apply {
                this.color = color
                textSize = 11f
                typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText(title, MARGIN_X, currentY, paint)
            val linePaint = Paint().apply {
                this.color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            canvas.drawLine(MARGIN_X, currentY + 4f, MARGIN_X + contentWidth, currentY + 4f, linePaint)
            currentY += 18f
        }

        fun drawWrappedText(
            text: String,
            x: Float = MARGIN_X,
            maxWidth: Float = contentWidth,
            paint: Paint,
            lineHeight: Float = 13f
        ) {
            if (text.isBlank()) return
            val paragraphs = text.split("\n")
            for (para in paragraphs) {
                val words = para.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) {
                    currentY += lineHeight * 0.5f
                    continue
                }
                var currentLine = StringBuilder()
                for (word in words) {
                    val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (paint.measureText(testLine) <= maxWidth) {
                        currentLine.append(if (currentLine.isEmpty()) word else " $word")
                    } else {
                        ensureSpace(lineHeight + 4f)
                        canvas.drawText(currentLine.toString(), x, currentY, paint)
                        currentY += lineHeight
                        currentLine = StringBuilder(word)
                    }
                }
                if (currentLine.isNotEmpty()) {
                    ensureSpace(lineHeight + 4f)
                    canvas.drawText(currentLine.toString(), x, currentY, paint)
                    currentY += lineHeight
                }
            }
        }
    }

    /**
     * Generates a formatted, multi-page PDF document from the optimized resume template
     * honoring user template style (Modern, Creative, Professional) and section toggles.
     * Page dimensions: Standard A4 (595 x 842 pt).
     */
    fun exportOptimizedResumeToPdf(
        context: Context,
        candidateName: String,
        targetRole: String,
        template: OptimizedResumeTemplate,
        options: ExportCustomizationOptions = ExportCustomizationOptions(),
        projects: List<ProjectExperienceItem> = emptyList(),
        contactLine: String = "",
        customFileName: String? = null
    ): File? {
        val pdfDocument = PdfDocument()
        try {
            val primaryColor = when (options.templateStyle) {
                PdfTemplateStyle.MODERN -> Color.rgb(30, 58, 138)
                PdfTemplateStyle.CREATIVE -> Color.rgb(109, 40, 217)
                PdfTemplateStyle.PROFESSIONAL -> Color.rgb(15, 23, 42)
            }
            val secondaryColor = when (options.templateStyle) {
                PdfTemplateStyle.MODERN -> Color.rgb(2, 132, 199)
                PdfTemplateStyle.CREATIVE -> Color.rgb(5, 150, 105)
                PdfTemplateStyle.PROFESSIONAL -> Color.rgb(51, 65, 85)
            }
            val baseTypeface = when (options.templateStyle) {
                PdfTemplateStyle.PROFESSIONAL -> Typeface.SERIF
                else -> Typeface.SANS_SERIF
            }
            val bannerHeight = when (options.templateStyle) {
                PdfTemplateStyle.CREATIVE -> 22f
                PdfTemplateStyle.MODERN -> 14f
                PdfTemplateStyle.PROFESSIONAL -> 8f
            }

            val writer = PaginatedPdfWriter(
                pdfDocument = pdfDocument,
                footerLabel = "Optimized Resume • ${options.templateStyle.label} Template",
                headerBannerColor = primaryColor,
                accentBarHeight = bannerHeight,
                baseTypeface = baseTypeface
            )

            val textColor = Color.rgb(30, 41, 59)
            val mutedTextColor = Color.rgb(100, 116, 139)

            val namePaint = Paint().apply {
                color = primaryColor
                textSize = 21f
                typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                isAntiAlias = true
            }
            writer.canvas.drawText(candidateName.ifBlank { "Candidate" }.uppercase(), MARGIN_X, writer.currentY, namePaint)
            writer.currentY += 18f

            val headlinePaint = Paint().apply {
                color = secondaryColor
                textSize = 11.5f
                typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                isAntiAlias = true
            }
            val displayHeadline = template.optimizedHeadline.ifBlank { "$targetRole Specialist" }
            writer.drawWrappedText(displayHeadline, MARGIN_X, writer.contentWidth, headlinePaint, 15f)
            writer.currentY += 2f

            val contactPaint = Paint().apply {
                color = mutedTextColor
                textSize = 9f
                typeface = baseTypeface
                isAntiAlias = true
            }
            val headerMetadataLine = contactLine.trim().ifBlank {
                "Target Role: ${targetRole.ifBlank { displayHeadline }}  •  ${options.templateStyle.label} ATS Format"
            }
            writer.drawWrappedText(headerMetadataLine, MARGIN_X, writer.contentWidth, contactPaint, 12f)
            writer.currentY += 4f

            val dividerPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }
            writer.canvas.drawLine(MARGIN_X, writer.currentY, MARGIN_X + writer.contentWidth, writer.currentY, dividerPaint)
            writer.currentY += 18f

            val bodyPaint = Paint().apply {
                color = textColor
                textSize = 9.5f
                typeface = baseTypeface
                isAntiAlias = true
            }

            // Executive Summary
            if (options.includeSummary && template.summaryStatement.isNotBlank()) {
                writer.drawSectionHeader("EXECUTIVE SUMMARY", primaryColor)
                writer.drawWrappedText(template.summaryStatement, MARGIN_X, writer.contentWidth, bodyPaint, 13f)
                writer.currentY += 12f
            }

            // Core Competencies
            if (options.includeCompetencies && template.coreCompetencies.isNotEmpty()) {
                writer.drawSectionHeader("CORE COMPETENCIES & KEYWORDS", primaryColor)
                val competenciesText = template.coreCompetencies.joinToString("  •  ")
                writer.drawWrappedText(competenciesText, MARGIN_X, writer.contentWidth, bodyPaint, 13f)
                writer.currentY += 12f
            }

            val rolePaint = Paint().apply {
                color = primaryColor
                textSize = 10f
                typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                isAntiAlias = true
            }
            val datePaint = Paint().apply {
                color = mutedTextColor
                textSize = 9f
                typeface = baseTypeface
                isAntiAlias = true
            }
            val bulletSymbolPaint = Paint().apply {
                color = secondaryColor
                textSize = 10f
                typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                isAntiAlias = true
            }

            // Experience
            if (options.includeExperience && template.experienceHistory.isNotEmpty()) {
                writer.drawSectionHeader("OPTIMIZED PROFESSIONAL EXPERIENCE", primaryColor)
                template.experienceHistory.forEach { exp ->
                    writer.ensureSpace(34f)
                    val titleText = "${exp.roleTitle} — ${exp.companyOrProject}"
                    writer.drawWrappedText(titleText, MARGIN_X, writer.contentWidth - 110f, rolePaint, 13f)
                    writer.canvas.drawText(exp.period, PAGE_WIDTH - MARGIN_X - datePaint.measureText(exp.period), writer.currentY - 13f, datePaint)
                    writer.currentY += 2f

                    exp.optimizedBullets.forEach { bullet ->
                        writer.ensureSpace(16f)
                        writer.canvas.drawText("•", MARGIN_X + 4f, writer.currentY, bulletSymbolPaint)
                        writer.drawWrappedText(bullet, MARGIN_X + 16f, writer.contentWidth - 18f, bodyPaint, 12.5f)
                        writer.currentY += 2f
                    }
                    writer.currentY += 8f
                }
            }

            // Project Experience (when extracted or provided)
            if (options.includeProjects && projects.isNotEmpty()) {
                writer.drawSectionHeader("KEY PROJECT EXPERIENCE", primaryColor)
                projects.forEach { proj ->
                    writer.ensureSpace(32f)
                    val titleLine = if (proj.roleOrTechStack.isNotBlank()) {
                        "${proj.projectName} (${proj.roleOrTechStack})"
                    } else {
                        proj.projectName
                    }
                    writer.drawWrappedText(titleLine, MARGIN_X, writer.contentWidth - 95f, rolePaint, 13f)
                    if (proj.period.isNotBlank()) {
                        writer.canvas.drawText(proj.period, PAGE_WIDTH - MARGIN_X - datePaint.measureText(proj.period), writer.currentY - 13f, datePaint)
                    }
                    writer.currentY += 2f
                    proj.highlights.forEach { hl ->
                        writer.ensureSpace(15f)
                        writer.canvas.drawText("•", MARGIN_X + 4f, writer.currentY, bulletSymbolPaint)
                        writer.drawWrappedText(hl, MARGIN_X + 16f, writer.contentWidth - 18f, bodyPaint, 12.5f)
                        writer.currentY += 2f
                    }
                    writer.currentY += 6f
                }
            }

            // Education & Certifications
            if (options.includeEducation && template.educationAndCerts.isNotEmpty()) {
                writer.drawSectionHeader("EDUCATION & CERTIFICATIONS", primaryColor)
                template.educationAndCerts.forEach { edu ->
                    writer.ensureSpace(15f)
                    writer.drawWrappedText("•  $edu", MARGIN_X + 4f, writer.contentWidth - 8f, bodyPaint, 13f)
                    writer.currentY += 2f
                }
            }

            writer.finish()

            val outputDir = File(context.cacheDir, "resumes").apply { mkdirs() }
            val sanitizedName = candidateName.ifBlank { "candidate" }.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "candidate" }
            val styleTag = options.templateStyle.name.lowercase()
            val resolvedFileName = customFileName?.trim()?.takeIf { it.isNotBlank() }?.let {
                if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf"
            } ?: "resume_${sanitizedName}_${styleTag}_optimized.pdf"
            val pdfFile = File(outputDir, resolvedFileName)
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
                out.flush()
            }
            if (pdfFile.exists() && pdfFile.length() > 100L) {
                Log.d(TAG, "Optimized Resume PDF generated at: ${pdfFile.absolutePath}")
                return pdfFile
            }
            return writeStructuredPdfFallback(
                outputFile = pdfFile,
                candidateName = candidateName,
                targetRole = targetRole,
                template = template,
                options = options,
                projects = projects,
                contactLine = contactLine
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Native PdfDocument unavailable (${t.message}); using pure-Kotlin PDF 1.4 writer")
            return try {
                val outputDir = File(context.cacheDir, "resumes").apply { mkdirs() }
                val sanitizedName = candidateName.ifBlank { "candidate" }.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "candidate" }
                val styleTag = options.templateStyle.name.lowercase()
                val resolvedFileName = customFileName?.trim()?.takeIf { it.isNotBlank() }?.let {
                    if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf"
                } ?: "resume_${sanitizedName}_${styleTag}_optimized.pdf"
                val pdfFile = File(outputDir, resolvedFileName)
                writeStructuredPdfFallback(
                    outputFile = pdfFile,
                    candidateName = candidateName,
                    targetRole = targetRole,
                    template = template,
                    options = options,
                    projects = projects,
                    contactLine = contactLine
                )
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Failed to generate resume PDF: ${fallbackErr.message}", fallbackErr)
                null
            }
        } finally {
            try {
                pdfDocument.close()
            } catch (_: Throwable) {
                // Ignore close failure if document initialization aborted early
            }
        }
    }

    private fun writeStructuredPdfFallback(
        outputFile: File,
        candidateName: String,
        targetRole: String,
        template: OptimizedResumeTemplate,
        options: ExportCustomizationOptions,
        projects: List<ProjectExperienceItem>,
        contactLine: String
    ): File {
        val lines = mutableListOf<String>()
        lines += candidateName.ifBlank { "Candidate" }.uppercase()
        lines += template.optimizedHeadline.ifBlank { targetRole }
        lines += contactLine.ifBlank { "Target Role: $targetRole | ${options.templateStyle.label} ATS Format" }
        lines += ""

        fun addWrapped(text: String, prefix: String = "", width: Int = 82) {
            val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return
            var line = StringBuilder(prefix)
            for (word in words) {
                if (line.length + word.length + 1 <= width) {
                    if (line.length > prefix.length) line.append(' ')
                    line.append(word)
                } else {
                    lines += line.toString()
                    line = StringBuilder("  ").append(word)
                }
            }
            if (line.isNotEmpty()) lines += line.toString()
        }

        if (options.includeSummary && template.summaryStatement.isNotBlank()) {
            lines += "EXECUTIVE SUMMARY"
            addWrapped(template.summaryStatement)
            lines += ""
        }
        if (options.includeCompetencies && template.coreCompetencies.isNotEmpty()) {
            lines += "CORE COMPETENCIES & KEYWORDS"
            addWrapped(template.coreCompetencies.joinToString(" | "))
            lines += ""
        }
        if (options.includeExperience && template.experienceHistory.isNotEmpty()) {
            lines += "OPTIMIZED PROFESSIONAL EXPERIENCE"
            template.experienceHistory.forEach { exp ->
                lines += "${exp.roleTitle} - ${exp.companyOrProject} (${exp.period})"
                exp.optimizedBullets.forEach { bullet ->
                    addWrapped(bullet, prefix = "* ")
                }
                lines += ""
            }
        }
        if (options.includeProjects && projects.isNotEmpty()) {
            lines += "KEY PROJECT EXPERIENCE"
            projects.forEach { proj ->
                val title = if (proj.roleOrTechStack.isNotBlank()) "${proj.projectName} (${proj.roleOrTechStack})" else proj.projectName
                lines += "$title ${proj.period}".trim()
                proj.highlights.forEach { hl ->
                    addWrapped(hl, prefix = "* ")
                }
                lines += ""
            }
        }
        if (options.includeEducation && template.educationAndCerts.isNotEmpty()) {
            lines += "EDUCATION & CERTIFICATIONS"
            template.educationAndCerts.forEach { edu ->
                addWrapped(edu, prefix = "* ")
            }
        }

        val pageLineBatches = lines.chunked(46).ifEmpty { listOf(listOf(candidateName)) }
        val fontName = if (options.templateStyle == PdfTemplateStyle.PROFESSIONAL) "/Times-Roman" else "/Helvetica"

        val objects = mutableListOf<String>()
        // 1: Catalog, 2: Pages, 3: Font
        val pageObjectIds = mutableListOf<Int>()
        val contentStreams = mutableListOf<String>()

        var nextId = 4
        pageLineBatches.forEach { pageLines ->
            val pageObjId = nextId++
            val contentObjId = nextId++
            pageObjectIds += pageObjId

            val streamBuilder = StringBuilder("BT\n$fontName 10 Tf\n44 795 Td\n14 TL\n")
            pageLines.forEachIndexed { idx, rawLine ->
                val escaped = rawLine
                    .replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)")
                    .filter { it.code in 32..126 }
                if (idx == 0) {
                    streamBuilder.append("($escaped) Tj\n")
                } else {
                    streamBuilder.append("T* ($escaped) Tj\n")
                }
            }
            streamBuilder.append("ET\n")
            val streamText = streamBuilder.toString()
            contentStreams += "$pageObjId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R >> >> /Contents $contentObjId 0 R >>\nendobj\n"
            contentStreams += "$contentObjId 0 obj\n<< /Length ${streamText.toByteArray(Charsets.US_ASCII).size} >>\nstream\n$streamText\nendstream\nendobj\n"
        }

        objects += "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n"
        objects += "2 0 obj\n<< /Type /Pages /Kids [${pageObjectIds.joinToString(" ") { "$it 0 R" }}] /Count ${pageObjectIds.size} >>\nendobj\n"
        objects += "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont $fontName >>\nendobj\n"
        objects.addAll(contentStreams)

        val pdfBuilder = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets += pdfBuilder.toString().toByteArray(Charsets.US_ASCII).size
            pdfBuilder.append(obj)
        }
        val xrefOffset = pdfBuilder.toString().toByteArray(Charsets.US_ASCII).size
        pdfBuilder.append("xref\n0 ${objects.size + 1}\n")
        pdfBuilder.append("0000000000 65535 f \n")
        offsets.forEach { offset ->
            pdfBuilder.append(String.format(Locale.US, "%010d 00000 n \n", offset))
        }
        pdfBuilder.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
        pdfBuilder.append("startxref\n$xrefOffset\n%%EOF\n")

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { out ->
            out.write(pdfBuilder.toString().toByteArray(Charsets.US_ASCII))
            out.flush()
        }
        return outputFile
    }

    /**
     * Transforms parsed resume fields (from Room DB / ML Kit OCR / text parser) into a clean,
     * ATS-optimized structure by upgrading passive bullet verbs, synthesizing a crisp summary
     * if missing, prioritizing core competencies, and normalizing education & certification lines.
     */
    fun buildOptimizedTemplateFromParsedResume(
        parsedResume: ParsedResumeData,
        style: PdfTemplateStyle = PdfTemplateStyle.MODERN
    ): OptimizedResumeTemplate {
        val role = parsedResume.targetRole.trim().ifBlank { "Software & Technology Specialist" }
        val topSkills = (parsedResume.technicalSkills + parsedResume.softSkills)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        val headlineSkills = topSkills.take(3).joinToString(" • ")
        val optimizedHeadline = if (headlineSkills.isNotBlank()) {
            "$role  |  $headlineSkills"
        } else {
            role
        }

        val summaryStatement = parsedResume.summary.trim().ifBlank {
            val expPhrase = parsedResume.yearsOfExperience.trim().takeIf { it.isNotBlank() } ?: "hands-on"
            val skillPhrase = topSkills.take(5).joinToString(", ").ifBlank { "modern engineering & delivery" }
            "Results-driven $role with $expPhrase experience specializing in $skillPhrase. " +
                "Proven track record of delivering scalable solutions, clean architecture, and measurable business outcomes."
        }

        val optimizedExperience = parsedResume.workExperience.map { exp ->
            val companyDisplay = listOf(exp.company.trim(), exp.location.trim())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { "Organization" }

            val cleanedBullets = exp.bulletPoints
                .map { optimizeBulletText(it) }
                .filter { it.isNotBlank() }
                .ifEmpty {
                    listOf("Delivered production initiatives and cross-functional milestones as ${exp.roleTitle.ifBlank { role }}.")
                }

            OptimizedBulletPoint(
                roleTitle = exp.roleTitle.trim().ifBlank { role },
                companyOrProject = companyDisplay,
                period = exp.period.trim(),
                optimizedBullets = cleanedBullets
            )
        }

        val educationLines = parsedResume.education
            .split("\n", "|", ";")
            .map { it.trim().trimStart('•', '-', '▸', ' ') }
            .filter { it.isNotBlank() }
        val certLines = parsedResume.certifications
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("Certification", ignoreCase = true)) it else "Certification: $it" }

        return OptimizedResumeTemplate(
            templateStyle = style.label,
            optimizedHeadline = optimizedHeadline,
            summaryStatement = summaryStatement,
            coreCompetencies = topSkills,
            experienceHistory = optimizedExperience,
            educationAndCerts = (educationLines + certLines).distinct()
        )
    }

    private fun optimizeBulletText(rawBullet: String): String {
        val cleaned = rawBullet.trim().trimStart('•', '-', '*', '▸', ' ')
        if (cleaned.isBlank()) return ""

        val verbUpgrades = listOf(
            Regex("^(worked on|helped with|assisted with|assisted in)\\b", RegexOption.IGNORE_CASE) to "Collaborated to deliver",
            Regex("^(responsible for|tasked with|handled)\\b", RegexOption.IGNORE_CASE) to "Owned and executed",
            Regex("^(made|created|did)\\b", RegexOption.IGNORE_CASE) to "Architected and built",
            Regex("^(fixed|resolved bugs in|debugged)\\b", RegexOption.IGNORE_CASE) to "Diagnosed and resolved",
            Regex("^(improved|updated)\\b", RegexOption.IGNORE_CASE) to "Enhanced and optimized",
            Regex("^(managed)\\b", RegexOption.IGNORE_CASE) to "Directed and scaled"
        )

        var upgraded = cleaned
        for ((pattern, replacement) in verbUpgrades) {
            if (pattern.containsMatchIn(upgraded)) {
                upgraded = pattern.replaceFirst(upgraded, replacement)
                break
            }
        }

        val capitalized = upgraded.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
        return if (capitalized.endsWith(".") || capitalized.endsWith("!") || capitalized.endsWith("%")) {
            capitalized
        } else {
            "$capitalized."
        }
    }

    /**
     * Generates a suggested download file name for an optimized parsed resume PDF.
     */
    fun suggestedParsedResumePdfFileName(
        parsedResume: ParsedResumeData,
        style: PdfTemplateStyle = PdfTemplateStyle.MODERN
    ): String {
        val candidateSlug = parsedResume.candidateName
            .ifBlank { "candidate" }
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "candidate" }
        val styleSlug = style.name.lowercase()
        return "${candidateSlug}_optimized_resume_${styleSlug}.pdf"
    }

    /**
     * Optimizes a ParsedResumeData record into a clean ATS-friendly resume and writes it
     * as a formatted multi-page PDF document ready for preview, download, or sharing.
     */
    fun exportOptimizedParsedResumeToPdf(
        context: Context,
        parsedResume: ParsedResumeData,
        options: ExportCustomizationOptions = ExportCustomizationOptions(),
        customFileName: String? = null
    ): File? {
        val optimizedTemplate = buildOptimizedTemplateFromParsedResume(
            parsedResume = parsedResume,
            style = options.templateStyle
        )
        val contactParts = listOf(
            parsedResume.email.trim(),
            parsedResume.phone.trim(),
            parsedResume.linkedinOrGithub.trim(),
            parsedResume.yearsOfExperience.trim().takeIf { it.isNotBlank() }?.let { "$it Exp" }.orEmpty()
        ).filter { it.isNotBlank() }

        val targetRole = parsedResume.targetRole.trim().ifBlank { "Software Engineer" }
        val fileName = customFileName ?: suggestedParsedResumePdfFileName(parsedResume, options.templateStyle)

        return exportOptimizedResumeToPdf(
            context = context,
            candidateName = parsedResume.candidateName.ifBlank { "Candidate" },
            targetRole = targetRole,
            template = optimizedTemplate,
            options = options,
            projects = parsedResume.projects,
            contactLine = contactParts.joinToString("  •  "),
            customFileName = fileName
        )
    }

    /**
     * Copies an exported PDF file into any Storage Access Framework destination URI
     * (e.g. chosen via ActivityResultContracts.CreateDocument("application/pdf"))
     * without requiring broad storage permissions.
     */
    fun savePdfToUri(
        context: Context,
        sourcePdfFile: File,
        destinationUri: Uri
    ): Result<Long> {
        return try {
            if (!sourcePdfFile.exists()) {
                return Result.failure(IllegalStateException("Source PDF file does not exist."))
            }
            val outputStream = context.contentResolver.openOutputStream(destinationUri)
                ?: return Result.failure(IllegalStateException("Unable to open destination file stream."))

            var totalBytes = 0L
            outputStream.use { out ->
                FileInputStream(sourcePdfFile).use { input ->
                    totalBytes = input.copyTo(out)
                }
                out.flush()
            }
            Result.success(totalBytes)
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving PDF to URI: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Generates a formatted PDF for a personalized Cover Letter draft.
     */
    fun exportCoverLetterToPdf(
        context: Context,
        candidateName: String,
        draft: CoverLetterDraft
    ): File? {
        val pdfDocument = PdfDocument()
        try {
            val primaryColor = Color.rgb(30, 58, 138)
            val writer = PaginatedPdfWriter(
                pdfDocument = pdfDocument,
                footerLabel = "Tailored Cover Letter • ${draft.companyName.ifBlank { draft.roleTitle }}",
                headerBannerColor = primaryColor
            )

            val titlePaint = Paint().apply {
                color = primaryColor
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subtitlePaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 10f
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 10.5f
                isAntiAlias = true
            }

            writer.canvas.drawText(candidateName.ifBlank { "Candidate" }, MARGIN_X, writer.currentY, titlePaint)
            writer.currentY += 16f
            writer.drawWrappedText(
                "Application for ${draft.roleTitle} at ${draft.companyName.ifBlank { "Hiring Team" }} (${draft.tone} Tone)",
                MARGIN_X,
                writer.contentWidth,
                subtitlePaint,
                14f
            )
            writer.currentY += 14f
            writer.drawWrappedText(draft.content, MARGIN_X, writer.contentWidth, bodyPaint, 15f)
            writer.finish()

            val outputDir = File(context.cacheDir, "resumes").apply { mkdirs() }
            val pdfFile = File(outputDir, "cover_letter_${System.currentTimeMillis()}.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
                out.flush()
            }
            return pdfFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export cover letter PDF: ${e.message}", e)
            return null
        } finally {
            try {
                pdfDocument.close()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    /**
     * Renders PDF pages to crisp Bitmaps using Android's native PdfRenderer
     * so users can preview exported PDFs directly inside Compose before saving/sharing.
     */
    fun renderPdfPagesForPreview(file: File, maxPages: Int = 5): List<Bitmap> {
        if (!file.exists()) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val count = renderer.pageCount.coerceAtMost(maxPages)
            for (i in 0 until count) {
                renderer.openPage(i).use { page ->
                    val scale = 2
                    val bmp = Bitmap.createBitmap(
                        page.width * scale,
                        page.height * scale,
                        Bitmap.Config.ARGB_8888
                    )
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bmp)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "PdfRenderer preview failed: ${e.message}", e)
        } finally {
            try {
                renderer?.close()
            } catch (_: Exception) {
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            }
        }
        return bitmaps
    }

    /**
     * Generates a formatted, multi-page PDF of the full Resume Analysis Report
     * including ATS breakdown, strengths, weaknesses, improvements, companies, and salary insights.
     */
    fun exportAnalysisReportToPdf(
        context: Context,
        result: ResumeAnalysisResult
    ): File? {
        val pdfDocument = PdfDocument()
        try {
            val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(result.timestamp))
            val writer = PaginatedPdfWriter(
                pdfDocument = pdfDocument,
                footerLabel = "Resume Evaluation Report • Generated $dateStr"
            )

            val primaryColor = Color.rgb(30, 58, 138)
            val secondaryColor = Color.rgb(2, 132, 199)
            val greenColor = Color.rgb(5, 150, 105)
            val amberColor = Color.rgb(217, 119, 6)
            val textColor = Color.rgb(30, 41, 59)
            val mutedTextColor = Color.rgb(100, 116, 139)

            val titlePaint = Paint().apply {
                color = primaryColor
                textSize = 19f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subTitlePaint = Paint().apply {
                color = secondaryColor
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = textColor
                textSize = 9.5f
                isAntiAlias = true
            }
            val boldBodyPaint = Paint().apply {
                color = textColor
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = mutedTextColor
                textSize = 8.5f
                isAntiAlias = true
            }

            // Header Block
            writer.canvas.drawText("RESUME EVALUATION REPORT", MARGIN_X, writer.currentY, mutedPaint)
            writer.currentY += 18f
            writer.canvas.drawText(result.candidateName.ifBlank { "Candidate" }, MARGIN_X, writer.currentY, titlePaint)
            writer.currentY += 16f
            writer.drawWrappedText(
                "Target Role: ${result.targetRole}  •  Analyzed: $dateStr",
                MARGIN_X,
                writer.contentWidth,
                subTitlePaint,
                14f
            )
            writer.currentY += 8f

            // Score Highlight Card
            writer.ensureSpace(78f)
            val boxTop = writer.currentY
            val boxRect = RectF(MARGIN_X, boxTop, MARGIN_X + writer.contentWidth, boxTop + 68f)
            val cardBgPaint = Paint().apply {
                color = Color.rgb(241, 245, 249)
                style = Paint.Style.FILL
            }
            writer.canvas.drawRoundRect(boxRect, 8f, 8f, cardBgPaint)

            val scorePaint = Paint().apply {
                color = if (result.overallScore >= 80) greenColor else primaryColor
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            writer.canvas.drawText("${result.overallScore}/100 (${result.scoreGrade})", MARGIN_X + 14f, boxTop + 30f, scorePaint)
            writer.canvas.drawText("Job Match: ${result.jobOpportunityRate}", MARGIN_X + 14f, boxTop + 50f, boldBodyPaint)

            val breakdown = result.scoreBreakdown
            val colX = MARGIN_X + 225f
            writer.canvas.drawText("Keyword Relevance: ${breakdown.keywordRelevanceScore}%", colX, boxTop + 20f, bodyPaint)
            writer.canvas.drawText("Impact & Metrics: ${breakdown.impactMetricsScore}%", colX, boxTop + 35f, bodyPaint)
            writer.canvas.drawText("Clarity & Length: ${breakdown.clarityLengthScore}%", colX, boxTop + 50f, bodyPaint)
            writer.canvas.drawText("Formatting: ${breakdown.formattingStructureScore}%", colX + 150f, boxTop + 20f, bodyPaint)

            writer.currentY = boxTop + 82f

            // Score Derivation & Market Summary
            writer.drawSectionHeader("ATS SCORE & MARKET SUMMARY", primaryColor)
            writer.drawWrappedText(result.scoreExplanation, MARGIN_X, writer.contentWidth, bodyPaint, 13f)
            writer.currentY += 4f
            writer.drawWrappedText(result.jobOpportunitySummary, MARGIN_X, writer.contentWidth, bodyPaint, 13f)
            writer.currentY += 10f

            // Compensation Benchmark
            val nf = NumberFormat.getNumberInstance(Locale.US)
            val sal = result.salaryEstimation
            writer.drawSectionHeader("COMPENSATION BENCHMARK (${sal.currency})", primaryColor)
            writer.drawWrappedText(
                "Range: $${nf.format(sal.minSalary)} – $${nf.format(sal.maxSalary)} (Median: $${nf.format(sal.medianSalary)})  •  ${sal.demandLevel}",
                MARGIN_X,
                writer.contentWidth,
                boldBodyPaint,
                13f
            )
            if (sal.marketInsight.isNotBlank()) {
                writer.drawWrappedText(sal.marketInsight, MARGIN_X, writer.contentWidth, bodyPaint, 13f)
            }
            writer.currentY += 10f

            // Strengths
            if (result.strengths.isNotEmpty()) {
                writer.drawSectionHeader("KEY RESUME STRENGTHS (ADVANTAGES)", greenColor)
                result.strengths.forEach { s ->
                    writer.ensureSpace(28f)
                    writer.drawWrappedText("✓ ${s.area}", MARGIN_X, writer.contentWidth, boldBodyPaint, 13f)
                    writer.drawWrappedText("${s.details} ${s.marketAdvantage}".trim(), MARGIN_X + 12f, writer.contentWidth - 12f, bodyPaint, 12.5f)
                    writer.currentY += 4f
                }
                writer.currentY += 6f
            }

            // Weaknesses
            if (result.weaknesses.isNotEmpty()) {
                writer.drawSectionHeader("DETECTED GAPS & WEAKNESSES", amberColor)
                result.weaknesses.forEach { w ->
                    writer.ensureSpace(28f)
                    writer.drawWrappedText("! ${w.area}", MARGIN_X, writer.contentWidth, boldBodyPaint, 13f)
                    writer.drawWrappedText("Impact: ${w.impactOnHiring}", MARGIN_X + 12f, writer.contentWidth - 12f, bodyPaint, 12.5f)
                    writer.drawWrappedText("Fix: ${w.recommendedFix}", MARGIN_X + 12f, writer.contentWidth - 12f, mutedPaint, 12f)
                    writer.currentY += 4f
                }
                writer.currentY += 6f
            }

            // Priority Improvements
            if (result.keyImprovements.isNotEmpty()) {
                writer.drawSectionHeader("PRIORITY IMPROVEMENTS (${result.keyImprovements.size})", primaryColor)
                result.keyImprovements.forEachIndexed { idx, imp ->
                    writer.ensureSpace(36f)
                    writer.drawWrappedText("${idx + 1}. ${imp.area} [${imp.category}]", MARGIN_X, writer.contentWidth, boldBodyPaint, 13f)
                    writer.drawWrappedText("Action: ${imp.concreteAction}", MARGIN_X + 12f, writer.contentWidth - 12f, bodyPaint, 12.5f)
                    writer.drawWrappedText("Ideal Rewrite: ${imp.idealRepresentation}", MARGIN_X + 12f, writer.contentWidth - 12f, mutedPaint, 12f)
                    writer.currentY += 5f
                }
                writer.currentY += 6f
            }

            // Target Company Matches
            if (result.recommendedCompanies.isNotEmpty()) {
                writer.drawSectionHeader("RECOMMENDED TARGET COMPANIES (${result.recommendedCompanies.size})", secondaryColor)
                result.recommendedCompanies.forEach { comp ->
                    writer.ensureSpace(30f)
                    writer.drawWrappedText(
                        "• ${comp.companyName} (${comp.companyCategory}) — ${comp.suggestedJobTitle} [${comp.hiringProbability}]",
                        MARGIN_X,
                        writer.contentWidth,
                        boldBodyPaint,
                        13f
                    )
                    writer.drawWrappedText(comp.successProbabilityReason, MARGIN_X + 10f, writer.contentWidth - 10f, bodyPaint, 12.5f)
                    writer.currentY += 4f
                }
                writer.currentY += 6f
            }

            // Optimized Executive Summary
            if (result.optimizedTemplate.summaryStatement.isNotBlank()) {
                writer.drawSectionHeader("OPTIMIZED EXECUTIVE SUMMARY", primaryColor)
                writer.drawWrappedText(result.optimizedTemplate.optimizedHeadline, MARGIN_X, writer.contentWidth, boldBodyPaint, 13f)
                writer.drawWrappedText(result.optimizedTemplate.summaryStatement, MARGIN_X, writer.contentWidth, bodyPaint, 13f)
            }

            writer.finish()

            val outputDir = File(context.cacheDir, "resumes").apply { mkdirs() }
            val sanitizedName = result.candidateName.ifBlank { "candidate" }.lowercase().replace(Regex("[^a-z0-9]+"), "_")
            val pdfFile = File(outputDir, "analysis_${sanitizedName}_report.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
                out.flush()
            }
            Log.d(TAG, "Analysis Report PDF generated at: ${pdfFile.absolutePath}")
            return pdfFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate analysis PDF: ${e.message}", e)
            return null
        } finally {
            try {
                pdfDocument.close()
            } catch (_: Exception) {
                // Ignore close failure if document initialization aborted early
            }
        }
    }

    fun sharePdf(context: Context, file: File, subject: String = "Resume Report - ${file.name}") {
        try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Resume PDF"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share PDF: ${e.message}", e)
            Toast.makeText(context, "Could not open share menu: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun viewPdf(context: Context, file: File) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Resume PDF"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to view PDF: ${e.message}", e)
            sharePdf(context, file)
        }
    }
}
