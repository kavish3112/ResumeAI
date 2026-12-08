package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AbTestVariationResult
import com.example.data.model.ApplicationStatus
import com.example.data.model.AudioEvaluationUiState
import com.example.data.model.AudioInterviewFeedback
import com.example.data.model.CareerCoachMessage
import com.example.data.model.CareerMilestoneItem
import com.example.data.model.CompanyRecommendation
import com.example.data.model.CourseRecommendation
import com.example.data.model.CoverLetterDraft
import com.example.data.model.ExportCustomizationOptions
import com.example.data.model.ExternalJobPosting
import com.example.data.model.InterviewChecklistItem
import com.example.data.model.InterviewEvaluationReport
import com.example.data.model.InterviewFlashcard
import com.example.data.model.InterviewQuestion
import com.example.data.model.InterviewSessionRecord
import com.example.data.model.JobApplicationItem
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import com.example.data.local.LinkedInTokenStorage
import com.example.data.local.UserProfileEntity
import com.example.data.local.UserProfileWithAnalyses
import com.example.data.model.JobDiscoveryFilterState
import com.example.data.model.JobDiscoveryUiState
import com.example.data.model.JobOpportunity
import com.example.data.repository.JobFilterMatcher
import com.example.data.model.LearningRoadmapStep
import com.example.data.model.LinkedInAuthState
import com.example.data.model.LinkedInImportSelection
import com.example.data.model.LinkedInSyncedProfile
import com.example.data.model.OptimizedBulletPoint
import com.example.data.model.OptimizedResumeTemplate
import com.example.data.model.ParsedResumeData
import com.example.data.model.PendingSyncItem
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.ResumeAuthenticityResult
import com.example.data.model.ResumeVersionItem
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import com.example.data.model.SalaryEstimateRecord
import com.example.data.model.SalaryEstimation
import com.example.data.model.SalaryEstimatorUiState
import com.example.data.model.SampleResume
import com.example.data.model.ScheduledInterview
import com.example.data.model.SmartTipItem
import com.example.data.model.VideoEvaluationUiState
import com.example.data.model.VideoInterviewFeedback
import com.example.data.model.VoiceNote
import com.example.data.remote.LinkedInAuthService
import com.example.data.remote.LinkedInCallbackResult
import com.example.data.repository.ResumeAuthenticityDetector
import com.example.data.repository.ResumeQualityEngine
import com.example.data.repository.ResumeRepository
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.data.service.ResumeTextRecognitionService
import com.example.util.DailyResumeTipWorker
import com.example.util.InterviewReminderScheduler
import com.example.util.OfflineSyncManager
import com.example.util.PdfExportHelper
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

private const val TAG = "ResumeViewModel"

sealed interface ResumeUiState {
    data object Idle : ResumeUiState
    data class Analyzing(val statusMessage: String) : ResumeUiState
    data class Success(val result: ResumeAnalysisResult) : ResumeUiState
    data class Error(val message: String) : ResumeUiState
}

class ResumeViewModel(val repository: ResumeRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<ResumeUiState>(ResumeUiState.Idle)
    val uiState: StateFlow<ResumeUiState> = _uiState.asStateFlow()

    // Resume input fields
    val resumeInputText = MutableStateFlow("")
    val targetRoleInput = MutableStateFlow("")
    val experienceLevelInput = MutableStateFlow("Mid-Senior Level")

    // Active Tab in Analysis View
    val activeDetailTab = MutableStateFlow(0)

    // Salary estimation state for dynamic recalculation
    val dynamicSalaryState = MutableStateFlow<SalaryEstimation?>(null)
    val isSalaryLoading = MutableStateFlow(false)

    // Course & certification recommendations based on skill gaps
    val recommendedCourses = MutableStateFlow<List<CourseRecommendation>>(emptyList())
    val isCoursesLoading = MutableStateFlow(false)
    val courseRecommendationSource = MutableStateFlow("Curated Benchmark Catalog")
    val courseRecommendationError = MutableStateFlow<String?>(null)
    val savedCourseIds = MutableStateFlow<Set<String>>(emptySet())
    val completedCourseSkills = MutableStateFlow<Set<String>>(emptySet())

    // Discovered job opportunities & personalization filters
    val discoveredJobs = MutableStateFlow<List<JobOpportunity>>(emptyList())
    val isJobsLoading = MutableStateFlow(false)
    val jobDiscoveryUiState = MutableStateFlow<JobDiscoveryUiState>(JobDiscoveryUiState.Idle)
    val jobDiscoverySourceBadge = MutableStateFlow<String?>(null)
    val jobDiscoveryError = MutableStateFlow<String?>(null)
    val jobDiscoveryFilterState = MutableStateFlow(JobDiscoveryFilterState())
    val filteredDiscoveredJobs: StateFlow<List<JobOpportunity>> = combine(
        discoveredJobs,
        jobDiscoveryFilterState
    ) { jobs, filter ->
        JobFilterMatcher.filterJobOpportunities(jobs, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Career Advice based on industry trends (initialized immediately so UI is never blank)
    val careerAdviceTips = MutableStateFlow<List<com.example.data.model.CareerAdviceTip>>(
        repository.getDefaultCareerAdvice("Technology")
    )
    val isCareerAdviceLoading = MutableStateFlow(false)
    val selectedAdviceIndustry = MutableStateFlow("Technology")

    // Saved History stream from Room
    val savedAnalyses: StateFlow<List<ResumeAnalysisResult>> = repository.getAllSavedAnalyses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Saved Salary Estimate History stream from Room
    val salaryEstimateHistory: StateFlow<List<SalaryEstimateRecord>> = repository.getAllSalaryEstimates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Persisted User Profile & Relational Analyses streams from Room (UserProfileDao)
    val userProfile: StateFlow<UserProfileEntity?> = repository.getPrimaryUserProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val profileWithAnalyses: StateFlow<UserProfileWithAnalyses?> = repository.getPrimaryUserProfileWithAnalyses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Resume Parser state & Room database persistence
    val parsedResumeState = MutableStateFlow<ParsedResumeData?>(null)
    val isParsingResume = MutableStateFlow(false)
    val parseStatusMessage = MutableStateFlow<String?>(null)
    val lastExportedParsedPdfFile = MutableStateFlow<File?>(null)
    val parsedPdfExportStatus = MutableStateFlow<String?>(null)

    // Saved Parsed Resumes stream from Room
    val savedParsedResumes: StateFlow<List<ParsedResumeData>> = repository.getAllParsedResumes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Scheduled Mock Interviews stream from Room
    val scheduledInterviews: StateFlow<List<ScheduledInterview>> = repository.getAllScheduledInterviews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Voice-to-Text Notes stream from Room
    val voiceNotes: StateFlow<List<VoiceNote>> = repository.getAllVoiceNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Salary Estimator interactive state
    val salaryEstimatorRole = MutableStateFlow("Senior Software Engineer")
    val salaryEstimatorExperience = MutableStateFlow("Mid Level (3-5 Yrs)")
    val salaryEstimatorLocation = MutableStateFlow("United States (Remote)")
    val salaryEstimatorJobTitles = MutableStateFlow<List<String>>(emptyList())
    val salaryEstimatorSkills = MutableStateFlow<List<String>>(
        listOf("Kotlin", "Cloud Architecture", "Distributed Systems", "Jetpack Compose", "REST APIs")
    )
    val salaryEstimatorResult = MutableStateFlow<SalaryEstimation?>(null)
    val salaryEstimatorSourceBadge = MutableStateFlow<String?>(null)
    val isSalaryEstimatorLoading = MutableStateFlow(false)
    val salaryEstimatorUiState = MutableStateFlow<SalaryEstimatorUiState>(SalaryEstimatorUiState.Idle)

    // Standalone Fake vs Real Resume Authenticity Check state
    val authenticityCheckResult = MutableStateFlow<ResumeAuthenticityResult?>(null)
    val isCheckingAuthenticity = MutableStateFlow(false)

    // External JobSearch API state
    val externalJobs = MutableStateFlow<List<ExternalJobPosting>>(emptyList())
    val isExternalJobsLoading = MutableStateFlow(false)
    val externalJobsError = MutableStateFlow<String?>(null)
    val jobSearchQuery = MutableStateFlow("")
    val filteredExternalJobs: StateFlow<List<ExternalJobPosting>> = combine(
        externalJobs,
        jobDiscoveryFilterState
    ) { jobs, filter ->
        JobFilterMatcher.filterExternalJobs(jobs, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // SkillGapAnalysis state (compares user skills vs JobSearch target role)
    val selectedGapJobTitle = MutableStateFlow("Senior Software Engineer")
    val selectedGapCompanyName = MutableStateFlow("")
    val userSkillSetForGap = MutableStateFlow<List<String>>(
        listOf("Kotlin", "Git", "REST APIs", "SQL")
    )
    val targetRequiredSkillsForGap = MutableStateFlow<List<String>>(
        listOf("Kotlin", "Jetpack Compose", "Coroutines", "CI/CD", "AWS", "System Design")
    )
    val gapMatchedSkills = MutableStateFlow<List<String>>(emptyList())
    val gapMissingSkills = MutableStateFlow<List<String>>(emptyList())

    // Recommended Skills to Learn (multi-target-job-title comparison)
    val recommendedTargetJobTitles = MutableStateFlow<List<String>>(
        listOf("Senior Software Engineer", "Full Stack Engineer")
    )
    val availableTargetJobTitles = MutableStateFlow<List<String>>(
        listOf(
            "Senior Software Engineer",
            "Senior Android Engineer",
            "Full Stack Engineer",
            "AI / ML Engineer",
            "DevOps / SRE",
            "Product Manager"
        )
    )

    // Live SmartTips state (as user types)
    val smartTips = MutableStateFlow<List<SmartTipItem>>(emptyList())
    val isSmartTipsLoading = MutableStateFlow(false)

    // Offline Sync Manager & Queue
    private val syncManager = OfflineSyncManager(repository.appContext)
    val isOnline: StateFlow<Boolean> = syncManager.isOnline
    val pendingSyncItems: StateFlow<List<PendingSyncItem>> = repository.getAllPendingSyncItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val isSyncing = MutableStateFlow(false)
    val syncStatusMessage = MutableStateFlow<String?>(null)

    // Resume Versions & Diff
    val resumeVersions: StateFlow<List<ResumeVersionItem>> = repository.getAllResumeVersions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Job Application Tracker
    val jobApplications: StateFlow<List<JobApplicationItem>> = repository.getAllJobApplications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Mock Interview Performance History
    val interviewHistory: StateFlow<List<InterviewSessionRecord>> = repository.getAllInterviewSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Career Milestones Badge System
    val careerMilestones: StateFlow<List<CareerMilestoneItem>> = repository.getAllCareerMilestones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResumeQualityEngine.defaultMilestones())

    // Daily Tip Notifications Toggle
    val dailyTipsEnabled: StateFlow<Boolean> = DailyResumeTipWorker.dailyTipsEnabledFlow(repository.appContext)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // 24/7 AI Career Coach Chat
    val coachMessages = MutableStateFlow(
        listOf(
            CareerCoachMessage(
                isUser = false,
                text = "Hi! I'm your 24/7 AI Career Coach. Ask me anything about your resume score, bullet rewrites, salary negotiation, or interview prep."
            )
        )
    )
    val isCoachResponding = MutableStateFlow(false)

    // Industry Tags / Keywords
    val industryTags = MutableStateFlow<List<String>>(emptyList())
    val isTagsLoading = MutableStateFlow(false)

    // Cover Letter Generator
    val coverLetterDraft = MutableStateFlow<CoverLetterDraft?>(null)
    val isGeneratingCoverLetter = MutableStateFlow(false)

    // Salary Negotiation Coach
    val negotiationScripts = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val isNegotiationLoading = MutableStateFlow(false)

    // Interview Flashcards & Prep Checklist
    val interviewFlashcards = MutableStateFlow<List<InterviewFlashcard>>(emptyList())
    val isFlashcardsLoading = MutableStateFlow(false)
    val prepChecklist = MutableStateFlow<List<InterviewChecklistItem>>(emptyList())
    val isChecklistLoading = MutableStateFlow(false)

    // Phased Learning Roadmap
    val learningRoadmap = MutableStateFlow<List<LearningRoadmapStep>>(
        ResumeQualityEngine.buildLearningRoadmap("Senior Software Engineer", listOf("System Design", "Kubernetes", "Observability", "CI/CD"))
    )
    val isRoadmapLoading = MutableStateFlow(false)

    // A/B Resume Split Test
    val abTestResults = MutableStateFlow<Pair<AbTestVariationResult, AbTestVariationResult>?>(null)
    val isAbTesting = MutableStateFlow(false)

    // Export Customization Preferences
    val exportOptions = MutableStateFlow(ExportCustomizationOptions())

    // LinkedIn OAuth 2.0 & Sync Summary State (backed by EncryptedSharedPreferences)
    private val linkedInTokenStorage by lazy { LinkedInTokenStorage(repository.appContext) }
    val linkedInAuthState = MutableStateFlow(LinkedInAuthState())
    val linkedInSyncedProfile = MutableStateFlow<LinkedInSyncedProfile?>(null)
    val linkedInImportSelection = MutableStateFlow(LinkedInImportSelection())
    val isLinkedInSyncing = MutableStateFlow(false)
    val shouldOpenLinkedInSyncSummary = MutableStateFlow(false)

    // AI Audio Mock Interview state
    val audioInterviewQuestions = MutableStateFlow<List<InterviewQuestion>>(emptyList())
    val isLoadingAudioQuestions = MutableStateFlow(false)
    val audioEvaluationState = MutableStateFlow<AudioEvaluationUiState>(AudioEvaluationUiState.Idle)
    val audioEvaluationHistory = MutableStateFlow<List<AudioInterviewFeedback>>(emptyList())

    // Front-Camera Video Mock Interview state
    val videoEvaluationState = MutableStateFlow<VideoEvaluationUiState>(VideoEvaluationUiState.Idle)
    val videoEvaluationHistory = MutableStateFlow<List<VideoInterviewFeedback>>(emptyList())

    init {
        linkedInTokenStorage.loadSession()?.let { restoredSession ->
            linkedInAuthState.value = restoredSession
        }
        viewModelScope.launch {
            repository.seedDefaultMilestones()
        }
        syncManager.startMonitoring {
            triggerManualSync()
        }
        refreshCareerAdvice("Technology")
        recomputeSkillGaps()
        recommendedCourses.value = RoleResumeAnalyzerEngine.getRoleMatchedCourses(
            targetRole = selectedGapJobTitle.value,
            skillGaps = gapMissingSkills.value,
            matchedSkills = gapMatchedSkills.value,
            experienceLevel = experienceLevelInput.value
        )
        observeRealtimeSmartTips()
    }

    override fun onCleared() {
        syncManager.stopMonitoring()
        super.onCleared()
    }

    @OptIn(FlowPreview::class)
    private fun observeRealtimeSmartTips() {
        viewModelScope.launch {
            combine(resumeInputText, targetRoleInput) { text, role -> text.trim() to role.trim() }
                .distinctUntilChanged()
                .debounce(1100L)
                .collectLatest { (text, role) ->
                    if (text.length < 35) {
                        smartTips.value = emptyList()
                        isSmartTipsLoading.value = false
                        return@collectLatest
                    }
                    isSmartTipsLoading.value = true
                    try {
                        smartTips.value = repository.generateRealtimeSmartTips(text, role)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "SmartTips observer error: ${e.message}")
                    } finally {
                        isSmartTipsLoading.value = false
                    }
                }
        }
    }

    fun searchExternalJobs(
        query: String = jobSearchQuery.value.ifBlank { targetRoleInput.value },
        candidateSkills: List<String> = userSkillSetForGap.value
    ) {
        val searchTerm = query.trim().ifBlank { candidateSkills.firstOrNull() ?: "Software Engineer" }
        val previousQuery = jobSearchQuery.value.trim()
        jobSearchQuery.value = searchTerm
        if (!previousQuery.equals(searchTerm, ignoreCase = true)) {
            externalJobs.value = emptyList()
        }
        viewModelScope.launch {
            isExternalJobsLoading.value = true
            externalJobsError.value = null
            try {
                val res = repository.searchExternalJobPostings(searchTerm, candidateSkills)
                res.onSuccess { list ->
                    externalJobs.value = list
                }.onFailure { err ->
                    externalJobsError.value = err.message ?: "Unable to fetch live jobs right now."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                externalJobsError.value = e.message ?: "Job search error."
            } finally {
                isExternalJobsLoading.value = false
            }
        }
    }

    fun analyzeSkillGapForJob(job: ExternalJobPosting, currentSkills: List<String> = userSkillSetForGap.value) {
        selectedGapJobTitle.value = job.title
        selectedGapCompanyName.value = job.companyName
        userSkillSetForGap.value = currentSkills.ifEmpty { RoleResumeAnalyzerEngine.extractGeneralSkills(resumeInputText.value) }
        targetRequiredSkillsForGap.value = job.requiredSkills
        recomputeSkillGaps()
        loadCoursesForGaps(job.title, gapMissingSkills.value)
    }

    fun analyzeSkillGapForRole(roleTitle: String, requiredSkills: List<String>, currentSkills: List<String>) {
        selectedGapJobTitle.value = roleTitle
        selectedGapCompanyName.value = ""
        userSkillSetForGap.value = currentSkills
        targetRequiredSkillsForGap.value = requiredSkills
        recomputeSkillGaps()
        loadCoursesForGaps(roleTitle, gapMissingSkills.value)
    }

    private fun recomputeSkillGaps() {
        val current = userSkillSetForGap.value
        val required = targetRequiredSkillsForGap.value
        val matched = required.filter { req ->
            current.any { cand ->
                cand.equals(req, true) || cand.contains(req, true) || req.contains(cand, true)
            }
        }
        val missing = required.filter { req -> matched.none { it.equals(req, true) } }
        gapMatchedSkills.value = matched
        gapMissingSkills.value = missing
    }

    fun toggleTargetJobTitleForComparison(title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        val current = recommendedTargetJobTitles.value
        val alreadySelected = current.any { it.equals(clean, ignoreCase = true) }
        val updated = if (alreadySelected) {
            if (current.size > 1) current.filterNot { it.equals(clean, ignoreCase = true) } else current
        } else {
            (current + clean).distinctBy { it.lowercase() }
        }
        recommendedTargetJobTitles.value = updated
    }

    fun addTargetJobTitleForComparison(title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        availableTargetJobTitles.value = (listOf(clean) + availableTargetJobTitles.value)
            .distinctBy { it.lowercase() }
        if (recommendedTargetJobTitles.value.none { it.equals(clean, ignoreCase = true) }) {
            recommendedTargetJobTitles.value = (recommendedTargetJobTitles.value + clean)
                .distinctBy { it.lowercase() }
        }
    }

    fun markRecommendedSkillAsLearned(skillName: String) {
        val clean = skillName.trim()
        if (clean.isBlank()) return
        val updated = (userSkillSetForGap.value + clean).distinctBy { it.lowercase() }
        userSkillSetForGap.value = updated
        val currentParsed = parsedResumeState.value
        if (currentParsed != null && currentParsed.technicalSkills.none { it.equals(clean, true) }) {
            parsedResumeState.value = currentParsed.copy(
                technicalSkills = (currentParsed.technicalSkills + clean).distinctBy { it.lowercase() }
            )
        }
        recomputeSkillGaps()
        if (discoveredJobs.value.isNotEmpty() || activeDetailTab.value == 6) {
            loadJobOpportunities(
                resumeText = resumeInputText.value,
                targetRole = targetRoleInput.value.ifBlank { selectedGapJobTitle.value },
                resumeSkills = resolvedCandidateSkills(resumeInputText.value),
                experienceLevel = resolvedCandidateExperienceLevel()
            )
        }
    }

    private fun syncRecommendedTargetJobTitles(titles: List<String>) {
        val cleanTitles = titles.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        if (cleanTitles.isEmpty()) return
        availableTargetJobTitles.value = (cleanTitles + availableTargetJobTitles.value)
            .distinctBy { it.lowercase() }
            .take(10)
        recommendedTargetJobTitles.value = cleanTitles.take(3)
    }

    fun refreshCareerAdvice(industry: String = selectedAdviceIndustry.value) {
        selectedAdviceIndustry.value = industry
        viewModelScope.launch {
            isCareerAdviceLoading.value = true
            try {
                val tips = repository.fetchCareerAdvice(industry)
                if (tips.isNotEmpty()) {
                    careerAdviceTips.value = tips
                }
            } catch (e: Exception) {
                Log.w(TAG, "Notice: using verified curated career advice: ${e.message}")
            } finally {
                isCareerAdviceLoading.value = false
            }
        }
    }

    fun parseAndSaveResume(text: String = resumeInputText.value) {
        val input = text.trim()
        if (input.length < 25) {
            parseStatusMessage.value = "Please enter or paste resume text with at least skills or experience."
            return
        }
        viewModelScope.launch {
            isParsingResume.value = true
            parseStatusMessage.value = "Extracting skills and work experience..."
            try {
                val parsed = repository.parseResumeAndSaveToRoom(input)
                parsedResumeState.value = parsed
                parseStatusMessage.value = "Extracted and saved to Room database!"
                if (parsed.technicalSkills.isNotEmpty()) {
                    val titles = RoleResumeAnalyzerEngine.extractResumeJobTitles(input, parsed)
                    val normalizedExp = normalizeExperienceLevel(parsed.yearsOfExperience.ifBlank { experienceLevelInput.value })
                    val extractedLoc = RoleResumeAnalyzerEngine.extractLocationFromResume(input, parsed)
                        .ifBlank { userProfile.value?.location.orEmpty() }
                        .ifBlank { salaryEstimatorLocation.value }
                    if (targetRoleInput.value.isBlank() && parsed.targetRole.isNotBlank()) {
                        targetRoleInput.value = parsed.targetRole
                    }
                    salaryEstimatorSkills.value = parsed.technicalSkills
                    salaryEstimatorRole.value = parsed.targetRole
                    if (parsed.yearsOfExperience.isNotBlank()) {
                        experienceLevelInput.value = normalizedExp
                    }
                    salaryEstimatorExperience.value = normalizedExp
                    salaryEstimatorLocation.value = extractedLoc
                    salaryEstimatorJobTitles.value = titles
                    calculateSalaryEstimateFromExternalApi(
                        parsedExperience = parsed.yearsOfExperience.ifBlank { normalizedExp },
                        location = extractedLoc,
                        role = parsed.targetRole,
                        skills = parsed.technicalSkills,
                        jobTitles = titles,
                        parsedResume = parsed
                    )

                    // Also sync JobSearch, SkillGapAnalysis & Recommended Skills Target Titles
                    val combinedParsedSkills = (parsed.technicalSkills + parsed.softSkills).distinctBy { it.lowercase() }
                    userSkillSetForGap.value = combinedParsedSkills
                    selectedGapJobTitle.value = parsed.targetRole
                    val benchmark = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                        targetRoleHint = parsed.targetRole,
                        resumeText = input,
                        explicitUserSkills = combinedParsedSkills
                    )
                    targetRequiredSkillsForGap.value = benchmark.industryBenchmarks.map { it.skillName }
                    recomputeSkillGaps()
                    jobSearchQuery.value = parsed.targetRole
                    syncRecommendedTargetJobTitles(listOf(parsed.targetRole) + titles)
                    searchExternalJobs(parsed.targetRole, combinedParsedSkills)
                    loadCoursesForGaps(parsed.targetRole, gapMissingSkills.value)
                    loadJobOpportunities(
                        resumeText = input,
                        targetRole = parsed.targetRole,
                        resumeSkills = combinedParsedSkills,
                        experienceLevel = normalizedExp
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Parsing failed: ${e.message}", e)
                parseStatusMessage.value = "Extraction notice: ${e.localizedMessage}"
            } finally {
                isParsingResume.value = false
            }
        }
    }

    fun deleteParsedResume(id: String) {
        viewModelScope.launch {
            repository.deleteParsedResume(id)
        }
    }

    /**
     * Optimizes the current (or supplied) ParsedResumeData and writes a formatted PDF document
     * to app cache ready for viewing, downloading, or sharing.
     */
    fun exportOptimizedParsedResumePdf(
        context: Context,
        parsedResume: ParsedResumeData? = parsedResumeState.value,
        options: ExportCustomizationOptions = exportOptions.value
    ): Result<File> {
        val data = parsedResume
            ?: return Result.failure(IllegalStateException("Parse or scan a resume first to export a PDF."))
        val pdfFile = PdfExportHelper.exportOptimizedParsedResumeToPdf(
            context = context,
            parsedResume = data,
            options = options
        )
        return if (pdfFile != null && pdfFile.exists()) {
            lastExportedParsedPdfFile.value = pdfFile
            val kb = (pdfFile.length() / 1024L).coerceAtLeast(1L)
            parsedPdfExportStatus.value = "Prepared ${options.templateStyle.label} PDF (${kb} KB)"
            Result.success(pdfFile)
        } else {
            parsedPdfExportStatus.value = "Could not generate optimized PDF."
            Result.failure(IllegalStateException("PDF generation failed."))
        }
    }

    /**
     * Generates an optimized PDF from ParsedResumeData and writes it cleanly to a user-selected
     * Storage Access Framework document URI for downloading.
     */
    fun downloadOptimizedParsedResumePdfToUri(
        context: Context,
        destinationUri: Uri,
        parsedResume: ParsedResumeData? = parsedResumeState.value,
        options: ExportCustomizationOptions = exportOptions.value
    ): Result<Long> {
        val exportResult = exportOptimizedParsedResumePdf(context, parsedResume, options)
        val file = exportResult.getOrElse { return Result.failure(it) }
        return PdfExportHelper.savePdfToUri(context, file, destinationUri).onSuccess { bytes ->
            val kb = (bytes / 1024L).coerceAtLeast(1L)
            parsedPdfExportStatus.value = "Downloaded optimized resume PDF (${kb} KB)."
        }.onFailure { err ->
            parsedPdfExportStatus.value = "Download failed: ${err.localizedMessage}"
        }
    }

    /**
     * Generates an optimized PDF from ParsedResumeData and launches the Android Share sheet.
     */
    fun shareOptimizedParsedResumePdf(
        context: Context,
        parsedResume: ParsedResumeData? = parsedResumeState.value,
        options: ExportCustomizationOptions = exportOptions.value
    ): Boolean {
        val exportResult = exportOptimizedParsedResumePdf(context, parsedResume, options)
        val file = exportResult.getOrNull() ?: return false
        val name = parsedResume?.candidateName?.ifBlank { "Candidate" } ?: "Candidate"
        PdfExportHelper.sharePdf(
            context = context,
            file = file,
            subject = "$name - Optimized Resume (${options.templateStyle.label})"
        )
        parsedPdfExportStatus.value = "Opened share sheet for ${file.name}"
        return true
    }

    fun resolvedRecommendedRolesForSalary(
        role: String = salaryEstimatorRole.value.ifBlank { targetRoleInput.value },
        skills: List<String> = resolvedCandidateSkills()
    ): List<String> {
        val derived = RoleResumeAnalyzerEngine.recommendAdjacentRolesForResume(
            resumeText = resumeInputText.value,
            targetRole = role,
            resumeJobTitles = salaryEstimatorJobTitles.value,
            explicitSkills = skills
        )
        return (listOf(role) + recommendedTargetJobTitles.value + derived)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(4)
    }

    fun analyzeResumeSalaryDashboard(
        role: String = salaryEstimatorRole.value.ifBlank { targetRoleInput.value }.ifBlank { "Senior Software Engineer" },
        experienceLevel: String = resolvedCandidateExperienceLevel(),
        location: String = salaryEstimatorLocation.value,
        recommendedRoles: List<String> = resolvedRecommendedRolesForSalary(role)
    ) {
        val raw = resumeInputText.value
        val parsed = parsedResumeState.value
        val skills = resolvedCandidateSkills(raw)
        val titles = RoleResumeAnalyzerEngine.extractResumeJobTitles(raw, parsed)
            .ifEmpty { salaryEstimatorJobTitles.value }
        syncRecommendedTargetJobTitles(recommendedRoles)
        querySalaryEstimator(
            role = role,
            skills = skills,
            experienceLevel = experienceLevel,
            jobTitles = titles,
            location = location,
            recommendedRoles = recommendedRoles
        )
    }

    fun querySalaryEstimator(
        role: String,
        skills: List<String>,
        experienceLevel: String = salaryEstimatorExperience.value,
        jobTitles: List<String> = salaryEstimatorJobTitles.value,
        location: String = salaryEstimatorLocation.value,
        recommendedRoles: List<String> = resolvedRecommendedRolesForSalary(role, skills)
    ) {
        val resolvedLoc = location.trim().ifBlank { salaryEstimatorLocation.value }
        val normalizedExp = normalizeExperienceLevel(experienceLevel)
        salaryEstimatorRole.value = role
        salaryEstimatorSkills.value = skills
        salaryEstimatorExperience.value = normalizedExp
        salaryEstimatorLocation.value = resolvedLoc
        salaryEstimatorJobTitles.value = jobTitles
        viewModelScope.launch {
            isSalaryEstimatorLoading.value = true
            salaryEstimatorUiState.value = SalaryEstimatorUiState.Loading
            try {
                val result = repository.estimateRealtimeMarketSalaryWithGemini(
                    role = role,
                    experienceLevel = normalizedExp,
                    skills = skills,
                    resumeJobTitles = jobTitles,
                    resumeTextSnippet = resumeInputText.value,
                    location = resolvedLoc,
                    recommendedRoles = recommendedRoles
                )
                result.onSuccess { estimate ->
                    val badge = "Gemini 4 Hydrogen • Search Grounded • $resolvedLoc"
                    salaryEstimatorResult.value = estimate
                    salaryEstimatorSourceBadge.value = badge
                    salaryEstimatorUiState.value = SalaryEstimatorUiState.Success(estimate, badge)
                }.onFailure { err ->
                    Log.e(TAG, "Gemini salary estimator query failed: ${err.message}", err)
                    salaryEstimatorUiState.value = SalaryEstimatorUiState.Error(
                        err.localizedMessage ?: "Failed to fetch live search-grounded market salary estimate."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Salary estimator query failed: ${e.message}", e)
                salaryEstimatorUiState.value = SalaryEstimatorUiState.Error(
                    e.localizedMessage ?: "Failed to fetch live search-grounded market salary estimate."
                )
            } finally {
                isSalaryEstimatorLoading.value = false
            }
        }
    }

    /**
     * Calculates a salary estimate by passing parsed experience and geographic location
     * directly to the external market salary estimation API.
     */
    fun calculateSalaryEstimateFromExternalApi(
        parsedExperience: String = parsedResumeState.value?.yearsOfExperience?.takeIf { it.isNotBlank() }
            ?: salaryEstimatorExperience.value,
        location: String = salaryEstimatorLocation.value,
        role: String = salaryEstimatorRole.value,
        skills: List<String> = salaryEstimatorSkills.value,
        jobTitles: List<String> = salaryEstimatorJobTitles.value,
        parsedResume: ParsedResumeData? = parsedResumeState.value
    ) {
        val resolvedLoc = location.trim().ifBlank { "United States (Remote)" }
        val normalizedExp = normalizeExperienceLevel(parsedExperience)
        salaryEstimatorRole.value = role
        salaryEstimatorSkills.value = skills
        salaryEstimatorExperience.value = normalizedExp
        salaryEstimatorLocation.value = resolvedLoc
        salaryEstimatorJobTitles.value = jobTitles
        viewModelScope.launch {
            isSalaryEstimatorLoading.value = true
            salaryEstimatorUiState.value = SalaryEstimatorUiState.Loading
            try {
                val estimate = repository.calculateSalaryEstimateFromExternalApi(
                    parsedExperience = parsedExperience.ifBlank { normalizedExp },
                    location = resolvedLoc,
                    role = role,
                    skills = skills,
                    resumeJobTitles = jobTitles,
                    parsedResume = parsedResume
                )
                val badge = "External Salary API • $resolvedLoc"
                salaryEstimatorResult.value = estimate
                salaryEstimatorSourceBadge.value = badge
                salaryEstimatorUiState.value = SalaryEstimatorUiState.Success(estimate, badge)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "External Salary API calculation failed: ${e.message}", e)
                salaryEstimatorUiState.value = SalaryEstimatorUiState.Error(
                    e.localizedMessage ?: "External salary estimation failed."
                )
            } finally {
                isSalaryEstimatorLoading.value = false
            }
        }
    }

    fun syncSalaryEstimatorFromResume() {
        val parsed = parsedResumeState.value
        val raw = resumeInputText.value
        val titles = RoleResumeAnalyzerEngine.extractResumeJobTitles(raw, parsed)
        val detectedSkills = when {
            parsed != null && parsed.technicalSkills.isNotEmpty() -> parsed.technicalSkills
            raw.isNotBlank() -> RoleResumeAnalyzerEngine.extractGeneralSkills(raw)
            else -> salaryEstimatorSkills.value
        }.ifEmpty { salaryEstimatorSkills.value }
        val resolvedRole = targetRoleInput.value.trim()
            .ifBlank { parsed?.targetRole.orEmpty() }
            .ifBlank { titles.firstOrNull().orEmpty() }
            .ifBlank { salaryEstimatorRole.value }
        val rawParsedExp = parsed?.yearsOfExperience?.takeIf { it.isNotBlank() } ?: experienceLevelInput.value
        val resolvedExp = normalizeExperienceLevel(rawParsedExp)
        val resolvedLoc = RoleResumeAnalyzerEngine.extractLocationFromResume(raw, parsed)
            .ifBlank { userProfile.value?.location?.takeIf { it.isNotBlank() }.orEmpty() }
            .ifBlank { linkedInSyncedProfile.value?.location?.takeIf { it.isNotBlank() }.orEmpty() }
            .ifBlank { salaryEstimatorLocation.value }

        salaryEstimatorJobTitles.value = titles
        salaryEstimatorExperience.value = resolvedExp
        salaryEstimatorLocation.value = resolvedLoc
        salaryEstimatorRole.value = resolvedRole
        salaryEstimatorSkills.value = detectedSkills
        syncRecommendedTargetJobTitles(
            listOf(resolvedRole) + titles + RoleResumeAnalyzerEngine.recommendAdjacentRolesForResume(
                resumeText = raw,
                targetRole = resolvedRole,
                resumeJobTitles = titles,
                explicitSkills = detectedSkills
            )
        )
        calculateSalaryEstimateFromExternalApi(
            parsedExperience = rawParsedExp,
            location = resolvedLoc,
            role = resolvedRole,
            skills = detectedSkills,
            jobTitles = titles,
            parsedResume = parsed
        )
    }

    fun applySavedSalaryEstimate(record: SalaryEstimateRecord) {
        salaryEstimatorRole.value = record.targetRole
        salaryEstimatorExperience.value = record.experienceLevel
        salaryEstimatorLocation.value = record.location
        val estimate = SalaryEstimation(
            currency = record.currency,
            minSalary = record.minSalary,
            medianSalary = record.medianSalary,
            maxSalary = record.maxSalary,
            demandLevel = record.demandLevel,
            topPayingSkills = record.topPayingSkills,
            marketInsight = record.marketInsight,
            yoyTrendPercent = record.yoyTrendPercent,
            percentile25Salary = record.percentile25Salary,
            percentile75Salary = record.percentile75Salary,
            dataTimestampLabel = record.sourceBadge
        )
        val badge = "${record.sourceBadge} • ${record.location}"
        salaryEstimatorResult.value = estimate
        salaryEstimatorSourceBadge.value = badge
        salaryEstimatorUiState.value = SalaryEstimatorUiState.Success(estimate, badge)
    }

    fun deleteSalaryEstimateRecord(id: String) {
        viewModelScope.launch {
            repository.deleteSalaryEstimate(id)
        }
    }

    fun clearSalaryEstimateHistory() {
        viewModelScope.launch {
            repository.clearSalaryEstimates()
        }
    }

    private fun normalizeExperienceLevel(raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("executive") || lower.contains("director") || lower.contains("vp") -> "Executive / Director"
            lower.contains("lead") || lower.contains("principal") || lower.contains("staff") || lower.contains("9+") || lower.contains("10+") -> "Lead / Principal (9+ Yrs)"
            lower.contains("senior") || lower.contains("6-8") || lower.contains("7") || lower.contains("8") -> "Senior (6-8 Yrs)"
            lower.contains("entry") || lower.contains("junior") || lower.contains("0-2") || lower.contains("1 ") -> "Entry Level (0-2 Yrs)"
            else -> "Mid Level (3-5 Yrs)"
        }
    }

    fun addSalarySkill(skill: String) {
        val trimmed = skill.trim()
        if (trimmed.isNotBlank() && !salaryEstimatorSkills.value.contains(trimmed)) {
            val updated = salaryEstimatorSkills.value + trimmed
            salaryEstimatorSkills.value = updated
            querySalaryEstimator(
                role = salaryEstimatorRole.value,
                skills = updated,
                experienceLevel = salaryEstimatorExperience.value,
                jobTitles = salaryEstimatorJobTitles.value,
                location = salaryEstimatorLocation.value
            )
        }
    }

    fun removeSalarySkill(skill: String) {
        val updated = salaryEstimatorSkills.value.filter { it != skill }
        salaryEstimatorSkills.value = updated
        querySalaryEstimator(
            role = salaryEstimatorRole.value,
            skills = updated,
            experienceLevel = salaryEstimatorExperience.value,
            jobTitles = salaryEstimatorJobTitles.value,
            location = salaryEstimatorLocation.value
        )
    }

    fun runStandaloneAuthenticityCheck(text: String = resumeInputText.value) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            authenticityCheckResult.value = ResumeAuthenticityDetector.evaluateForensically("")
            return
        }
        authenticityCheckResult.value = ResumeAuthenticityDetector.evaluateForensically(trimmed)
        viewModelScope.launch {
            isCheckingAuthenticity.value = true
            try {
                authenticityCheckResult.value = repository.checkResumeAuthenticity(trimmed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Standalone authenticity check fallback used: ${e.message}")
            } finally {
                isCheckingAuthenticity.value = false
            }
        }
    }

    fun saveVoiceNote(
        title: String,
        content: String,
        category: String = "Interview Prep",
        durationSeconds: Int = 0
    ) {
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) return
        val noteTitle = title.trim().ifBlank { "Voice Note (${category})" }
        viewModelScope.launch {
            repository.saveVoiceNote(
                VoiceNote(
                    title = noteTitle,
                    content = cleanContent,
                    category = category,
                    durationSeconds = durationSeconds
                )
            )
        }
    }

    fun deleteVoiceNote(id: String) {
        viewModelScope.launch {
            repository.deleteVoiceNote(id)
        }
    }

    fun appendNoteToResume(content: String) {
        val clean = content.trim()
        if (clean.isBlank()) return
        val current = resumeInputText.value.trimEnd()
        resumeInputText.value = if (current.isBlank()) clean else "$current\n$clean"
    }

    fun updateResumeText(text: String) {
        resumeInputText.value = text
    }

    fun updateTargetRole(role: String) {
        targetRoleInput.value = role
        val trimmed = role.trim()
        if (trimmed.isNotBlank()) {
            selectedGapJobTitle.value = trimmed
            salaryEstimatorRole.value = trimmed
            if (!jobSearchQuery.value.trim().equals(trimmed, ignoreCase = true)) {
                jobSearchQuery.value = trimmed
                externalJobs.value = emptyList()
            }
            val currentSkills = resolvedCandidateSkills(resumeInputText.value)
            if (currentSkills.isNotEmpty()) {
                userSkillSetForGap.value = currentSkills
            }
            val benchmark = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                targetRoleHint = trimmed,
                resumeText = resumeInputText.value,
                explicitUserSkills = currentSkills
            )
            targetRequiredSkillsForGap.value = benchmark.industryBenchmarks.map { it.skillName }
            recomputeSkillGaps()
        }
    }

    fun updateExperienceLevel(level: String) {
        experienceLevelInput.value = level
    }

    fun updateJobDiscoveryFilter(updated: JobDiscoveryFilterState) {
        jobDiscoveryFilterState.value = updated
    }

    fun resetJobDiscoveryFilters() {
        jobDiscoveryFilterState.value = JobDiscoveryFilterState()
    }

    fun syncSkillGapsAndCoursesFromResume(
        resumeText: String = resumeInputText.value,
        targetRole: String = targetRoleInput.value.ifBlank { selectedGapJobTitle.value }
    ) {
        val cleanRole = targetRole.trim().ifBlank { "Senior Software Engineer" }
        val extracted = RoleResumeAnalyzerEngine.extractGeneralSkills(resumeText)
        val mergedSkills = (parsedResumeState.value?.technicalSkills.orEmpty() +
            parsedResumeState.value?.softSkills.orEmpty() +
            extracted +
            userSkillSetForGap.value)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        if (mergedSkills.isNotEmpty()) {
            userSkillSetForGap.value = mergedSkills
        }
        selectedGapJobTitle.value = cleanRole
        selectedGapCompanyName.value = ""
        val benchmark = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
            targetRoleHint = cleanRole,
            resumeText = resumeText,
            explicitUserSkills = mergedSkills
        )
        val cleanGaps = RoleResumeAnalyzerEngine.extractCleanSkillGaps(
            targetRole = cleanRole,
            resumeText = resumeText,
            explicitUserSkills = mergedSkills
        )
        targetRequiredSkillsForGap.value = (benchmark.industryBenchmarks.map { it.skillName } + cleanGaps)
            .distinctBy { it.lowercase() }
            .take(10)
        recomputeSkillGaps()
        recommendedCourses.value = emptyList()
        loadCoursesForGaps(cleanRole, gapMissingSkills.value.ifEmpty { cleanGaps })
    }

    fun loadSample(sample: SampleResume) {
        resumeInputText.value = sample.resumeText
        targetRoleInput.value = sample.targetRole
        experienceLevelInput.value = sample.experienceLevel
        selectedFileName.value = null
        parseStatusMessage.value = null

        val extractedSkills = RoleResumeAnalyzerEngine.extractGeneralSkills(sample.resumeText)
        if (extractedSkills.isNotEmpty()) {
            userSkillSetForGap.value = extractedSkills
        }
        selectedGapJobTitle.value = sample.targetRole
        selectedGapCompanyName.value = ""
        val benchmark = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
            targetRoleHint = sample.targetRole,
            resumeText = sample.resumeText,
            explicitUserSkills = extractedSkills
        )
        targetRequiredSkillsForGap.value = benchmark.industryBenchmarks.map { it.skillName }
        recomputeSkillGaps()
        syncRecommendedTargetJobTitles(
            listOf(sample.targetRole) + RoleResumeAnalyzerEngine.extractResumeJobTitles(sample.resumeText, null)
        )
        externalJobs.value = emptyList()
        jobSearchQuery.value = sample.targetRole
        searchExternalJobs(sample.targetRole, extractedSkills)
        loadJobOpportunities(
            resumeText = sample.resumeText,
            targetRole = sample.targetRole,
            resumeSkills = extractedSkills,
            experienceLevel = sample.experienceLevel
        )
        loadCoursesForGaps(sample.targetRole, gapMissingSkills.value)
        syncSalaryEstimatorFromResume()
    }

    fun clearInput() {
        resumeInputText.value = ""
        selectedFileName.value = null
        parseStatusMessage.value = null
    }

    fun setDetailTab(tabIndex: Int) {
        activeDetailTab.value = tabIndex
    }

    fun resetToInput() {
        _uiState.value = ResumeUiState.Idle
    }

    fun loadCoursesForGaps(
        targetRole: String = selectedGapJobTitle.value,
        skillGaps: List<String> = gapMissingSkills.value
    ) {
        val cleanGaps = RoleResumeAnalyzerEngine.extractCleanSkillGaps(
            targetRole = targetRole,
            resumeText = resumeInputText.value,
            explicitUserSkills = userSkillSetForGap.value
        ).let { fallbackGaps ->
            val filtered = skillGaps
                .map { it.substringBefore("(").trim() }
                .filter {
                    it.length in 2..40 &&
                        !it.contains("absence", true) &&
                        !it.contains("passive", true) &&
                        !it.contains("under-detailed", true)
                }
            if (filtered.isNotEmpty()) filtered.distinctBy { it.lowercase() } else fallbackGaps
        }

        // Immediately show role- & gap-matched recommendations while Gemini refreshes asynchronously
        val immediateCurated = RoleResumeAnalyzerEngine.getRoleMatchedCourses(
            targetRole = targetRole,
            skillGaps = cleanGaps,
            matchedSkills = userSkillSetForGap.value,
            experienceLevel = experienceLevelInput.value
        )
        if (recommendedCourses.value.isEmpty()) {
            recommendedCourses.value = immediateCurated
            courseRecommendationSource.value = "Curated Benchmark Catalog"
        }

        viewModelScope.launch {
            isCoursesLoading.value = true
            courseRecommendationError.value = null
            try {
                val batch = repository.fetchCourseRecommendationsDetailed(
                    targetRole = targetRole,
                    skillGaps = cleanGaps,
                    matchedSkills = userSkillSetForGap.value,
                    experienceLevel = experienceLevelInput.value,
                    resumeText = resumeInputText.value
                )
                recommendedCourses.value = batch.courses
                courseRecommendationSource.value = batch.sourceLabel
                courseRecommendationError.value = batch.errorMessage
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed loading course recommendations: ${e.message}")
                courseRecommendationError.value = e.message ?: "Unable to refresh AI course recommendations."
                if (recommendedCourses.value.isEmpty()) {
                    recommendedCourses.value = immediateCurated
                    courseRecommendationSource.value = "Curated Benchmark Catalog"
                }
            } finally {
                isCoursesLoading.value = false
            }
        }
    }

    fun toggleSaveCourse(courseId: String) {
        val current = savedCourseIds.value
        savedCourseIds.value = if (current.contains(courseId)) current - courseId else current + courseId
    }

    fun completeCourseAndApplySkill(course: CourseRecommendation) {
        val skill = course.skillCovered.trim()
        if (skill.isBlank()) return
        completedCourseSkills.value = completedCourseSkills.value + skill
        markRecommendedSkillAsLearned(skill)
    }

    fun resolvedCandidateSkills(resumeText: String = resumeInputText.value): List<String> {
        val parsed = parsedResumeState.value
        val parsedTech = parsed?.technicalSkills.orEmpty()
        val parsedSoft = parsed?.softSkills.orEmpty()
        val extracted = if (resumeText.isNotBlank()) {
            RoleResumeAnalyzerEngine.extractGeneralSkills(resumeText)
        } else {
            emptyList()
        }
        return (parsedTech + userSkillSetForGap.value + salaryEstimatorSkills.value + extracted + parsedSoft)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    fun resolvedCandidateExperienceLevel(): String {
        val parsedExp = parsedResumeState.value?.yearsOfExperience?.trim().orEmpty()
        val inputExp = experienceLevelInput.value.trim()
        val salaryExp = salaryEstimatorExperience.value.trim()
        return when {
            inputExp.isNotBlank() && inputExp != "Mid-Senior Level" -> inputExp
            parsedExp.isNotBlank() -> parsedExp
            inputExp.isNotBlank() -> inputExp
            salaryExp.isNotBlank() -> salaryExp
            else -> "Mid-Senior Level"
        }
    }

    fun loadJobOpportunities(
        resumeText: String = resumeInputText.value,
        targetRole: String = targetRoleInput.value,
        resumeSkills: List<String> = resolvedCandidateSkills(resumeText),
        experienceLevel: String = resolvedCandidateExperienceLevel()
    ) {
        val resolvedRole = targetRole.trim()
            .ifBlank { selectedGapJobTitle.value.trim() }
            .ifBlank { "Software Engineer" }
        val resolvedSkills = (resumeSkills + resolvedCandidateSkills(resumeText))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        val resolvedExp = experienceLevel.trim().ifBlank { resolvedCandidateExperienceLevel() }

        viewModelScope.launch {
            isJobsLoading.value = true
            jobDiscoveryError.value = null
            jobDiscoveryUiState.value = JobDiscoveryUiState.Loading
            try {
                if (isOnline.value) {
                    val result = repository.discoverPersonalizedJobsWithGemini(
                        resumeText = resumeText,
                        targetRole = resolvedRole,
                        resumeSkills = resolvedSkills,
                        experienceLevel = resolvedExp,
                        filterPreferences = jobDiscoveryFilterState.value
                    )
                    result.onSuccess { jobs ->
                        val badge = "Gemini AI • $resolvedExp"
                        discoveredJobs.value = jobs
                        jobDiscoverySourceBadge.value = badge
                        jobDiscoveryError.value = null
                        jobDiscoveryUiState.value = JobDiscoveryUiState.Success(jobs, badge)
                    }.onFailure { err ->
                        Log.e(TAG, "Gemini personalized job discovery failed: ${err.message}", err)
                        val msg = err.localizedMessage ?: "Unable to fetch personalized job recommendations from Gemini."
                        jobDiscoveryError.value = msg
                        jobDiscoveryUiState.value = JobDiscoveryUiState.Error(msg)
                    }
                } else {
                    loadOfflineJobOpportunitiesInternal(
                        resumeText = resumeText,
                        targetRole = resolvedRole,
                        resumeSkills = resolvedSkills,
                        experienceLevel = resolvedExp
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed loading job opportunities: ${e.message}", e)
                val msg = e.localizedMessage ?: "Failed loading personalized job opportunities."
                jobDiscoveryError.value = msg
                jobDiscoveryUiState.value = JobDiscoveryUiState.Error(msg)
            } finally {
                isJobsLoading.value = false
            }
        }
    }

    fun loadOfflineJobOpportunitiesFallback(
        resumeText: String = resumeInputText.value,
        targetRole: String = targetRoleInput.value,
        resumeSkills: List<String> = resolvedCandidateSkills(resumeText),
        experienceLevel: String = resolvedCandidateExperienceLevel()
    ) {
        val resolvedRole = targetRole.trim()
            .ifBlank { selectedGapJobTitle.value.trim() }
            .ifBlank { "Software Engineer" }
        val resolvedSkills = (resumeSkills + resolvedCandidateSkills(resumeText))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        val resolvedExp = experienceLevel.trim().ifBlank { resolvedCandidateExperienceLevel() }

        loadOfflineJobOpportunitiesInternal(
            resumeText = resumeText,
            targetRole = resolvedRole,
            resumeSkills = resolvedSkills,
            experienceLevel = resolvedExp
        )
    }

    private fun loadOfflineJobOpportunitiesInternal(
        resumeText: String,
        targetRole: String,
        resumeSkills: List<String>,
        experienceLevel: String
    ) {
        val offlineJobs = RoleResumeAnalyzerEngine.getRoleMatchedJobOpportunities(
            resumeText = resumeText,
            targetRole = targetRole,
            resumeSkills = resumeSkills,
            experienceLevel = experienceLevel
        )
        val badge = "Role & Experience Match • $experienceLevel"
        discoveredJobs.value = offlineJobs
        jobDiscoverySourceBadge.value = badge
        jobDiscoveryError.value = null
        jobDiscoveryUiState.value = JobDiscoveryUiState.Success(offlineJobs, badge)
    }

    fun selectSavedAnalysis(analysis: ResumeAnalysisResult) {
        dynamicSalaryState.value = analysis.salaryEstimation
        activeDetailTab.value = 0
        _uiState.value = ResumeUiState.Success(analysis)
        val extracted = RoleResumeAnalyzerEngine.extractGeneralSkills(analysis.rawResumeText)
        val userSkills = (extracted + analysis.optimizedTemplate.coreCompetencies).distinctBy { it.lowercase() }
        val resolvedExp = resolvedCandidateExperienceLevel()
        userSkillSetForGap.value = userSkills
        selectedGapJobTitle.value = analysis.targetRole
        selectedGapCompanyName.value = ""
        val benchmarkProfile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
            targetRoleHint = analysis.targetRole,
            resumeText = analysis.rawResumeText,
            explicitUserSkills = userSkills
        )
        val cleanGaps = RoleResumeAnalyzerEngine.extractCleanSkillGaps(
            targetRole = analysis.targetRole,
            resumeText = analysis.rawResumeText,
            explicitUserSkills = userSkills,
            weaknesses = analysis.weaknesses
        )
        targetRequiredSkillsForGap.value = (benchmarkProfile.industryBenchmarks.map { it.skillName } + cleanGaps)
            .distinctBy { it.lowercase() }
            .take(10)
        recomputeSkillGaps()
        syncRecommendedTargetJobTitles(
            listOf(analysis.targetRole) +
                RoleResumeAnalyzerEngine.recommendAdjacentRolesForResume(
                    resumeText = analysis.rawResumeText,
                    targetRole = analysis.targetRole,
                    explicitSkills = userSkills
                )
        )
        salaryEstimatorRole.value = analysis.targetRole
        salaryEstimatorSkills.value = userSkills
        loadCoursesForGaps(analysis.targetRole, cleanGaps)
        loadJobOpportunities(
            resumeText = analysis.rawResumeText,
            targetRole = analysis.targetRole,
            resumeSkills = userSkills,
            experienceLevel = resolvedExp
        )
        searchExternalJobs(analysis.targetRole, userSkills)
    }

    fun deleteSavedAnalysis(id: String) {
        viewModelScope.launch {
            repository.deleteAnalysis(id)
        }
    }

    // File name of selected document
    val selectedFileName = MutableStateFlow<String?>(null)

    // Function to parse document from URI (PDF, DOCX, TXT)
    fun readDocumentUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val contentResolver = context.contentResolver
                var displayName = "Selected Document"

                // Extract real file name
                try {
                    contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1 && cursor.moveToFirst()) {
                            displayName = cursor.getString(nameIndex) ?: displayName
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Could not resolve file display name: ${e.message}")
                }
                selectedFileName.value = displayName

                val mimeType = contentResolver.getType(uri) ?: ""
                val isDocx = displayName.endsWith(".docx", ignoreCase = true) || mimeType.contains("wordprocessingml")
                val isPdf = displayName.endsWith(".pdf", ignoreCase = true) || mimeType.contains("pdf")

                val extractedText = when {
                    isDocx -> withContext(Dispatchers.IO) { extractDocxText(context, uri) }
                    isPdf -> {
                        val renderedOcr = extractPdfTextViaRendererAndOcr(context, uri)
                        if (renderedOcr.length >= 40) renderedOcr
                        else withContext(Dispatchers.IO) { extractGeneralText(context, uri) }
                    }
                    else -> withContext(Dispatchers.IO) { extractGeneralText(context, uri) }
                }

                if (extractedText.length >= 40) {
                    resumeInputText.value = extractedText
                    // Auto-fill target role if empty and detected
                    if (targetRoleInput.value.isBlank()) {
                        when {
                            extractedText.contains("Android", true) -> targetRoleInput.value = "Android Engineer"
                            extractedText.contains("Machine Learning", true) || extractedText.contains("AI", true) -> targetRoleInput.value = "AI / ML Engineer"
                            extractedText.contains("Product Manager", true) -> targetRoleInput.value = "Product Manager"
                            extractedText.contains("Full Stack", true) -> targetRoleInput.value = "Full Stack Engineer"
                            extractedText.contains("Growth", true) || extractedText.contains("Marketing", true) -> targetRoleInput.value = "Growth Marketing Manager"
                            extractedText.contains("Software", true) -> targetRoleInput.value = "Software Engineer"
                        }
                    }
                } else {
                    _uiState.value = ResumeUiState.Error("Extracted $displayName but text was too short. You can also paste text directly.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read file URI: ${e.message}", e)
                _uiState.value = ResumeUiState.Error("Failed to open file: ${e.localizedMessage}")
            }
        }
    }

    private suspend fun extractPdfTextViaRendererAndOcr(context: Context, uri: Uri): String {
        val pageBitmaps = withContext(Dispatchers.IO) {
            val bitmaps = mutableListOf<Bitmap>()
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val pagesToScan = renderer.pageCount.coerceAtMost(3)
                        for (index in 0 until pagesToScan) {
                            renderer.openPage(index).use { page ->
                                val width = (page.width * 2).coerceIn(800, 2200)
                                val height = (page.height * 2).coerceIn(1000, 3000)
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmaps.add(bmp)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "PdfRenderer extraction skipped: ${e.message}")
            }
            bitmaps
        }

        if (pageBitmaps.isEmpty()) return ""
        val sb = StringBuilder()
        try {
            ResumeTextRecognitionService().use { ocrService ->
                for (bmp in pageBitmaps) {
                    val ocrRes = ocrService.extractTextFromBitmap(bmp, 0).getOrNull()
                    if (ocrRes != null && ocrRes.extractedText.isNotBlank()) {
                        sb.appendLine(ocrRes.extractedText)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "PDF OCR recognition failed: ${e.message}")
        } finally {
            pageBitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
        return sb.toString().trim()
    }

    private fun extractDocxText(context: Context, uri: Uri): String {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return ""
        val zip = java.util.zip.ZipInputStream(inputStream)
        val sb = StringBuilder()
        try {
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val reader = BufferedReader(InputStreamReader(zip))
                    var line = reader.readLine()
                    while (line != null) {
                        // Strip XML tags: <w:t>Hello</w:t> -> Hello
                        val stripped = line.replace(Regex("<[^>]*>"), " ").trim()
                        if (stripped.isNotBlank()) {
                            sb.append(stripped).append(" ")
                        }
                        line = reader.readLine()
                    }
                    break
                }
                entry = zip.nextEntry
            }
        } finally {
            zip.close()
        }
        return sb.toString().trim()
    }

    private fun extractGeneralText(context: Context, uri: Uri): String {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return ""
        val reader = BufferedReader(InputStreamReader(inputStream))
        val sb = StringBuilder()
        var line = reader.readLine()
        var count = 0
        while (line != null && count < 2000) {
            // Filter printable chars for text/PDF
            val clean = line.filter { it.isLetterOrDigit() || it.isWhitespace() || it in "!@#$%^&*()_+-=[]{}|;':,.<>?/" }.trim()
            if (clean.length > 3) {
                sb.appendLine(clean)
                count++
            }
            line = reader.readLine()
        }
        reader.close()
        return sb.toString().trim()
    }

    // Main AI Resume Analysis
    fun analyzeResume() {
        val text = resumeInputText.value.trim()
        if (text.length < 40) {
            _uiState.value = ResumeUiState.Error("Please enter or upload a resume with at least a summary, skills, or experience section.")
            return
        }

        viewModelScope.launch {
            _uiState.value = ResumeUiState.Analyzing("Extracting skills, computing ATS score, and evaluating company matches...")
            try {
                val targetRole = targetRoleInput.value.trim()
                val expLevel = experienceLevelInput.value.trim()

                val result = if (isOnline.value) {
                    repository.analyzeResume(
                        resumeText = text,
                        targetRoleHint = targetRole,
                        experienceLevelHint = expLevel
                    )
                } else {
                    val offline = RoleResumeAnalyzerEngine.analyzeResumeLocally(text, targetRole, expLevel)
                    repository.saveAnalysis(offline)
                    repository.enqueueSyncItem(
                        PendingSyncItem(
                            operationType = "ANALYZE_RESUME",
                            payloadText = text,
                            targetRole = targetRole.ifBlank { offline.targetRole }
                        )
                    )
                    syncStatusMessage.value = "Analyzed offline & queued for cloud AI sync when online."
                    offline
                }
                dynamicSalaryState.value = result.salaryEstimation
                activeDetailTab.value = 0
                _uiState.value = ResumeUiState.Success(result)

                repository.unlockMilestone("first_optimization")
                if (result.overallScore >= 85) {
                    repository.unlockMilestone("score_85_club")
                }

                val extracted = RoleResumeAnalyzerEngine.extractGeneralSkills(text)
                val combinedSkills = (extracted + result.optimizedTemplate.coreCompetencies.take(4)).distinctBy { it.lowercase() }
                userSkillSetForGap.value = combinedSkills
                selectedGapJobTitle.value = result.targetRole
                selectedGapCompanyName.value = ""
                val benchmarkProfile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                    targetRoleHint = result.targetRole,
                    resumeText = text,
                    explicitUserSkills = combinedSkills
                )
                val cleanGaps = RoleResumeAnalyzerEngine.extractCleanSkillGaps(
                    targetRole = result.targetRole,
                    resumeText = text,
                    explicitUserSkills = combinedSkills,
                    weaknesses = result.weaknesses
                )
                targetRequiredSkillsForGap.value = (benchmarkProfile.industryBenchmarks.map { it.skillName } + cleanGaps)
                    .distinctBy { it.lowercase() }
                    .take(10)
                syncRecommendedTargetJobTitles(
                    listOf(result.targetRole) + RoleResumeAnalyzerEngine.extractResumeJobTitles(text, parsedResumeState.value)
                )
                recomputeSkillGaps()

                loadCoursesForGaps(result.targetRole, cleanGaps)
                loadJobOpportunities(
                    resumeText = result.rawResumeText.ifBlank { text },
                    targetRole = result.targetRole,
                    resumeSkills = combinedSkills,
                    experienceLevel = expLevel.ifBlank { resolvedCandidateExperienceLevel() }
                )
                searchExternalJobs(result.targetRole, combinedSkills)
                refreshIndustryTags(result.rawResumeText.ifBlank { text }, result.targetRole)
                refreshLearningRoadmap(result.targetRole, cleanGaps)
                syncSalaryEstimatorFromResume()
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Gemini timed out; generating role- and resume-tailored analysis via RoleResumeAnalyzerEngine")
                val fallback = RoleResumeAnalyzerEngine.analyzeResumeLocally(text, targetRoleInput.value, experienceLevelInput.value)
                repository.saveAnalysis(fallback)
                repository.unlockMilestone("first_optimization")
                if (fallback.overallScore >= 85) repository.unlockMilestone("score_85_club")
                dynamicSalaryState.value = fallback.salaryEstimation
                activeDetailTab.value = 0
                _uiState.value = ResumeUiState.Success(fallback)
                syncPostAnalysisDiscovery(fallback, text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Resume analysis error: ${e.message}", e)
                val fallback = RoleResumeAnalyzerEngine.analyzeResumeLocally(text, targetRoleInput.value, experienceLevelInput.value)
                repository.saveAnalysis(fallback)
                repository.unlockMilestone("first_optimization")
                if (fallback.overallScore >= 85) repository.unlockMilestone("score_85_club")
                dynamicSalaryState.value = fallback.salaryEstimation
                activeDetailTab.value = 0
                _uiState.value = ResumeUiState.Success(fallback)
                syncPostAnalysisDiscovery(fallback, text)
            }
        }
    }

    private fun syncPostAnalysisDiscovery(result: ResumeAnalysisResult, rawText: String) {
        val extracted = RoleResumeAnalyzerEngine.extractGeneralSkills(rawText)
        val combinedSkills = (extracted + result.optimizedTemplate.coreCompetencies.take(4)).distinctBy { it.lowercase() }
        userSkillSetForGap.value = combinedSkills
        selectedGapJobTitle.value = result.targetRole
        selectedGapCompanyName.value = ""
        val benchmarkProfile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
            targetRoleHint = result.targetRole,
            resumeText = rawText,
            explicitUserSkills = combinedSkills
        )
        val cleanGaps = RoleResumeAnalyzerEngine.extractCleanSkillGaps(
            targetRole = result.targetRole,
            resumeText = rawText,
            explicitUserSkills = combinedSkills,
            weaknesses = result.weaknesses
        )
        targetRequiredSkillsForGap.value = (benchmarkProfile.industryBenchmarks.map { it.skillName } + cleanGaps)
            .distinctBy { it.lowercase() }
            .take(10)
        syncRecommendedTargetJobTitles(
            listOf(result.targetRole) + RoleResumeAnalyzerEngine.extractResumeJobTitles(rawText, parsedResumeState.value)
        )
        recomputeSkillGaps()
        loadCoursesForGaps(result.targetRole, cleanGaps)
        loadJobOpportunities(
            resumeText = result.rawResumeText.ifBlank { rawText },
            targetRole = result.targetRole,
            resumeSkills = combinedSkills,
            experienceLevel = resolvedCandidateExperienceLevel()
        )
        searchExternalJobs(result.targetRole, combinedSkills)
        refreshIndustryTags(result.rawResumeText.ifBlank { rawText }, result.targetRole)
        refreshLearningRoadmap(result.targetRole, cleanGaps)
    }

    // Specific function requested: uses Gemini API to estimate salary range based on parsed skills
    fun estimateSalaryRange(skills: List<String>, role: String) {
        viewModelScope.launch {
            isSalaryLoading.value = true
            try {
                val estimate = repository.estimateSalaryForSkills(
                    skills = skills,
                    role = role,
                    experienceLevel = salaryEstimatorExperience.value,
                    location = salaryEstimatorLocation.value
                )
                dynamicSalaryState.value = estimate
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Salary range calculation failed: ${e.message}", e)
            } finally {
                isSalaryLoading.value = false
            }
        }
    }

    fun scheduleMockInterview(context: Context, session: ScheduledInterview) {
        viewModelScope.launch {
            repository.saveScheduledInterview(session)
            InterviewReminderScheduler.scheduleReminder(context, session)
        }
    }

    fun markInterviewAddedToCalendar(session: ScheduledInterview) {
        viewModelScope.launch {
            repository.saveScheduledInterview(session.copy(addedToDeviceCalendar = true))
        }
    }

    fun deleteScheduledInterview(context: Context, id: String) {
        viewModelScope.launch {
            InterviewReminderScheduler.cancelReminder(context, id)
            repository.deleteScheduledInterview(id)
        }
    }

    // ==========================================
    // NEW FEATURE ACTIONS
    // ==========================================

    fun saveCurrentAsVersion(label: String, notes: String = "") {
        val currentState = _uiState.value as? ResumeUiState.Success
        val raw = resumeInputText.value.ifBlank { currentState?.result?.rawResumeText.orEmpty() }
        if (raw.trim().length < 25) return
        val role = targetRoleInput.value.ifBlank { currentState?.result?.targetRole.orEmpty() }.ifBlank { "Target Role" }
        val score = currentState?.result?.overallScore
            ?: RoleResumeAnalyzerEngine.analyzeResumeLocally(raw, role, experienceLevelInput.value).overallScore

        viewModelScope.launch {
            val nextNum = (resumeVersions.value.maxOfOrNull { it.versionNumber } ?: 0) + 1
            val cleanLabel = label.trim().ifBlank { "v$nextNum • $role" }
            repository.saveResumeVersion(
                ResumeVersionItem(
                    versionNumber = nextNum,
                    label = cleanLabel,
                    targetRole = role,
                    resumeText = raw,
                    overallScore = score,
                    notes = notes.trim()
                )
            )
            if (resumeVersions.value.size + 1 >= 2) {
                repository.unlockMilestone("version_architect")
            }
        }
    }

    fun restoreVersion(version: ResumeVersionItem) {
        resumeInputText.value = version.resumeText
        targetRoleInput.value = version.targetRole
    }

    fun deleteVersion(id: String) {
        viewModelScope.launch {
            repository.deleteResumeVersion(id)
        }
    }

    fun trackJobPosting(
        jobTitle: String,
        companyName: String,
        location: String = "Remote",
        salaryRange: String = "",
        jobUrl: String = "",
        status: ApplicationStatus = ApplicationStatus.APPLIED
    ) {
        viewModelScope.launch {
            repository.upsertJobApplication(
                JobApplicationItem(
                    jobTitle = jobTitle.ifBlank { "Target Position" },
                    companyName = companyName.ifBlank { "Hiring Organization" },
                    location = location.ifBlank { "Remote" },
                    salaryRange = salaryRange,
                    status = status,
                    jobUrl = jobUrl
                )
            )
            repository.unlockMilestone("first_application_sent")
        }
    }

    fun updateJobApplicationStatus(item: JobApplicationItem, newStatus: ApplicationStatus, notes: String = item.notes) {
        viewModelScope.launch {
            repository.upsertJobApplication(
                item.copy(
                    status = newStatus,
                    notes = notes,
                    updatedAt = System.currentTimeMillis()
                )
            )
            repository.unlockMilestone("first_application_sent")
        }
    }

    fun deleteJobApplication(id: String) {
        viewModelScope.launch {
            repository.deleteJobApplication(id)
        }
    }

    fun recordCompletedMockInterview(
        targetRole: String,
        report: InterviewEvaluationReport,
        questionCount: Int
    ) {
        viewModelScope.launch {
            repository.saveInterviewSession(
                InterviewSessionRecord(
                    targetRole = targetRole.ifBlank { "Target Role" },
                    overallScore = report.overallScore,
                    technicalScore = report.technicalKnowledgeScore,
                    clarityScore = report.communicationClarityScore,
                    problemSolvingScore = report.problemSolvingScore,
                    questionCount = questionCount
                )
            )
            repository.unlockMilestone("mock_interview_pro")
        }
    }

    fun loadAudioInterviewQuestions(resumeText: String, targetRole: String) {
        viewModelScope.launch {
            isLoadingAudioQuestions.value = true
            try {
                val generated = repository.generateMockInterviewQuestions(resumeText, targetRole)
                audioInterviewQuestions.value = generated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load audio interview questions: ${e.message}", e)
            } finally {
                isLoadingAudioQuestions.value = false
            }
        }
    }

    fun evaluateRecordedInterviewAudio(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        question: String,
        targetRole: String,
        resumeContext: String,
        durationSeconds: Int
    ) {
        viewModelScope.launch {
            audioEvaluationState.value = AudioEvaluationUiState.Evaluating(
                "Sending recorded audio (${durationSeconds}s) to Gemini AI..."
            )
            try {
                val result = repository.evaluateAudioInterviewResponse(
                    audioBytes = audioBytes,
                    mimeType = mimeType,
                    question = question,
                    targetRole = targetRole,
                    resumeContext = resumeContext,
                    durationSeconds = durationSeconds
                )
                result.onSuccess { feedback ->
                    audioEvaluationState.value = AudioEvaluationUiState.Success(feedback)
                    audioEvaluationHistory.value = listOf(feedback) + audioEvaluationHistory.value
                    repository.saveInterviewSession(
                        InterviewSessionRecord(
                            targetRole = "${targetRole.ifBlank { "Target Role" }} (Audio)",
                            overallScore = feedback.overallScore,
                            technicalScore = feedback.technicalDepthScore,
                            clarityScore = feedback.clarityAndPacingScore,
                            problemSolvingScore = feedback.starStructureScore,
                            questionCount = 1
                        )
                    )
                    repository.unlockMilestone("mock_interview_pro")
                }.onFailure { err ->
                    val message = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Gemini audio evaluation failed. Check App Check & network connectivity."
                    Log.e(TAG, "Audio interview evaluation failed: $message", err)
                    audioEvaluationState.value = AudioEvaluationUiState.Error(message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during audio interview evaluation", e)
                audioEvaluationState.value = AudioEvaluationUiState.Error(
                    e.localizedMessage ?: "Audio evaluation failed."
                )
            }
        }
    }

    fun resetAudioEvaluationState() {
        audioEvaluationState.value = AudioEvaluationUiState.Idle
    }

    fun evaluateRecordedInterviewVideo(
        videoFile: File,
        question: String,
        targetRole: String,
        resumeContext: String,
        durationSeconds: Int
    ) {
        viewModelScope.launch {
            videoEvaluationState.value = VideoEvaluationUiState.Evaluating(
                "Sending ${durationSeconds}s front-camera video to Gemini AI for style & clarity feedback..."
            )
            try {
                val result = repository.evaluateVideoInterviewFile(
                    videoFile = videoFile,
                    mimeType = "video/mp4",
                    question = question,
                    targetRole = targetRole,
                    resumeContext = resumeContext,
                    durationSeconds = durationSeconds
                )
                result.onSuccess { feedback ->
                    videoEvaluationState.value = VideoEvaluationUiState.Success(feedback)
                    videoEvaluationHistory.value = listOf(feedback) + videoEvaluationHistory.value
                    repository.saveInterviewSession(
                        InterviewSessionRecord(
                            targetRole = "${targetRole.ifBlank { "Target Role" }} (Video)",
                            overallScore = feedback.overallScore,
                            technicalScore = feedback.pacingAndStructureScore,
                            clarityScore = feedback.clarityScore,
                            problemSolvingScore = feedback.communicationStyleScore,
                            questionCount = 1
                        )
                    )
                    repository.unlockMilestone("mock_interview_pro")
                }.onFailure { err ->
                    val message = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Gemini video evaluation failed. Check App Check & network connectivity."
                    Log.e(TAG, "Video interview evaluation failed: $message", err)
                    videoEvaluationState.value = VideoEvaluationUiState.Error(message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during video interview evaluation", e)
                videoEvaluationState.value = VideoEvaluationUiState.Error(
                    e.localizedMessage ?: "Video evaluation failed."
                )
            }
        }
    }

    fun resetVideoEvaluationState() {
        videoEvaluationState.value = VideoEvaluationUiState.Idle
    }

    fun sendCoachMessage(promptText: String) {
        val clean = promptText.trim()
        if (clean.isBlank() || isCoachResponding.value) return

        val activeResult = (_uiState.value as? ResumeUiState.Success)?.result
        val resumeContext = buildString {
            if (activeResult != null) {
                appendLine("Score: ${activeResult.overallScore}/100 (${activeResult.scoreGrade})")
                appendLine("Weaknesses: ${activeResult.weaknesses.joinToString { it.area }}")
                appendLine(activeResult.rawResumeText)
            } else {
                append(resumeInputText.value)
            }
        }
        val role = targetRoleInput.value.ifBlank { activeResult?.targetRole.orEmpty() }

        val userMsg = CareerCoachMessage(isUser = true, text = clean)
        val assistantMsgId = UUID.randomUUID().toString()
        val historySnapshot = coachMessages.value + userMsg
        coachMessages.value = historySnapshot + CareerCoachMessage(id = assistantMsgId, isUser = false, text = "")

        viewModelScope.launch {
            isCoachResponding.value = true
            val acc = StringBuilder()
            try {
                repository.streamCareerCoachReply(
                    history = historySnapshot,
                    userPrompt = clean,
                    resumeContext = resumeContext,
                    targetRole = role
                ).collect { chunk ->
                    acc.append(chunk)
                    val updatedText = acc.toString()
                    coachMessages.value = coachMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(text = updatedText) else msg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Coach response error: ${e.message}")
            } finally {
                isCoachResponding.value = false
            }
        }
    }

    fun refreshIndustryTags(resumeText: String = resumeInputText.value, role: String = targetRoleInput.value) {
        viewModelScope.launch {
            isTagsLoading.value = true
            try {
                industryTags.value = repository.generateIndustryTags(resumeText, role)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Industry tags error: ${e.message}")
            } finally {
                isTagsLoading.value = false
            }
        }
    }

    fun generateCoverLetter(
        companyName: String,
        roleTitle: String,
        jobDescription: String,
        tone: String
    ) {
        val activeResume = resumeInputText.value.ifBlank {
            (_uiState.value as? ResumeUiState.Success)?.result?.rawResumeText.orEmpty()
        }
        viewModelScope.launch {
            isGeneratingCoverLetter.value = true
            try {
                coverLetterDraft.value = repository.generateCoverLetter(
                    resumeText = activeResume,
                    jobDescription = jobDescription,
                    companyName = companyName,
                    roleTitle = roleTitle,
                    tone = tone
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cover letter generation error: ${e.message}")
            } finally {
                isGeneratingCoverLetter.value = false
            }
        }
    }

    fun generateNegotiationAdvice(
        role: String,
        salaryEst: SalaryEstimation,
        offeredBase: String,
        offeredBonusEquity: String
    ) {
        viewModelScope.launch {
            isNegotiationLoading.value = true
            try {
                negotiationScripts.value = repository.generateSalaryNegotiationScripts(
                    role = role,
                    salaryEst = salaryEst,
                    offeredBase = offeredBase,
                    offeredBonusEquity = offeredBonusEquity
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Negotiation scripts error: ${e.message}")
            } finally {
                isNegotiationLoading.value = false
            }
        }
    }

    fun refreshFlashcards(resumeText: String = resumeInputText.value, targetRole: String = targetRoleInput.value) {
        viewModelScope.launch {
            isFlashcardsLoading.value = true
            try {
                interviewFlashcards.value = repository.generateInterviewFlashcards(resumeText, targetRole)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Flashcards error: ${e.message}")
            } finally {
                isFlashcardsLoading.value = false
            }
        }
    }

    fun toggleFlashcardMastered(id: String) {
        interviewFlashcards.value = interviewFlashcards.value.map { card ->
            if (card.id == id) card.copy(isMastered = !card.isMastered) else card
        }
    }

    fun refreshPrepChecklist(companyName: String, targetRole: String) {
        viewModelScope.launch {
            isChecklistLoading.value = true
            try {
                prepChecklist.value = repository.generateInterviewPrepChecklist(companyName, targetRole)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Checklist error: ${e.message}")
            } finally {
                isChecklistLoading.value = false
            }
        }
    }

    fun toggleChecklistItem(id: String) {
        prepChecklist.value = prepChecklist.value.map { item ->
            if (item.id == id) item.copy(isChecked = !item.isChecked) else item
        }
    }

    fun refreshLearningRoadmap(targetRole: String, missingSkills: List<String>) {
        viewModelScope.launch {
            isRoadmapLoading.value = true
            try {
                learningRoadmap.value = repository.generateLearningRoadmap(targetRole, missingSkills)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                learningRoadmap.value = ResumeQualityEngine.buildLearningRoadmap(targetRole, missingSkills)
            } finally {
                isRoadmapLoading.value = false
            }
        }
    }

    fun runAbSplitTest(varA: String, varB: String, jobDescription: String) {
        if (varA.isBlank() || varB.isBlank() || jobDescription.isBlank()) return
        viewModelScope.launch {
            isAbTesting.value = true
            try {
                abTestResults.value = repository.evaluateAbSplitTest(varA, varB, jobDescription)
                repository.unlockMilestone("ab_split_tester")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                abTestResults.value = ResumeQualityEngine.evaluateAbVariationLocally("Variation A", varA, jobDescription) to
                    ResumeQualityEngine.evaluateAbVariationLocally("Variation B", varB, jobDescription)
            } finally {
                isAbTesting.value = false
            }
        }
    }

    fun updateExportOptions(options: ExportCustomizationOptions) {
        exportOptions.value = options
    }

    fun toggleDailyTips(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            DailyResumeTipWorker.setDailyTipsEnabled(context, enabled)
        }
    }

    fun sendTestDailyTip(context: Context) {
        DailyResumeTipWorker.sendTestTipNow(context)
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            if (!isOnline.value) {
                syncStatusMessage.value = "Offline mode active — drafts cached in Room."
                return@launch
            }
            isSyncing.value = true
            try {
                val synced = repository.processPendingSyncQueue()
                syncStatusMessage.value = if (synced > 0) {
                    "Synchronized $synced offline item(s) with cloud AI."
                } else {
                    "All Room data up to date."
                }
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun queueOfflineEditOrCheck(text: String = resumeInputText.value, role: String = targetRoleInput.value) {
        if (text.trim().length < 25) return
        viewModelScope.launch {
            repository.enqueueSyncItem(
                PendingSyncItem(
                    operationType = "ANALYZE_RESUME",
                    payloadText = text,
                    targetRole = role.ifBlank { "Senior Software Engineer" }
                )
            )
            syncStatusMessage.value = "Saved draft & queued for cloud sync."
        }
    }

    fun ingestOcrResumeText(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        resumeInputText.value = clean
        if (targetRoleInput.value.isBlank()) {
            when {
                clean.contains("Android", true) -> targetRoleInput.value = "Android Engineer"
                clean.contains("Machine Learning", true) || clean.contains("AI", true) -> targetRoleInput.value = "AI / ML Engineer"
                clean.contains("Product Manager", true) -> targetRoleInput.value = "Product Manager"
                clean.contains("Full Stack", true) -> targetRoleInput.value = "Full Stack Engineer"
                clean.contains("Software", true) -> targetRoleInput.value = "Software Engineer"
            }
        }
        parseAndSaveResume(clean)
    }

    fun saveStructuredScanResult(parsed: ParsedResumeData) {
        viewModelScope.launch {
            isParsingResume.value = true
            parseStatusMessage.value = "Saving structured OCR resume fields..."
            try {
                val saved = repository.saveStructuredParsedResume(parsed)
                parsedResumeState.value = saved
                resumeInputText.value = saved.rawText
                if (saved.targetRole.isNotBlank()) {
                    targetRoleInput.value = saved.targetRole
                    selectedGapJobTitle.value = saved.targetRole
                    salaryEstimatorRole.value = saved.targetRole
                }
                val skills = (saved.technicalSkills + saved.softSkills).distinct()
                if (skills.isNotEmpty()) {
                    userSkillSetForGap.value = skills
                    salaryEstimatorSkills.value = skills
                }
                val resolvedTarget = saved.targetRole.ifBlank { selectedGapJobTitle.value }
                val benchmark = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                    targetRoleHint = resolvedTarget,
                    resumeText = saved.rawText,
                    explicitUserSkills = skills
                )
                targetRequiredSkillsForGap.value = benchmark.industryBenchmarks.map { it.skillName }
                val titles = RoleResumeAnalyzerEngine.extractResumeJobTitles(saved.rawText, saved)
                syncRecommendedTargetJobTitles((listOf(saved.targetRole) + titles).filter { it.isNotBlank() })
                recomputeSkillGaps()
                loadCoursesForGaps(resolvedTarget, gapMissingSkills.value)
                parseStatusMessage.value = "Saved structured scan for ${saved.candidateName.ifBlank { "Candidate" }}!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving structured OCR resume: ${e.message}", e)
                parseStatusMessage.value = "Save notice: ${e.localizedMessage}"
            } finally {
                isParsingResume.value = false
            }
        }
    }

    // ==========================================
    // LINKEDIN OAUTH 2.0 & SYNC SUMMARY
    // ==========================================

    fun consumeLinkedInSyncNavigation() {
        shouldOpenLinkedInSyncSummary.value = false
    }

    fun updateLinkedInSelection(selection: LinkedInImportSelection) {
        linkedInImportSelection.value = selection
    }

    fun beginLinkedInOAuth(context: Context): Boolean {
        if (!LinkedInAuthService.isClientIdConfigured()) {
            linkedInAuthState.value = linkedInAuthState.value.copy(
                isAuthenticating = false,
                errorMessage = "Configure LINKEDIN_CLIENT_ID and LINKEDIN_CLIENT_SECRET in AI Studio Secrets for live OAuth 2.0. You can also import your LinkedIn JSON or profile text below."
            )
            return false
        }

        val csrfState = LinkedInAuthService.generateCsrfState()
        val codeVerifier = LinkedInAuthService.generateCodeVerifier()
        val codeChallenge = LinkedInAuthService.generateCodeChallenge(codeVerifier)

        linkedInTokenStorage.savePendingOAuthRequest(csrfState, codeVerifier)

        linkedInAuthState.value = linkedInAuthState.value.copy(
            isAuthenticating = true,
            csrfState = csrfState,
            codeVerifier = codeVerifier,
            errorMessage = null,
            statusMessage = "Waiting for LinkedIn OAuth 2.0 authorization..."
        )

        val authUrl = LinkedInAuthService.buildAuthorizationUrl(
            state = csrfState,
            codeChallenge = codeChallenge
        )

        return try {
            val parsedUri = Uri.parse(authUrl)
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            if (context is android.app.Activity) {
                customTabsIntent.launchUrl(context, parsedUri)
            } else {
                customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(customTabsIntent.intent.setData(parsedUri))
            }
            true
        } catch (e: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                true
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Unable to open LinkedIn OAuth URL: ${fallbackErr.message}", fallbackErr)
                linkedInAuthState.value = linkedInAuthState.value.copy(
                    isAuthenticating = false,
                    errorMessage = "Could not launch browser for LinkedIn sign-in: ${fallbackErr.localizedMessage}"
                )
                false
            }
        }
    }

    fun handleLinkedInOAuthCallback(context: Context, uri: Uri?) {
        if (!LinkedInAuthService.isLinkedInCallbackUri(uri)) return

        val expectedState = linkedInAuthState.value.csrfState.ifBlank {
            linkedInTokenStorage.getPendingCsrfState()
        }
        val verifier = linkedInAuthState.value.codeVerifier.ifBlank {
            linkedInTokenStorage.getPendingCodeVerifier()
        }

        when (val result = LinkedInAuthService.parseOAuthCallbackUri(uri, expectedState.ifBlank { null })) {
            is LinkedInCallbackResult.Ignored -> Unit
            is LinkedInCallbackResult.Error -> {
                linkedInTokenStorage.clearPendingOAuthRequest()
                linkedInAuthState.value = linkedInAuthState.value.copy(
                    isAuthenticating = false,
                    errorMessage = result.message,
                    statusMessage = "LinkedIn authorization was not completed."
                )
                shouldOpenLinkedInSyncSummary.value = true
            }
            is LinkedInCallbackResult.Success -> {
                shouldOpenLinkedInSyncSummary.value = true
                viewModelScope.launch {
                    isLinkedInSyncing.value = true
                    linkedInAuthState.value = linkedInAuthState.value.copy(
                        isAuthenticating = true,
                        errorMessage = null,
                        statusMessage = "Exchanging OAuth code & fetching LinkedIn profile..."
                    )
                    val exchangeResult = LinkedInAuthService.completeOAuthExchange(
                        code = result.code,
                        codeVerifier = verifier.ifBlank { null }
                    )
                    linkedInTokenStorage.clearPendingOAuthRequest()

                    exchangeResult.onSuccess { (session, apiProfile) ->
                        linkedInTokenStorage.saveSession(session)
                        linkedInAuthState.value = session
                        val existing = linkedInSyncedProfile.value
                        linkedInSyncedProfile.value = if (existing != null) {
                            existing.copy(
                                fullName = session.fullName.ifBlank { existing.fullName },
                                email = session.email.ifBlank { existing.email },
                                location = existing.location.ifBlank { session.locale },
                                pictureUrl = session.pictureUrl.ifBlank { existing.pictureUrl },
                                fetchedViaOAuthApi = true,
                                syncedAt = System.currentTimeMillis()
                            )
                        } else {
                            apiProfile
                        }
                    }.onFailure { err ->
                        linkedInAuthState.value = linkedInAuthState.value.copy(
                            isConnected = false,
                            isAuthenticating = false,
                            errorMessage = err.message ?: "LinkedIn OAuth token exchange failed.",
                            statusMessage = "LinkedIn OAuth exchange failed."
                        )
                    }
                    isLinkedInSyncing.value = false
                }
            }
        }
    }

    fun parseLinkedInProfileExport(rawInput: String) {
        val clean = rawInput.trim()
        if (clean.length < 20) {
            linkedInAuthState.value = linkedInAuthState.value.copy(
                errorMessage = "Please paste or upload at least a headline, summary, or experience block."
            )
            return
        }

        viewModelScope.launch {
            isLinkedInSyncing.value = true
            linkedInAuthState.value = linkedInAuthState.value.copy(
                errorMessage = null,
                statusMessage = "Parsing LinkedIn profile into Sync Summary..."
            )
            try {
                val parsed = repository.parseLinkedInProfileWithAi(clean, linkedInAuthState.value)
                linkedInSyncedProfile.value = parsed
                linkedInAuthState.value = linkedInAuthState.value.copy(
                    statusMessage = "Synced ${parsed.fullName}'s profile sections for review."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "LinkedIn parse fallback used: ${e.message}")
                val fallback = LinkedInAuthService.parseLinkedInProfileInput(clean, linkedInAuthState.value)
                linkedInSyncedProfile.value = fallback
                linkedInAuthState.value = linkedInAuthState.value.copy(
                    statusMessage = "Parsed LinkedIn profile sections for review."
                )
            } finally {
                isLinkedInSyncing.value = false
            }
        }
    }

    fun readLinkedInExportUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val mimeType = context.contentResolver.getType(uri).orEmpty()
                val rawText = if (mimeType.contains("wordprocessingml") || uri.toString().endsWith(".docx", ignoreCase = true)) {
                    extractDocxText(context, uri)
                } else {
                    extractGeneralText(context, uri)
                }
                if (rawText.length >= 20) {
                    parseLinkedInProfileExport(rawText)
                } else {
                    linkedInAuthState.value = linkedInAuthState.value.copy(
                        errorMessage = "Selected LinkedIn file had too little readable text. Try .txt or .json export, or paste profile text."
                    )
                }
            } catch (e: Exception) {
                linkedInAuthState.value = linkedInAuthState.value.copy(
                    errorMessage = "Unable to read LinkedIn export file: ${e.localizedMessage}"
                )
            }
        }
    }

    fun importLinkedInSummaryIntoResume(runAnalysisImmediately: Boolean = false): Boolean {
        val profile = linkedInSyncedProfile.value ?: return false
        val formattedResume = LinkedInAuthService.buildResumeTextFromSelection(
            profile = profile,
            selection = linkedInImportSelection.value
        )
        if (formattedResume.trim().length < 25) return false

        resumeInputText.value = formattedResume
        val resolvedRole = profile.targetRole.ifBlank {
            profile.headline.split("|", "•", " at ").firstOrNull()?.trim().orEmpty()
        }
        if (resolvedRole.isNotBlank()) {
            targetRoleInput.value = resolvedRole
        }
        if (profile.location.isNotBlank()) {
            salaryEstimatorLocation.value = profile.location
        }
        if (profile.skills.isNotEmpty() && linkedInImportSelection.value.includeSkills) {
            userSkillSetForGap.value = profile.skills
            salaryEstimatorSkills.value = profile.skills
        }
        parseAndSaveResume(formattedResume)
        viewModelScope.launch {
            repository.syncProfileFromLinkedIn(
                profile = profile,
                isOAuthConnected = linkedInAuthState.value.isConnected
            )
        }
        if (runAnalysisImmediately && formattedResume.trim().length >= 40) {
            analyzeResume()
        }
        return true
    }

    fun saveUserProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
        }
    }

    fun disconnectLinkedIn(context: Context) {
        linkedInTokenStorage.clearAll()
        linkedInAuthState.value = LinkedInAuthState()
        linkedInSyncedProfile.value = null
    }

    class Factory(private val repository: ResumeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ResumeViewModel::class.java)) {
                return ResumeViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
