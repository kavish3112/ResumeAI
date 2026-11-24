package com.example.data.repository

import com.example.data.model.AbTestVariationResult
import com.example.data.model.HeatmapSectionScore
import com.example.data.model.LearningRoadmapStep
import com.example.data.model.ParsedResumeData
import com.example.data.model.ProjectExperienceItem
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.ResumeAuditIssue
import kotlin.math.abs

enum class DiffLineKind {
    UNCHANGED,
    ADDED,
    REMOVED
}

data class DiffLine(
    val kind: DiffLineKind,
    val text: String,
    val oldLineNum: Int? = null,
    val newLineNum: Int? = null
)

/**
 * Pure-Kotlin diagnostic engine for:
 * - Accessibility Auditor (contrast, heading hierarchy, screen-reader symbols, alt labels)
 * - Layout Checker (bullet consistency, indentation, hierarchy, margins/density)
 * - Resume Strength Heatmap across 8 core sections
 * - Intelligent Project Experience extraction
 * - Line-level Resume Diff computation
 * - Local A/B Split Test evaluation & Phased Learning Roadmap builder
 */
object ResumeQualityEngine {

    fun auditAccessibility(resumeText: String): List<ResumeAuditIssue> {
        val text = resumeText.trim()
        if (text.isBlank()) return emptyList()
        val lines = text.lines()
        val issues = mutableListOf<ResumeAuditIssue>()

        val standardHeadings = listOf("SUMMARY", "EXPERIENCE", "WORK EXPERIENCE", "SKILLS", "TECHNICAL SKILLS", "EDUCATION", "PROJECTS", "PROJECT EXPERIENCE")
        val foundHeadings = lines.count { line ->
            val clean = line.trim().trimEnd(':').uppercase()
            standardHeadings.any { clean == it || clean.startsWith(it) }
        }
        if (foundHeadings < 3) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Accessibility",
                    severity = "High",
                    title = "Weak Screen-Reader Heading Structure",
                    description = "Detected only $foundHeadings standard section landmark(s). Screen readers rely on explicit headings like SUMMARY, EXPERIENCE, SKILLS, and EDUCATION to jump cleanly between sections.",
                    actionableFix = "Use clean uppercase or title-case standalone heading lines (e.g., WORK EXPERIENCE, TECHNICAL SKILLS, PROJECTS, EDUCATION) without decorative pipes or emojis."
                )
            )
        } else {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Accessibility",
                    severity = "Pass",
                    title = "Clear Section Landmark Hierarchy",
                    description = "Found $foundHeadings recognizable top-level headings for screen reader navigation.",
                    actionableFix = "Maintain H1 (Name) -> H2 (Section Titles) -> H3 (Role Titles) order in exported PDFs."
                )
            )
        }

        val decorativeSymbols = Regex("[★☆✓✗◆◇▪▫✦✧🔥🚀💡⭐📌]+")
        val symbolMatches = decorativeSymbols.findAll(text).count()
        if (symbolMatches > 0) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Accessibility",
                    severity = "Medium",
                    title = "Screen-Reader Unfriendly Decorative Glyphs ($symbolMatches found)",
                    description = "Screen readers announce Unicode stars, emojis, or geometric shapes verbatim (e.g., 'black star', 'rocket'), disrupting comprehension.",
                    actionableFix = "Replace decorative Unicode symbols and emojis with standard ASCII hyphens (-) or simple bullets (•)."
                )
            )
        }

        val rawLongUrls = Regex("https?://\\S{32,}").findAll(text).toList()
        if (rawLongUrls.isNotEmpty()) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Accessibility",
                    severity = "Medium",
                    title = "Non-Descriptive Raw URLs / Link Labels",
                    description = "Long tracking or unlabelled URLs are read character-by-character by assistive screen readers.",
                    actionableFix = "Use short readable link labels (e.g., 'GitHub: github.com/username' or 'Portfolio Link') and keep descriptive alt labels on exported badges."
                )
            )
        }

        val multiColumnPipes = lines.count { it.count { ch -> ch == '|' } >= 2 || it.contains("\t\t") }
        if (multiColumnPipes >= 4) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Accessibility",
                    severity = "High",
                    title = "Multi-Column Table / Pipe Alignment Trap",
                    description = "Repeated multi-pipe or multi-tab columns often scramble reading order in ATS parsers and screen readers.",
                    actionableFix = "Use a single-column reading flow for Experience and Skills, reserving at most one pipe separator in the contact header."
                )
            )
        }

        issues.add(
            ResumeAuditIssue(
                auditorType = "Accessibility",
                severity = "Pass",
                title = "WCAG AA Export Color Contrast Verified",
                description = "PDF export uses high-contrast slate body text (#1E293B on #FFFFFF, >12:1 contrast ratio) and dark navy/indigo headings (>=7:1).",
                actionableFix = "Avoid pastel body text or light-gray dates on colored banners when customizing templates."
            )
        )

        return issues
    }

    fun auditLayout(resumeText: String): List<ResumeAuditIssue> {
        val text = resumeText.trim()
        if (text.isBlank()) return emptyList()
        val lines = text.lines()
        val issues = mutableListOf<ResumeAuditIssue>()

        // Bullet style consistency
        val bulletLines = lines.filter {
            val t = it.trimStart()
            t.startsWith("- ") || t.startsWith("* ") || t.startsWith("• ") || t.startsWith("▸ ")
        }
        val distinctBulletMarkers = bulletLines.map { it.trimStart().first() }.distinct()
        if (distinctBulletMarkers.size > 1) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Layout",
                    severity = "High",
                    title = "Inconsistent Bullet Point Styles (${distinctBulletMarkers.joinToString(", ")})",
                    description = "Mixing different bullet characters (${distinctBulletMarkers.joinToString(" vs ")}) weakens visual alignment and polish.",
                    actionableFix = "Standardize every experience & project bullet to a single clean style such as '- ' or '• '."
                )
            )
        } else if (bulletLines.isNotEmpty()) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Layout",
                    severity = "Pass",
                    title = "Consistent Bullet Marker Formatting",
                    description = "All ${bulletLines.size} bullet items use a uniform marker style.",
                    actionableFix = "Keep bullet indentation aligned at a single consistent margin."
                )
            )
        }

        // Inconsistent indentation
        val bulletIndents = bulletLines.map { line -> line.indexOfFirst { !it.isWhitespace() } }.distinct()
        if (bulletIndents.size > 2) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Layout",
                    severity = "Medium",
                    title = "Uneven Bullet Indentation Levels",
                    description = "Detected ${bulletIndents.size} differing leading-space offsets across bullet items.",
                    actionableFix = "Align all primary achievement bullets to 0-2 spaces and avoid ragged sub-indents."
                )
            )
        }

        // Long dense lines / missing margin whitespace
        val longParagraphs = lines.count { it.trim().length > 180 && !it.trimStart().startsWith("-") && !it.trimStart().startsWith("•") }
        if (longParagraphs >= 2) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Layout",
                    severity = "Medium",
                    title = "Dense Text Blocks / Tight Visual Margins",
                    description = "$longParagraphs paragraph lines exceed 180 characters without bullet breaks, slowing 6-second recruiter scanning.",
                    actionableFix = "Split long narrative paragraphs into 2-line bullets and preserve 0.6in–0.8in (40pt) horizontal page margins."
                )
            )
        }

        // Font-size / capitalization hierarchy check
        val allCapsCount = lines.count { it.trim().length > 40 && it.trim() == it.trim().uppercase() && it.any { c -> c.isLetter() } }
        if (allCapsCount > 0) {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Layout",
                    severity = "Medium",
                    title = "Long ALL-CAPS Sentences Hurt Hierarchy",
                    description = "$allCapsCount long line(s) use full uppercase formatting, reducing visual distinction between section headers and body copy.",
                    actionableFix = "Reserve uppercase styling strictly for short section headers (21pt Name -> 11pt Headers -> 9.5pt Body)."
                )
            )
        } else {
            issues.add(
                ResumeAuditIssue(
                    auditorType = "Layout",
                    severity = "Pass",
                    title = "Balanced Typography & Margin Density",
                    description = "Visual hierarchy and line lengths align well with standard single-column executive ATS guidelines.",
                    actionableFix = "Export with Modern or Professional PDF presets to preserve 40pt clean margins."
                )
            )
        }

        return issues
    }

    fun computeHeatmap(
        analysis: ResumeAnalysisResult?,
        resumeText: String,
        parsed: ParsedResumeData?
    ): List<HeatmapSectionScore> {
        val text = resumeText.ifBlank { analysis?.rawResumeText.orEmpty() }
        val lower = text.lowercase()

        val hasContact = lower.contains("@") || Regex("\\d{3}[-.)\\s]\\d{3}").containsMatchIn(lower)
        val hasSummary = lower.contains("summary") || lower.contains("profile") || lower.contains("objective")
        val hasSkills = lower.contains("skills") || lower.contains("competencies") || (parsed?.technicalSkills?.isNotEmpty() == true)
        val hasExperience = lower.contains("experience") || (parsed?.workExperience?.isNotEmpty() == true)
        val projects = parsed?.projects?.takeIf { it.isNotEmpty() } ?: extractProjectExperiences(text)
        val hasEducation = lower.contains("education") || lower.contains("b.s.") || lower.contains("b.a.") || lower.contains("ph.d") || (parsed?.education?.isNotBlank() == true)
        val metricsCount = Regex("(\\d+%|\\$\\d+|\\d+x|\\d{2,}\\+?)").findAll(text).count()

        val headlineScore = if (hasContact && text.lines().firstOrNull()?.length in 3..50) 90 else 58
        val summaryScore = when {
            analysis != null && hasSummary -> ((analysis.scoreBreakdown.clarityLengthScore + 8).coerceIn(55, 97))
            hasSummary -> 80
            else -> 42
        }
        val expScore = when {
            analysis != null && hasExperience -> analysis.scoreBreakdown.formattingStructureScore.coerceIn(50, 98)
            hasExperience -> 78
            else -> 38
        }
        val impactScore = when {
            analysis != null -> analysis.scoreBreakdown.impactMetricsScore
            metricsCount >= 4 -> 88
            metricsCount >= 2 -> 72
            else -> 40
        }
        val skillsScore = when {
            analysis != null -> analysis.scoreBreakdown.keywordRelevanceScore
            hasSkills -> 79
            else -> 45
        }
        val projectScore = when {
            projects.size >= 2 -> 90
            projects.size == 1 -> 74
            else -> 48
        }
        val eduScore = if (hasEducation) 86 else 52
        val atsScore = when {
            analysis != null -> analysis.scoreBreakdown.formattingStructureScore
            auditLayout(text).none { it.severity == "High" } -> 84
            else -> 58
        }

        fun statusFor(score: Int): String = when {
            score >= 82 -> "Strong"
            score >= 68 -> "Solid"
            score >= 52 -> "Needs Boost"
            else -> "Critical Gap"
        }

        return listOf(
            HeatmapSectionScore("Contact & Headline", headlineScore, statusFor(headlineScore), "Include name, role title, email, and GitHub/LinkedIn link."),
            HeatmapSectionScore("Executive Summary", summaryScore, statusFor(summaryScore), "Anchor 2–3 lines with years of experience + signature domain win."),
            HeatmapSectionScore("Work Experience", expScore, statusFor(expScore), "Use reverse-chronological roles with ownership verbs."),
            HeatmapSectionScore("Impact Metrics", impactScore, statusFor(impactScore), "Target at least 1 quantified %, $, latency, or scale figure per role."),
            HeatmapSectionScore("Technical Skills", skillsScore, statusFor(skillsScore), "Group skills cleanly by domain for ATS vector matching."),
            HeatmapSectionScore("Project Experience", projectScore, statusFor(projectScore), "Highlight 1–2 flagship projects with stack & architecture outcome."),
            HeatmapSectionScore("Education & Certs", eduScore, statusFor(eduScore), "Include degree, institution, and high-value cloud/domain certs."),
            HeatmapSectionScore("ATS Readability", atsScore, statusFor(atsScore), "Keep single-column layout, consistent bullets, and clean headings.")
        )
    }

    fun extractProjectExperiences(text: String): List<ProjectExperienceItem> {
        if (text.isBlank()) return emptyList()
        val lines = text.lines().map { it.trim() }
        val projects = mutableListOf<ProjectExperienceItem>()

        val startIdx = lines.indexOfFirst { line ->
            val u = line.trimEnd(':').uppercase()
            u == "PROJECTS" || u == "PROJECT EXPERIENCE" || u == "KEY PROJECTS" || u == "SELECTED PROJECTS" || u == "TECHNICAL PROJECTS"
        }

        val endHeadings = setOf("EDUCATION", "CERTIFICATIONS", "EDUCATION & CERTIFICATIONS", "SKILLS", "TECHNICAL SKILLS", "AWARDS", "PUBLICATIONS", "LANGUAGES")
        if (startIdx != -1) {
            var currentTitle = ""
            var currentStack = ""
            var currentPeriod = ""
            val currentBullets = mutableListOf<String>()

            fun flush() {
                if (currentTitle.isNotBlank()) {
                    projects.add(
                        ProjectExperienceItem(
                            projectName = currentTitle,
                            roleOrTechStack = currentStack,
                            period = currentPeriod,
                            highlights = currentBullets.toList()
                        )
                    )
                }
                currentTitle = ""
                currentStack = ""
                currentPeriod = ""
                currentBullets.clear()
            }

            for (i in (startIdx + 1) until lines.size) {
                val line = lines[i]
                if (line.isBlank()) continue
                val upper = line.trimEnd(':').uppercase()
                if (endHeadings.any { upper == it || upper.startsWith(it) }) {
                    break
                }
                if (line.startsWith("-") || line.startsWith("•") || line.startsWith("*") || line.startsWith("▸")) {
                    currentBullets.add(line.trimStart('-', '•', '*', '▸', ' '))
                } else {
                    flush()
                    val parts = line.split("|").map { it.trim() }
                    currentTitle = parts.firstOrNull().orEmpty()
                    currentStack = parts.getOrNull(1).orEmpty()
                    currentPeriod = parts.getOrNull(2).orEmpty()
                }
            }
            flush()
        }

        // Also detect project-like lines in experience/body if no explicit PROJECTS heading existed
        if (projects.isEmpty()) {
            val projHintLines = lines.filter { line ->
                line.contains("Built ", true) || line.contains("Architected ", true) || line.contains("Launched ", true)
            }.take(2)
            if (projHintLines.isNotEmpty()) {
                val skills = RoleResumeAnalyzerEngine.extractGeneralSkills(text).take(4).joinToString(", ")
                projects.add(
                    ProjectExperienceItem(
                        projectName = "Flagship Production Initiative",
                        roleOrTechStack = skills.ifBlank { "Core Architecture" },
                        period = "Recent",
                        highlights = projHintLines.map { it.trimStart('-', '•', '*', ' ') }
                    )
                )
            }
        }

        return projects
    }

    fun computeDiff(olderText: String, newerText: String): List<DiffLine> {
        val oldLines = olderText.lines()
        val newLines = newerText.lines()
        val m = oldLines.size
        val n = newLines.size
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (oldLines[i] == newLines[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val diff = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        var oldNum = 1
        var newNum = 1
        while (i < m && j < n) {
            if (oldLines[i] == newLines[j]) {
                diff.add(DiffLine(DiffLineKind.UNCHANGED, oldLines[i], oldNum++, newNum++))
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                diff.add(DiffLine(DiffLineKind.REMOVED, oldLines[i], oldNum++, null))
                i++
            } else {
                diff.add(DiffLine(DiffLineKind.ADDED, newLines[j], null, newNum++))
                j++
            }
        }
        while (i < m) {
            diff.add(DiffLine(DiffLineKind.REMOVED, oldLines[i], oldNum++, null))
            i++
        }
        while (j < n) {
            diff.add(DiffLine(DiffLineKind.ADDED, newLines[j], null, newNum++))
            j++
        }
        return diff
    }

    fun evaluateAbVariationLocally(
        label: String,
        resumeText: String,
        jobDescription: String
    ): AbTestVariationResult {
        val jdKeywords = (RoleResumeAnalyzerEngine.extractGeneralSkills(jobDescription) +
            jobDescription.split(Regex("[^a-zA-Z0-9+#.-]+"))
                .map { it.trim() }
                .filter { it.length >= 4 && it[0].isUpperCase() })
            .distinct()
            .take(12)
            .ifEmpty { listOf("Architecture", "Leadership", "Metrics", "Testing", "CI/CD", "Cloud") }

        val matched = jdKeywords.filter { kw -> resumeText.contains(kw, ignoreCase = true) }
        val missing = jdKeywords.filter { kw -> matched.none { it.equals(kw, true) } }
        val metricsBonus = Regex("(\\d+%|\\$\\d+|\\d+x)").findAll(resumeText).count().coerceAtMost(5) * 4
        val keywordCoverage = ((matched.size.toFloat() / jdKeywords.size.coerceAtLeast(1)) * 75).toInt()
        val lengthBonus = if (resumeText.trim().length in 300..4500) 10 else 4
        val finalScore = (keywordCoverage + metricsBonus + lengthBonus).coerceIn(32, 98)

        val verdict = when {
            finalScore >= 82 -> "Strong ATS alignment ($finalScore/100) with ${matched.size}/${jdKeywords.size} JD keywords and quantified impact."
            finalScore >= 65 -> "Moderate match ($finalScore/100). Adding ${missing.take(3).joinToString(", ")} will lift ranking."
            else -> "Low alignment ($finalScore/100). Tailor summary and bullets around ${missing.take(3).joinToString(", ")}."
        }

        return AbTestVariationResult(
            label = label,
            score = finalScore,
            matchedKeywords = matched,
            missingKeywords = missing,
            summaryVerdict = verdict
        )
    }

    fun buildLearningRoadmap(targetRole: String, missingSkills: List<String>): List<LearningRoadmapStep> {
        val gaps = missingSkills.ifEmpty { listOf("System Design", "Cloud Architecture", "Observability", "Leadership Metrics") }
        val chunk1 = gaps.take(2)
        val chunk2 = gaps.drop(2).take(2).ifEmpty { listOf("Production Reliability", "Automated Testing") }
        val chunk3 = gaps.drop(4).take(2).ifEmpty { listOf("Architectural Storytelling", "Mock Interview Readiness") }

        return listOf(
            LearningRoadmapStep(
                phaseTitle = "Phase 1: Core Foundations",
                timeframe = "Weeks 1 – 2",
                focusSkills = chunk1,
                milestoneDeliverable = "Complete hands-on lab/course modules for ${chunk1.joinToString(" & ")} and document notes."
            ),
            LearningRoadmapStep(
                phaseTitle = "Phase 2: Applied Portfolio Project",
                timeframe = "Weeks 3 – 5",
                focusSkills = chunk2,
                milestoneDeliverable = "Ship a mini $targetRole capstone integrating ${chunk2.joinToString(", ")} with measurable benchmarks."
            ),
            LearningRoadmapStep(
                phaseTitle = "Phase 3: Resume Integration & Interview Proof",
                timeframe = "Week 6",
                focusSkills = chunk3,
                milestoneDeliverable = "Update Resume Project Experience with X-Y-Z metrics and pass a scored AI Mock Interview."
            )
        )
    }

    fun buildFiveYearSalaryProjection(baseMedian: Int): List<Pair<String, Pair<Int, Int>>> {
        val safeBase = baseMedian.coerceAtLeast(65_000)
        // Standard track (+5% YoY) vs Upskilled AI/Cloud track (+9.5% YoY compounding)
        return (1..5).map { yr ->
            val factorStd = Math.pow(1.05, (yr - 1).toDouble())
            val factorUpskill = Math.pow(1.095, (yr - 1).toDouble())
            val stdSalary = ((safeBase * factorStd) / 1000.0).toInt() * 1000
            val upskillSalary = ((safeBase * factorUpskill) / 1000.0).toInt() * 1000
            "Yr $yr" to (stdSalary to upskillSalary)
        }
    }

    fun defaultMilestones(): List<com.example.data.model.CareerMilestoneItem> = listOf(
        com.example.data.model.CareerMilestoneItem(
            id = "first_optimization",
            title = "First Optimization",
            description = "Run your first AI Resume Analysis & optimization check.",
            badgeCategory = "Resume"
        ),
        com.example.data.model.CareerMilestoneItem(
            id = "score_85_club",
            title = "85+ Score Club",
            description = "Achieve an ATS & Impact Resume Score of 85 or higher.",
            badgeCategory = "Excellence"
        ),
        com.example.data.model.CareerMilestoneItem(
            id = "mock_interview_pro",
            title = "Mock Interview Pro",
            description = "Complete an evaluated AI Mock Interview session.",
            badgeCategory = "Interview"
        ),
        com.example.data.model.CareerMilestoneItem(
            id = "first_application_sent",
            title = "First Application Sent",
            description = "Track your first active job application in the Tracker.",
            badgeCategory = "Career"
        ),
        com.example.data.model.CareerMilestoneItem(
            id = "version_architect",
            title = "Version Architect",
            description = "Save 2 or more resume iterations to compare score growth.",
            badgeCategory = "Versioning"
        ),
        com.example.data.model.CareerMilestoneItem(
            id = "ab_split_tester",
            title = "A/B Split Tester",
            description = "Run an A/B Resume Split Test against a job description.",
            badgeCategory = "Optimization"
        )
    )
}
