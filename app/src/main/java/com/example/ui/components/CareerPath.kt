package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExternalJobPosting
import com.example.data.model.JobOpportunity
import com.example.data.model.ParsedResumeData
import com.example.data.model.ResumeAnalysisResult
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.data.repository.RoleResumeAnalyzerEngine.RoleDomain
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class CareerTrackFilter(val label: String) {
    ALL("All Paths"),
    SPECIALIST("Specialist IC"),
    LEADERSHIP("Leadership")
}

data class CareerPathNode(
    val id: String,
    val stepIndex: Int,
    val title: String,
    val stageLabel: String,
    val trackType: String, // "core", "specialist", "leadership", "executive"
    val timeHorizon: String,
    val salaryRange: String,
    val readinessPercent: Int,
    val description: String,
    val matchedSkills: List<String>,
    val skillsToUnlock: List<String>,
    val nx: Float, // normalized X in 0..1
    val ny: Float  // normalized Y in 0..1
)

data class CareerPathLink(
    val fromId: String,
    val toId: String,
    val durationLabel: String,
    val trackType: String // "core", "specialist", "leadership"
)

data class CareerPathGraph(
    val targetRoleTitle: String,
    val domainSector: String,
    val nodes: List<CareerPathNode>,
    val links: List<CareerPathLink>
)

private data class DomainCareerLadder(
    val baselineRole: String,
    val icStepTitle: String,
    val icStepSkills: List<String>,
    val leadStepTitle: String,
    val leadStepSkills: List<String>,
    val executiveTitle: String,
    val executiveSkills: List<String>
)

/**
 * Generates a domain- and profile-aware directed career progression DAG
 * based on the candidate's current resume profile and target job roles.
 */
object CareerPathBuilder {

    fun buildTargetRoleOptions(
        analysis: ResumeAnalysisResult,
        externalJobs: List<ExternalJobPosting>,
        discoveredJobs: List<JobOpportunity>
    ): List<String> {
        val candidates = mutableListOf<String>()
        if (analysis.targetRole.isNotBlank()) {
            candidates.add(analysis.targetRole.trim())
        }
        externalJobs.map { it.title.trim() }.filter { it.isNotBlank() }.forEach { title ->
            if (candidates.none { it.equals(title, ignoreCase = true) }) {
                candidates.add(title)
            }
        }
        discoveredJobs.map { it.jobTitle.trim() }.filter { it.isNotBlank() }.forEach { title ->
            if (candidates.none { it.equals(title, ignoreCase = true) }) {
                candidates.add(title)
            }
        }
        analysis.recommendedCompanies.map { it.suggestedJobTitle.trim() }.filter { it.isNotBlank() }.forEach { title ->
            if (candidates.none { it.equals(title, ignoreCase = true) }) {
                candidates.add(title)
            }
        }
        return candidates.take(4).ifEmpty { listOf("Target Role") }
    }

    fun buildGraph(
        analysis: ResumeAnalysisResult,
        parsedResume: ParsedResumeData?,
        selectedTargetRole: String,
        externalJobs: List<ExternalJobPosting> = emptyList()
    ): CareerPathGraph {
        val effectiveTargetRole = selectedTargetRole.trim().ifBlank { analysis.targetRole }
        val signals = RoleResumeAnalyzerEngine.extractPromptSignals(
            resumeText = analysis.rawResumeText,
            targetRoleHint = effectiveTargetRole
        )
        val domain = RoleResumeAnalyzerEngine.detectRoleDomain(
            targetRole = effectiveTargetRole,
            resumeText = analysis.rawResumeText
        )
        val ladder = ladderForDomain(domain)

        val matchedJob = externalJobs.firstOrNull {
            it.title.equals(effectiveTargetRole, ignoreCase = true)
        }

        val currentSkills = buildList {
            parsedResume?.technicalSkills?.forEach { add(it) }
            addAll(signals.matchedResumeSkills)
            matchedJob?.matchedSkills?.forEach { add(it) }
        }.distinct().take(6)

        val missingForTarget = buildList {
            matchedJob?.missingSkills?.forEach { add(it) }
            addAll(signals.missingBenchmarkSkills)
        }.distinct().filter { missing ->
            currentSkills.none { it.equals(missing, ignoreCase = true) }
        }.take(4)

        val currentRoleTitle = parsedResume?.workExperience?.firstOrNull()?.roleTitle
            ?.takeIf { it.isNotBlank() }
            ?: ladder.baselineRole

        val yearsHint = parsedResume?.yearsOfExperience?.takeIf { it.isNotBlank() }
            ?: "Current Profile"

        val baseMin = (analysis.salaryEstimation.minSalary.takeIf { it > 0 } ?: 110000)
        val baseMax = (analysis.salaryEstimation.maxSalary.takeIf { it > 0 } ?: 165000)

        fun formatRange(minUsd: Int, maxUsd: Int): String {
            val lo = (minUsd / 1000.0).roundToInt()
            val hi = (maxUsd / 1000.0).roundToInt()
            return "\$${lo}k - \$${hi}k"
        }

        val currentReadiness = analysis.overallScore.coerceIn(45, 98)
        val targetReadiness = (matchedJob?.matchPercent ?: analysis.overallScore).coerceIn(40, 96)
        val icReadiness = (targetReadiness - 16).coerceIn(30, 88)
        val leadReadiness = (targetReadiness - 20).coerceIn(28, 84)
        val execReadiness = (targetReadiness - 32).coerceIn(20, 75)

        val nodes = listOf(
            CareerPathNode(
                id = "current",
                stepIndex = 0,
                title = currentRoleTitle,
                stageLabel = "Current Profile",
                trackType = "core",
                timeHorizon = yearsHint,
                salaryRange = formatRange((baseMin * 0.85).toInt(), (baseMax * 0.82).toInt()),
                readinessPercent = currentReadiness,
                description = "Your current resume baseline anchored on ${currentSkills.take(3).joinToString(", ").ifBlank { "core domain skills" }}.",
                matchedSkills = currentSkills.take(5),
                skillsToUnlock = emptyList(),
                nx = 0.50f,
                ny = 0.13f
            ),
            CareerPathNode(
                id = "target",
                stepIndex = 1,
                title = effectiveTargetRole,
                stageLabel = "Target Role",
                trackType = "core",
                timeHorizon = if (targetReadiness >= 82) "Ready Now" else "3 - 6 mos",
                salaryRange = matchedJob?.salary?.takeIf { it.contains("$") }
                    ?: formatRange(baseMin, baseMax),
                readinessPercent = targetReadiness,
                description = if (missingForTarget.isEmpty()) {
                    "High overlap with your current strengths; polish quantified metrics for ${effectiveTargetRole} interviews."
                } else {
                    "Immediate career step combining your existing strengths with ${missingForTarget.take(2).joinToString(" & ")}."
                },
                matchedSkills = currentSkills.take(4),
                skillsToUnlock = missingForTarget.ifEmpty { listOf("System Design", "Quantified Impact") },
                nx = 0.50f,
                ny = 0.39f
            ),
            CareerPathNode(
                id = "specialist",
                stepIndex = 2,
                title = ladder.icStepTitle,
                stageLabel = "Specialist IC Track",
                trackType = "specialist",
                timeHorizon = "+2 - 3 yrs",
                salaryRange = formatRange((baseMin * 1.24).toInt(), (baseMax * 1.28).toInt()),
                readinessPercent = icReadiness,
                description = "Deep technical authority track focusing on architecture, scalability, and cross-team technical standards.",
                matchedSkills = currentSkills.take(3),
                skillsToUnlock = ladder.icStepSkills,
                nx = 0.25f,
                ny = 0.66f
            ),
            CareerPathNode(
                id = "leadership",
                stepIndex = 3,
                title = ladder.leadStepTitle,
                stageLabel = "Leadership Track",
                trackType = "leadership",
                timeHorizon = "+2 - 4 yrs",
                salaryRange = formatRange((baseMin * 1.28).toInt(), (baseMax * 1.35).toInt()),
                readinessPercent = leadReadiness,
                description = "People and organizational impact track owning hiring, execution velocity, and multi-quarter roadmaps.",
                matchedSkills = currentSkills.take(3),
                skillsToUnlock = ladder.leadStepSkills,
                nx = 0.75f,
                ny = 0.66f
            ),
            CareerPathNode(
                id = "executive",
                stepIndex = 4,
                title = ladder.executiveTitle,
                stageLabel = "Executive Horizon",
                trackType = "executive",
                timeHorizon = "+5 - 7 yrs",
                salaryRange = formatRange((baseMin * 1.55).toInt(), (baseMax * 1.72).toInt()),
                readinessPercent = execReadiness,
                description = "Long-term executive milestone shaping company-wide strategy, budget allocation, and industry positioning.",
                matchedSkills = currentSkills.take(2),
                skillsToUnlock = ladder.executiveSkills,
                nx = 0.50f,
                ny = 0.90f
            )
        )

        val links = listOf(
            CareerPathLink(
                fromId = "current",
                toId = "target",
                durationLabel = if (targetReadiness >= 82) "Ready" else "3-6m",
                trackType = "core"
            ),
            CareerPathLink(
                fromId = "target",
                toId = "specialist",
                durationLabel = "+2-3y",
                trackType = "specialist"
            ),
            CareerPathLink(
                fromId = "target",
                toId = "leadership",
                durationLabel = "+2-4y",
                trackType = "leadership"
            ),
            CareerPathLink(
                fromId = "specialist",
                toId = "executive",
                durationLabel = "+3-4y",
                trackType = "specialist"
            ),
            CareerPathLink(
                fromId = "leadership",
                toId = "executive",
                durationLabel = "+3-4y",
                trackType = "leadership"
            )
        )

        return CareerPathGraph(
            targetRoleTitle = effectiveTargetRole,
            domainSector = signals.domainSector,
            nodes = nodes,
            links = links
        )
    }

    private fun ladderForDomain(domain: RoleDomain): DomainCareerLadder = when (domain) {
        RoleDomain.ANDROID_MOBILE -> DomainCareerLadder(
            baselineRole = "Mobile Developer",
            icStepTitle = "Staff Android Architect",
            icStepSkills = listOf("KMP Multiplatform", "Modularization", "App Performance"),
            leadStepTitle = "Mobile Engineering Manager",
            leadStepSkills = listOf("Team Mentoring", "Release Governance", "Hiring Loops"),
            executiveTitle = "VP of Mobile Engineering",
            executiveSkills = listOf("Platform Strategy", "Org Design", "Executive Alignment")
        )
        RoleDomain.AI_ML_DATA_SCIENCE -> DomainCareerLadder(
            baselineRole = "ML / Data Engineer",
            icStepTitle = "Principal AI Scientist",
            icStepSkills = listOf("Distributed GPU Training", "LLM Alignment", "Inference Scaling"),
            leadStepTitle = "Head of Applied AI",
            leadStepSkills = listOf("AI Governance", "Research-to-Prod", "Cross-Org Strategy"),
            executiveTitle = "Chief AI Officer (CAIO)",
            executiveSkills = listOf("Enterprise AI Vision", "Board Strategy", "R&D Portfolio")
        )
        RoleDomain.DATA_ANALYTICS -> DomainCareerLadder(
            baselineRole = "Business / Data Analyst",
            icStepTitle = "Principal Analytics Architect",
            icStepSkills = listOf("Causal Inference", "Semantic Layer", "Data Mesh"),
            leadStepTitle = "Director of Analytics & BI",
            leadStepSkills = listOf("Executive Storytelling", "KPI Governance", "Team Scaling"),
            executiveTitle = "Chief Data Officer (CDO)",
            executiveSkills = listOf("Enterprise Data ROI", "Board Reporting", "Data Monetization")
        )
        RoleDomain.FRONTEND_WEB -> DomainCareerLadder(
            baselineRole = "Frontend Developer",
            icStepTitle = "Staff UI Platform Architect",
            icStepSkills = listOf("Design Systems", "Edge Rendering", "Core Web Vitals"),
            leadStepTitle = "Frontend Engineering Manager",
            leadStepSkills = listOf("UX-Eng Collaboration", "Roadmap Delivery", "Mentorship"),
            executiveTitle = "VP of Product Engineering",
            executiveSkills = listOf("Org Architecture", "Multi-Product Vision", "Executive P&L")
        )
        RoleDomain.BACKEND_CLOUD -> DomainCareerLadder(
            baselineRole = "Backend Engineer",
            icStepTitle = "Principal Distributed Systems",
            icStepSkills = listOf("Multi-Region Consensus", "High-QPS Storage", "RFC Leadership"),
            leadStepTitle = "Director of Platform Engineering",
            leadStepSkills = listOf("SLA Ownership", "Cloud FinOps", "Engineering Hiring"),
            executiveTitle = "VP of Engineering / CTO",
            executiveSkills = listOf("Technical Vision", "R&D Budgeting", "Enterprise Architecture")
        )
        RoleDomain.FULL_STACK -> DomainCareerLadder(
            baselineRole = "Full Stack Developer",
            icStepTitle = "Staff Product Architect",
            icStepSkills = listOf("End-to-End Systems", "Micro-Frontends", "Event-Driven APIs"),
            leadStepTitle = "Engineering Manager",
            leadStepSkills = listOf("Agile Execution", "Career Ladders", "Stakeholder Sync"),
            executiveTitle = "VP of Engineering / CTO",
            executiveSkills = listOf("Platform Strategy", "Org Scaling", "Executive Leadership")
        )
        RoleDomain.CYBERSECURITY -> DomainCareerLadder(
            baselineRole = "Security Analyst / Engineer",
            icStepTitle = "Principal Security Architect",
            icStepSkills = listOf("Zero Trust Mesh", "Threat Modeling", "Cloud Posture"),
            leadStepTitle = "Head of Security Operations",
            leadStepSkills = listOf("SOC Leadership", "Incident Command", "SOC2 / ISO27001"),
            executiveTitle = "Chief Information Security Officer",
            executiveSkills = listOf("Board Risk Advisory", "Enterprise Governance", "Cyber Resilience")
        )
        RoleDomain.DEVOPS_SRE -> DomainCareerLadder(
            baselineRole = "Cloud / DevOps Engineer",
            icStepTitle = "Principal Reliability Architect",
            icStepSkills = listOf("Chaos Engineering", "Multi-Cluster K8s", "Service Mesh"),
            leadStepTitle = "Director of Cloud Infrastructure",
            leadStepSkills = listOf("FinOps Optimization", "Incident Culture", "Vendor Strategy"),
            executiveTitle = "VP of Infrastructure & SRE",
            executiveSkills = listOf("Global Availability", "Cloud CapEx/OpEx", "Org Transformation")
        )
        RoleDomain.PRODUCT_MANAGEMENT -> DomainCareerLadder(
            baselineRole = "Associate / Product Manager",
            icStepTitle = "Principal Product Strategist",
            icStepSkills = listOf("0-to-1 Incubation", "Pricing Strategy", "Platform APIs"),
            leadStepTitle = "Director of Product Management",
            leadStepSkills = listOf("Portfolio Roadmaps", "PM Coaching", "P&L Ownership"),
            executiveTitle = "Chief Product Officer (CPO)",
            executiveSkills = listOf("Company Strategy", "Board Alignment", "Market Expansion")
        )
        RoleDomain.UI_UX_DESIGN -> DomainCareerLadder(
            baselineRole = "Product / UI Designer",
            icStepTitle = "Principal Design Technologist",
            icStepSkills = listOf("Multi-Brand Systems", "Motion Architecture", "UX Research Ops"),
            leadStepTitle = "Head of Product Design",
            leadStepSkills = listOf("Design Critiques", "Brand Coherence", "Design Hiring"),
            executiveTitle = "VP of Design (CDO)",
            executiveSkills = listOf("Experience Strategy", "Executive Storytelling", "Design Culture")
        )
        RoleDomain.MARKETING_GROWTH -> DomainCareerLadder(
            baselineRole = "Growth / Marketing Specialist",
            icStepTitle = "Principal Growth Strategist",
            icStepSkills = listOf("MMM Attribution", "Lifecycle Automation", "PLG Loops"),
            leadStepTitle = "Director of Demand & Brand",
            leadStepSkills = listOf("Pipeline Ownership", "Agency Management", "GTM Alignment"),
            executiveTitle = "Chief Marketing Officer (CMO)",
            executiveSkills = listOf("Revenue Marketing", "Category Creation", "Board Strategy")
        )
        RoleDomain.FINANCE_BANKING -> DomainCareerLadder(
            baselineRole = "Financial Analyst",
            icStepTitle = "Principal Valuation & M&A Lead",
            icStepSkills = listOf("LBO / M&A Modeling", "Capital Markets", "Treasury Risk"),
            leadStepTitle = "VP / Director of FP&A",
            leadStepSkills = listOf("Board Decks", "Annual Operating Plan", "Audit Leadership"),
            executiveTitle = "Chief Financial Officer (CFO)",
            executiveSkills = listOf("Capital Allocation", "Investor Relations", "M&A Governance")
        )
        RoleDomain.MECHANICAL_HARDWARE -> DomainCareerLadder(
            baselineRole = "Mechanical / Hardware Eng",
            icStepTitle = "Principal Systems Architect",
            icStepSkills = listOf("DFMA Mastery", "Thermal Simulation", "Reliability Physics"),
            leadStepTitle = "Hardware Engineering Manager",
            leadStepSkills = listOf("EVT/DVT/PVT Scaling", "Supplier Tooling", "BOM Costing"),
            executiveTitle = "VP of Hardware Engineering",
            executiveSkills = listOf("Supply Chain Strategy", "CapEx Planning", "Product Portfolio")
        )
        RoleDomain.SALES_BD -> DomainCareerLadder(
            baselineRole = "Account Executive / BDR",
            icStepTitle = "Principal Enterprise AE",
            icStepSkills = listOf("Multi-Thread Deals", "C-Suite Negotiation", "MEDDPICC"),
            leadStepTitle = "VP of Enterprise Sales",
            leadStepSkills = listOf("Forecast Accuracy", "Territory Planning", "Quota Coaching"),
            executiveTitle = "Chief Revenue Officer (CRO)",
            executiveSkills = listOf("Global GTM Engine", "Board ARR Targets", "Channel Strategy")
        )
        RoleDomain.HR_PEOPLE -> DomainCareerLadder(
            baselineRole = "People Ops / Recruiter",
            icStepTitle = "Principal Compensation & Talent",
            icStepSkills = listOf("Equity Frameworks", "Org Diagnostics", "Workforce Analytics"),
            leadStepTitle = "Director of People & Talent",
            leadStepSkills = listOf("Exec Recruiting", "DEIB & Retention", "HRBP Strategy"),
            executiveTitle = "Chief People Officer (CPO)",
            executiveSkills = listOf("Culture Architecture", "Board Comp Committee", "M&A Integration")
        )
        RoleDomain.HEALTHCARE_CLINICAL -> DomainCareerLadder(
            baselineRole = "Clinical Specialist / RN",
            icStepTitle = "Lead Clinical Informatics",
            icStepSkills = listOf("Epic Optimization", "Clinical Pathways", "Quality Outcomes"),
            leadStepTitle = "Director of Clinical Operations",
            leadStepSkills = listOf("Patient Safety Ops", "Staffing Models", "Accreditation"),
            executiveTitle = "Chief Clinical / Nursing Officer",
            executiveSkills = listOf("Health System Strategy", "Regulatory Policy", "Care Innovation")
        )
    }
}

/**
 * CareerPath Visualizer Component
 *
 * D3-inspired interactive directed node-link graph rendered natively in Jetpack Compose Canvas.
 * Supports target role switching (synced with JobSearch), track filtering, zoom/pan gestures,
 * direct node tap inspection, and one-tap navigation to Skill Gap bridge courses.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerPath(
    analysis: ResumeAnalysisResult,
    parsedResume: ParsedResumeData? = null,
    externalJobs: List<ExternalJobPosting> = emptyList(),
    discoveredJobs: List<JobOpportunity> = emptyList(),
    onExploreSkillGaps: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val targetOptions = remember(analysis, externalJobs, discoveredJobs) {
        CareerPathBuilder.buildTargetRoleOptions(analysis, externalJobs, discoveredJobs)
    }

    var selectedTargetIndex by remember(targetOptions) { mutableIntStateOf(0) }
    val activeTargetRole = targetOptions.getOrElse(selectedTargetIndex) { analysis.targetRole }

    val graph = remember(analysis, parsedResume, activeTargetRole, externalJobs) {
        CareerPathBuilder.buildGraph(
            analysis = analysis,
            parsedResume = parsedResume,
            selectedTargetRole = activeTargetRole,
            externalJobs = externalJobs
        )
    }

    var selectedTrackFilter by remember { mutableStateOf(CareerTrackFilter.ALL) }
    var selectedNodeId by remember(graph) { mutableStateOf("target") }
    var compareDualRoles by remember { mutableStateOf(false) }
    var secondaryTargetIndex by remember(targetOptions) { mutableIntStateOf(if (targetOptions.size > 1) 1 else 0) }
    val secondaryTargetRole = targetOptions.getOrElse(secondaryTargetIndex) { activeTargetRole }
    val secondaryGraph = remember(compareDualRoles, analysis, parsedResume, secondaryTargetRole, externalJobs) {
        if (compareDualRoles && targetOptions.size > 1 && secondaryTargetRole != activeTargetRole) {
            CareerPathBuilder.buildGraph(
                analysis = analysis,
                parsedResume = parsedResume,
                selectedTargetRole = secondaryTargetRole,
                externalJobs = externalJobs
            )
        } else {
            null
        }
    }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val edgeAnim = remember(graph, selectedTrackFilter) { Animatable(0f) }
    LaunchedEffect(graph, selectedTrackFilter) {
        edgeAnim.snapTo(0f)
        edgeAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    val selectedNode = graph.nodes.firstOrNull { it.id == selectedNodeId } ?: graph.nodes.first()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("career_path_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountTree,
                                contentDescription = "Career Path Visualizer",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Career Path Progression Map",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${graph.domainSector} • Interactive DAG",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Target Job Role Selector (from current profile & JobSearch targets)
            Text(
                text = "Target Job Role Anchor",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                targetOptions.forEachIndexed { idx, roleTitle ->
                    val isSelected = idx == selectedTargetIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTargetIndex = idx }
                            .testTag("career_target_role_chip_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = roleTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (targetOptions.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (compareDualRoles) Color(0xFF06B6D4).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (compareDualRoles) Color(0xFF06B6D4) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { compareDualRoles = !compareDualRoles }
                            .testTag("career_dual_compare_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                text = if (compareDualRoles) "Comparing 2nd Role ✓" else "Compare 2nd Role",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (compareDualRoles) Color(0xFF0891B2) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (compareDualRoles && secondaryGraph != null) {
                        Text(
                            text = "Overlay: ${secondaryTargetRole.take(20)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0891B2)
                        )
                    }
                }

                if (compareDualRoles) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        targetOptions.forEachIndexed { idx, altTitle ->
                            if (idx != selectedTargetIndex) {
                                val chosen = idx == secondaryTargetIndex
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (chosen) Color(0xFF06B6D4) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { secondaryTargetIndex = idx }
                                        .testTag("career_secondary_role_chip_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = "2nd: $altTitle",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Track Filter + Zoom Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    CareerTrackFilter.entries.forEach { filter ->
                        val active = selectedTrackFilter == filter
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedTrackFilter = filter
                                    if (filter == CareerTrackFilter.SPECIALIST && selectedNodeId == "leadership") {
                                        selectedNodeId = "specialist"
                                    } else if (filter == CareerTrackFilter.LEADERSHIP && selectedNodeId == "specialist") {
                                        selectedNodeId = "leadership"
                                    }
                                }
                                .testTag("career_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Zoom Controls (48dp touch targets)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.85f) },
                        modifier = Modifier.testTag("career_zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Zoom out career graph",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier.testTag("career_zoom_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Reset career graph zoom and pan",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.75f) },
                        modifier = Modifier.testTag("career_zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom in career graph",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // D3-Inspired Directed Progression Graph Canvas
            val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
            val surfaceColor = MaterialTheme.colorScheme.surface
            val primaryColor = MaterialTheme.colorScheme.primary
            val secondaryColor = MaterialTheme.colorScheme.secondary
            val tertiaryColor = MaterialTheme.colorScheme.tertiary
            val outlineColor = MaterialTheme.colorScheme.outline
            val onSurfaceArgb = MaterialTheme.colorScheme.onSurface.toArgb()
            val onSurfaceVariantArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = surfaceVariantColor.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("career_path_canvas")
                        .pointerInput(graph, zoomScale, panOffset, selectedTrackFilter) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val marginX = 52.dp.toPx()
                                val marginY = 36.dp.toPx()
                                val center = Offset(w / 2f, h / 2f)

                                var closestId: String? = null
                                var closestDist = Float.MAX_VALUE
                                val hitRadius = 42.dp.toPx() * zoomScale

                                graph.nodes.forEach { node ->
                                    val basePos = Offset(
                                        x = marginX + node.nx * (w - marginX * 2f),
                                        y = marginY + node.ny * (h - marginY * 2f)
                                    )
                                    val transformed = center + (basePos - center) * zoomScale + panOffset
                                    val dist = hypot(tapOffset.x - transformed.x, tapOffset.y - transformed.y)
                                    if (dist <= hitRadius && dist < closestDist) {
                                        closestDist = dist
                                        closestId = node.id
                                    }
                                }
                                if (closestId != null) {
                                    selectedNodeId = closestId!!
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val maxPan = 120.dp.toPx()
                                panOffset = Offset(
                                    x = (panOffset.x + dragAmount.x).coerceIn(-maxPan, maxPan),
                                    y = (panOffset.y + dragAmount.y).coerceIn(-maxPan, maxPan)
                                )
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val marginX = 52.dp.toPx()
                    val marginY = 36.dp.toPx()
                    val center = Offset(w / 2f, h / 2f)

                    fun nodeColor(node: CareerPathNode): Color = when (node.trackType) {
                        "core" -> if (node.id == "current") primaryColor else ScoreGreen
                        "specialist" -> SalaryPurple
                        "leadership" -> secondaryColor
                        else -> tertiaryColor
                    }

                    fun toScreen(nx: Float, ny: Float): Offset {
                        val base = Offset(
                            x = marginX + nx * (w - marginX * 2f),
                            y = marginY + ny * (h - marginY * 2f)
                        )
                        return center + (base - center) * zoomScale + panOffset
                    }

                    // 1. Subtle D3 blueprint dot grid
                    val gridStep = 22.dp.toPx()
                    var gx = gridStep / 2f
                    while (gx < w) {
                        var gy = gridStep / 2f
                        while (gy < h) {
                            drawCircle(
                                color = outlineColor.copy(alpha = 0.22f),
                                radius = 1.dp.toPx(),
                                center = Offset(gx, gy)
                            )
                            gy += gridStep
                        }
                        gx += gridStep
                    }

                    val nodePositions = graph.nodes.associate { it.id to toScreen(it.nx, it.ny) }
                    val nodeMap = graph.nodes.associateBy { it.id }

                    // 2. D3-style cubic Bezier links with animated progressive drawing & directional arrows
                    val badgeTextPaint = Paint().apply {
                        color = onSurfaceVariantArgb
                        textSize = 9.sp.toPx()
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                    }

                    graph.links.forEach { link ->
                        val fromPos = nodePositions[link.fromId] ?: return@forEach
                        val toPos = nodePositions[link.toId] ?: return@forEach
                        val targetNode = nodeMap[link.toId]

                        val isTrackDimmed = when (selectedTrackFilter) {
                            CareerTrackFilter.ALL -> false
                            CareerTrackFilter.SPECIALIST -> link.trackType == "leadership"
                            CareerTrackFilter.LEADERSHIP -> link.trackType == "specialist"
                        }

                        val isHighlightedEdge = !isTrackDimmed && (
                            link.toId == selectedNodeId || link.fromId == selectedNodeId || link.trackType == "core"
                        )

                        val edgeColor = when {
                            isTrackDimmed -> outlineColor.copy(alpha = 0.22f)
                            link.trackType == "specialist" -> SalaryPurple
                            link.trackType == "leadership" -> secondaryColor
                            else -> primaryColor
                        }

                        val nodeRadiusPx = 22.dp.toPx() * zoomScale
                        val startPt = Offset(fromPos.x, fromPos.y + nodeRadiusPx)
                        val endPt = Offset(toPos.x, toPos.y - nodeRadiusPx - 4.dp.toPx())
                        val midY = (startPt.y + endPt.y) / 2f

                        val fullPath = Path().apply {
                            moveTo(startPt.x, startPt.y)
                            cubicTo(
                                startPt.x, midY,
                                endPt.x, midY,
                                endPt.x, endPt.y
                            )
                        }

                        val pathMeasure = PathMeasure()
                        pathMeasure.setPath(fullPath, false)
                        val partialPath = Path()
                        pathMeasure.getSegment(
                            0f,
                            pathMeasure.length * edgeAnim.value,
                            partialPath,
                            true
                        )

                        drawPath(
                            path = partialPath,
                            color = if (isHighlightedEdge) edgeColor else edgeColor.copy(alpha = 0.45f),
                            style = Stroke(
                                width = (if (isHighlightedEdge) 3.dp else 1.8.dp).toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = if (isHighlightedEdge) null else PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        )

                        // Arrowhead once edge draws near end
                        if (edgeAnim.value > 0.85f && !isTrackDimmed) {
                            val angle = atan2(endPt.y - midY, endPt.x - endPt.x.let { it }) // downward entry tangent
                            val arrowLen = 7.dp.toPx()
                            val leftWing = Offset(
                                endPt.x - arrowLen * cos(angle - 0.55f),
                                endPt.y - arrowLen * sin(angle - 0.55f)
                            )
                            val rightWing = Offset(
                                endPt.x - arrowLen * cos(angle + 0.55f),
                                endPt.y - arrowLen * sin(angle + 0.55f)
                            )
                            drawLine(edgeColor, endPt, leftWing, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(edgeColor, endPt, rightWing, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }

                        // Duration pill label at curve midpoint
                        if (!isTrackDimmed && targetNode != null) {
                            val labelCenter = Offset((startPt.x + endPt.x) / 2f, midY)
                            val pillW = 36.dp.toPx()
                            val pillH = 15.dp.toPx()
                            drawRoundRect(
                                color = surfaceColor.copy(alpha = 0.92f),
                                topLeft = Offset(labelCenter.x - pillW / 2f, labelCenter.y - pillH / 2f),
                                size = Size(pillW, pillH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f)
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                link.durationLabel,
                                labelCenter.x,
                                labelCenter.y + 3.dp.toPx(),
                                badgeTextPaint
                            )
                        }
                    }

                    // 3. Graph Nodes with Readiness Rings, Selection Halo, Title & Salary
                    val titlePaint = Paint().apply {
                        color = onSurfaceArgb
                        textSize = (10.5.sp.toPx() * zoomScale).coerceIn(20f, 36f)
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }
                    val subPaint = Paint().apply {
                        color = onSurfaceVariantArgb
                        textSize = (9.sp.toPx() * zoomScale).coerceIn(17f, 30f)
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                    }
                    val stepPaint = Paint().apply {
                        textSize = (12.sp.toPx() * zoomScale).coerceIn(22f, 40f)
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }

                    graph.nodes.forEach { node ->
                        val pos = nodePositions[node.id] ?: return@forEach
                        val isDimmed = when (selectedTrackFilter) {
                            CareerTrackFilter.ALL -> false
                            CareerTrackFilter.SPECIALIST -> node.trackType == "leadership"
                            CareerTrackFilter.LEADERSHIP -> node.trackType == "specialist"
                        }
                        val isSelected = node.id == selectedNodeId
                        val accent = nodeColor(node)
                        val r = 21.dp.toPx() * zoomScale
                        val alphaMul = if (isDimmed) 0.30f else 1f

                        // Outer pulsing/selection halo
                        if (isSelected) {
                            drawCircle(
                                color = accent.copy(alpha = 0.18f),
                                radius = r + 9.dp.toPx(),
                                center = pos
                            )
                            drawCircle(
                                color = accent,
                                radius = r + 5.dp.toPx(),
                                center = pos,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        // Node background circle
                        drawCircle(
                            color = surfaceColor,
                            radius = r,
                            center = pos
                        )

                        // Readiness ring track + progress arc
                        drawCircle(
                            color = surfaceVariantColor.copy(alpha = alphaMul),
                            radius = r,
                            center = pos,
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                        drawArc(
                            color = accent.copy(alpha = alphaMul),
                            startAngle = -90f,
                            sweepAngle = 360f * (node.readinessPercent / 100f) * edgeAnim.value,
                            useCenter = false,
                            topLeft = Offset(pos.x - r, pos.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Center fill if selected
                        if (isSelected) {
                            drawCircle(
                                color = accent.copy(alpha = 0.14f),
                                radius = r - 3.dp.toPx(),
                                center = pos
                            )
                        }

                        // Step number or % inside node
                        stepPaint.color = accent.copy(alpha = alphaMul).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(
                            "${node.readinessPercent}%",
                            pos.x,
                            pos.y + 4.dp.toPx(),
                            stepPaint
                        )

                        // Node Title + Salary Pill below/beside node
                        val shortTitle = if (node.title.length > 24) {
                            node.title.take(22).trimEnd() + "…"
                        } else {
                            node.title
                        }
                        titlePaint.color = Color(onSurfaceArgb).copy(alpha = alphaMul).toArgb()
                        subPaint.color = Color(onSurfaceVariantArgb).copy(alpha = alphaMul).toArgb()

                        val textY = pos.y + r + 13.dp.toPx()
                        drawContext.canvas.nativeCanvas.drawText(shortTitle, pos.x, textY, titlePaint)
                        drawContext.canvas.nativeCanvas.drawText(
                            node.salaryRange,
                            pos.x,
                            textY + 12.dp.toPx(),
                            subPaint
                        )
                    }

                    // 4. Dual Target-Role Overlay Trajectory (dashed cyan path + hollow ring offset)
                    secondaryGraph?.let { overlay ->
                        val cyanOverlay = Color(0xFF06B6D4)
                        val offsetShift = 18.dp.toPx() * zoomScale
                        val overlayPositions = overlay.nodes.associate { n ->
                            val p = toScreen(n.nx, n.ny)
                            val shifted = if (n.id == "current") p else Offset((p.x + offsetShift).coerceAtMost(w - 24.dp.toPx()), p.y - 4.dp.toPx())
                            n.id to shifted
                        }
                        overlay.links.forEach { link ->
                            val fromP = overlayPositions[link.fromId] ?: return@forEach
                            val toP = overlayPositions[link.toId] ?: return@forEach
                            val midY = (fromP.y + toP.y) / 2f
                            val p = Path().apply {
                                moveTo(fromP.x, fromP.y)
                                cubicTo(fromP.x, midY, toP.x, midY, toP.x, toP.y)
                            }
                            drawPath(
                                path = p,
                                color = cyanOverlay.copy(alpha = 0.85f),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                )
                            )
                        }
                        overlay.nodes.filter { it.id != "current" }.forEach { n ->
                            val pos = overlayPositions[n.id] ?: return@forEach
                            val rOverlay = 14.dp.toPx() * zoomScale
                            drawCircle(
                                color = cyanOverlay,
                                radius = rOverlay,
                                center = pos,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            stepPaint.color = cyanOverlay.toArgb()
                            drawContext.canvas.nativeCanvas.drawText(
                                "${n.readinessPercent}%",
                                pos.x,
                                pos.y - rOverlay - 4.dp.toPx(),
                                stepPaint
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Accessible Quick-Select Step Pills (48dp+ touch targets matching graph nodes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                graph.nodes.forEach { node ->
                    val isSelected = node.id == selectedNodeId
                    val pillColor = when (node.trackType) {
                        "core" -> if (node.id == "current") primaryColor else ScoreGreen
                        "specialist" -> SalaryPurple
                        "leadership" -> secondaryColor
                        else -> tertiaryColor
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) pillColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) pillColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedNodeId = node.id }
                            .testTag("career_node_pill_${node.stepIndex}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(pillColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${node.stepIndex + 1}. ${node.stageLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) pillColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Milestone Detail Inspector Card
            AnimatedContent(
                targetState = selectedNode,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "career_node_inspector_anim"
            ) { node ->
                val accent = when (node.trackType) {
                    "core" -> if (node.id == "current") primaryColor else ScoreGreen
                    "specialist" -> SalaryPurple
                    "leadership" -> secondaryColor
                    else -> tertiaryColor
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("career_node_inspector")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accent.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = node.stageLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = node.timeHorizon,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = node.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = node.salaryRange,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                                Text(
                                    text = "${node.readinessPercent}% Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { node.readinessPercent / 100f },
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = node.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )

                        if (node.matchedSkills.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Current Foundation Skills",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ScoreGreen
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                node.matchedSkills.forEach { skill ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ScoreGreen.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = ScoreGreen,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = skill,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (node.skillsToUnlock.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Next Milestones & Skills to Unlock",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ScoreAmber
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                node.skillsToUnlock.forEach { skill ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ScoreAmber.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Timeline,
                                                contentDescription = null,
                                                tint = ScoreAmber,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = skill,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = onExploreSkillGaps,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("career_bridge_gaps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bridge Gaps with Courses",
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
