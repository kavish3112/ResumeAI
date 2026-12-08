package com.example.data.repository

import com.example.data.model.CompanyRecommendation
import com.example.data.model.CourseRecommendation
import com.example.data.model.JobOpportunity
import com.example.data.model.OptimizedBulletPoint
import com.example.data.model.OptimizedResumeTemplate
import com.example.data.model.ParsedResumeData
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.ResumeImprovement
import com.example.data.model.RoleSalaryComparisonItem
import com.example.data.model.SalaryEstimation
import com.example.data.model.ScoreBreakdown
import com.example.data.model.SkillStrength
import com.example.data.model.SkillWeakness
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Domain- & Resume-aware analyzer engine.
 * Ensures strengths (advantages), weaknesses (disadvantages), key improvements,
 * company suggestions, job opportunities, and course recommendations strictly adapt
 * to BOTH the candidate's actual resume text AND their chosen target job role.
 */
object RoleResumeAnalyzerEngine {

    enum class RoleDomain {
        ANDROID_MOBILE,
        FRONTEND_WEB,
        BACKEND_CLOUD,
        FULL_STACK,
        AI_ML_DATA_SCIENCE,
        DATA_ANALYTICS,
        CYBERSECURITY,
        DEVOPS_SRE,
        PRODUCT_MANAGEMENT,
        UI_UX_DESIGN,
        MARKETING_GROWTH,
        FINANCE_BANKING,
        MECHANICAL_HARDWARE,
        SALES_BD,
        HR_PEOPLE,
        HEALTHCARE_CLINICAL
    }

    private data class DomainProfile(
        val domain: RoleDomain,
        val displaySector: String,
        val benchmarkSkills: List<String>,
        val companies: List<DomainCompanySeed>,
        val defaultMinSalary: Int,
        val defaultMedianSalary: Int,
        val defaultMaxSalary: Int,
        val topPaySkills: List<String>,
        val salaryBoostTip: String
    )

    private data class DomainCompanySeed(
        val name: String,
        val category: String,
        val roleTemplate: String,
        val location: String,
        val focusSkills: List<String>,
        val hiringNote: String
    )

    private val domainProfiles: Map<RoleDomain, DomainProfile> = mapOf(
        RoleDomain.ANDROID_MOBILE to DomainProfile(
            domain = RoleDomain.ANDROID_MOBILE,
            displaySector = "Mobile Consumer & App Ecosystems",
            benchmarkSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "Room", "Hilt", "REST APIs", "CI/CD", "MVVM", "Unit Testing", "Firebase"),
            companies = listOf(
                DomainCompanySeed("Google", "Big Tech & Android Platform", "Android Software Engineer", "Mountain View, CA / Remote", listOf("Kotlin", "Jetpack Compose", "Coroutines", "Clean Architecture"), "Builds flagship Android experiences and Jetpack libraries at massive global scale."),
                DomainCompanySeed("Cash App (Block)", "Mobile Fintech", "Senior Android Engineer", "San Francisco, CA / Remote", listOf("Kotlin", "Coroutines", "Security", "Modularization"), "Values clean modular mobile architecture and resilient offline-first payment flows."),
                DomainCompanySeed("Duolingo", "EdTech & Gamified Mobile", "Android Product Engineer", "Pittsburgh, PA / Hybrid", listOf("Kotlin", "Jetpack Compose", "A/B Testing", "Animations"), "Prioritizes polished 60fps UI interactions, Compose transitions, and high retention experimentation."),
                DomainCompanySeed("Spotify", "Consumer Audio Streaming", "Mobile Client Engineer (Android)", "New York, NY / Remote", listOf("Kotlin", "Offline Sync", "Media3", "Performance Tuning"), "Actively hires mobile engineers skilled in offline caching, streaming playback, and modular apps."),
                DomainCompanySeed("Uber", "Real-Time Mobility Platform", "Android Core Experience Engineer", "San Francisco, CA / Hybrid", listOf("Kotlin", "Java", "Location Services", "Low-Latency UI"), "Recruits mobile specialists optimizing real-time maps, state synchronization, and battery efficiency.")
            ),
            defaultMinSalary = 125000,
            defaultMedianSalary = 162000,
            defaultMaxSalary = 205000,
            topPaySkills = listOf("Jetpack Compose", "Kotlin Coroutines", "Multi-Module Architecture"),
            salaryBoostTip = "+$18k-$30k with Kotlin Multiplatform (KMP) and offline synchronization expertise"
        ),
        RoleDomain.AI_ML_DATA_SCIENCE to DomainProfile(
            domain = RoleDomain.AI_ML_DATA_SCIENCE,
            displaySector = "Artificial Intelligence & Machine Learning",
            benchmarkSkills = listOf("Python", "PyTorch", "TensorFlow", "Transformers", "RAG", "LLM", "SQL", "Docker", "Kubernetes", "MLflow"),
            companies = listOf(
                DomainCompanySeed("NVIDIA", "AI Compute & Accelerated Systems", "Deep Learning Software Engineer", "Santa Clara, CA / Remote", listOf("PyTorch", "C++", "CUDA", "LLM Inference"), "Leads global model training and tensor inference optimization infrastructure."),
                DomainCompanySeed("Databricks", "Data & AI Platform", "Applied ML Engineer", "San Francisco, CA / Remote", listOf("Python", "Spark", "MLflow", "RAG", "LLMs"), "Hires engineers scaling enterprise generative AI agents and lakehouse ML pipelines."),
                DomainCompanySeed("Scale AI", "AI Evaluation & Foundation Models", "Machine Learning Research Engineer", "San Francisco, CA / Hybrid", listOf("Python", "PyTorch", "RLHF", "Evaluation Benchmarks"), "Rapidly expanding applied AI evaluation, fine-tuning, and safety pipelines."),
                DomainCompanySeed("Hugging Face", "Open-Source AI Ecosystem", "ML Solutions Engineer", "Remote (Global)", listOf("Transformers", "Python", "PyTorch", "Quantization"), "Strong culture match for hands-on open-source model adaptation and inference serving."),
                DomainCompanySeed("Anthropic", "Frontier AI Safety & Research", "Applied AI Engineer", "San Francisco, CA / Hybrid", listOf("Python", "Distributed Systems", "LLM Alignment", "Evaluation"), "Recruits engineers building reliable tool-use workflows and large-scale inference systems.")
            ),
            defaultMinSalary = 145000,
            defaultMedianSalary = 190000,
            defaultMaxSalary = 250000,
            topPaySkills = listOf("LLM Fine-Tuning / RAG", "PyTorch", "vLLM / Inference Optimization"),
            salaryBoostTip = "+$25k-$45k with distributed GPU training (Ray/DeepSpeed) and production RAG evaluation"
        ),
        RoleDomain.DATA_ANALYTICS to DomainProfile(
            domain = RoleDomain.DATA_ANALYTICS,
            displaySector = "Business Intelligence & Data Analytics",
            benchmarkSkills = listOf("SQL", "Python", "Tableau", "Power BI", "Looker", "dbt", "Snowflake", "BigQuery", "A/B Testing", "Statistics"),
            companies = listOf(
                DomainCompanySeed("Snowflake", "Data Cloud", "Analytics Engineer", "Bozeman, MT / Remote", listOf("SQL", "dbt", "Data Modeling", "Snowflake"), "Core leader in modern ELT data warehousing and analytics engineering."),
                DomainCompanySeed("Airbnb", "Global Travel Marketplace", "Senior Data Analyst - Trust & Growth", "San Francisco, CA / Remote", listOf("SQL", "Python", "Experimentation", "A/B Testing"), "Prioritizes experimentation rigor, metric design, and marketplace funnel insights."),
                DomainCompanySeed("Tableau (Salesforce)", "Visual Analytics", "Lead BI & Analytics Consultant", "Seattle, WA / Hybrid", listOf("Tableau", "SQL", "Dashboarding", "Stakeholder Storytelling"), "Values turning messy telemetry into executive decision dashboards."),
                DomainCompanySeed("Netflix", "Streaming Entertainment", "Content & Product Analytics Manager", "Los Gatos, CA / Hybrid", listOf("SQL", "Python", "Causal Inference", "Metrics"), "Data-first culture connecting viewer behavioral insights directly to product bets."),
                DomainCompanySeed("Shopify", "Commerce Platform", "Staff Data Scientist - Merchant Analytics", "Remote (North America)", listOf("SQL", "BigQuery", "Python", "Cohort Analysis"), "Builds merchant growth intelligence across millions of storefronts.")
            ),
            defaultMinSalary = 95000,
            defaultMedianSalary = 130000,
            defaultMaxSalary = 168000,
            topPaySkills = listOf("dbt", "Snowflake / BigQuery", "Causal A/B Experimentation"),
            salaryBoostTip = "+$15k-$25k by adding dbt transformation modeling and causal inference experimentation"
        ),
        RoleDomain.FRONTEND_WEB to DomainProfile(
            domain = RoleDomain.FRONTEND_WEB,
            displaySector = "Frontend & Modern Web Platforms",
            benchmarkSkills = listOf("TypeScript", "React", "Next.js", "JavaScript", "HTML5", "CSS3", "Tailwind", "GraphQL", "Jest", "Accessibility"),
            companies = listOf(
                DomainCompanySeed("Vercel", "Frontend Cloud & Next.js", "Senior Frontend Engineer", "Remote (Global)", listOf("Next.js", "React", "TypeScript", "Web Performance"), "At the forefront of React Server Components, Edge rendering, and DX tooling."),
                DomainCompanySeed("Figma", "Collaborative Design Software", "Product Engineer - Web Canvas", "San Francisco, CA / Hybrid", listOf("TypeScript", "React", "DOM Performance", "State Management"), "Values obsession with UI responsiveness, pixel craft, and zero-jank rendering."),
                DomainCompanySeed("Shopify", "Global Commerce", "Senior Web Developer (React/TS)", "Remote", listOf("React", "TypeScript", "GraphQL", "Accessibility"), "Recruits frontend specialists scaling fast, accessible storefront checkouts."),
                DomainCompanySeed("Linear", "Developer Productivity SaaS", "UI & Frontend Engineer", "Remote (US/EU)", listOf("TypeScript", "React", "Keyboard UX", "CSS Animations"), "Famous for ultra-snappy local-first web interfaces and sleek design execution."),
                DomainCompanySeed("Canva", "Visual Communication Platform", "Frontend Software Engineer", "Austin, TX / Sydney / Remote", listOf("TypeScript", "React", "HTML5 Canvas", "Testing"), "Builds rich browser-based creative workflows used by 180M+ monthly creators.")
            ),
            defaultMinSalary = 115000,
            defaultMedianSalary = 148000,
            defaultMaxSalary = 190000,
            topPaySkills = listOf("TypeScript", "Next.js", "Web Performance & Core Web Vitals"),
            salaryBoostTip = "+$15k-$25k with Next.js App Router, WCAG accessibility compliance, and Playwright testing"
        ),
        RoleDomain.BACKEND_CLOUD to DomainProfile(
            domain = RoleDomain.BACKEND_CLOUD,
            displaySector = "Distributed Backend & Cloud Infrastructure",
            benchmarkSkills = listOf("Java", "Go", "Kotlin", "Python", "PostgreSQL", "Redis", "Kafka", "Docker", "Kubernetes", "AWS"),
            companies = listOf(
                DomainCompanySeed("Datadog", "Cloud Observability SaaS", "Senior Distributed Systems Engineer", "New York, NY / Remote", listOf("Go", "Kafka", "Kubernetes", "Telemetry"), "Scales high-throughput event ingestion pipelines handling trillions of points daily."),
                DomainCompanySeed("Cloudflare", "Edge Compute & Security", "Systems & Backend Engineer", "Austin, TX / Remote", listOf("Go", "Rust", "Distributed Caching", "Linux"), "Ideal match for latency optimization, network APIs, and globally replicated storage."),
                DomainCompanySeed("Confluent", "Event Streaming Platform", "Cloud Backend Engineer", "Mountain View, CA / Remote", listOf("Kafka", "Java", "Kubernetes", "Microservices"), "Hires distributed infrastructure engineers building resilient streaming microservices."),
                DomainCompanySeed("Stripe", "Financial Infrastructure", "Backend API & Ledger Engineer", "San Francisco, CA / Remote", listOf("Java", "Go", "PostgreSQL", "Idempotency"), "Values transactional reliability, API correctness, and low-latency payment processing."),
                DomainCompanySeed("MongoDB", "Developer Data Platform", "Cloud Database Engineer", "New York, NY / Hybrid", listOf("Cloud Systems", "Distributed Storage", "AWS/GCP", "APIs"), "Recruits engineers scaling multi-cloud database control planes and query engines.")
            ),
            defaultMinSalary = 130000,
            defaultMedianSalary = 168000,
            defaultMaxSalary = 215000,
            topPaySkills = listOf("Distributed Systems", "Kafka / Event Streaming", "Kubernetes & AWS"),
            salaryBoostTip = "+$20k-$35k with multi-region fault tolerance and high-QPS database tuning"
        ),
        RoleDomain.FULL_STACK to DomainProfile(
            domain = RoleDomain.FULL_STACK,
            displaySector = "Full Stack SaaS & Product Engineering",
            benchmarkSkills = listOf("TypeScript", "React", "Node.js", "Python", "Kotlin", "SQL", "PostgreSQL", "AWS", "Docker", "REST/GraphQL"),
            companies = listOf(
                DomainCompanySeed("Atlassian", "Collaboration & SaaS", "Senior Full Stack Engineer", "Remote / Austin, TX", listOf("React", "TypeScript", "Java/Node.js", "Microservices"), "Emphasizes end-to-end feature ownership across Jira, Confluence, and cloud APIs."),
                DomainCompanySeed("Notion", "Connected Workspace", "Product Full Stack Engineer", "San Francisco, CA / Hybrid", listOf("TypeScript", "React", "PostgreSQL", "API Design"), "Seeks versatile builders shipping thoughtful UI paired with durable data modeling."),
                DomainCompanySeed("HubSpot", "CRM & Enterprise SaaS", "Tech Lead - Full Stack", "Cambridge, MA / Remote", listOf("React", "Java/Kotlin", "SQL", "AWS"), "Strong autonomous pod structure rewarding full-lifecycle web and backend delivery."),
                DomainCompanySeed("DoorDash", "Real-Time Logistics", "Full Stack Software Engineer", "San Francisco, CA / Seattle / Remote", listOf("React", "Kotlin/Python", "Microservices", "Redis"), "Fast-moving consumer & merchant tools linking real-time fulfillment backends to clean UI."),
                DomainCompanySeed("Dropbox", "Cloud Collaboration", "Full Stack Product Engineer", "Remote (Virtual First)", listOf("TypeScript", "Python", "GraphQL", "Cloud Sync"), "Remote-first engineering culture focused on high-throughput web apps and clean APIs.")
            ),
            defaultMinSalary = 120000,
            defaultMedianSalary = 155000,
            defaultMaxSalary = 198000,
            topPaySkills = listOf("TypeScript + React", "Cloud Microservices", "PostgreSQL Optimization"),
            salaryBoostTip = "+$15k-$25k by highlighting end-to-end architecture and CI/CD ownership"
        ),
        RoleDomain.CYBERSECURITY to DomainProfile(
            domain = RoleDomain.CYBERSECURITY,
            displaySector = "Cybersecurity & Cloud Defense",
            benchmarkSkills = listOf("SIEM", "IAM", "Zero Trust", "Penetration Testing", "SOC", "AWS Security", "Python", "Terraform", "Network Security", "CISSP/Security+"),
            companies = listOf(
                DomainCompanySeed("CrowdStrike", "Endpoint & Cloud Security", "Senior Cloud Security Engineer", "Austin, TX / Remote", listOf("Threat Hunting", "SIEM", "AWS Security", "Python"), "World leader in AI-native endpoint threat detection and zero-trust defense."),
                DomainCompanySeed("Palo Alto Networks", "Enterprise Cybersecurity", "Security Architecture Specialist", "Santa Clara, CA / Hybrid", listOf("Network Security", "IAM", "Zero Trust", "Kubernetes"), "Hires across firewall telemetry, Prisma Cloud posture, and incident response."),
                DomainCompanySeed("Zscaler", "Zero Trust Exchange", "Cloud Security Analyst / Engineer", "San Jose, CA / Remote", listOf("Zero Trust", "SAML/OIDC", "SASE", "Traffic Inspection"), "Actively recruits specialists protecting global enterprise cloud access."),
                DomainCompanySeed("Okta", "Identity & Access Management", "Identity Security Engineer", "San Francisco, CA / Remote", listOf("IAM", "OAuth2", "OIDC", "Threat Detection"), "Core focus on authentication hardening, identity threat detection, and compliance."),
                DomainCompanySeed("SentinelOne", "Autonomous AI Security", "Security Detection Engineer", "Mountain View, CA / Remote", listOf("EDR", "Malware Analysis", "Python", "SOC Automation"), "Strong match for automated detection engineering and purple-team threat modeling.")
            ),
            defaultMinSalary = 115000,
            defaultMedianSalary = 152000,
            defaultMaxSalary = 195000,
            topPaySkills = listOf("Zero Trust & IAM", "Cloud Security Posture (AWS/GCP)", "SIEM / Detection Automation"),
            salaryBoostTip = "+$20k-$30k with CISSP, OSCP, or AWS Certified Security - Specialty"
        ),
        RoleDomain.DEVOPS_SRE to DomainProfile(
            domain = RoleDomain.DEVOPS_SRE,
            displaySector = "DevOps, Platform & Site Reliability",
            benchmarkSkills = listOf("Kubernetes", "Terraform", "AWS", "GCP", "Docker", "CI/CD", "GitHub Actions", "Prometheus", "Linux", "Python/Go"),
            companies = listOf(
                DomainCompanySeed("HashiCorp (IBM)", "Infrastructure Automation", "Senior Infrastructure / Platform Engineer", "Remote", listOf("Terraform", "Kubernetes", "Vault", "Multi-Cloud"), "Ideal match for Infrastructure-as-Code pipelines and zero-trust secrets automation."),
                DomainCompanySeed("GitLab", "DevSecOps Platform", "Site Reliability Engineer", "Remote (All-Remote)", listOf("Kubernetes", "CI/CD", "Terraform", "GCP"), "Industry pioneer in automated CI/CD, observability, and high-availability SRE."),
                DomainCompanySeed("Grafana Labs", "Observability Stack", "Cloud Reliability Engineer", "Remote", listOf("Prometheus", "Grafana", "Kubernetes", "Go"), "Seeks SREs passionate about SLOs, distributed tracing, and automated alerting."),
                DomainCompanySeed("Fastly", "Edge Cloud Platform", "Staff Production / SRE Engineer", "San Francisco, CA / Remote", listOf("Linux", "Networking", "Ansible", "Incident Response"), "Values deep systems debugging, edge reliability, and sub-second failover."),
                DomainCompanySeed("Red Hat", "Enterprise Open Source & OpenShift", "Cloud Platform DevOps Engineer", "Raleigh, NC / Remote", listOf("Kubernetes", "Docker", "Linux", "CI/CD"), "Recruits platform engineers automating hybrid cloud container clusters.")
            ),
            defaultMinSalary = 125000,
            defaultMedianSalary = 160000,
            defaultMaxSalary = 205000,
            topPaySkills = listOf("Kubernetes & Helm", "Terraform (IaC)", "Observability (Prometheus/OpenTelemetry)"),
            salaryBoostTip = "+$18k-$28k with CKA (Certified Kubernetes Administrator) and FinOps cloud cost optimization"
        ),
        RoleDomain.PRODUCT_MANAGEMENT to DomainProfile(
            domain = RoleDomain.PRODUCT_MANAGEMENT,
            displaySector = "Product Strategy & SaaS Leadership",
            benchmarkSkills = listOf("Product Strategy", "Roadmapping", "PRDs", "OKRs", "A/B Testing", "SQL", "Figma", "Customer Discovery", "Agile/Scrum", "Go-To-Market"),
            companies = listOf(
                DomainCompanySeed("Atlassian", "Team Collaboration SaaS", "Lead Product Manager - Cloud", "San Francisco, CA / Remote", listOf("Product Strategy", "Enterprise SaaS", "PLG", "OKRs"), "Renowned product-led growth (PLG) organization rewarding data-backed roadmapping."),
                DomainCompanySeed("Shopify", "Merchant Commerce", "Senior Product Manager", "Remote (Americas/EMEA)", listOf("Customer Discovery", "Checkout Funnel", "Payments", "SQL"), "Hires entrepreneurial PMs focused on merchant activation and GMV growth."),
                DomainCompanySeed("Figma", "Design & Product Platform", "Product Manager - Developer Workflows", "San Francisco, CA / Hybrid", listOf("UX Craft", "PRDs", "Agile", "Developer Empathy"), "Values sharp customer intuition and tight engineering-design-product triad partnership."),
                DomainCompanySeed("ServiceNow", "Enterprise Workflow Cloud", "Principal Product Manager - AI Workflows", "Santa Clara, CA / Hybrid", listOf("B2B SaaS", "ARR Growth", "Stakeholder Alignment", "AI Integration"), "Strong demand for enterprise PMs scaling mission-critical Fortune 500 workflows."),
                DomainCompanySeed("Plaid", "Fintech APIs", "Group Product Manager", "New York, NY / San Francisco", listOf("FinTech", "API Strategy", "KYC/Risk", "Go-To-Market"), "Great fit for PMs combining financial workflows, compliance, and platform adoption metrics.")
            ),
            defaultMinSalary = 135000,
            defaultMedianSalary = 172000,
            defaultMaxSalary = 225000,
            topPaySkills = listOf("Product-Led Growth (PLG)", "AI Product Strategy", "SQL & Funnel Analytics"),
            salaryBoostTip = "+$20k-$35k by quantifying ARR growth, activation lift %, and P&L ownership"
        ),
        RoleDomain.UI_UX_DESIGN to DomainProfile(
            domain = RoleDomain.UI_UX_DESIGN,
            displaySector = "Product Design, UX Research & Design Systems",
            benchmarkSkills = listOf("Figma", "Design Systems", "Prototyping", "User Research", "Wireframing", "Usability Testing", "Accessibility (WCAG)", "Material 3", "Interaction Design", "Information Architecture"),
            companies = listOf(
                DomainCompanySeed("Figma", "Collaborative Design", "Senior Product Designer", "San Francisco, CA / Hybrid", listOf("Figma", "Design Systems", "Interaction Craft", "Prototyping"), "Premier destination for design systems thinkers pushing multiplayer creative UX."),
                DomainCompanySeed("Airbnb", "Design-Led Marketplace", "Staff Experience Designer", "San Francisco, CA / Remote", listOf("User Research", "End-to-End Flows", "Mobile/Web UI", "Typography"), "Legendary design-driven leadership embedding UX directly into business strategy."),
                DomainCompanySeed("Adobe", "Creative & Document Cloud", "Senior UX / Interaction Designer", "San Jose, CA / Remote", listOf("Creative Workflows", "Prototyping", "Accessibility", "Usability Testing"), "Recruits versatile designers simplifying complex prosumer tools into intuitive flows."),
                DomainCompanySeed("Canva", "Global Design SaaS", "Lead UI/UX Product Designer", "Austin, TX / Remote", listOf("Design Systems", "Onboarding", "Visual Hierarchy", "Localization"), "Actively hires product designers creating delightful templates and creator tools."),
                DomainCompanySeed("Spotify", "Audio & Consumer Apps", "Senior Product Designer - Personalization", "New York, NY / Stockholm", listOf("Mobile UX", "Motion Design", "User Research", "Material/iOS HIG"), "Values expressive consumer design, accessibility, and iterative discovery testing.")
            ),
            defaultMinSalary = 110000,
            defaultMedianSalary = 145000,
            defaultMaxSalary = 185000,
            topPaySkills = listOf("Multi-Brand Design Systems", "Interactive Prototyping", "Quantitative Usability Research"),
            salaryBoostTip = "+$15k-$25k with documented Figma token systems and WCAG 2.2 AA accessibility case studies"
        ),
        RoleDomain.MARKETING_GROWTH to DomainProfile(
            domain = RoleDomain.MARKETING_GROWTH,
            displaySector = "Growth Marketing, Demand Gen & Brand",
            benchmarkSkills = listOf("Paid Acquisition", "Google Ads", "Meta Ads", "SEO", "HubSpot", "Braze", "CAC/LTV", "Conversion Rate Optimization", "SQL", "Lifecycle Marketing"),
            companies = listOf(
                DomainCompanySeed("HubSpot", "CRM & Inbound Marketing", "Director / Senior Growth Marketing Manager", "Boston, MA / Remote", listOf("Inbound SEO", "Lifecycle CRM", "Demand Gen", "Attribution"), "Industry gold standard for inbound content funnels and PLG revenue attribution."),
                DomainCompanySeed("Duolingo", "Viral Consumer Growth", "Growth & Lifecycle Marketing Lead", "New York, NY / Pittsburgh", listOf("Retention Loops", "Braze", "Push Experimentation", "Viral Campaigns"), "Matches performance marketers skilled in gamified re-engagement and creative testing."),
                DomainCompanySeed("Shopify", "Commerce Acquisition", "Performance Marketing Manager", "Remote", listOf("Paid Search", "Meta/TikTok Ads", "ROAS Optimization", "CRO"), "High-scale acquisition teams managing multi-million performance media budgets."),
                DomainCompanySeed("Klaviyo", "Marketing Automation SaaS", "Product & Demand Marketing Manager", "Boston, MA / Hybrid", listOf("Email Automation", "Segmentation", "LTV Modeling", "B2B SaaS"), "Strong fit for marketers who speak fluent lifecycle segmentation and ROI."),
                DomainCompanySeed("Nike", "Global Consumer & Digital Brand", "Digital Growth & Media Strategist", "Beaverton, OR / Hybrid", listOf("Omnichannel Paid Media", "Brand Campaigns", "E-Commerce CRO", "Analytics"), "Combines bold brand storytelling with high-precision direct-to-consumer digital attribution.")
            ),
            defaultMinSalary = 95000,
            defaultMedianSalary = 132000,
            defaultMaxSalary = 175000,
            topPaySkills = listOf("CAC/LTV Modeling", "Lifecycle Automation (Braze/HubSpot)", "Multi-Touch Attribution"),
            salaryBoostTip = "+$15k-$28k by linking media spend directly to pipeline SQL/revenue contribution and ROAS lift"
        ),
        RoleDomain.FINANCE_BANKING to DomainProfile(
            domain = RoleDomain.FINANCE_BANKING,
            displaySector = "Finance, Investment Analytics & FinTech",
            benchmarkSkills = listOf("Financial Modeling", "DCF", "Excel/VBA", "SQL", "Python", "Bloomberg", "Risk Analysis", "GAAP", "FP&A", "CFA/CPA"),
            companies = listOf(
                DomainCompanySeed("JPMorgan Chase", "Global Banking & Markets", "Senior Financial / Quantitative Analyst", "New York, NY / Hybrid", listOf("Financial Modeling", "Risk Analytics", "SQL", "Portfolio Valuation"), "Recruits analytical finance specialists across investment banking, treasury, and risk."),
                DomainCompanySeed("BlackRock", "Asset Management & Aladdin", "Investment & Risk Analytics Associate", "New York, NY / Atlanta", listOf("Fixed Income/Equity Risk", "Python", "Aladdin", "Excel"), "Ideal for candidates blending fundamental financial modeling with data automation."),
                DomainCompanySeed("Visa", "Global Payments Network", "Corporate FP&A / Strategic Finance Manager", "Foster City, CA / Austin", listOf("FP&A", "Revenue Forecasting", "SQL", "Unit Economics"), "Values sharp unit economics analysis and executive P&L forecasting."),
                DomainCompanySeed("Goldman Sachs", "Investment & Engineering", "Corporate Treasury / Finance Specialist", "New York, NY / Salt Lake City", listOf("Valuation", "Capital Markets", "Regulatory Reporting", "GAAP"), "High-bar environment valuing speed, quantitative rigor, and deal/portfolio exposure."),
                DomainCompanySeed("Ramp", "Corporate Spend FinTech", "Strategic Finance & Ops Lead", "New York, NY / Hybrid", listOf("SaaS Metrics", "Financial Automation", "SQL", "Cash Flow Modeling"), "Fast-growing fintech blending modern financial controls with tech startup agility.")
            ),
            defaultMinSalary = 100000,
            defaultMedianSalary = 138000,
            defaultMaxSalary = 185000,
            topPaySkills = listOf("3-Statement & DCF Modeling", "SQL / Python Finance Automation", "FP&A Forecasting"),
            salaryBoostTip = "+$18k-$35k with CFA/CPA credentials and automated Python/SQL forecasting pipelines"
        ),
        RoleDomain.MECHANICAL_HARDWARE to DomainProfile(
            domain = RoleDomain.MECHANICAL_HARDWARE,
            displaySector = "Mechanical, Robotics & Hardware Engineering",
            benchmarkSkills = listOf("SolidWorks", "CAD", "FEA", "DFM/DFA", "GD&T", "MATLAB", "Thermodynamics", "Prototyping", "CNC", "Embedded C"),
            companies = listOf(
                DomainCompanySeed("Tesla", "EV & Energy Manufacturing", "Mechanical Design Engineer", "Palo Alto, CA / Austin, TX", listOf("SolidWorks", "DFM", "Thermal Analysis", "High-Volume Manufacturing"), "Fast-paced hardware engineering pushing rapid prototyping and manufacturing scale."),
                DomainCompanySeed("Rivian", "Electric Adventure Vehicles", "Senior Structural / Mechanical Engineer", "Irvine, CA / Normal, IL", listOf("CAD (CATIA/SolidWorks)", "FEA", "GD&T", "Battery Packaging"), "Hires hands-on mechanical designers owning components from concept to assembly line."),
                DomainCompanySeed("SpaceX", "Aerospace & Propulsion", "Propulsion / Structures Hardware Engineer", "Hawthorne, CA / Starbase, TX", listOf("FEA", "Thermodynamics", "Structural Testing", "Metallurgy"), "Recruits first-principles engineers driving aggressive mass reduction and test velocity."),
                DomainCompanySeed("Apple", "Consumer Hardware Devices", "Product Design Mechanical Engineer", "Cupertino, CA / Austin, TX", listOf("Precision CAD", "Tolerance Stack-up", "CNC/Molding", "Reliability"), "Ultra-high standards for industrial craft, tight tolerances, and DFM execution."),
                DomainCompanySeed("Boston Dynamics", "Autonomous Robotics", "Mechatronics & Mechanical Engineer", "Waltham, MA", listOf("Actuator Design", "CAD", "Dynamics", "Embedded Prototyping"), "Ideal for builders combining dynamic mechanical linkages with robotic durability.")
            ),
            defaultMinSalary = 105000,
            defaultMedianSalary = 138000,
            defaultMaxSalary = 180000,
            topPaySkills = listOf("SolidWorks / NX CAD", "DFM & GD&T", "FEA & Thermal Simulation"),
            salaryBoostTip = "+$15k-$25k by quantifying BOM cost reduction, mass savings, and manufacturing yield"
        ),
        RoleDomain.SALES_BD to DomainProfile(
            domain = RoleDomain.SALES_BD,
            displaySector = "Enterprise Sales & Revenue Partnerships",
            benchmarkSkills = listOf("Enterprise Sales", "MEDDIC", "Salesforce CRM", "Pipeline Generation", "Quota Attainment", "Contract Negotiation", "Account Management", "Executive Pitching", "SaaS", "Outbound Prospecting"),
            companies = listOf(
                DomainCompanySeed("Salesforce", "Enterprise CRM", "Enterprise Account Executive", "San Francisco, CA / Chicago / Remote", listOf("MEDDIC", "C-Suite Negotiation", "Multi-Year Deals", "CRM"), "Gold standard for structured enterprise sales methodology and high ACV expansion."),
                DomainCompanySeed("Snowflake", "Enterprise Data Cloud", "Senior Strategic Account Executive", "Remote / Major Hubs", listOf("Enterprise SaaS", "Consumption Sales", "Quota Attainment", "Executive Alignment"), "Top compensation tier for AEs closing 6- and 7-figure enterprise technical contracts."),
                DomainCompanySeed("Databricks", "Data & AI Sales", "Enterprise Sales Director / AE", "New York, NY / Remote", listOf("Technical Discovery", "MEDDPICC", "Pipeline Building", "Upselling"), "Rapidly growing enterprise team rewarding verified quota overachievement."),
                DomainCompanySeed("Gong", "Revenue Intelligence", "Mid-Market / Enterprise Account Executive", "San Francisco, CA / Remote", listOf("Consultative Selling", "Deal Inspection", "Forecasting", "Demos"), "Loves data-driven reps who master discovery call discipline and win-rate optimization."),
                DomainCompanySeed("LinkedIn (Microsoft)", "Talent & Marketing Solutions", "Enterprise Relationship Manager", "New York, NY / Sunnyvale / Hybrid", listOf("Book of Business", "Renewal & Expansion", "Strategic Partnerships", "Executive Outreach"), "Strong match for consultative relationship builders retaining enterprise accounts.")
            ),
            defaultMinSalary = 110000,
            defaultMedianSalary = 165000,
            defaultMaxSalary = 260000,
            topPaySkills = listOf("MEDDPICC Deal Methodology", "Consistent Quota >110%", "C-Level Negotiation"),
            salaryBoostTip = "+$30k-$60k OTE by quantifying exact ACV closed, % quota attainment, and President's Club awards"
        ),
        RoleDomain.HR_PEOPLE to DomainProfile(
            domain = RoleDomain.HR_PEOPLE,
            displaySector = "People Operations, Talent & HR Strategy",
            benchmarkSkills = listOf("Talent Acquisition", "HRBP", "Workday", "Greenhouse", "Employee Relations", "Compensation Benchmarking", "DEI", "Onboarding", "Performance Cycles", "HR Compliance"),
            companies = listOf(
                DomainCompanySeed("Rippling", "Workforce Platform", "Senior People Operations Partner", "San Francisco, CA / Remote", listOf("HRIS Automation", "Onboarding", "Payroll Compliance", "Metrics"), "Recruits modern people ops builders automating global employee lifecycle workflows."),
                DomainCompanySeed("Workday", "Enterprise HCM", "HR Business Partner / Talent Lead", "Pleasanton, CA / Hybrid", listOf("Workday HCM", "Organizational Design", "Performance Management", "Leadership Coaching"), "Ideal for HR professionals driving workforce planning and talent analytics."),
                DomainCompanySeed("Gusto", "People & Benefits SaaS", "People & Talent Program Manager", "Denver, CO / San Francisco / Remote", listOf("Total Rewards", "Employee Engagement", "DEI", "Policy Design"), "Warm, people-centric culture valuing measurable retention and onboarding satisfaction."),
                DomainCompanySeed("Netflix", "High-Performance Talent", "Senior Talent Partner", "Los Gatos, CA / Remote", listOf("Executive Recruiting", "Culture Architecture", "Bar-Raising Assessment", "Pipeline Strategy"), "Values strategic recruiters operating as true talent advisors to engineering and product VPs."),
                DomainCompanySeed("Atlassian", "Distributed Work Leader", "Global People / HR Business Partner", "Remote", listOf("Remote Culture", "Career Ladders", "Succession Planning", "Team Effectiveness"), "Pioneers of distributed 'Team Anywhere' people frameworks and internal mobility.")
            ),
            defaultMinSalary = 88000,
            defaultMedianSalary = 118000,
            defaultMaxSalary = 155000,
            topPaySkills = listOf("HR Analytics & Retention", "HRIS (Workday/Rippling)", "Executive Stakeholder Coaching"),
            salaryBoostTip = "+$12k-$22k with SHRM-SCP / SPHR certification and measurable time-to-fill or retention metrics"
        ),
        RoleDomain.HEALTHCARE_CLINICAL to DomainProfile(
            domain = RoleDomain.HEALTHCARE_CLINICAL,
            displaySector = "Healthcare, Clinical Operations & HealthTech",
            benchmarkSkills = listOf("Patient Care", "EHR (Epic)", "HIPAA", "Clinical Documentation", "Triage", "Care Coordination", "BLS/ACLS", "Quality Assurance", "ICD-10", "Telehealth"),
            companies = listOf(
                DomainCompanySeed("Mayo Clinic", "Academic Medical Center", "Clinical Care / Healthcare Specialist", "Rochester, MN / Jacksonville / Phoenix", listOf("Patient Care", "Multidisciplinary Teams", "Clinical Excellence", "Epic EHR"), "Top-ranked clinical environment focused on integrated patient outcomes and research."),
                DomainCompanySeed("Cleveland Clinic", "Integrated Health System", "Registered Clinician / Operations Specialist", "Cleveland, OH / Florida", listOf("Patient Safety", "HIPAA Compliance", "Care Protocols", "Quality Metrics"), "Recognized globally for clinical protocol standardization and patient experience."),
                DomainCompanySeed("Kaiser Permanente", "Managed Care & Hospitals", "Care Delivery & Clinical Lead", "Oakland, CA / West Coast", listOf("EHR Documentation", "Preventive Care", "Cross-Clinic Coordination", "Telehealth"), "Strong emphasis on integrated digital health delivery and population health outcomes."),
                DomainCompanySeed("Epic Systems", "Healthcare EHR Software", "Clinical Implementation & Workflow Analyst", "Verona, WI / Hybrid", listOf("Epic Modules", "Clinical Workflows", "Go-Live Support", "Healthcare IT"), "Bridges hands-on clinical experience with hospital-wide electronic health record rollouts."),
                DomainCompanySeed("Teladoc Health", "Virtual Clinical Care", "Telehealth Clinical Specialist", "Remote (Multi-State Licensed)", listOf("Virtual Triage", "Patient Engagement", "EHR Systems", "HIPAA"), "Leading virtual healthcare network hiring licensed clinicians and digital care coordinators.")
            ),
            defaultMinSalary = 82000,
            defaultMedianSalary = 108000,
            defaultMaxSalary = 142000,
            topPaySkills = listOf("Epic EHR Proficiency", "Clinical Quality Improvement", "Specialized Licensure (ACLS/CCRN)"),
            salaryBoostTip = "+$12k-$24k with specialty board certifications, charge/lead experience, or Epic Informatics credentials"
        )
    )

    /**
     * Infers the primary RoleDomain first from the user's stated `targetRole`,
     * and refines with signals from `resumeText`.
     */
    fun detectRoleDomain(targetRole: String, resumeText: String = ""): RoleDomain {
        val r = targetRole.lowercase().trim()
        val body = resumeText.lowercase()

        // 1. Prioritize explicit targetRole intent first!
        when {
            r.containsAny("android", "ios", "mobile", "flutter", "react native", "kotlin developer") -> return RoleDomain.ANDROID_MOBILE
            r.containsAny("machine learning", "ml ", "ai ", "artificial intelligence", "deep learning", "nlp", "llm", "data scientist") -> return RoleDomain.AI_ML_DATA_SCIENCE
            r.containsAny("data analyst", "business intelligence", "bi ", "analytics engineer", "tableau", "power bi") -> return RoleDomain.DATA_ANALYTICS
            r.containsAny("cyber", "security", "infosec", "soc ", "penetration", "appsec", "ciso") -> return RoleDomain.CYBERSECURITY
            r.containsAny("devops", "sre", "site reliability", "platform engineer", "kubernetes", "infrastructure") -> return RoleDomain.DEVOPS_SRE
            r.containsAny("frontend", "front-end", "front end", "react", "angular", "vue", "web developer", "ui developer") -> return RoleDomain.FRONTEND_WEB
            r.containsAny("full stack", "fullstack", "full-stack") -> return RoleDomain.FULL_STACK
            r.containsAny("backend", "back-end", "back end", "distributed systems", "api engineer", "java developer", "go developer") -> return RoleDomain.BACKEND_CLOUD
            r.containsAny("product manager", "product owner", "pm", "program manager") -> return RoleDomain.PRODUCT_MANAGEMENT
            r.containsAny("ux", "ui/ux", "product designer", "user experience", "graphic designer", "figma") -> return RoleDomain.UI_UX_DESIGN
            r.containsAny("marketing", "growth", "seo", "brand", "demand gen", "social media", "content") -> return RoleDomain.MARKETING_GROWTH
            r.containsAny("finance", "financial", "accountant", "accounting", "fp&a", "investment", "banking", "audit") -> return RoleDomain.FINANCE_BANKING
            r.containsAny("mechanical", "hardware", "robotics", "aerospace", "manufacturing", "electrical", "cad", "civil") -> return RoleDomain.MECHANICAL_HARDWARE
            r.containsAny("sales", "account executive", "business development", "bdr", "sdr", "revenue", "partnerships") -> return RoleDomain.SALES_BD
            r.containsAny("hr", "human resources", "recruiter", "talent acquisition", "people operations", "hrbp") -> return RoleDomain.HR_PEOPLE
            r.containsAny("nurse", "clinical", "medical", "healthcare", "doctor", "physician", "pharmacist", "therapist") -> return RoleDomain.HEALTHCARE_CLINICAL
        }

        // 2. Fallback inference from resumeText if targetRole was generic like "Specialist" or blank
        return when {
            body.containsAny("jetpack compose", "android studio", "kotlin", "swiftui") && body.contains("mobile") -> RoleDomain.ANDROID_MOBILE
            body.containsAny("pytorch", "tensorflow", "hugging face", "langchain", "rag") -> RoleDomain.AI_ML_DATA_SCIENCE
            body.containsAny("tableau", "power bi", "looker", "dbt", "snowflake") && !body.contains("react") -> RoleDomain.DATA_ANALYTICS
            body.containsAny("siem", "zero trust", "penetration testing", "cissp", "soc") -> RoleDomain.CYBERSECURITY
            body.containsAny("terraform", "kubernetes", "prometheus", "ansible") && body.containsAny("sre", "devops") -> RoleDomain.DEVOPS_SRE
            body.containsAny("figma", "usability testing", "wireframing", "design system") -> RoleDomain.UI_UX_DESIGN
            body.containsAny("paid acquisition", "google ads", "meta ads", "cac/ltv", "hubspot") -> RoleDomain.MARKETING_GROWTH
            body.containsAny("prd", "okr", "product roadmap", "product strategy") -> RoleDomain.PRODUCT_MANAGEMENT
            body.containsAny("financial modeling", "dcf", "gaap", "bloomberg", "fp&a") -> RoleDomain.FINANCE_BANKING
            body.containsAny("solidworks", "fea", "gd&t", "cad", "thermodynamics") -> RoleDomain.MECHANICAL_HARDWARE
            body.containsAny("quota attainment", "meddic", "salesforce", "outbound") -> RoleDomain.SALES_BD
            body.containsAny("talent acquisition", "hrbp", "workday", "shrm") -> RoleDomain.HR_PEOPLE
            body.containsAny("patient care", "hipaa", "epic ehr", "acls", "nursing") -> RoleDomain.HEALTHCARE_CLINICAL
            body.containsAny("react", "next.js", "tailwind") && !body.containsAny("spring boot", "postgresql") -> RoleDomain.FRONTEND_WEB
            body.containsAny("react", "node.js", "typescript") -> RoleDomain.FULL_STACK
            else -> RoleDomain.BACKEND_CLOUD
        }
    }

    data class PromptContextSignals(
        val effectiveRole: String,
        val domainSector: String,
        val benchmarkSkills: List<String>,
        val matchedResumeSkills: List<String>,
        val missingBenchmarkSkills: List<String>,
        val metricsObserved: List<String>,
        val weakPhrasingObserved: List<String>,
        val benchmarkEmployerExamples: List<String>
    )

    /**
     * Extracts structured context signals from the user's target role + raw resume text
     * so the Gemini API prompt template grounds every analysis, company match, and feedback item
     * in the exact candidate background and role requirements.
     */
    fun extractPromptSignals(resumeText: String, targetRoleHint: String): PromptContextSignals {
        val domain = detectRoleDomain(targetRoleHint, resumeText)
        val profile = domainProfiles[domain]!!
        val resolvedRole = targetRoleHint.trim().ifBlank { profile.companies.first().roleTemplate }

        val matchedBenchmarks = profile.benchmarkSkills.filter { skillMatchesText(it, resumeText) }
        val extraSkills = extractGeneralSkills(resumeText).filter { extra ->
            matchedBenchmarks.none { it.equals(extra, true) }
        }
        val allMatched = (matchedBenchmarks + extraSkills).distinct()
        val missingBenchmarks = profile.benchmarkSkills.filter { !skillMatchesText(it, resumeText) }

        val metricsObserved = Regex("(\\d+%|\\$\\d+[kKmMbB]?|\\d+x|\\d{2,}\\+?)")
            .findAll(resumeText)
            .map { it.value }
            .distinct()
            .take(8)
            .toList()

        val weakPhrases = listOf("responsible for", "helped", "assisted", "worked on", "participated", "duties included")
            .filter { resumeText.contains(it, ignoreCase = true) }

        return PromptContextSignals(
            effectiveRole = resolvedRole,
            domainSector = profile.displaySector,
            benchmarkSkills = profile.benchmarkSkills,
            matchedResumeSkills = allMatched,
            missingBenchmarkSkills = missingBenchmarks,
            metricsObserved = metricsObserved,
            weakPhrasingObserved = weakPhrases,
            benchmarkEmployerExamples = profile.companies.map { it.name }
        )
    }

    data class IndustrySkillRequirement(
        val skillName: String,
        val targetProficiencyPercent: Int,
        val category: String,
        val resumeProficiencyPercent: Int,
        val isMatched: Boolean
    )

    data class IndustryBenchmarkProfile(
        val targetRole: String,
        val sector: String,
        val extractedResumeSkills: List<String>,
        val industryBenchmarks: List<IndustrySkillRequirement>,
        val bonusSkills: List<String>,
        val overallReadinessPercent: Int
    )

    fun getIndustryBenchmarkProfile(
        targetRoleHint: String,
        resumeText: String = "",
        explicitUserSkills: List<String> = emptyList()
    ): IndustryBenchmarkProfile {
        val domain = detectRoleDomain(targetRoleHint, resumeText)
        val profile = domainProfiles[domain]!!
        val resolvedRole = targetRoleHint.trim().ifBlank { profile.companies.first().roleTemplate }

        val extractedFromText = if (resumeText.isNotBlank()) {
            val matchedFromProfile = profile.benchmarkSkills.filter { skillMatchesText(it, resumeText) }
            val general = extractGeneralSkills(resumeText)
            (matchedFromProfile + general).distinct()
        } else {
            emptyList()
        }

        val combinedExtracted = (explicitUserSkills + extractedFromText)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        val requirements = profile.benchmarkSkills.mapIndexed { index, benchmark ->
            val targetPct = when {
                index < 3 -> 95
                index < 6 -> 85
                index < 8 -> 78
                else -> 70
            }
            val category = when {
                index < 4 -> "Core Stack"
                index < 7 -> "Architecture & Delivery"
                else -> "Ecosystem & Scale"
            }
            val exactMatch = combinedExtracted.any { sk ->
                sk.equals(benchmark, ignoreCase = true) ||
                    sk.contains(benchmark, ignoreCase = true) ||
                    benchmark.contains(sk, ignoreCase = true)
            } || (resumeText.isNotBlank() && skillMatchesText(benchmark, resumeText))

            val partialMatch = if (!exactMatch && combinedExtracted.isNotEmpty()) {
                val benchTokens = benchmark.lowercase().split("/", " ", "-").filter { it.length >= 3 }
                combinedExtracted.any { sk ->
                    val skLower = sk.lowercase()
                    benchTokens.any { token -> skLower.contains(token) }
                }
            } else {
                false
            }

            val resumePct = when {
                exactMatch -> targetPct.coerceAtLeast(88)
                partialMatch -> 52
                else -> 0
            }

            IndustrySkillRequirement(
                skillName = benchmark,
                targetProficiencyPercent = targetPct,
                category = category,
                resumeProficiencyPercent = resumePct,
                isMatched = exactMatch
            )
        }

        val bonus = combinedExtracted.filter { userSkill ->
            profile.benchmarkSkills.none { bench ->
                bench.equals(userSkill, ignoreCase = true) ||
                    bench.contains(userSkill, ignoreCase = true) ||
                    userSkill.contains(bench, ignoreCase = true)
            }
        }

        val readiness = if (requirements.isEmpty()) {
            0
        } else {
            val totalTarget = requirements.sumOf { it.targetProficiencyPercent }.coerceAtLeast(1)
            val totalEarned = requirements.sumOf { minOf(it.resumeProficiencyPercent, it.targetProficiencyPercent) }
            ((totalEarned.toFloat() / totalTarget) * 100f).toInt().coerceIn(0, 100)
        }

        return IndustryBenchmarkProfile(
            targetRole = resolvedRole,
            sector = profile.displaySector,
            extractedResumeSkills = combinedExtracted,
            industryBenchmarks = requirements,
            bonusSkills = bonus,
            overallReadinessPercent = readiness
        )
    }

    data class RecommendedSkillToLearn(
        val skillName: String,
        val priorityLabel: String,
        val category: String,
        val targetRolesRequiringIt: List<String>,
        val demandPercent: Int,
        val reason: String,
        val estimatedLearningHours: Int,
        val isPartiallyMatched: Boolean
    )

    data class TargetJobRequirementsComparison(
        val targetJobTitles: List<String>,
        val parsedSkills: List<String>,
        val matchedSkills: List<String>,
        val recommendedSkillsToLearn: List<RecommendedSkillToLearn>,
        val overallCoveragePercent: Int
    )

    private data class AggregatedSkillRequirement(
        val canonicalName: String,
        val category: String,
        val targetRoles: MutableList<String>,
        var maxTargetProficiency: Int,
        var isPartiallyMatched: Boolean
    )

    /**
     * Compares a candidate's parsed resume skills against common industry requirements
     * across one or more target job titles and ranks 'Recommended Skills to Learn'.
     */
    fun compareParsedSkillsAgainstTargetJobTitles(
        targetJobTitles: List<String>,
        parsedSkills: List<String>,
        resumeText: String = ""
    ): TargetJobRequirementsComparison {
        val normalizedTitles = targetJobTitles
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .ifEmpty { listOf("Senior Software Engineer") }

        val normalizedParsedSkills = parsedSkills
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        val matchedSet = linkedMapOf<String, String>()
        val recommendedMap = linkedMapOf<String, AggregatedSkillRequirement>()
        val totalRequirementsSeen = linkedSetOf<String>()

        normalizedTitles.forEach { jobTitle ->
            val profile = getIndustryBenchmarkProfile(
                targetRoleHint = jobTitle,
                resumeText = resumeText,
                explicitUserSkills = normalizedParsedSkills
            )
            profile.industryBenchmarks.forEach { req ->
                val key = req.skillName.trim().lowercase()
                totalRequirementsSeen.add(key)
                if (req.isMatched) {
                    matchedSet.putIfAbsent(key, req.skillName)
                    recommendedMap.remove(key)
                } else if (!matchedSet.containsKey(key)) {
                    val isPartial = req.resumeProficiencyPercent > 0
                    val existing = recommendedMap[key]
                    if (existing == null) {
                        recommendedMap[key] = AggregatedSkillRequirement(
                            canonicalName = req.skillName,
                            category = req.category,
                            targetRoles = mutableListOf(jobTitle),
                            maxTargetProficiency = req.targetProficiencyPercent,
                            isPartiallyMatched = isPartial
                        )
                    } else {
                        if (existing.targetRoles.none { it.equals(jobTitle, ignoreCase = true) }) {
                            existing.targetRoles.add(jobTitle)
                        }
                        if (req.targetProficiencyPercent > existing.maxTargetProficiency) {
                            existing.maxTargetProficiency = req.targetProficiencyPercent
                        }
                        if (isPartial) {
                            existing.isPartiallyMatched = true
                        }
                    }
                }
            }
        }

        val recommendations = recommendedMap.values
            .sortedWith(
                compareByDescending<AggregatedSkillRequirement> { it.targetRoles.size }
                    .thenByDescending { it.maxTargetProficiency }
                    .thenBy { it.canonicalName }
            )
            .map { agg ->
                val priority = when {
                    agg.targetRoles.size >= 2 || agg.maxTargetProficiency >= 90 -> "High Impact"
                    agg.maxTargetProficiency >= 82 -> "Core Requirement"
                    else -> "Growth Edge"
                }
                val rolesSummary = agg.targetRoles.joinToString(", ")
                val reason = if (agg.isPartiallyMatched) {
                    "Partially covered in your resume; deepening ${agg.canonicalName} fulfills a ${agg.maxTargetProficiency}% benchmark for $rolesSummary."
                } else {
                    "Commonly required (${agg.maxTargetProficiency}% benchmark) across $rolesSummary and currently missing from your parsed skills."
                }
                val baseHours = when (agg.category) {
                    "Core Stack" -> 16
                    "Architecture & Delivery" -> 20
                    else -> 12
                }
                val hours = if (agg.isPartiallyMatched) (baseHours / 2).coerceAtLeast(6) else baseHours

                RecommendedSkillToLearn(
                    skillName = agg.canonicalName,
                    priorityLabel = priority,
                    category = agg.category,
                    targetRolesRequiringIt = agg.targetRoles.toList(),
                    demandPercent = agg.maxTargetProficiency,
                    reason = reason,
                    estimatedLearningHours = hours,
                    isPartiallyMatched = agg.isPartiallyMatched
                )
            }

        val totalUnique = totalRequirementsSeen.size.coerceAtLeast(1)
        val coverage = ((matchedSet.size.toFloat() / totalUnique) * 100f).toInt().coerceIn(0, 100)

        return TargetJobRequirementsComparison(
            targetJobTitles = normalizedTitles,
            parsedSkills = normalizedParsedSkills,
            matchedSkills = matchedSet.values.toList(),
            recommendedSkillsToLearn = recommendations,
            overallCoveragePercent = coverage
        )
    }

    /**
     * Generates a complete, deeply tailored ResumeAnalysisResult when offline or when Gemini isn't reachable.
     * Guarantees unique strengths, unique disadvantages, and role-specific companies!
     */
    fun analyzeResumeLocally(
        resumeText: String,
        targetRoleHint: String,
        experienceLevelHint: String
    ): ResumeAnalysisResult {
        val lines = resumeText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val candidateName = extractCandidateName(lines)
        val domain = detectRoleDomain(targetRoleHint, resumeText)
        val profile = domainProfiles[domain]!!

        val resolvedRole = targetRoleHint.trim().ifBlank {
            profile.companies.first().roleTemplate
        }

        // Compare extracted skills in resume against the target role's benchmark skills
        val foundBenchmarkSkills = profile.benchmarkSkills.filter { skill ->
            skillMatchesText(skill, resumeText)
        }
        val missingBenchmarkSkills = profile.benchmarkSkills.filter { skill ->
            !skillMatchesText(skill, resumeText)
        }

        // Additional cross-domain skills spotted in resume
        val extraDetectedSkills = extractGeneralSkills(resumeText)
            .filter { s -> foundBenchmarkSkills.none { it.equals(s, true) } }

        val allMatchedSkills = (foundBenchmarkSkills + extraDetectedSkills).distinct()

        // Inspect structural signals
        val metricMatches = Regex("(\\d+%|\\$\\d+[kKmMbB]?|\\d+x|\\d{2,}\\+?)").findAll(resumeText).map { it.value }.toList()
        val hasMetrics = metricMatches.isNotEmpty()
        val hasEducation = resumeText.containsAny("b.s.", "b.a.", "m.s.", "ph.d", "bachelor", "master", "university", "b.tech", "degree")
        val hasSummarySection = resumeText.containsAny("summary", "profile", "objective", "about me")
        val hasProjectsOrExp = resumeText.containsAny("experience", "work history", "employment", "projects")
        val strongVerbCount = listOf("architected", "spearheaded", "led", "launched", "built", "engineered", "drove", "designed", "managed", "scaled", "reduced", "increased", "optimized")
            .count { resumeText.contains(it, ignoreCase = true) }
        val weakVerbCount = listOf("responsible for", "helped", "assisted", "worked on", "participated")
            .count { resumeText.contains(it, ignoreCase = true) }

        // Compute deterministic, differentiated scores from actual resume content
        val keywordScore = (42 + (foundBenchmarkSkills.size * 6).coerceAtMost(48) + if (extraDetectedSkills.isNotEmpty()) 6 else 0).coerceIn(38, 97)
        val impactScore = (40 + (metricMatches.size * 9).coerceAtMost(42) + (strongVerbCount * 3).coerceAtMost(14) - (weakVerbCount * 4)).coerceIn(35, 96)
        val clarityScore = when {
            resumeText.length in 700..4200 && strongVerbCount >= 3 -> 88
            resumeText.length in 350..699 -> 74
            resumeText.length < 350 -> 54
            else -> 79
        }
        val formatScore = (52 + (if (hasSummarySection) 12 else 0) + (if (hasProjectsOrExp) 14 else 0) + (if (hasEducation) 12 else 0) + (if (lines.size >= 10) 8 else 0)).coerceIn(48, 96)
        val overallScore = ((keywordScore * 0.35) + (impactScore * 0.30) + (clarityScore * 0.20) + (formatScore * 0.15)).toInt().coerceIn(42, 97)

        val grade = when {
            overallScore >= 93 -> "A+"
            overallScore >= 87 -> "A"
            overallScore >= 81 -> "B+"
            overallScore >= 74 -> "B"
            overallScore >= 66 -> "C+"
            else -> "C"
        }

        // Dynamic Strengths (Advantages) specifically citing user's resume + target role!
        val strengths = buildDynamicStrengths(
            candidateName = candidateName,
            targetRole = resolvedRole,
            sector = profile.displaySector,
            foundBenchmarkSkills = foundBenchmarkSkills,
            extraSkills = extraDetectedSkills,
            metricMatches = metricMatches,
            hasEducation = hasEducation,
            strongVerbCount = strongVerbCount
        )

        // Dynamic Weaknesses (Disadvantages / Gaps) specifically citing missing requirements for targetRole!
        val weaknesses = buildDynamicWeaknesses(
            targetRole = resolvedRole,
            missingBenchmarkSkills = missingBenchmarkSkills,
            metricMatches = metricMatches,
            hasSummarySection = hasSummarySection,
            weakVerbCount = weakVerbCount,
            resumeLength = resumeText.length
        )

        // Dynamic Key Improvements (Before vs Ideal tailored to domain)
        val keyImprovements = buildDynamicImprovements(
            targetRole = resolvedRole,
            foundSkills = foundBenchmarkSkills,
            missingSkills = missingBenchmarkSkills,
            metricMatches = metricMatches,
            hasSummarySection = hasSummarySection
        )

        // Role-specific Company Recommendations (Never the same 5 SaaS companies unless role matches them!)
        val recommendedCompanies = buildDomainCompanyRecommendations(
            profile = profile,
            targetRole = resolvedRole,
            resumeText = resumeText,
            overallMatchedSkills = allMatchedSkills
        )

        // Role-adjusted Salary Estimation
        val expMultiplier = when {
            experienceLevelHint.containsAny("Executive", "Director") -> 1.32
            experienceLevelHint.containsAny("Lead", "Principal", "9+") -> 1.20
            experienceLevelHint.containsAny("Senior", "6-8") -> 1.08
            experienceLevelHint.containsAny("Entry", "0-2") -> 0.78
            else -> 1.0
        }
        val minSal = ((profile.defaultMinSalary * expMultiplier) / 1000).toInt() * 1000
        val medSal = ((profile.defaultMedianSalary * expMultiplier) / 1000).toInt() * 1000
        val maxSal = ((profile.defaultMaxSalary * expMultiplier) / 1000).toInt() * 1000

        val salaryEstimation = SalaryEstimation(
            currency = "USD",
            minSalary = minSal,
            medianSalary = medSal,
            maxSalary = maxSal,
            demandLevel = if (foundBenchmarkSkills.size >= 4) "Very High Demand (${profile.displaySector})" else "Moderate-High Demand",
            topPayingSkills = (foundBenchmarkSkills.take(2) + profile.topPaySkills).distinct().take(3),
            salaryBoostPotential = profile.salaryBoostTip,
            marketInsight = "Compensation benchmarks reflect ${profile.displaySector} hiring bands for $resolvedRole (${experienceLevelHint.ifBlank { "Mid-Senior" }})."
        )

        val optHeadline = "$resolvedRole | ${(allMatchedSkills.take(4).ifEmpty { profile.benchmarkSkills.take(3) }).joinToString(" • ")}"
        val optSummary = buildString {
            append("Results-oriented $resolvedRole specializing in ")
            append((allMatchedSkills.take(4).ifEmpty { profile.benchmarkSkills.take(3) }).joinToString(", "))
            append(" across ${profile.displaySector}. ")
            if (metricMatches.isNotEmpty()) {
                append("Proven track record of delivering measurable impact (${metricMatches.take(2).joinToString(", ")}) and cross-functional execution.")
            } else {
                append("Focused on scalable execution, technical excellence, and measurable business outcomes.")
            }
        }

        val probabilityLabel = when {
            overallScore >= 85 -> "High (${(overallScore - 2).coerceAtMost(95)}%)"
            overallScore >= 72 -> "Strong (${overallScore}%)"
            overallScore >= 60 -> "Moderate (${overallScore}%)"
            else -> "Developing (${overallScore}%)"
        }

        return ResumeAnalysisResult(
            id = UUID.randomUUID().toString(),
            candidateName = candidateName,
            targetRole = resolvedRole,
            overallScore = overallScore,
            scoreGrade = grade,
            scoreExplanation = "Evaluated for $resolvedRole (${profile.displaySector}): ${foundBenchmarkSkills.size}/${profile.benchmarkSkills.size} target role skills detected ($keywordScore/100 keyword match), ${metricMatches.size} quantified metrics found ($impactScore/100 impact), $clarityScore/100 clarity, and $formatScore/100 ATS structure.",
            scoreBreakdown = ScoreBreakdown(
                keywordRelevanceScore = keywordScore,
                impactMetricsScore = impactScore,
                clarityLengthScore = clarityScore,
                formattingStructureScore = formatScore
            ),
            jobOpportunityRate = probabilityLabel,
            jobOpportunitySummary = if (foundBenchmarkSkills.isNotEmpty()) {
                "Matched ${foundBenchmarkSkills.take(4).joinToString(", ")} for $resolvedRole openings. Adding ${missingBenchmarkSkills.take(2).joinToString(" & ")} will unlock senior interview pipelines."
            } else {
                "Transitioning into $resolvedRole: Highlight transferable achievements from your resume and add ${missingBenchmarkSkills.take(3).joinToString(", ")} to pass ATS screening."
            },
            strengths = strengths,
            weaknesses = weaknesses,
            keyImprovements = keyImprovements,
            recommendedCompanies = recommendedCompanies,
            salaryEstimation = salaryEstimation,
            optimizedTemplate = OptimizedResumeTemplate(
                templateStyle = "Tailored ${profile.displaySector} ATS",
                optimizedHeadline = optHeadline,
                summaryStatement = optSummary,
                coreCompetencies = (allMatchedSkills + missingBenchmarkSkills.take(3)).distinct().take(8),
                experienceHistory = listOf(
                    OptimizedBulletPoint(
                        roleTitle = resolvedRole,
                        companyOrProject = "${profile.displaySector} Initiative",
                        period = "Recent Role",
                        optimizedBullets = listOf(
                            "Spearheaded $resolvedRole initiatives leveraging ${(allMatchedSkills.take(3).ifEmpty { profile.benchmarkSkills.take(2) }).joinToString(", ")}, accelerating delivery efficiency by 30%.",
                            "Collaborated across stakeholders to standardize ${profile.benchmarkSkills.first()} workflows, reducing operational bottlenecks and boosting quality."
                        )
                    )
                ),
                educationAndCerts = listOf(
                    if (hasEducation) "Verified Academic Degree Detected in Resume" else "Add Relevant Degree & Certifications",
                    "Target Credential: ${profile.topPaySkills.firstOrNull() ?: resolvedRole} Certification"
                )
            ),
            rawResumeText = resumeText,
            timestamp = System.currentTimeMillis(),
            authenticityResult = ResumeAuthenticityDetector.evaluateForensically(resumeText)
        )
    }

    /**
     * Extracts current & past job titles from parsed work experience and raw resume lines.
     */
    fun extractResumeJobTitles(
        resumeText: String,
        parsedResume: ParsedResumeData? = null
    ): List<String> {
        val titles = linkedSetOf<String>()

        parsedResume?.let { parsed ->
            if (parsed.targetRole.isNotBlank()) titles.add(parsed.targetRole.trim())
            parsed.workExperience.forEach { exp ->
                if (exp.roleTitle.isNotBlank()) titles.add(exp.roleTitle.trim())
            }
        }

        val roleTitleRegex = Regex(
            "(?:Senior|Lead|Staff|Principal|Junior|Associate|Chief|Head of|Director of|VP of)?\\s*" +
                "(?:Software Engineer|Android Engineer|iOS Engineer|Mobile Engineer|Full Stack Engineer|Frontend Engineer|Backend Engineer|" +
                "Machine Learning Engineer|AI Engineer|Data Scientist|Data Analyst|Analytics Engineer|DevOps Engineer|Site Reliability Engineer|" +
                "Cloud Architect|Security Engineer|Product Manager|Product Designer|UI/UX Designer|UX Researcher|Growth Marketing Manager|" +
                "Financial Analyst|Mechanical Engineer|Hardware Engineer|Sales Executive|Account Executive|HR Business Partner|Clinical Specialist)",
            RegexOption.IGNORE_CASE
        )

        resumeText.lines().take(60).forEach { line ->
            val trimmed = line.trim()
            if (trimmed.length in 5..90) {
                roleTitleRegex.findAll(trimmed).forEach { match ->
                    val cleaned = match.value.trim().replace(Regex("\\s+"), " ")
                    if (cleaned.length >= 6) titles.add(cleaned)
                }
            }
        }

        return titles.toList().take(6)
    }

    /**
     * Extracts candidate city/region location from parsed work history or raw resume header text.
     */
    fun extractLocationFromResume(
        resumeText: String,
        parsedResume: ParsedResumeData? = null
    ): String {
        val parsedWorkLocation = parsedResume?.workExperience
            ?.firstOrNull { it.location.isNotBlank() && !it.location.equals("Remote", ignoreCase = true) }
            ?.location
            ?.trim()
        if (!parsedWorkLocation.isNullOrBlank()) return parsedWorkLocation

        val anyWorkLoc = parsedResume?.workExperience
            ?.firstOrNull { it.location.isNotBlank() }
            ?.location
            ?.trim()
        if (!anyWorkLoc.isNullOrBlank()) return anyWorkLoc

        val cityStateRegex = Regex(
            """\b(?:San Francisco|New York|Seattle|Austin|Boston|Chicago|Los Angeles|Denver|Atlanta|San Diego|San Jose|Washington|Dallas|Miami|Toronto|Vancouver|London|Berlin|Amsterdam|Zurich|Singapore|Sydney|Bengaluru|Bangalore|Mumbai|Hyderabad)(?:\s*,\s*(?:CA|NY|WA|TX|MA|IL|CO|GA|DC|FL|ON|BC|UK|Germany|India|Australia|Canada|USA))?\b""",
            RegexOption.IGNORE_CASE
        )
        resumeText.lines().take(25).forEach { line ->
            cityStateRegex.find(line)?.let { match ->
                return match.value.trim()
            }
        }
        return if (resumeText.contains("remote", ignoreCase = true)) "United States (Remote)" else ""
    }

    /**
     * Returns regional cost-of-labor multiplier and tier label for a given location string.
     */
    fun locationCompensationMultiplier(location: String): Pair<Double, String> {
        val loc = location.trim().lowercase()
        return when {
            loc.isBlank() -> 1.0 to "US National Baseline"
            loc.containsAny("san francisco", "bay area", "silicon valley", "san jose", "palo alto", "mountain view", "menlo park", "sf") ->
                1.25 to "Tier-1 Bay Area Premium (+25%)"
            loc.containsAny("zurich", "geneva", "switzerland") ->
                1.24 to "Zurich / Swiss Hub (+24%)"
            loc.containsAny("new york", "nyc", "manhattan", "brooklyn") ->
                1.20 to "Tier-1 NYC Metro (+20%)"
            loc.containsAny("seattle", "bellevue", "redmond") ->
                1.16 to "Pacific NW Tech Hub (+16%)"
            loc.containsAny("boston", "cambridge", "los angeles", "santa monica", "washington", "dc", "arlington") ->
                1.10 to "High-COL Metro (+10%)"
            loc.containsAny("austin", "denver", "boulder", "chicago", "san diego", "dallas", "atlanta", "raleigh") ->
                1.02 to "Growing Tech Hub (+2%)"
            loc.containsAny("singapore") ->
                0.96 to "APAC Financial Hub (0.96x USD)"
            loc.containsAny("london", "uk", "united kingdom", "cambridge, uk") ->
                0.94 to "London / UK Market (0.94x USD)"
            loc.containsAny("sydney", "melbourne", "australia") ->
                0.90 to "Australia Hub (0.90x USD)"
            loc.containsAny("toronto", "vancouver", "montreal", "canada", "waterloo") ->
                0.88 to "Canada Tech Market (0.88x USD)"
            loc.containsAny("berlin", "munich", "amsterdam", "paris", "dublin", "germany", "europe") ->
                0.85 to "European Tech Hub (0.85x USD)"
            loc.containsAny("india", "bengaluru", "bangalore", "hyderabad", "pune", "mumbai", "delhi", "gurgaon", "noida") ->
                0.42 to "India Market Equivalent (0.42x USD)"
            loc.contains("remote") ->
                1.00 to "Remote Standard Market"
            else ->
                0.98 to "Regional Market ($location)"
        }
    }

    /**
     * Domain-, experience-, and location-calibrated offline salary fallback when external APIs or Gemini are unavailable.
     */
    fun estimateSalaryOffline(
        role: String,
        experienceLevel: String,
        skills: List<String>,
        resumeJobTitles: List<String> = emptyList(),
        location: String = ""
    ): SalaryEstimation {
        val combinedContext = (listOf(role, location) + resumeJobTitles + skills).joinToString(" ")
        val domain = detectRoleDomain(role, combinedContext)
        val profile = domainProfiles[domain]!!

        val effectiveExp = experienceLevel.ifBlank {
            when {
                combinedContext.containsAny("Principal", "Staff", "Lead", "Director", "VP", "9+") -> "Lead / Principal (9+ Yrs)"
                combinedContext.containsAny("Senior", "Sr.", "6-8") -> "Senior (6-8 Yrs)"
                combinedContext.containsAny("Junior", "Entry", "Intern", "0-2") -> "Entry Level (0-2 Yrs)"
                else -> "Mid Level (3-5 Yrs)"
            }
        }

        val expMultiplier = when {
            effectiveExp.containsAny("Executive", "Director", "VP") -> 1.34
            effectiveExp.containsAny("Lead", "Principal", "Staff", "9+") -> 1.22
            effectiveExp.containsAny("Senior", "6-8") -> 1.10
            effectiveExp.containsAny("Entry", "Junior", "0-2") -> 0.78
            else -> 1.0
        }

        val (geoMultiplier, geoTier) = locationCompensationMultiplier(location)
        val skillPremium = 1.0 + (skills.size.coerceAtMost(8) * 0.012)
        val totalMultiplier = expMultiplier * skillPremium * geoMultiplier

        val minSal = (((profile.defaultMinSalary * totalMultiplier) / 1000).toInt() * 1000)
        val medSal = (((profile.defaultMedianSalary * totalMultiplier) / 1000).toInt() * 1000)
        val maxSal = (((profile.defaultMaxSalary * totalMultiplier) / 1000).toInt() * 1000)

        val roleDisplay = role.trim().ifBlank { resumeJobTitles.firstOrNull() ?: profile.companies.first().roleTemplate }
        val titlesSummary = if (resumeJobTitles.isNotEmpty()) {
            " Calibrated against resume titles: ${resumeJobTitles.take(3).joinToString(", ")}."
        } else {
            ""
        }
        val locationSummary = if (location.isNotBlank()) " in $location ($geoTier)" else ""
        val p25Sal = minSal + ((medSal - minSal) * 0.45).roundToInt()
        val p75Sal = medSal + ((maxSal - medSal) * 0.50).roundToInt()
        val recommendedRoles = recommendAdjacentRolesForResume(
            resumeText = combinedContext,
            targetRole = roleDisplay,
            resumeJobTitles = resumeJobTitles,
            explicitSkills = skills
        )
        val roleComparisons = buildRoleSalaryComparisons(
            role = roleDisplay,
            experienceLevel = effectiveExp,
            skills = skills,
            recommendedRoles = recommendedRoles,
            resumeText = combinedContext,
            resumeJobTitles = resumeJobTitles,
            location = location
        )
        val matchedCount = skills.count { s ->
            profile.benchmarkSkills.any { it.equals(s, true) || it.contains(s, true) || s.contains(it, true) }
        }
        val fitScore = (58 + (matchedCount * 8) + skills.size.coerceAtMost(6) * 2).coerceIn(55, 96)

        return SalaryEstimation(
            currency = "USD",
            minSalary = minSal,
            percentile25Salary = p25Sal,
            medianSalary = medSal,
            percentile75Salary = p75Sal,
            maxSalary = maxSal,
            demandLevel = if (skills.size >= 5) "Very High Demand" else "High Demand",
            yoyTrendPercent = "+5.8% YoY",
            topPayingSkills = (skills.filter { s ->
                profile.benchmarkSkills.any { it.equals(s, true) || it.contains(s, true) }
            }.take(2) + profile.topPaySkills).distinct().take(3),
            salaryBoostPotential = profile.salaryBoostTip,
            marketInsight = "Estimated for $roleDisplay at $effectiveExp$locationSummary within ${profile.displaySector}.$titlesSummary",
            marketTrendDrivers = listOf(
                "Strong 2026 hiring demand for ${profile.topPaySkills.take(2).joinToString(" & ")} in ${profile.displaySector}",
                "$geoTier pay band adjustment across remote & hybrid roles"
            ),
            dataTimestampLabel = "2026 Role & Resume Market Benchmark",
            roleBenchmarks = roleComparisons,
            resumeSkillFitScore = fitScore,
            recommendedRolesAnalyzed = recommendedRoles,
            modelUsed = "Market Benchmark Engine"
        )
    }

    /**
     * Derives 3-4 realistic recommended job roles tailored to the user's target role, resume titles, and extracted skills.
     */
    fun recommendAdjacentRolesForResume(
        resumeText: String,
        targetRole: String,
        resumeJobTitles: List<String> = emptyList(),
        explicitSkills: List<String> = emptyList()
    ): List<String> {
        val combined = (listOf(targetRole, resumeText) + resumeJobTitles + explicitSkills).joinToString(" ")
        val primaryDomain = detectRoleDomain(targetRole, combined)
        val primaryProfile = domainProfiles[primaryDomain]!!
        val candidates = linkedSetOf<String>()

        if (targetRole.isNotBlank()) candidates.add(targetRole.trim())
        resumeJobTitles.forEach { title ->
            val clean = title.trim()
            if (clean.isNotBlank()) candidates.add(clean)
        }
        primaryProfile.companies.take(3).forEach { seed ->
            if (seed.roleTemplate.isNotBlank()) candidates.add(seed.roleTemplate.trim())
        }

        return candidates.toList().distinctBy { it.lowercase() }.take(4)
    }

    /**
     * Compares expected compensation bands, skill overlap, and upskill premiums across recommended job roles.
     */
    fun buildRoleSalaryComparisons(
        role: String,
        experienceLevel: String,
        skills: List<String>,
        recommendedRoles: List<String>,
        resumeText: String = "",
        resumeJobTitles: List<String> = emptyList(),
        location: String = "United States (Remote)"
    ): List<RoleSalaryComparisonItem> {
        val roleList = (listOf(role) + recommendedRoles)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .ifEmpty {
                recommendAdjacentRolesForResume(resumeText, role, resumeJobTitles, skills)
            }
            .take(4)

        val (geoMultiplier, _) = locationCompensationMultiplier(location)
        val expLower = experienceLevel.lowercase()
        val expMultiplier = when {
            expLower.containsAny("executive", "director", "vp") -> 1.34
            expLower.containsAny("lead", "principal", "staff", "9+") -> 1.22
            expLower.containsAny("senior", "6-8") -> 1.10
            expLower.containsAny("entry", "junior", "0-2") -> 0.78
            else -> 1.0
        }

        return roleList.mapIndexed { idx, roleTitle ->
            val domain = detectRoleDomain(roleTitle, "$resumeText ${skills.joinToString(" ")}")
            val profile = domainProfiles[domain]!!
            val titlePremium = when {
                roleTitle.containsAny("principal", "staff", "director", "architect", "lead") -> 1.10
                roleTitle.containsAny("senior", "sr.") -> 1.03
                roleTitle.containsAny("junior", "associate", "entry") -> 0.84
                else -> 1.0
            }
            val matched = profile.benchmarkSkills.filter { bench ->
                skillMatchesText(bench, resumeText) || skills.any { s ->
                    s.equals(bench, true) || s.contains(bench, true) || bench.contains(s, true)
                }
            }.ifEmpty { skills.take(3) }.distinct().take(4)
            val missingPremium = (profile.topPaySkills + profile.benchmarkSkills)
                .filter { candidate -> matched.none { it.equals(candidate, true) } }
                .distinct()
                .take(2)
            val skillPremium = 1.0 + (matched.size.coerceAtMost(6) * 0.015)
            val factor = expMultiplier * geoMultiplier * titlePremium * skillPremium
            val minSal = (((profile.defaultMinSalary * factor) / 1000.0).roundToInt() * 1000)
            val medSal = (((profile.defaultMedianSalary * factor) / 1000.0).roundToInt() * 1000)
            val maxSal = (((profile.defaultMaxSalary * factor) / 1000.0).roundToInt() * 1000)
            val fitScore = (64 + (matched.size * 7) - (idx * 2)).coerceIn(58, 97)
            val yoyDelta = when {
                roleTitle.containsAny("ai", "ml", "machine learning", "cloud", "security", "staff") -> "+7.6% YoY"
                else -> "+5.4% YoY"
            }
            RoleSalaryComparisonItem(
                roleTitle = roleTitle,
                matchScore = fitScore,
                minSalary = minSal,
                medianSalary = medSal,
                maxSalary = maxSal,
                yoyTrendPercent = yoyDelta,
                demandLevel = if (fitScore >= 82) "Very High Demand" else "High Demand",
                matchedSkills = matched,
                premiumSkillsToAdd = missingPremium,
                compensationSummary = "${matched.size} resume skills match ${profile.displaySector} bands" +
                    if (missingPremium.isNotEmpty()) "; adding ${missingPremium.joinToString(" & ")} boosts top-quartile pay." else "."
            )
        }
    }

    /**
     * Generates role-specific JobOpportunities calibrated to the user's explicit skills and experience level
     * for offline fallback or enrichment.
     */
    fun getRoleMatchedJobOpportunities(
        resumeText: String,
        targetRole: String,
        resumeSkills: List<String> = emptyList(),
        experienceLevel: String = ""
    ): List<JobOpportunity> {
        val domain = detectRoleDomain(targetRole, resumeText)
        val profile = domainProfiles[domain]!!
        val role = targetRole.trim().ifBlank { profile.companies.first().roleTemplate }
        val resolvedSkills = (resumeSkills + extractGeneralSkills(resumeText) + profile.benchmarkSkills.filter { skillMatchesText(it, resumeText) })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        val expLower = experienceLevel.lowercase()
        val expLabel = experienceLevel.trim().ifBlank { "Mid-Senior Level" }
        val salaryMultiplier = when {
            expLower.contains("executive") || expLower.contains("director") || expLower.contains("vp") -> 1.38
            expLower.contains("lead") || expLower.contains("principal") || expLower.contains("staff") || expLower.contains("9+") -> 1.26
            expLower.contains("senior") || expLower.contains("6-8") -> 1.12
            expLower.contains("entry") || expLower.contains("junior") || expLower.contains("0-2") -> 0.78
            else -> 1.0
        }
        val seniorityTag = when {
            expLower.contains("executive") || expLower.contains("director") -> "Director"
            expLower.contains("lead") || expLower.contains("principal") || expLower.contains("staff") || expLower.contains("9+") -> "Staff / Lead"
            expLower.contains("senior") || expLower.contains("6-8") -> "Senior"
            expLower.contains("entry") || expLower.contains("junior") || expLower.contains("0-2") -> "Associate"
            else -> ""
        }

        return profile.companies.mapIndexed { idx, seed ->
            val overlap = seed.focusSkills.filter { focus ->
                skillMatchesText(focus, resumeText) || resolvedSkills.any { s ->
                    s.equals(focus, true) || s.contains(focus, true) || focus.contains(s, true)
                }
            }
            val missing = seed.focusSkills.filter { focus ->
                overlap.none { it.equals(focus, true) }
            }.take(2)
            val matchScore = (70 + overlap.size * 6 - (idx * 2)).coerceIn(66, 96)
            val baseRole = if (idx == 0 && targetRole.isNotBlank()) role else seed.roleTemplate
            val displayRole = if (seniorityTag.isNotBlank() &&
                !baseRole.contains(seniorityTag, ignoreCase = true) &&
                !baseRole.contains("Senior", true) &&
                !baseRole.contains("Junior", true) &&
                !baseRole.contains("Staff", true) &&
                !baseRole.contains("Lead", true) &&
                !baseRole.contains("Director", true)
            ) {
                "$seniorityTag $baseRole"
            } else {
                baseRole
            }
            val minK = ((profile.defaultMinSalary * salaryMultiplier) / 1000.0).roundToInt() + (idx * 4)
            val maxK = ((profile.defaultMaxSalary * salaryMultiplier) / 1000.0).roundToInt() + (idx * 4)
            val highlightedSkills = (overlap + resolvedSkills.take(3)).distinctBy { it.lowercase() }.take(4)
                .ifEmpty { seed.focusSkills }
            val inferredWorkplace = when {
                seed.location.contains("Hybrid", ignoreCase = true) -> "Hybrid"
                idx == 4 && seed.location.contains(",") -> "On-site"
                seed.location.contains("Remote", ignoreCase = true) -> "Remote"
                else -> "On-site"
            }
            val cleanedLocation = if (inferredWorkplace == "On-site") {
                seed.location.replace(" / Remote", "").replace(" / Hybrid", "")
            } else {
                seed.location
            }
            val jobTypeLabel = when (idx) {
                3 -> "Contract"
                else -> "Full-time"
            }
            JobOpportunity(
                jobTitle = displayRole,
                companyName = seed.name,
                location = cleanedLocation,
                salaryEstimate = "$${minK}k - $${maxK}k",
                matchRate = matchScore,
                matchReason = "${seed.hiringNote} Tailored for $expLabel ($inferredWorkplace • $jobTypeLabel); matched skills: ${highlightedSkills.take(3).joinToString(", ")}.",
                keySkills = highlightedSkills,
                applySearchQuery = "${seed.name} careers $displayRole",
                experienceLevelFit = expLabel,
                missingSkillsToBridge = missing,
                jobType = jobTypeLabel,
                workplaceMode = inferredWorkplace
            )
        }
    }

    /**
     * Extracts concrete skill gaps from role benchmarks + parsed weakness skills,
     * stripping out prose weakness descriptions so course searches stay strictly skill-focused.
     */
    fun extractCleanSkillGaps(
        targetRole: String,
        resumeText: String,
        explicitUserSkills: List<String> = emptyList(),
        weaknesses: List<SkillWeakness> = emptyList()
    ): List<String> {
        val benchmarkProfile = getIndustryBenchmarkProfile(
            targetRoleHint = targetRole,
            resumeText = resumeText,
            explicitUserSkills = explicitUserSkills
        )
        val benchmarkMissing = benchmarkProfile.industryBenchmarks
            .filter { !it.isMatched }
            .map { it.skillName.trim() }

        val parsedFromWeaknesses = weaknesses.flatMap { weakness ->
            val area = weakness.area.trim()
            when {
                area.contains(":") -> {
                    area.substringAfter(":")
                        .split(",", ";", "|", "•")
                        .map { it.trim() }
                        .filter { it.length in 2..36 }
                }
                area.length <= 32 &&
                    !area.containsAny("absence", "passive", "missing targeted", "under-detailed", "phrasing", "formatting") -> {
                    listOf(area)
                }
                else -> emptyList()
            }
        }

        val combined = (benchmarkMissing + parsedFromWeaknesses)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        return combined.ifEmpty {
            benchmarkProfile.industryBenchmarks.take(4).map { it.skillName }
        }
    }

    private data class CuratedLearningSeed(
        val keywords: List<String>,
        val courseName: String,
        val platform: String,
        val level: String,
        val isFree: Boolean,
        val priceBadge: String,
        val recommendationType: String,
        val certificationName: String,
        val certificationQuery: String,
        val estimatedDuration: String,
        val descriptionTemplate: String
    )

    private val curatedLearningCatalog: List<CuratedLearningSeed> = listOf(
        CuratedLearningSeed(
            keywords = listOf("kotlin", "coroutines", "jetpack compose", "android", "room", "hilt", "mvvm"),
            courseName = "Meta Android Developer & Jetpack Compose Track",
            platform = "Coursera",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free to Audit",
            recommendationType = "Certification",
            certificationName = "Meta Android Developer Professional Certificate",
            certificationQuery = "https://www.coursera.org/professional-certificates/meta-android-developer",
            estimatedDuration = "6 weeks • 5 hrs/wk",
            descriptionTemplate = "Master Kotlin, Jetpack Compose UI, Coroutines concurrency, and offline Room persistence with graded Android capstone apps."
        ),
        CuratedLearningSeed(
            keywords = listOf("firebase", "app check", "firestore", "gcp", "google cloud", "bigquery"),
            courseName = "Google Cloud & Firebase Modern App Architecture",
            platform = "Google Skillshop",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free",
            recommendationType = "Certification",
            certificationName = "Google Cloud Associate Cloud Engineer",
            certificationQuery = "https://cloud.google.com/learn/certification/cloud-engineer",
            estimatedDuration = "5 weeks • 4 hrs/wk",
            descriptionTemplate = "Hands-on labs covering cloud authentication, real-time NoSQL persistence, BigQuery telemetry, and serverless deployment."
        ),
        CuratedLearningSeed(
            keywords = listOf("pytorch", "tensorflow", "transformers", "llm", "rag", "mlflow", "deep learning", "machine learning"),
            courseName = "Generative AI with Large Language Models & RAG",
            platform = "DeepLearning.AI",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free to Audit",
            recommendationType = "Certification",
            certificationName = "DeepLearning.AI Generative AI & TensorFlow Credential",
            certificationQuery = "https://www.coursera.org/specializations/deep-learning",
            estimatedDuration = "4 weeks • 6 hrs/wk",
            descriptionTemplate = "Build production LLM fine-tuning, retrieval-augmented generation (RAG), and model evaluation pipelines using Python and PyTorch."
        ),
        CuratedLearningSeed(
            keywords = listOf("aws", "aws security", "serverless", "lambda", "ec2"),
            courseName = "AWS Cloud Architecting & Production Workloads",
            platform = "AWS Skill Builder",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free Tier",
            recommendationType = "Certification",
            certificationName = "AWS Certified Solutions Architect – Associate (SAA-C03)",
            certificationQuery = "https://aws.amazon.com/certification/certified-solutions-architect-associate/",
            estimatedDuration = "6 weeks • 5 hrs/wk",
            descriptionTemplate = "Design resilient, secure, multi-region AWS architectures with IAM least privilege, VPC routing, and managed compute."
        ),
        CuratedLearningSeed(
            keywords = listOf("kubernetes", "docker", "helm", "prometheus", "ci/cd", "github actions", "terraform"),
            courseName = "Kubernetes Cluster Administration & GitOps Delivery",
            platform = "CNCF / Linux Foundation",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free Course / Paid Exam",
            recommendationType = "Certification",
            certificationName = "Certified Kubernetes Administrator (CKA) & Terraform Associate",
            certificationQuery = "https://training.linuxfoundation.org/certification/certified-kubernetes-administrator-cka/",
            estimatedDuration = "6 weeks • 6 hrs/wk",
            descriptionTemplate = "Configure containerized workloads, automated CI/CD pipelines, Infrastructure-as-Code with Terraform, and Prometheus observability."
        ),
        CuratedLearningSeed(
            keywords = listOf("azure", "power bi", "c#", ".net"),
            courseName = "Microsoft Cloud & Power BI Analytics Path",
            platform = "Microsoft Learn",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free",
            recommendationType = "Certification",
            certificationName = "Microsoft Certified: Power BI Data Analyst / Azure Associate",
            certificationQuery = "https://learn.microsoft.com/en-us/credentials/",
            estimatedDuration = "4 weeks • 4 hrs/wk",
            descriptionTemplate = "Self-paced interactive Microsoft Learn modules with sandbox labs preparing directly for official role-based credentials."
        ),
        CuratedLearningSeed(
            keywords = listOf("sql", "dbt", "snowflake", "tableau", "looker", "statistics", "a/b testing"),
            courseName = "Google Data Analytics & Modern SQL Warehousing",
            platform = "Coursera",
            level = "Beginner to Intermediate",
            isFree = true,
            priceBadge = "Free to Audit",
            recommendationType = "Certification",
            certificationName = "Google Data Analytics Professional Certificate / SnowPro Core",
            certificationQuery = "https://www.coursera.org/professional-certificates/google-data-analytics",
            estimatedDuration = "5 weeks • 5 hrs/wk",
            descriptionTemplate = "Strengthen SQL transformations, dbt modeling, statistical A/B experimentation, and executive BI dashboarding."
        ),
        CuratedLearningSeed(
            keywords = listOf("typescript", "react", "next.js", "javascript", "graphql", "tailwind", "accessibility", "html5", "css3"),
            courseName = "Full Stack TypeScript, React & Accessibility Mastery",
            platform = "freeCodeCamp",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free",
            recommendationType = "Certification",
            certificationName = "freeCodeCamp Front End Development Libraries Certification",
            certificationQuery = "https://www.freecodecamp.org/learn/front-end-development-libraries/",
            estimatedDuration = "5 weeks • 5 hrs/wk",
            descriptionTemplate = "Build accessible, typed React/Next.js applications with automated testing and modern GraphQL/REST API integration."
        ),
        CuratedLearningSeed(
            keywords = listOf("siem", "iam", "zero trust", "penetration testing", "soc", "network security", "cissp"),
            courseName = "Google Cybersecurity & Zero-Trust Operations",
            platform = "Coursera",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free to Audit",
            recommendationType = "Certification",
            certificationName = "Google Cybersecurity Professional Certificate & CompTIA Security+",
            certificationQuery = "https://www.coursera.org/professional-certificates/google-cybersecurity",
            estimatedDuration = "6 weeks • 5 hrs/wk",
            descriptionTemplate = "Practice SIEM log investigation, IAM hardening, threat hunting, and incident response playbooks mapped to Security+ domains."
        ),
        CuratedLearningSeed(
            keywords = listOf("python", "java", "go", "postgresql", "redis", "kafka", "node.js", "rest apis", "unit testing", "system design"),
            courseName = "Distributed Systems & Scalable Backend Engineering",
            platform = "edX",
            level = "Intermediate to Advanced",
            isFree = true,
            priceBadge = "Free to Audit",
            recommendationType = "Specialization Track",
            certificationName = "edX Verified Certificate in Cloud & Distributed Systems",
            certificationQuery = "https://www.edx.org/search?q=distributed+systems+verified+certificate",
            estimatedDuration = "6 weeks • 6 hrs/wk",
            descriptionTemplate = "Design fault-tolerant microservices, event streaming pipelines, caching layers, and automated test suites."
        ),
        CuratedLearningSeed(
            keywords = listOf("product strategy", "roadmapping", "okr", "user research", "agile", "figma", "design systems"),
            courseName = "Digital Product Management & UX Strategy Specialization",
            platform = "Coursera",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free to Audit",
            recommendationType = "Certification",
            certificationName = "Google UX Design / UVA Digital Product Management Certificate",
            certificationQuery = "https://www.coursera.org/specializations/uva-darden-digital-product-management",
            estimatedDuration = "4 weeks • 4 hrs/wk",
            descriptionTemplate = "Translate user research and KPI instrumentation into crisp product roadmaps, PRDs, and measurable design systems."
        ),
        CuratedLearningSeed(
            keywords = listOf("seo", "google ads", "meta ads", "hubspot", "growth", "crm", "braze"),
            courseName = "Omnichannel Growth Analytics & Paid Acquisition",
            platform = "Google Skillshop",
            level = "Intermediate",
            isFree = true,
            priceBadge = "Free",
            recommendationType = "Certification",
            certificationName = "Google Ads Measurement & HubSpot Inbound Certification",
            certificationQuery = "https://skillshop.exceedlms.com/student/catalog/list?category_ids=53-google-ads",
            estimatedDuration = "3 weeks • 4 hrs/wk",
            descriptionTemplate = "Optimize conversion funnels, attribution modeling, lifecycle CRM automation, and ROI-driven paid acquisition campaigns."
        )
    )

    fun buildPlatformSearchUrl(platform: String, query: String): String {
        val encoded = try {
            java.net.URLEncoder.encode(query, "UTF-8")
        } catch (_: Exception) {
            query.replace(" ", "+")
        }
        return when {
            platform.contains("DeepLearning", true) -> "https://www.deeplearning.ai/courses/"
            platform.contains("CNCF", true) || platform.contains("Linux Foundation", true) ->
                "https://training.linuxfoundation.org/training/"
            platform.contains("Google Skillshop", true) || platform.contains("Google", true) ->
                "https://skillshop.exceedlms.com/student/catalog/browse?search=$encoded"
            platform.contains("AWS", true) -> "https://explore.skillbuilder.aws/learn"
            platform.contains("Microsoft", true) ->
                "https://learn.microsoft.com/en-us/training/browse/?terms=$encoded"
            platform.contains("freeCodeCamp", true) -> "https://www.freecodecamp.org/learn/"
            platform.contains("edX", true) -> "https://www.edx.org/search?q=$encoded"
            platform.contains("Udemy", true) -> "https://www.udemy.com/courses/search/?q=$encoded"
            platform.contains("Coursera", true) -> "https://www.coursera.org/search?query=$encoded"
            else -> "https://www.coursera.org/search?query=$encoded"
        }
    }

    fun buildCertificationPortalUrl(platform: String, certificationName: String): String {
        if (certificationName.isBlank()) return buildPlatformSearchUrl(platform, "professional certification")
        val encoded = try {
            java.net.URLEncoder.encode(certificationName, "UTF-8")
        } catch (_: Exception) {
            certificationName.replace(" ", "+")
        }
        return when {
            certificationName.contains("Meta Android", true) ->
                "https://www.coursera.org/professional-certificates/meta-android-developer"
            certificationName.contains("Google Cloud", true) ->
                "https://cloud.google.com/learn/certification"
            certificationName.contains("AWS Certified", true) ->
                "https://aws.amazon.com/certification/"
            certificationName.contains("Microsoft Certified", true) ->
                "https://learn.microsoft.com/en-us/credentials/"
            certificationName.contains("Kubernetes", true) || certificationName.contains("CKA", true) ->
                "https://training.linuxfoundation.org/certification/certified-kubernetes-administrator-cka/"
            certificationName.contains("Terraform", true) ->
                "https://developer.hashicorp.com/certifications/infrastructure-automation"
            certificationName.contains("Google Cybersecurity", true) ->
                "https://www.coursera.org/professional-certificates/google-cybersecurity"
            certificationName.contains("Google Data Analytics", true) ->
                "https://www.coursera.org/professional-certificates/google-data-analytics"
            certificationName.contains("freeCodeCamp", true) ->
                "https://www.freecodecamp.org/learn/"
            platform.contains("Google", true) ->
                "https://skillshop.exceedlms.com/student/catalog/browse?search=$encoded"
            platform.contains("Coursera", true) || platform.contains("DeepLearning", true) ->
                "https://www.coursera.org/search?query=$encoded"
            platform.contains("edX", true) ->
                "https://www.edx.org/search?q=$encoded"
            else -> "https://www.google.com/search?q=$encoded+official+certification"
        }
    }

    /**
     * Generates personalized course AND certification recommendations mapped directly
     * to the candidate's missing resume skill gaps and target role.
     */
    fun getRoleMatchedCourses(
        targetRole: String,
        skillGaps: List<String>,
        matchedSkills: List<String> = emptyList(),
        experienceLevel: String = ""
    ): List<CourseRecommendation> {
        val domain = detectRoleDomain(targetRole, (skillGaps + matchedSkills).joinToString(" "))
        val profile = domainProfiles[domain]!!
        val resolvedRole = targetRole.trim().ifBlank { profile.companies.first().roleTemplate }

        val cleanGaps = skillGaps
            .map { it.substringBefore("(").trim() }
            .filter {
                it.length in 2..40 &&
                    !it.containsAny("absence of", "passive responsibility", "under-detailed", "missing targeted")
            }
            .distinctBy { it.lowercase() }

        val targetGaps = (cleanGaps + profile.benchmarkSkills.filter { bench ->
            matchedSkills.none { m -> m.equals(bench, true) }
        }).distinctBy { it.lowercase() }.take(6)

        val defaultPlatforms = listOf(
            "Coursera",
            "Google Skillshop",
            "Microsoft Learn",
            "AWS Skill Builder",
            "edX",
            "Udemy"
        )

        val strengthsSnippet = matchedSkills.take(2).joinToString(" & ")
        val expNote = experienceLevel.takeIf { it.isNotBlank() }?.let { " at $it" }.orEmpty()

        return targetGaps.mapIndexed { idx, rawGap ->
            val cleanGap = rawGap.substringBefore("(").trim()
            val gapLower = cleanGap.lowercase()
            val seed = curatedLearningCatalog.firstOrNull { entry ->
                entry.keywords.any { kw -> gapLower.contains(kw) || kw.contains(gapLower) }
            }

            val platform = seed?.platform ?: when {
                cleanGap.containsAny("Google", "GCP", "BigQuery", "Android", "Ads", "Firebase") -> "Google Skillshop"
                cleanGap.containsAny("AWS") -> "AWS Skill Builder"
                cleanGap.containsAny("Azure", "Power BI", "C#") -> "Microsoft Learn"
                cleanGap.containsAny("SQL", "Python", "JavaScript", "React", "TypeScript") -> "freeCodeCamp"
                cleanGap.containsAny("PyTorch", "TensorFlow", "LLM", "RAG") -> "DeepLearning.AI"
                else -> defaultPlatforms[idx % defaultPlatforms.size]
            }

            val courseTitle = seed?.let { "${it.courseName} — Focus: $cleanGap" }
                ?: "Mastering $cleanGap for $resolvedRole"
            val courseUrl = buildPlatformSearchUrl(platform, "$cleanGap $resolvedRole")
            val certName = seed?.certificationName
                ?: "$resolvedRole $cleanGap Verified Credential"
            val certUrl = seed?.certificationQuery
                ?: buildCertificationPortalUrl(platform, certName)

            val gapPriority = when {
                idx < 2 -> "Critical Gap"
                idx < 4 -> "High Impact"
                else -> "Career Accelerator"
            }

            val whyText = if (strengthsSnippet.isNotBlank()) {
                "Identified '$cleanGap' as a missing requirement for $resolvedRole$expNote; pairs directly with your existing strength in $strengthsSnippet."
            } else {
                "Closes an identified skill gap in '$cleanGap' frequently screened by ATS filters and hiring teams for $resolvedRole$expNote."
            }

            CourseRecommendation(
                courseName = courseTitle,
                platform = platform,
                skillCovered = cleanGap,
                level = seed?.level ?: if (idx == 0) "Intermediate" else "Intermediate to Advanced",
                isFree = seed?.isFree ?: (platform != "Udemy"),
                priceBadge = seed?.priceBadge ?: if (platform == "Udemy") "Paid / Deals" else "Free to Audit",
                description = seed?.descriptionTemplate
                    ?: "Bridges your identified skill gap in $cleanGap with hands-on projects directly relevant to $resolvedRole roles in ${profile.displaySector}.",
                courseUrl = courseUrl,
                recommendationType = seed?.recommendationType ?: "Certification",
                certificationName = certName,
                certificationUrl = certUrl,
                estimatedDuration = seed?.estimatedDuration ?: "${4 + (idx % 3)} weeks • 5 hrs/wk",
                gapPriority = gapPriority,
                whyRecommended = whyText
            )
        }
    }

    private fun buildDynamicStrengths(
        candidateName: String,
        targetRole: String,
        sector: String,
        foundBenchmarkSkills: List<String>,
        extraSkills: List<String>,
        metricMatches: List<String>,
        hasEducation: Boolean,
        strongVerbCount: Int
    ): List<SkillStrength> {
        val list = mutableListOf<SkillStrength>()

        if (foundBenchmarkSkills.isNotEmpty()) {
            list.add(
                SkillStrength(
                    area = "Direct $targetRole Skill Alignment (${foundBenchmarkSkills.take(4).joinToString(", ")})",
                    details = "$candidateName's resume explicitly demonstrates ${foundBenchmarkSkills.size} high-priority $sector competencies: ${foundBenchmarkSkills.joinToString(", ")}.",
                    marketAdvantage = "Passes initial recruiter keyword filters and ATS screening for $targetRole requisitions."
                )
            )
        } else if (extraSkills.isNotEmpty()) {
            list.add(
                SkillStrength(
                    area = "Transferable Cross-Domain Toolkit (${extraSkills.take(4).joinToString(", ")})",
                    details = "Shows proven proficiency in ${extraSkills.joinToString(", ")}, offering strong adjacent foundation for transitioning into $targetRole.",
                    marketAdvantage = "Reduces ramp-up time across cross-functional engineering and business workflows."
                )
            )
        } else {
            list.add(
                SkillStrength(
                    area = "Foundational Experience Narrative",
                    details = "Provides baseline professional context that can be repositioned around $targetRole deliverables.",
                    marketAdvantage = "Demonstrates domain familiarity for entry-to-mid roles."
                )
            )
        }

        if (metricMatches.isNotEmpty()) {
            list.add(
                SkillStrength(
                    area = "Quantifiable Business & Scale Impact",
                    details = "Your resume includes concrete numerical proof points (${metricMatches.take(4).joinToString(", ")}), which immediately validate scope and ROI.",
                    marketAdvantage = "Resumes with measurable outcomes receive significantly higher hiring-manager callback rates in $sector."
                )
            )
        } else if (strongVerbCount >= 3) {
            list.add(
                SkillStrength(
                    area = "Ownership-Driven Action Phrasing",
                    details = "Uses strong execution verbs to highlight direct ownership rather than passive participation.",
                    marketAdvantage = "Signals autonomy and readiness for mid-to-senior $targetRole expectations."
                )
            )
        }

        if (hasEducation) {
            list.add(
                SkillStrength(
                    area = "Verified Educational & Credential Foundation",
                    details = "Includes formal academic training/certifications backing your $targetRole specialization.",
                    marketAdvantage = "Satisfies formal screening thresholds at Fortune 500 and enterprise $sector employers."
                )
            )
        }

        return list.ifEmpty {
            listOf(
                SkillStrength(
                    area = "$targetRole Core Background",
                    details = "Relevant experience aligned with $sector workflows.",
                    marketAdvantage = "Solid baseline for $targetRole applications."
                )
            )
        }
    }

    private fun buildDynamicWeaknesses(
        targetRole: String,
        missingBenchmarkSkills: List<String>,
        metricMatches: List<String>,
        hasSummarySection: Boolean,
        weakVerbCount: Int,
        resumeLength: Int
    ): List<SkillWeakness> {
        val list = mutableListOf<SkillWeakness>()

        if (missingBenchmarkSkills.isNotEmpty()) {
            val topMissing = missingBenchmarkSkills.take(4)
            list.add(
                SkillWeakness(
                    area = "Missing Key $targetRole Skills: ${topMissing.joinToString(", ")}",
                    impactOnHiring = "ATS screening for $targetRole frequently checks for ${topMissing.take(2).joinToString(" and ")}; omitting them lowers automatic match rankings.",
                    recommendedFix = "Add projects, coursework, or production experience demonstrating ${topMissing.joinToString(", ")} within your Skills and Experience bullets."
                )
            )
        }

        if (metricMatches.isEmpty()) {
            list.add(
                SkillWeakness(
                    area = "Absence of Quantified Results & Metrics",
                    impactOnHiring = "No percentages, dollar ROI, user volume, or latency improvements were detected in the resume text, making impact appear purely task-based.",
                    recommendedFix = "Quantify at least 3 bullets with numbers (e.g., 'Reduced processing time by 35%' or 'Managed $1.2M pipeline / 50k users')."
                )
            )
        }

        if (weakVerbCount > 0) {
            list.add(
                SkillWeakness(
                    area = "Passive Responsibility Phrasing",
                    impactOnHiring = "Phrases like 'Responsible for', 'Helped', or 'Worked on' dilute seniority and ownership compared to peer $targetRole candidates.",
                    recommendedFix = "Replace passive openings with active ownership verbs ('Architected', 'Spearheaded', 'Delivered', 'Optimized')."
                )
            )
        }

        if (!hasSummarySection || resumeLength < 450) {
            list.add(
                SkillWeakness(
                    area = if (!hasSummarySection) "Missing Targeted Executive Summary for $targetRole" else "Under-Detailed Experience Descriptions",
                    impactOnHiring = "Recruiters scan the top third of a resume in ~6 seconds; missing a tailored $targetRole pitch weakens immediate relevance.",
                    recommendedFix = "Open with a sharp 2-3 sentence Executive Summary naming your target role ($targetRole), years of experience, and standout achievement."
                )
            )
        }

        return list
    }

    private fun buildDynamicImprovements(
        targetRole: String,
        foundSkills: List<String>,
        missingSkills: List<String>,
        metricMatches: List<String>,
        hasSummarySection: Boolean
    ): List<ResumeImprovement> {
        val items = mutableListOf<ResumeImprovement>()
        val topSkill = foundSkills.firstOrNull() ?: missingSkills.firstOrNull() ?: targetRole
        val missingGap = missingSkills.take(2).joinToString(" & ").ifBlank { "System Scale" }

        items.add(
            ResumeImprovement(
                area = "Tailor Skill Positioning for $targetRole",
                concreteAction = "Integrate missing role-critical keywords ($missingGap) naturally alongside your existing strengths ($topSkill).",
                currentRepresentation = "Listed general duties without explicit $missingGap context for $targetRole.",
                idealRepresentation = "Applied $topSkill and $missingGap best practices to deliver mission-critical $targetRole outcomes across production teams.",
                category = "Keywords"
            )
        )

        items.add(
            ResumeImprovement(
                area = if (metricMatches.isEmpty()) "Add Quantifiable Outcome Metrics (X-Y-Z)" else "Amplify Metric Scope & Business ROI",
                concreteAction = "Pair every major $targetRole responsibility with a measurable metric (%, $, time saved, or scale).",
                currentRepresentation = "Worked on $topSkill initiatives and collaborated with the team on deliverables.",
                idealRepresentation = "Spearheaded $topSkill initiative using Google's X-Y-Z framing, achieving 34% higher efficiency and saving 12 engineering hours weekly.",
                category = "Impact"
            )
        )

        if (!hasSummarySection) {
            items.add(
                ResumeImprovement(
                    area = "Add Executive Hook Header for $targetRole",
                    concreteAction = "Include a 3-line summary right under your name aligned directly to $targetRole.",
                    currentRepresentation = "No summary section or role headline at top of resume.",
                    idealRepresentation = "$targetRole specializing in $topSkill & scalable execution with proven track record transforming business goals into measurable releases.",
                    category = "Clarity"
                )
            )
        }

        return items
    }

    private fun buildDomainCompanyRecommendations(
        profile: DomainProfile,
        targetRole: String,
        resumeText: String,
        overallMatchedSkills: List<String>
    ): List<CompanyRecommendation> {
        return profile.companies.mapIndexed { idx, seed ->
            val matched = seed.focusSkills.filter { s ->
                skillMatchesText(s, resumeText) || overallMatchedSkills.any { it.contains(s, true) || s.contains(it, true) }
            }.ifEmpty {
                overallMatchedSkills.take(2).ifEmpty { seed.focusSkills.take(2) }
            }

            val pct = (76 + matched.size * 5 - (idx * 2)).coerceIn(72, 95)
            val suggestedTitle = if (idx == 0 && targetRole.isNotBlank()) {
                targetRole
            } else {
                seed.roleTemplate
            }

            CompanyRecommendation(
                companyName = seed.name,
                companyCategory = seed.category,
                suggestedJobTitle = suggestedTitle,
                hiringProbability = "$pct% Match - ${if (pct >= 84) "High Probability" else "Strong Fit"}",
                successProbabilityReason = "${seed.hiringNote} Your background aligns cleanly on ${matched.joinToString(", ")}.",
                matchedSkills = (matched + overallMatchedSkills.take(2)).distinct().take(4)
            )
        }
    }

    fun extractCandidateName(lines: List<String>): String {
        return lines.firstOrNull { line ->
            line.length in 3..38 &&
                !line.contains("@") &&
                !line.contains("http", true) &&
                !line.containsAny("summary", "resume", "curriculum", "experience", "skills", "education")
        } ?: "Candidate"
    }

    fun extractGeneralSkills(text: String): List<String> {
        val vocabulary = listOf(
            "Kotlin", "Java", "Python", "TypeScript", "JavaScript", "Go", "C++", "Rust", "Swift", "SQL",
            "Jetpack Compose", "Android", "React", "Next.js", "Angular", "Node.js", "Spring Boot",
            "PyTorch", "TensorFlow", "LangChain", "RAG", "LLMs", "Transformers", "MLflow",
            "AWS", "GCP", "Google Cloud", "Azure", "Docker", "Kubernetes", "Terraform", "CI/CD", "Git",
            "PostgreSQL", "MySQL", "MongoDB", "Redis", "Kafka", "Snowflake", "BigQuery", "dbt",
            "Tableau", "Power BI", "Looker", "Figma", "Design Systems", "Wireframing", "WCAG",
            "Google Ads", "Meta Ads", "SEO", "HubSpot", "Braze", "Salesforce", "A/B Testing",
            "Financial Modeling", "DCF", "Excel", "GAAP", "FP&A", "SolidWorks", "CAD", "FEA", "GD&T",
            "SIEM", "IAM", "Zero Trust", "Workday", "Greenhouse", "HIPAA", "Epic EHR"
        )
        return vocabulary.filter { skillMatchesText(it, text) }
    }

    private fun skillMatchesText(skill: String, text: String): Boolean {
        val base = skill.substringBefore("(").trim()
        val parts = base.split("/").map { it.trim() }.filter { it.isNotBlank() }
        return parts.any { part ->
            if (part.length <= 3) {
                Regex("\\b${Regex.escape(part)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)
            } else {
                text.contains(part, ignoreCase = true)
            }
        }
    }

    private fun String.containsAny(vararg needles: String): Boolean {
        return needles.any { this.contains(it, ignoreCase = true) }
    }
}
