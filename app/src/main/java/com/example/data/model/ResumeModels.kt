package com.example.data.model

import java.util.UUID

data class ScoreBreakdown(
    val keywordRelevanceScore: Int = 0,
    val impactMetricsScore: Int = 0,
    val clarityLengthScore: Int = 0,
    val formattingStructureScore: Int = 0
)

data class SkillStrength(
    val area: String,
    val details: String,
    val marketAdvantage: String
)

data class SkillWeakness(
    val area: String,
    val impactOnHiring: String,
    val recommendedFix: String
)

data class ResumeImprovement(
    val area: String,
    val concreteAction: String,
    val currentRepresentation: String,
    val idealRepresentation: String,
    val category: String = "Impact" // "Impact", "Skills", "Clarity", "Keywords", "Experience"
)

data class CompanyRecommendation(
    val companyName: String,
    val companyCategory: String, // e.g., "Enterprise Cloud", "High-Growth Fintech", "Global Tech"
    val suggestedJobTitle: String,
    val hiringProbability: String, // e.g. "88% Match - High Probability"
    val successProbabilityReason: String,
    val matchedSkills: List<String> = emptyList()
)

data class GroundingSource(
    val title: String,
    val uri: String,
    val domain: String = ""
)

data class RoleSalaryComparisonItem(
    val roleTitle: String,
    val matchScore: Int = 80,
    val minSalary: Int = 0,
    val medianSalary: Int = 0,
    val maxSalary: Int = 0,
    val yoyTrendPercent: String = "",
    val demandLevel: String = "High Demand",
    val matchedSkills: List<String> = emptyList(),
    val premiumSkillsToAdd: List<String> = emptyList(),
    val compensationSummary: String = ""
)

data class SalaryEstimation(
    val currency: String = "USD",
    val minSalary: Int = 0,
    val medianSalary: Int = 0,
    val maxSalary: Int = 0,
    val demandLevel: String = "High Demand",
    val topPayingSkills: List<String> = emptyList(),
    val salaryBoostPotential: String = "",
    val marketInsight: String = "",
    val yoyTrendPercent: String = "",
    val marketTrendDrivers: List<String> = emptyList(),
    val percentile25Salary: Int = 0,
    val percentile75Salary: Int = 0,
    val dataTimestampLabel: String = "",
    val roleBenchmarks: List<RoleSalaryComparisonItem> = emptyList(),
    val resumeSkillFitScore: Int = 0,
    val recommendedRolesAnalyzed: List<String> = emptyList(),
    val webSearchQueries: List<String> = emptyList(),
    val groundingSources: List<GroundingSource> = emptyList(),
    val searchEntryPointHtml: String = "",
    val modelUsed: String = "gemini-4-hydrogen"
)

sealed interface SalaryEstimatorUiState {
    data object Idle : SalaryEstimatorUiState
    data object Loading : SalaryEstimatorUiState
    data class Success(
        val estimate: SalaryEstimation,
        val sourceBadge: String
    ) : SalaryEstimatorUiState
    data class Error(val message: String) : SalaryEstimatorUiState
}

data class SalaryEstimateRecord(
    val id: String = UUID.randomUUID().toString(),
    val targetRole: String,
    val experienceLevel: String,
    val location: String,
    val currency: String = "USD",
    val minSalary: Int,
    val percentile25Salary: Int = 0,
    val medianSalary: Int,
    val percentile75Salary: Int = 0,
    val maxSalary: Int,
    val demandLevel: String = "High Demand",
    val yoyTrendPercent: String = "",
    val sourceBadge: String = "Gemini AI Market Estimate",
    val topPayingSkills: List<String> = emptyList(),
    val marketInsight: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class OptimizedBulletPoint(
    val roleTitle: String,
    val companyOrProject: String,
    val period: String,
    val optimizedBullets: List<String>
)
data class OptimizedResumeTemplate(
    val templateStyle: String = "Executive Tech Clean",
    val optimizedHeadline: String = "",
    val summaryStatement: String = "",
    val coreCompetencies: List<String> = emptyList(),
    val experienceHistory: List<OptimizedBulletPoint> = emptyList(),
    val educationAndCerts: List<String> = emptyList()
)

data class CareerAdviceTip(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val category: String, // e.g. "ATS Algorithms", "Impact Metrics", "Executive Presence", "Skill Signals"
    val tipContent: String,
    val trendInsight: String,
    val exampleBefore: String,
    val exampleAfter: String,
    val targetIndustry: String = "Technology"
)

data class CourseRecommendation(
    val id: String = java.util.UUID.randomUUID().toString(),
    val courseName: String,
    val platform: String, // "Coursera", "Google Skillshop", "DeepLearning.AI", "AWS Skill Builder", "Microsoft Learn", "freeCodeCamp", "edX", "Udemy"
    val skillCovered: String,
    val level: String = "Beginner", // "Beginner", "Intermediate", "Advanced"
    val isFree: Boolean = true,
    val priceBadge: String = "Free",
    val description: String,
    val courseUrl: String,
    val recommendationType: String = "Hands-On Course", // "Certification", "Specialization Track", "Hands-On Course"
    val certificationName: String = "",
    val certificationUrl: String = "",
    val estimatedDuration: String = "4 weeks",
    val gapPriority: String = "High Impact", // "Critical Gap", "High Impact", "Career Accelerator"
    val whyRecommended: String = ""
)

data class InterviewQuestion(
    val id: String = java.util.UUID.randomUUID().toString(),
    val questionNumber: Int,
    val category: String, // "Introduction", "Technical Skills", "Project Deep Dive", "System Scenarios", "HR & Behavioral"
    val questionText: String,
    val targetSkillOrTopic: String = "",
    val candidateAnswer: String = ""
)

data class EvaluatedAnswer(
    val question: String,
    val category: String,
    val candidateAnswer: String,
    val feedback: String,
    val score: Int = 80,
    val sampleImprovedAnswer: String
)

data class InterviewEvaluationReport(
    val overallScore: Int = 82,
    val technicalKnowledgeScore: Int = 85,
    val communicationClarityScore: Int = 80,
    val problemSolvingScore: Int = 82,
    val confidenceIndicators: String = "Articulate and structured delivery with consistent technical depth",
    val strongAreas: List<String> = emptyList(),
    val improvementAreas: List<String> = emptyList(),
    val recommendedTopicsToStudy: List<String> = emptyList(),
    val suggestedPracticeQuestions: List<String> = emptyList(),
    val evaluatedAnswers: List<EvaluatedAnswer> = emptyList()
)

data class JobOpportunity(
    val id: String = java.util.UUID.randomUUID().toString(),
    val jobTitle: String,
    val companyName: String,
    val location: String = "Remote / Hybrid",
    val salaryEstimate: String = "$130k - $175k",
    val matchRate: Int = 90,
    val matchReason: String,
    val keySkills: List<String> = emptyList(),
    val applySearchQuery: String = "",
    val experienceLevelFit: String = "",
    val missingSkillsToBridge: List<String> = emptyList(),
    val jobType: String = "Full-time",
    val workplaceMode: String = ""
)

enum class WorkplaceFilter(val label: String) {
    ALL("All Modes"),
    REMOTE("Remote"),
    HYBRID("Hybrid"),
    ONSITE("On-site")
}

enum class SalaryRangeFilter(
    val label: String,
    val minDollars: Int?,
    val maxDollars: Int?
) {
    ALL("Any Salary", null, null),
    UP_TO_100K("Under $100k", 0, 100_000),
    RANGE_100K_150K("$100k - $150k", 100_000, 150_000),
    RANGE_150K_200K("$150k - $200k", 150_000, 200_000),
    ABOVE_200K("$200k+", 200_000, null)
}

enum class JobTypeFilter(val label: String) {
    ALL("All Types"),
    FULL_TIME("Full-time"),
    CONTRACT("Contract"),
    PART_TIME("Part-time"),
    INTERNSHIP("Internship")
}

data class JobDiscoveryFilterState(
    val workplace: WorkplaceFilter = WorkplaceFilter.ALL,
    val salaryRange: SalaryRangeFilter = SalaryRangeFilter.ALL,
    val jobType: JobTypeFilter = JobTypeFilter.ALL
) {
    val activeFilterCount: Int
        get() = listOf(
            workplace != WorkplaceFilter.ALL,
            salaryRange != SalaryRangeFilter.ALL,
            jobType != JobTypeFilter.ALL
        ).count { it }

    val hasActiveFilters: Boolean
        get() = activeFilterCount > 0

    fun summaryTags(): List<String> = buildList {
        if (workplace != WorkplaceFilter.ALL) add(workplace.label)
        if (salaryRange != SalaryRangeFilter.ALL) add(salaryRange.label)
        if (jobType != JobTypeFilter.ALL) add(jobType.label)
    }
}

sealed interface JobDiscoveryUiState {
    data object Idle : JobDiscoveryUiState
    data object Loading : JobDiscoveryUiState
    data class Success(
        val jobs: List<JobOpportunity>,
        val sourceLabel: String
    ) : JobDiscoveryUiState
    data class Error(val message: String) : JobDiscoveryUiState
}

data class ResumeAuthenticityResult(
    val verdict: String = "Authentic Resume", // "Authentic Resume", "Suspicious / Unverified", "Likely Fake / Fabricated"
    val trustScore: Int = 85,
    val isLikelyFake: Boolean = false,
    val summary: String = "Resume timeline, organizations, and technical claims appear consistent and verifiable.",
    val authenticitySignals: List<String> = emptyList(),
    val redFlags: List<String> = emptyList(),
    val verificationTips: List<String> = emptyList()
)

data class ResumeAnalysisResult(
    val id: String = UUID.randomUUID().toString(),
    val candidateName: String,
    val targetRole: String,
    val overallScore: Int,
    val scoreGrade: String,
    val scoreExplanation: String,
    val scoreBreakdown: ScoreBreakdown,
    val jobOpportunityRate: String,
    val jobOpportunitySummary: String,
    val strengths: List<SkillStrength>,
    val weaknesses: List<SkillWeakness>,
    val keyImprovements: List<ResumeImprovement>,
    val recommendedCompanies: List<CompanyRecommendation>,
    val salaryEstimation: SalaryEstimation,
    val optimizedTemplate: OptimizedResumeTemplate,
    val rawResumeText: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val authenticityResult: ResumeAuthenticityResult = ResumeAuthenticityResult()
)

data class WorkExperienceItem(
    val roleTitle: String,
    val company: String,
    val period: String,
    val location: String = "Remote",
    val bulletPoints: List<String> = emptyList()
)

data class ProjectExperienceItem(
    val projectName: String,
    val roleOrTechStack: String = "",
    val period: String = "",
    val highlights: List<String> = emptyList()
)

data class ParsedResumeData(
    val id: String = java.util.UUID.randomUUID().toString(),
    val candidateName: String = "",
    val email: String = "",
    val phone: String = "",
    val linkedinOrGithub: String = "",
    val targetRole: String = "",
    val summary: String = "",
    val technicalSkills: List<String> = emptyList(),
    val softSkills: List<String> = emptyList(),
    val workExperience: List<WorkExperienceItem> = emptyList(),
    val projects: List<ProjectExperienceItem> = emptyList(),
    val education: String = "",
    val certifications: List<String> = emptyList(),
    val yearsOfExperience: String = "",
    val rawText: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ExternalJobPosting(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val companyName: String,
    val location: String = "Remote",
    val salary: String = "Competitive",
    val jobType: String = "Full-time",
    val requiredSkills: List<String> = emptyList(),
    val matchedSkills: List<String> = emptyList(),
    val missingSkills: List<String> = emptyList(),
    val matchPercent: Int = 75,
    val descriptionSnippet: String = "",
    val url: String = "",
    val source: String = "Remotive API",
    val publishedAt: String = ""
)

data class SmartTipItem(
    val id: String = UUID.randomUUID().toString(),
    val category: String, // "Metric", "Action Verb", "Keyword", "Clarity", "Structure"
    val title: String,
    val suggestion: String,
    val exampleRewrite: String = ""
)

data class QuickInterviewTipItem(
    val id: String = UUID.randomUUID().toString(),
    val category: String, // "Opening Hook", "Technical Proof", "Project Story", "Pacing"
    val tipTitle: String,
    val actionableAdvice: String
)

data class ScheduledInterview(
    val id: String = UUID.randomUUID().toString(),
    val targetRole: String,
    val scheduledTimeMillis: Long,
    val reminderMinutesBefore: Int = 15,
    val notes: String = "",
    val addedToDeviceCalendar: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class VoiceNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val category: String = "Interview Prep",
    val durationSeconds: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class ResumeVersionItem(
    val id: String = UUID.randomUUID().toString(),
    val versionNumber: Int,
    val label: String,
    val targetRole: String,
    val resumeText: String,
    val overallScore: Int,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class ApplicationStatus(val label: String) {
    SAVED("Saved"),
    APPLIED("Applied"),
    INTERVIEWING("Interviewing"),
    OFFERED("Offered"),
    REJECTED("Rejected")
}

data class JobApplicationItem(
    val id: String = UUID.randomUUID().toString(),
    val jobTitle: String,
    val companyName: String,
    val location: String = "Remote",
    val salaryRange: String = "",
    val status: ApplicationStatus = ApplicationStatus.APPLIED,
    val notes: String = "",
    val jobUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class InterviewSessionRecord(
    val id: String = UUID.randomUUID().toString(),
    val targetRole: String,
    val overallScore: Int,
    val technicalScore: Int,
    val clarityScore: Int,
    val problemSolvingScore: Int,
    val questionCount: Int = 5,
    val timestamp: Long = System.currentTimeMillis()
)

data class CareerMilestoneItem(
    val id: String,
    val title: String,
    val description: String,
    val badgeCategory: String,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long = 0L
)

data class PendingSyncItem(
    val id: String = UUID.randomUUID().toString(),
    val operationType: String, // "ANALYZE_RESUME", "SAVE_DRAFT"
    val payloadText: String,
    val targetRole: String,
    val createdAt: Long = System.currentTimeMillis(),
    val status: String = "PENDING"
)

enum class PdfTemplateStyle(val label: String, val subtitle: String) {
    MODERN("Modern", "Accent header bar & crisp blue section headers"),
    CREATIVE("Creative", "Vibrant purple/emerald highlights & dynamic badges"),
    PROFESSIONAL("Professional", "Classic executive navy & minimal ATS serif styling")
}

data class ExportCustomizationOptions(
    val templateStyle: PdfTemplateStyle = PdfTemplateStyle.MODERN,
    val includeSummary: Boolean = true,
    val includeCompetencies: Boolean = true,
    val includeExperience: Boolean = true,
    val includeProjects: Boolean = true,
    val includeEducation: Boolean = true
)

data class CareerCoachMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CoverLetterDraft(
    val roleTitle: String,
    val companyName: String,
    val tone: String,
    val content: String
)

data class InterviewFlashcard(
    val id: String = UUID.randomUUID().toString(),
    val frontPrompt: String,
    val backTalkingPoint: String,
    val category: String,
    val isMastered: Boolean = false
)

data class InterviewChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val category: String, // "Documentation", "Company & Role Research", "Attire & Environment"
    val title: String,
    val detail: String,
    val isChecked: Boolean = false
)

data class HeatmapSectionScore(
    val sectionName: String,
    val scorePercent: Int,
    val statusLabel: String, // "Strong", "Solid", "Needs Boost", "Critical Gap"
    val recommendation: String
)

data class ResumeAuditIssue(
    val id: String = UUID.randomUUID().toString(),
    val auditorType: String, // "Accessibility", "Layout"
    val severity: String, // "High", "Medium", "Pass"
    val title: String,
    val description: String,
    val actionableFix: String
)

data class AbTestVariationResult(
    val label: String,
    val score: Int,
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val summaryVerdict: String
)

data class LearningRoadmapStep(
    val phaseTitle: String,
    val timeframe: String,
    val focusSkills: List<String>,
    val milestoneDeliverable: String
)

data class SampleResume(
    val id: String,
    val title: String,
    val candidateName: String,
    val targetRole: String,
    val experienceLevel: String,
    val resumeText: String
)

object SampleResumeData {
    val samples = listOf(
        SampleResume(
            id = "se_cloud",
            title = "Full Stack Cloud Engineer",
            candidateName = "Alex Morgan",
            targetRole = "Senior Full Stack Engineer",
            experienceLevel = "4-6 Years Exp",
            resumeText = """
Alex Morgan
San Francisco, CA | alex.morgan.dev@email.com | github.com/alexm-cloud | linkedin.com/in/alexmorgan-dev

PROFESSIONAL SUMMARY
Passionate Full Stack Engineer with 5 years of software engineering experience specializing in Kotlin, TypeScript, React, and cloud architectures on AWS and GCP. Experienced in building microservices, REST/GraphQL APIs, and scalable mobile/web applications.

TECHNICAL SKILLS
- Languages: Kotlin, Java, TypeScript, Python, SQL
- Frontend & Mobile: React, Next.js, Android (Jetpack Compose), HTML5, CSS3, Tailwind CSS
- Backend & Cloud: Node.js, Spring Boot, PostgreSQL, MongoDB, Redis, AWS (S3, Lambda, ECS), Docker, Kubernetes
- Tools & Practices: CI/CD (GitHub Actions), Git, Agile/Scrum, Jest, JUnit, REST, GraphQL

WORK EXPERIENCE

Full Stack Software Engineer | CloudScale Systems (2022 - Present)
- Developed and maintained multiple customer-facing web and mobile applications using React and Kotlin.
- Worked on AWS infrastructure migration and set up Docker containers for microservices.
- Implemented user authentication and security features.
- Collaborated with product managers and designers to deliver new sprint features on schedule.
- Participated in code reviews and fixed critical bugs in production databases.

Junior Software Developer | Apex Next Innovations (2020 - 2022)
- Built internal tooling dashboards using React and Node.js.
- Wrote unit and integration tests using Jest and JUnit.
- Optimized SQL queries and database schemas for PostgreSQL.
- Assisted senior engineers in debugging production incidents.

EDUCATION
B.S. in Computer Science | University of California, Davis (2016 - 2020)
- Relevant Coursework: Data Structures & Algorithms, Distributed Systems, Database Management
            """.trimIndent()
        ),
        SampleResume(
            id = "product_mgr",
            title = "Technical Product Manager",
            candidateName = "Jordan Lee",
            targetRole = "Lead Product Manager",
            experienceLevel = "6+ Years Exp",
            resumeText = """
Jordan Lee
New York, NY | jordan.lee.pm@email.com | linkedin.com/in/jordanlee-pm

EXECUTIVE SUMMARY
Data-driven Product Manager with 6+ years driving enterprise B2B SaaS and AI-powered products from zero to one and scaling to multi-million ARR. Expert in product strategy, user discovery, agile product roadmapping, and cross-functional team leadership.

CORE COMPETENCIES
Product Strategy, Agile / Scrum Roadmapping, OKR Planning, Customer Discovery, Market Research, Product Analytics (Mixpanel, Amplitude), SQL, Wireframing (Figma), A/B Testing, Go-To-Market Execution.

PROFESSIONAL EXPERIENCE

Senior Product Manager | Omnivue Analytics (2021 - Present)
- Led product roadmap for enterprise business intelligence analytics dashboard used by 120+ Fortune 500 customers.
- Defined product vision, wrote PRDs, and partnered with engineering and UX design teams.
- Conducted user interviews and analyzed qualitative/quantitative telemetry to prioritize feature backlogs.
- Launched self-serve onboarding flow that improved customer activation.
- Managed sprint ceremonies, bi-weekly releases, and customer advisory board reviews.

Product Manager | FinEdge Solutions (2018 - 2021)
- Managed core payments and checkout experience for mobile banking app.
- Collaborated with engineering to integrate stripe payments and KYC verification workflows.
- Increased user retention through targeted feature experiments and personalization.
- Coordinated cross-departmental product launches with sales, marketing, and legal teams.

EDUCATION & CERTIFICATIONS
- B.A. in Economics & Information Science | Columbia University (2014 - 2018)
- Certified Scrum Product Owner (CSPO) | Pragmatic Institute Certified (PMC-III)
            """.trimIndent()
        ),
        SampleResume(
            id = "ai_ml",
            title = "AI / ML Data Scientist",
            candidateName = "Dr. Priya Sharma",
            targetRole = "Staff AI / ML Engineer",
            experienceLevel = "5+ Years Exp",
            resumeText = """
Dr. Priya Sharma
Seattle, WA | priya.sharma.ml@email.com | github.com/priyasharma-ai

SUMMARY
Applied AI / Machine Learning Scientist with Ph.D. in Computer Science and 5 years industry experience developing Large Language Model (LLM) fine-tuning pipelines, RAG systems, NLP recommendation engines, and computer vision models deployed at scale.

TECHNICAL EXPERTISE
- Frameworks: PyTorch, TensorFlow, Hugging Face Transformers, LangChain, LlamaIndex, vLLM
- ML Disciplines: LLM Fine-Tuning (LoRA, QLoRA), Retrieval-Augmented Generation (RAG), Vector Embeddings (Milvus, Pinecone), Deep Learning
- MLOps & Infrastructure: MLflow, Kubeflow, Ray, Triton Inference Server, AWS SageMaker, Docker, Kubernetes
- Languages: Python, C++, SQL, Bash

EXPERIENCE

Senior Machine Learning Engineer | DeepCognition Labs (2022 - Present)
- Built enterprise multimodal generative AI pipelines utilizing Gemini and open-source foundation models.
- Developed RAG architecture integrating vector search over unstructured enterprise PDF/JSON documents.
- Optimized inference latency using model quantization (AWQ/FP8) and tensor parallelism.
- Supervised data curation, evaluation benchmarks, and safety guardrails.

Data Scientist | Visionary Data Technologies (2019 - 2022)
- Researched and deployed predictive NLP classification models for customer sentiment and churn prediction.
- Designed automated feature engineering pipelines in Spark and Snowflake.
- Authored 3 papers accepted at top ML conferences (NeurIPS/ICLR workshops).

EDUCATION
- Ph.D. in Computer Science (Machine Learning focus) | University of Washington (2015 - 2019)
- B.Tech in Computer Engineering | IIT Bombay (2011 - 2015)
            """.trimIndent()
        ),
        SampleResume(
            id = "growth_mkt",
            title = "Growth Marketing Manager",
            candidateName = "Marcus Vance",
            targetRole = "Director of Growth Marketing",
            experienceLevel = "7+ Years Exp",
            resumeText = """
Marcus Vance
Austin, TX | marcus.vance.mkt@email.com | linkedin.com/in/marcusvance-growth

SUMMARY
Performance & Growth Marketing Leader with 7 years driving scalable customer acquisition, lifecycle marketing, and brand expansion for fast-growing SaaS and consumer tech businesses. Proven track record of managing $5M+ annual paid media budgets.

KEY SKILLS
Growth Marketing, Paid Acquisition (Google Ads, Meta, LinkedIn, TikTok), SEO & Content Strategy, CRM & Marketing Automation (HubSpot, Braze), Funnel Optimization, CAC/LTV Modeling, SQL, Looker, Webflow.

EXPERIENCE

Head of Growth Marketing | NovaWave SaaS (2021 - Present)
- Directed omnichannel acquisition strategies across search, social, and programmatic display channels.
- Managed an annual performance marketing budget of $4.2M while reducing customer acquisition cost.
- Built email lifecycle nurturing sequences that lifted conversion rates from freemium to paid tiers.
- Led growth experimentation team conducting weekly landing page and onboarding A/B tests.

Growth Marketing Specialist | PulseDigital Media (2017 - 2021)
- Managed paid search and paid social campaigns for B2B tech clients.
- Implemented conversion tracking, Google Tag Manager, and UTM attribution schemas.
- Produced SEO content strategy and targeted landing pages that drove organic inbound pipeline.

EDUCATION
B.S. in Business Administration & Marketing | University of Texas at Austin (2013 - 2017)
            """.trimIndent()
        )
    )
}

data class LinkedInAuthState(
    val isConnected: Boolean = false,
    val isAuthenticating: Boolean = false,
    val accessToken: String = "",
    val expiresAtMillis: Long = 0L,
    val csrfState: String = "",
    val codeVerifier: String = "",
    val memberSub: String = "",
    val fullName: String = "",
    val email: String = "",
    val pictureUrl: String = "",
    val locale: String = "",
    val statusMessage: String = "Not connected to LinkedIn yet.",
    val errorMessage: String? = null
)

data class LinkedInSyncedProfile(
    val fullName: String = "",
    val email: String = "",
    val headline: String = "",
    val targetRole: String = "",
    val location: String = "",
    val summary: String = "",
    val skills: List<String> = emptyList(),
    val workExperience: List<WorkExperienceItem> = emptyList(),
    val education: String = "",
    val certifications: List<String> = emptyList(),
    val profileUrl: String = "",
    val pictureUrl: String = "",
    val fetchedViaOAuthApi: Boolean = false,
    val rawSourceText: String = "",
    val syncedAt: Long = System.currentTimeMillis()
)

data class LinkedInImportSelection(
    val includeSummary: Boolean = true,
    val includeSkills: Boolean = true,
    val includeExperience: Boolean = true,
    val includeEducation: Boolean = true
)

