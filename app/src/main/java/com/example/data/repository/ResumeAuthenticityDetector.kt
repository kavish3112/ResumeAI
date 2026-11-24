package com.example.data.repository

import com.example.data.model.ResumeAuthenticityResult
import java.util.Calendar

/**
 * Forensic resume authenticity analyzer that distinguishes real, verifiable resumes
 * from fake, fabricated, placeholder-filled, timeline-contradictory, or keyword-stuffed resumes.
 */
object ResumeAuthenticityDetector {

    private val placeholderNames = listOf(
        "john doe", "jane doe", "test user", "your name", "full name", "candidate name",
        "firstname lastname", "lorem ipsum", "sample candidate", "demo user"
    )

    private val placeholderEmployers = listOf(
        "acme corp", "acme inc", "xyz company", "xyz corp", "abc corp", "abc company",
        "company name", "example inc", "sample company", "fake company", "insert company",
        "test company", "foobar", "qwerty"
    )

    private val boilerplateClichéPhrases = listOf(
        "synergistic paradigm", "leverage synergies", "rockstar ninja", "10x wizard",
        "guru of everything", "world-class unicorn", "passionate visionary thought leader",
        "results-oriented dynamic self-starter team player", "lorem ipsum", "asdf"
    )

    // Technology release years to detect impossible "15 years experience in X" claims
    private val techLaunchYears = mapOf(
        "jetpack compose" to 2021,
        "kotlin" to 2016,
        "swiftui" to 2019,
        "flutter" to 2018,
        "react" to 2013,
        "next.js" to 2016,
        "kubernetes" to 2014,
        "docker" to 2013,
        "pytorch" to 2016,
        "tensorflow" to 2015,
        "langchain" to 2022,
        "chatgpt" to 2022,
        "gpt-4" to 2023,
        "terraform" to 2014,
        "rust" to 2015,
        "typescript" to 2012
    )

    fun evaluateForensically(resumeText: String): ResumeAuthenticityResult {
        val trimmed = resumeText.trim()
        if (trimmed.length < 40) {
            return ResumeAuthenticityResult(
                verdict = "Suspicious / Incomplete",
                trustScore = 25,
                isLikelyFake = true,
                summary = "Resume text is too sparse (${trimmed.length} chars) to substantiate employment history, skills, or contact identity.",
                authenticitySignals = emptyList(),
                redFlags = listOf(
                    "Insufficient content length (${trimmed.length} characters) for genuine work history verification",
                    "Missing chronological employment dates and measurable project deliverables"
                ),
                verificationTips = listOf(
                    "Request full chronological employment history with company names and dates",
                    "Ask for verifiable portfolio links (GitHub, LinkedIn, publications)"
                )
            )
        }

        val lower = trimmed.lowercase()
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        var score = 78
        val positiveSignals = mutableListOf<String>()
        val redFlags = mutableListOf<String>()

        // 1. Check placeholder identities & fake companies
        val matchedPlaceholderName = placeholderNames.firstOrNull { lower.contains(it) }
        if (matchedPlaceholderName != null) {
            score -= 28
            redFlags.add("Placeholder candidate name detected (\"$matchedPlaceholderName\") — common indicator of unedited template or synthetic resume.")
        }

        val matchedPlaceholderEmployer = placeholderEmployers.firstOrNull { lower.contains(it) }
        if (matchedPlaceholderEmployer != null) {
            score -= 25
            redFlags.add("Generic/fake organization name detected (\"$matchedPlaceholderEmployer\") instead of a verifiable employer.")
        }

        // 2. Contact & verifiable identity footprint
        val hasValidEmail = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}").containsMatchIn(trimmed)
        val hasFakeEmail = listOf("example.com", "test.com", "fake.com", "mailinator", "tempmail", "youremail@")
            .any { lower.contains(it) }
        val hasProfileUrl = Regex("(github\\.com/[a-zA-Z0-9_-]+|linkedin\\.com/in/[a-zA-Z0-9_-]+|gitlab\\.com|behance\\.net|dribbble\\.com)")
            .containsMatchIn(lower)

        if (hasFakeEmail) {
            score -= 18
            redFlags.add("Disposible or template placeholder email domain found (e.g., example.com / test.com / yourmail).")
        } else if (hasValidEmail) {
            score += 5
            positiveSignals.add("Consistent direct contact email format present.")
        } else {
            score -= 6
            redFlags.add("No valid contact email address detected.")
        }

        if (hasProfileUrl) {
            score += 8
            positiveSignals.add("Includes verifiable public profile link (LinkedIn/GitHub/Portfolio).")
        }

        // 3. Impossible technology tenure claims (e.g., "12 years of Jetpack Compose" or "15 years of Kubernetes")
        val yearsPattern = Regex("(\\d{1,2})\\+?\\s*(?:years?|yrs?)\\s+(?:of\\s+)?(?:experience\\s+(?:in|with)\\s+)?([a-zA-Z0-9.+\\-\\s]{2,28})", RegexOption.IGNORE_CASE)
        yearsPattern.findAll(trimmed).forEach { match ->
            val claimedYears = match.groupValues[1].toIntOrNull() ?: 0
            val contextPhrase = match.groupValues[2].lowercase()
            if (claimedYears > 45) {
                score -= 24
                redFlags.add("Implausible total career tenure claimed ($claimedYears years).")
            }
            techLaunchYears.forEach { (tech, launchYear) ->
                if (contextPhrase.contains(tech)) {
                    val maxPossibleAge = (currentYear - launchYear).coerceAtLeast(1)
                    if (claimedYears > maxPossibleAge + 1) {
                        score -= 25
                        redFlags.add("Impossible timeline claim: \"$claimedYears years with $tech\" ($tech was released in $launchYear, max ~$maxPossibleAge yrs ago).")
                    }
                }
            }
        }

        // 4. Unrealistic inflated metrics (e.g., "increased revenue by 95000%", "10000x faster")
        val absurdPercentMatch = Regex("\\b([5-9]\\d{2,}|\\d{4,})%").find(trimmed)
        if (absurdPercentMatch != null) {
            score -= 18
            redFlags.add("Implausible hyper-inflated percentage claim (${absurdPercentMatch.value}) inconsistent with real production benchmarks.")
        }

        // 5. Chronological date consistency
        val yearMatches = Regex("\\b(19\\d{2}|20\\d{2})\\b").findAll(trimmed).mapNotNull { it.value.toIntOrNull() }.toList()
        val futureYears = yearMatches.filter { it > currentYear + 1 }
        if (futureYears.isNotEmpty()) {
            score -= 22
            redFlags.add("Invalid future employment/graduation year detected (${futureYears.distinct().joinToString(", ")}).")
        }
        val validCareerYears = yearMatches.filter { it in 1970..currentYear }
        if (validCareerYears.size >= 2) {
            score += 6
            positiveSignals.add("Chronological career timeline anchored with concrete years (${validCareerYears.min()}–${validCareerYears.max()}).")
        } else {
            score -= 10
            redFlags.add("Lacks clear chronological employment years/dates — common in fabricated resumes.")
        }

        // 6. Keyword stuffing & low-entropy repetition check
        val words = trimmed.split(Regex("\\s+")).filter { it.length > 2 }
        val uniqueRatio = if (words.isNotEmpty()) words.map { it.lowercase() }.toSet().size.toFloat() / words.size else 1f
        if (words.size >= 35 && uniqueRatio < 0.35f) {
            score -= 20
            redFlags.add("High word repetition / keyword stuffing detected (lexical diversity ${(uniqueRatio * 100).toInt()}%), typical of ATS-gaming or generated text.")
        } else if (words.size >= 60 && uniqueRatio >= 0.48f) {
            score += 6
            positiveSignals.add("Natural, varied vocabulary (${(uniqueRatio * 100).toInt()}% lexical diversity) without keyword stuffing.")
        }

        // 7. Generic AI buzzword / cliché density
        val clichéHits = boilerplateClichéPhrases.filter { lower.contains(it) }
        if (clichéHits.isNotEmpty()) {
            score -= (clichéHits.size * 12).coerceAtMost(24)
            redFlags.add("Synthetic buzzword/template phrasing detected (${clichéHits.take(2).joinToString(", ")}) without concrete engineering evidence.")
        }

        // 8. Concrete project depth vs pure generic claims
        val detectedSkills = RoleResumeAnalyzerEngine.extractGeneralSkills(trimmed)
        val hasStructure = lower.contains("experience") || lower.contains("education") || lower.contains("skills")
        val hasRealisticMetrics = Regex("\\b([1-9]\\d{0,2}%|\\$[\\d,]+(?:[kKmMbB])?|\\d+x|\\d{2,}\\+\\s*(?:users|requests|rps|clients|engineers))\\b")
            .containsMatchIn(trimmed)

        if (detectedSkills.size >= 4 && hasStructure) {
            score += 5
            positiveSignals.add("Structured sections with cohesive domain stack (${detectedSkills.take(4).joinToString(", ")}).")
        } else if (!hasStructure) {
            score -= 10
            redFlags.add("Missing standard resume sections (Experience, Education, or Skills).")
        }

        if (hasRealisticMetrics && absurdPercentMatch == null) {
            score += 6
            positiveSignals.add("Grounded, plausible production impact metrics present.")
        }

        val finalScore = score.coerceIn(5, 98)
        val verdict = when {
            finalScore >= 72 && redFlags.size <= 1 -> "Authentic Resume"
            finalScore >= 46 -> "Suspicious / Needs Verification"
            else -> "Likely Fake / Fabricated"
        }
        val isLikelyFake = finalScore < 65 || redFlags.count {
            it.contains("Impossible", true) || it.contains("Placeholder", true) || it.contains("fake organization", true) || it.contains("repetition", true)
        } >= 1

        val summary = when (verdict) {
            "Authentic Resume" -> "Verified coherent timeline, domain-consistent skill stack, and grounded experience evidence with minimal deception risk."
            "Suspicious / Needs Verification" -> "Mixed authenticity signals: ${redFlags.size} potential inconsistency or unverified claim(s) require recruiter cross-checking."
            else -> "High probability of fabricated, template-stuffed, or contradictory resume claims (${redFlags.size} critical red flags detected)."
        }

        val verificationTips = if (isLikelyFake || redFlags.isNotEmpty()) {
            listOf(
                "Cross-check claimed employment dates & employers via LinkedIn or reference checks.",
                "Probe depth on any single flagship project (architecture trade-offs, teammates, failures).",
                "Verify claimed public GitHub commits, live URLs, or certification credential IDs."
            )
        } else {
            listOf(
                "Ask targeted STAR follow-ups to confirm individual vs. team ownership.",
                "Spot-check one quantified achievement during technical screening."
            )
        }

        return ResumeAuthenticityResult(
            verdict = verdict,
            trustScore = finalScore,
            isLikelyFake = isLikelyFake,
            summary = summary,
            authenticitySignals = positiveSignals.ifEmpty { listOf("Basic text structure present") },
            redFlags = redFlags,
            verificationTips = verificationTips
        )
    }

    const val SAMPLE_FAKE_RESUME = """
John Doe
john.doe@example.com | www.example.com

SUMMARY
Rockstar ninja 10x wizard and passionate visionary thought leader with 14 years of experience in Jetpack Compose and 12 years with LangChain and ChatGPT.

EXPERIENCE
Senior Principal Architect | Acme Corp (2025 - 2028)
- Responsible for synergistic paradigm shifts across everything.
- Increased company revenue by 85000% using Kubernetes Kubernetes Kubernetes React React Python Java Docker Docker AWS AWS.
- Built 500 enterprise platforms single-handedly in 2 weeks.
"""
}
