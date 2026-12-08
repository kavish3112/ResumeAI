package com.example.data.repository

import com.example.data.model.ExternalJobPosting
import com.example.data.model.JobDiscoveryFilterState
import com.example.data.model.JobOpportunity
import com.example.data.model.JobTypeFilter
import com.example.data.model.SalaryRangeFilter
import com.example.data.model.WorkplaceFilter

object JobFilterMatcher {

    private val SALARY_TOKEN_REGEX = Regex("""(\d[\d,]*)\s*([kKmM])?""")

    fun inferWorkplaceMode(location: String, explicitMode: String = ""): String {
        val explicit = explicitMode.trim()
        if (explicit.isNotBlank()) return explicit
        val lower = location.lowercase()
        return when {
            lower.contains("hybrid") -> "Hybrid"
            lower.contains("remote") || lower.contains("anywhere") || lower.contains("distributed") -> "Remote"
            location.isNotBlank() -> "On-site"
            else -> "Remote"
        }
    }

    fun matchesWorkplace(
        location: String,
        workplaceMode: String,
        filter: WorkplaceFilter
    ): Boolean {
        if (filter == WorkplaceFilter.ALL) return true
        val loc = location.lowercase()
        val mode = workplaceMode.lowercase()
        val combined = "$loc $mode"
        return when (filter) {
            WorkplaceFilter.ALL -> true
            WorkplaceFilter.REMOTE ->
                combined.contains("remote") ||
                    combined.contains("anywhere") ||
                    combined.contains("distributed") ||
                    combined.contains("wfh")
            WorkplaceFilter.HYBRID ->
                combined.contains("hybrid")
            WorkplaceFilter.ONSITE -> {
                val explicitlyOnsite = combined.contains("on-site") ||
                    combined.contains("onsite") ||
                    combined.contains("in-office") ||
                    combined.contains("in office")
                if (explicitlyOnsite) {
                    true
                } else if (mode.contains("remote") || mode.contains("hybrid")) {
                    false
                } else {
                    val hasRemoteOnlyMarker = loc.trim() == "remote" ||
                        loc.startsWith("remote (") ||
                        loc.startsWith("remote -") ||
                        loc.contains("remote only") ||
                        loc.contains("anywhere")
                    loc.isNotBlank() && !hasRemoteOnlyMarker && !loc.contains("/ remote") && !loc.contains("/ hybrid")
                }
            }
        }
    }

    /**
     * Parses salary strings like "$130k - $175k", "$140,000 - $180,000", "$95k+", or "Competitive".
     */
    fun parseSalaryRangeDollars(salaryText: String): Pair<Int, Int>? {
        val clean = salaryText.trim()
        if (clean.isBlank()) return null

        val matches = SALARY_TOKEN_REGEX.findAll(clean).toList()
        if (matches.isEmpty()) return null

        val values = matches.mapNotNull { match ->
            val rawNum = match.groupValues[1].replace(",", "").toLongOrNull() ?: return@mapNotNull null
            val suffix = match.groupValues[2].lowercase()
            val normalized = when {
                suffix == "m" -> rawNum * 1_000_000L
                suffix == "k" -> rawNum * 1_000L
                rawNum in 25L..999L -> rawNum * 1_000L
                else -> rawNum
            }
            if (normalized in 15_000L..2_000_000L) normalized.toInt() else null
        }

        if (values.isEmpty()) return null
        val minVal = values.minOrNull() ?: return null
        val maxVal = values.maxOrNull() ?: minVal
        return minVal to maxVal
    }

    fun matchesSalaryRange(salaryText: String, filter: SalaryRangeFilter): Boolean {
        if (filter == SalaryRangeFilter.ALL) return true
        val range = parseSalaryRangeDollars(salaryText) ?: return false
        val jobMin = range.first
        val jobMax = range.second
        val filterMin = filter.minDollars ?: 0
        val filterMax = filter.maxDollars ?: Int.MAX_VALUE
        return jobMax >= filterMin && jobMin <= filterMax
    }

    fun matchesJobType(
        jobTypeText: String,
        titleText: String,
        filter: JobTypeFilter
    ): Boolean {
        if (filter == JobTypeFilter.ALL) return true
        val normalized = "${jobTypeText.lowercase()} ${titleText.lowercase()}"
            .replace("_", " ")
            .replace("-", " ")
        return when (filter) {
            JobTypeFilter.ALL -> true
            JobTypeFilter.FULL_TIME ->
                normalized.contains("full time") ||
                    normalized.contains("fulltime") ||
                    (jobTypeText.isBlank() &&
                        !normalized.contains("contract") &&
                        !normalized.contains("part time") &&
                        !normalized.contains("intern"))
            JobTypeFilter.CONTRACT ->
                normalized.contains("contract") ||
                    normalized.contains("freelance") ||
                    normalized.contains("consultant")
            JobTypeFilter.PART_TIME ->
                normalized.contains("part time") ||
                    normalized.contains("parttime")
            JobTypeFilter.INTERNSHIP ->
                normalized.contains("intern")
        }
    }

    fun filterJobOpportunities(
        jobs: List<JobOpportunity>,
        filter: JobDiscoveryFilterState
    ): List<JobOpportunity> {
        if (!filter.hasActiveFilters) return jobs
        return jobs.filter { job ->
            matchesWorkplace(job.location, job.workplaceMode, filter.workplace) &&
                matchesSalaryRange(job.salaryEstimate, filter.salaryRange) &&
                matchesJobType(job.jobType, job.jobTitle, filter.jobType)
        }
    }

    fun filterExternalJobs(
        jobs: List<ExternalJobPosting>,
        filter: JobDiscoveryFilterState
    ): List<ExternalJobPosting> {
        if (!filter.hasActiveFilters) return jobs
        return jobs.filter { job ->
            matchesWorkplace(job.location, "", filter.workplace) &&
                matchesSalaryRange(job.salary, filter.salaryRange) &&
                matchesJobType(job.jobType, job.title, filter.jobType)
        }
    }
}
