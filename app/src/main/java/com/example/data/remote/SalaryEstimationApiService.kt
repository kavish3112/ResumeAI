package com.example.data.remote

import android.util.Log
import com.example.data.model.ParsedResumeData
import com.example.data.model.SalaryEstimation
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val TAG = "SalaryEstimationApi"

/**
 * Retrofit contract for querying external salary & compensation market APIs
 * using parsed candidate experience and geographic location.
 */
interface ExternalSalaryApi {

    /**
     * Queries public labor-market openings filtered by candidate experience level and location
     * via The Muse Public API (https://www.themuse.com/api/public/jobs).
     */
    @GET("api/public/jobs")
    suspend fun fetchPublicMarketJobsByExperienceAndLocation(
        @Query("level") experienceLevel: String,
        @Query("location") location: String,
        @Query("category") category: String? = null,
        @Query("page") page: Int = 0
    ): ResponseBody

    /**
     * Queries public remote compensation listings (https://remotive.com/api/remote-jobs)
     * that frequently disclose annual salary ranges.
     */
    @GET
    suspend fun fetchRemoteJobsWithSalary(
        @Url endpointUrl: String,
        @Query("search") search: String,
        @Query("limit") limit: Int = 20
    ): ResponseBody

    /**
     * Queries a dedicated external salary estimation endpoint accepting parsed experience,
     * numeric experience years, location, role, and skills.
     */
    @GET
    suspend fun fetchExternalSalaryEstimate(
        @Url endpointUrl: String,
        @Query("role") role: String,
        @Query("experience") parsedExperience: String,
        @Query("experience_years") experienceYears: Int,
        @Query("location") location: String,
        @Query("skills") skillsCsv: String = ""
    ): ResponseBody
}

/**
 * Result details parsed from external compensation & job market endpoints.
 */
data class ExternalSalaryApiSignal(
    val directMinSalary: Int? = null,
    val directMedianSalary: Int? = null,
    val directMaxSalary: Int? = null,
    val sampledSalaries: List<Pair<Int, Int>> = emptyList(),
    val marketOpeningsCount: Int = 0,
    val currency: String = "USD",
    val sourceName: String = ""
)

/**
 * Testable, Retrofit-backed client that calculates annual salary estimates by passing
 * a user's parsed experience and location to external compensation/job-market REST APIs.
 */
class SalaryEstimationApiClient(
    private val api: ExternalSalaryApi = createDefaultApi(),
    private val externalSalaryEndpointUrl: String? = null
) {

    /**
     * Calculates a salary estimate by passing the user's parsed experience and location
     * to external salary estimation / labor-market REST APIs.
     *
     * Flow:
     * 1. Normalizes parsed experience (years + seniority tier) & location (regional COL benchmark).
     * 2. Calls configured external salary endpoint (if provided) and public market APIs
     *    (The Muse filtered by `level` + `location`, and Remotive salary listings by role).
     * 3. Parses live compensation bands & regional demand signals, blending them with
     *    experience and location multipliers; falls back gracefully to calibrated
     *    domain + location + experience estimation when offline.
     */
    suspend fun calculateSalaryEstimate(
        parsedExperience: String,
        location: String,
        role: String = "",
        skills: List<String> = emptyList(),
        resumeJobTitles: List<String> = emptyList(),
        parsedResume: ParsedResumeData? = null
    ): SalaryEstimation = withContext(Dispatchers.IO) {
        val resolvedExperience = parsedExperience.trim()
            .ifBlank { parsedResume?.yearsOfExperience?.trim().orEmpty() }
            .ifBlank { inferExperienceFromResumeTitles(resumeJobTitles, parsedResume) }
            .ifBlank { "Mid Level (3-5 Yrs)" }

        val resolvedLocation = location.trim()
            .ifBlank { parsedResume?.workExperience?.firstOrNull { it.location.isNotBlank() }?.location.orEmpty() }
            .ifBlank { "United States (Remote)" }

        val resolvedRole = role.trim()
            .ifBlank { parsedResume?.targetRole?.trim().orEmpty() }
            .ifBlank { resumeJobTitles.firstOrNull().orEmpty() }
            .ifBlank { "Software Engineer" }

        val resolvedSkills = skills
            .ifEmpty { parsedResume?.technicalSkills.orEmpty() }
            .distinct()

        val experienceYears = extractYearsFromExperience(resolvedExperience, parsedResume)
        val apiExperienceLevel = mapExperienceToApiLevel(resolvedExperience, experienceYears)
        val (locationMultiplier, locationTierLabel) = RoleResumeAnalyzerEngine.locationCompensationMultiplier(resolvedLocation)

        // Baseline calibrated for domain + experience + location
        val calibratedBaseline = RoleResumeAnalyzerEngine.estimateSalaryOffline(
            role = resolvedRole,
            experienceLevel = resolvedExperience,
            skills = resolvedSkills,
            resumeJobTitles = resumeJobTitles,
            location = resolvedLocation
        )

        var directEstimate: SalaryEstimation? = null
        val sampledRanges = mutableListOf<Pair<Int, Int>>()
        var liveMarketOpenings = 0
        val activeSources = mutableListOf<String>()

        // 1. Optional custom external salary endpoint if supplied
        if (!externalSalaryEndpointUrl.isNullOrBlank()) {
            try {
                val rawBody = api.fetchExternalSalaryEstimate(
                    endpointUrl = externalSalaryEndpointUrl,
                    role = resolvedRole,
                    parsedExperience = resolvedExperience,
                    experienceYears = experienceYears,
                    location = resolvedLocation,
                    skillsCsv = resolvedSkills.take(8).joinToString(",")
                ).string()

                parseDirectSalaryEstimateJson(rawBody, resolvedLocation, resolvedExperience)?.let { parsed ->
                    directEstimate = parsed
                    activeSources.add("External Salary API")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Custom external salary endpoint unavailable: ${e.message}")
            }
        }

        // Return immediately if a dedicated salary API provided an explicit estimate
        directEstimate?.let { explicit ->
            return@withContext explicit
        }

        // 2. Query The Muse Public API with parsed experience level & location
        try {
            val museBody = api.fetchPublicMarketJobsByExperienceAndLocation(
                experienceLevel = apiExperienceLevel,
                location = normalizeLocationForQuery(resolvedLocation),
                category = inferMuseCategory(resolvedRole),
                page = 0
            ).string()

            val museRoot = JSONObject(museBody)
            // Also support tests/mirrors that return explicit salary fields on this route
            parseDirectSalaryEstimateJson(museBody, resolvedLocation, resolvedExperience)?.let { direct ->
                return@withContext direct
            }
            val total = museRoot.optInt("total", 0)
            val resultCount = museRoot.optJSONArray("results")?.length() ?: 0
            liveMarketOpenings = maxOf(total, resultCount)
            if (liveMarketOpenings > 0 || museRoot.has("results")) {
                activeSources.add("The Muse Market API")
            }
        } catch (e: Exception) {
            Log.w(TAG, "The Muse location/experience API query failed: ${e.message}")
        }

        // 3. Query Remotive Public Jobs API for disclosed salary strings
        try {
            val remotiveBody = api.fetchRemoteJobsWithSalary(
                endpointUrl = "https://remotive.com/api/remote-jobs",
                search = resolvedRole,
                limit = 20
            ).string()

            parseDirectSalaryEstimateJson(remotiveBody, resolvedLocation, resolvedExperience)?.let { direct ->
                return@withContext direct
            }

            val root = JSONObject(remotiveBody)
            val jobs = root.optJSONArray("jobs")
            if (jobs != null) {
                for (i in 0 until jobs.length()) {
                    val job = jobs.optJSONObject(i) ?: continue
                    val salaryStr = job.optString("salary", "")
                    parseSalaryRangeFromText(salaryStr)?.let { range ->
                        sampledRanges.add(range)
                    }
                }
                if (jobs.length() > 0) {
                    activeSources.add("Remotive Compensation API")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remotive salary API query failed: ${e.message}")
        }

        // 4. Compute final location- and experience-calibrated SalaryEstimation
        val finalSalary = if (sampledRanges.isNotEmpty()) {
            // Adjust raw sampled market salaries by experience ratio vs Mid-level & geographic COL ratio
            val expFactor = experienceMultiplierFromYears(experienceYears, resolvedExperience)
            val avgSampleMin = sampledRanges.map { it.first }.average()
            val avgSampleMax = sampledRanges.map { it.second }.average()
            val rawSampleMid = (avgSampleMin + avgSampleMax) / 2.0

            val adjustedSampleMid = rawSampleMid * (expFactor / 1.04) * locationMultiplier
            val blendedMid = ((adjustedSampleMid * 0.45 + calibratedBaseline.medianSalary * 0.55) / 1000.0).roundToInt() * 1000
            val blendedMin = (((blendedMid * 0.80) / 1000.0).roundToInt() * 1000).coerceAtLeast(35_000)
            val blendedMax = (((blendedMid * 1.24) / 1000.0).roundToInt() * 1000).coerceAtLeast(blendedMid + 12_000)

            val demandText = when {
                liveMarketOpenings >= 100 -> "Very High Demand ($liveMarketOpenings+ regional roles)"
                liveMarketOpenings > 0 -> "High Demand ($liveMarketOpenings live roles)"
                sampledRanges.size >= 4 -> "High Demand (${sampledRanges.size} salary benchmarks)"
                else -> calibratedBaseline.demandLevel
            }

            val sourceSummary = if (activeSources.isNotEmpty()) {
                "Calculated via ${activeSources.joinToString(" + ")}"
            } else {
                "Calculated via Market Benchmark Engine"
            }

            calibratedBaseline.copy(
                minSalary = blendedMin,
                medianSalary = blendedMid,
                maxSalary = blendedMax,
                demandLevel = demandText,
                marketInsight = "$sourceSummary using experience '$resolvedExperience' (~$experienceYears yrs, API tier: $apiExperienceLevel) " +
                    "and location '$resolvedLocation' ($locationTierLabel) across ${sampledRanges.size} live salary disclosures."
            )
        } else if (activeSources.isNotEmpty()) {
            val demandText = if (liveMarketOpenings > 0) {
                "Active Market ($liveMarketOpenings live '$apiExperienceLevel' roles)"
            } else {
                calibratedBaseline.demandLevel
            }
            calibratedBaseline.copy(
                demandLevel = demandText,
                marketInsight = "Calculated via ${activeSources.joinToString(" + ")} using parsed experience '$resolvedExperience' " +
                    "(API tier: $apiExperienceLevel) and location '$resolvedLocation' ($locationTierLabel)."
            )
        } else {
            calibratedBaseline.copy(
                marketInsight = "Regional market benchmark calculated offline for '$resolvedRole' with experience '$resolvedExperience' " +
                    "in '$resolvedLocation' ($locationTierLabel)."
            )
        }

        return@withContext finalSalary
    }

    internal fun parseDirectSalaryEstimateJson(
        rawJson: String,
        location: String,
        experience: String
    ): SalaryEstimation? {
        return try {
            val obj = JSONObject(rawJson)
            val min = obj.optInt("minSalary", obj.optInt("min_salary", 0))
            val med = obj.optInt("medianSalary", obj.optInt("median_salary", obj.optInt("estimated_salary", 0)))
            val max = obj.optInt("maxSalary", obj.optInt("max_salary", 0))

            if (med <= 0 && min <= 0 && max <= 0) return null

            val resolvedMin = if (min > 0) min else ((med * 0.82).roundToInt() / 1000) * 1000
            val resolvedMax = if (max > 0) max else ((med * 1.22).roundToInt() / 1000) * 1000
            val resolvedMed = if (med > 0) med else (resolvedMin + resolvedMax) / 2

            val topSkills = mutableListOf<String>()
            obj.optJSONArray("topPayingSkills")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank()) topSkills.add(s)
                }
            }

            SalaryEstimation(
                currency = obj.optString("currency", "USD").ifBlank { "USD" },
                minSalary = resolvedMin,
                medianSalary = resolvedMed,
                maxSalary = resolvedMax,
                demandLevel = obj.optString("demandLevel", obj.optString("demand_level", "High Demand"))
                    .ifBlank { "High Demand" },
                topPayingSkills = topSkills,
                salaryBoostPotential = obj.optString("salaryBoostPotential", "+$15k-$30k with specialization")
                    .ifBlank { "+$15k-$30k with specialization" },
                marketInsight = obj.optString("marketInsight", "").ifBlank {
                    "External Salary API estimate for $experience in $location."
                }
            )
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseSalaryRangeFromText(rawSalary: String): Pair<Int, Int>? {
        val text = rawSalary.trim()
        if (text.isBlank()) return null

        // Ignore hourly rates under 500 unless converted; match annual figures like $140,000 or $140k
        val regex = Regex("""(?:USD|\$|EUR|€|GBP|£|CAD)?\s*(\d{2,3}(?:,\d{3})|\d{2,3}\s*[kK])""")
        val matches = regex.findAll(text).mapNotNull { match ->
            val token = match.groupValues[1].replace(",", "").trim().lowercase()
            val num = if (token.endsWith("k")) {
                token.dropLast(1).trim().toIntOrNull()?.times(1000)
            } else {
                token.toIntOrNull()
            }
            num?.takeIf { it in 28_000..650_000 }
        }.toList()

        if (matches.isEmpty()) return null
        return if (matches.size >= 2) {
            val low = minOf(matches[0], matches[1])
            val high = maxOf(matches[0], matches[1])
            low to high
        } else {
            val center = matches[0]
            (center * 0.90).roundToInt() to (center * 1.12).roundToInt()
        }
    }

    internal fun extractYearsFromExperience(
        parsedExperience: String,
        parsedResume: ParsedResumeData? = null
    ): Int {
        // Explicit numeric extraction from string like "Senior (6-8 Yrs)" or "7 years"
        val rangeMatch = Regex("""(\d+)\s*[-–]\s*(\d+)""").find(parsedExperience)
        if (rangeMatch != null) {
            val low = rangeMatch.groupValues[1].toIntOrNull() ?: 3
            val high = rangeMatch.groupValues[2].toIntOrNull() ?: 5
            return ((low + high) / 2.0).roundToInt()
        }
        val singleMatch = Regex("""(\d+)\s*\+?\s*(?:yrs?|years?)""", RegexOption.IGNORE_CASE).find(parsedExperience)
        if (singleMatch != null) {
            return singleMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 35) ?: 4
        }

        val resumeYrs = parsedResume?.yearsOfExperience.orEmpty()
        val resumeNum = Regex("""(\d+)""").find(resumeYrs)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (resumeNum != null) return resumeNum.coerceIn(0, 35)

        val lower = parsedExperience.lowercase()
        return when {
            lower.contains("executive") || lower.contains("director") || lower.contains("vp") -> 13
            lower.contains("lead") || lower.contains("principal") || lower.contains("staff") || lower.contains("9+") -> 10
            lower.contains("senior") || lower.contains("sr") -> 7
            lower.contains("entry") || lower.contains("junior") || lower.contains("intern") || lower.contains("grad") -> 1
            else -> 4
        }
    }

    internal fun mapExperienceToApiLevel(parsedExperience: String, experienceYears: Int): String {
        val lower = parsedExperience.lowercase()
        return when {
            lower.contains("executive") || lower.contains("director") || lower.contains("vp") || experienceYears >= 12 -> "Management"
            lower.contains("senior") || lower.contains("lead") || lower.contains("principal") || lower.contains("staff") || experienceYears >= 6 -> "Senior Level"
            lower.contains("entry") || lower.contains("junior") || lower.contains("intern") || experienceYears <= 2 -> "Entry Level"
            else -> "Mid Level"
        }
    }

    private fun experienceMultiplierFromYears(years: Int, label: String): Double {
        val lower = label.lowercase()
        return when {
            lower.contains("executive") || lower.contains("director") || lower.contains("vp") || years >= 12 -> 1.34
            lower.contains("lead") || lower.contains("principal") || lower.contains("staff") || years >= 9 -> 1.22
            lower.contains("senior") || years >= 6 -> 1.10
            lower.contains("entry") || lower.contains("junior") || years <= 2 -> 0.78
            else -> 1.0
        }
    }

    private fun inferExperienceFromResumeTitles(
        resumeJobTitles: List<String>,
        parsedResume: ParsedResumeData?
    ): String {
        val combined = (resumeJobTitles + parsedResume?.workExperience?.map { it.roleTitle }.orEmpty()).joinToString(" ").lowercase()
        return when {
            combined.contains("director") || combined.contains("vp") || combined.contains("head of") -> "Executive / Director"
            combined.contains("principal") || combined.contains("staff") || combined.contains("lead") -> "Lead / Principal (9+ Yrs)"
            combined.contains("senior") || combined.contains("sr.") -> "Senior (6-8 Yrs)"
            combined.contains("junior") || combined.contains("intern") || combined.contains("associate") -> "Entry Level (0-2 Yrs)"
            else -> "Mid Level (3-5 Yrs)"
        }
    }

    private fun normalizeLocationForQuery(location: String): String {
        val trimmed = location.trim()
        return when {
            trimmed.contains("remote", ignoreCase = true) -> "Flexible / Remote"
            trimmed.equals("NYC", ignoreCase = true) -> "New York, NY"
            trimmed.equals("SF", ignoreCase = true) -> "San Francisco, CA"
            else -> trimmed
        }
    }

    private fun inferMuseCategory(role: String): String {
        val lower = role.lowercase()
        return when {
            lower.contains("product") && !lower.contains("engineer") -> "Product Management"
            lower.contains("design") || lower.contains("ux") || lower.contains("ui") -> "Design and UX"
            lower.contains("data") || lower.contains("analytics") -> "Data and Analytics"
            lower.contains("marketing") || lower.contains("growth") -> "Marketing"
            lower.contains("sales") || lower.contains("account") -> "Sales"
            lower.contains("finance") || lower.contains("analyst") -> "Finance"
            lower.contains("hr") || lower.contains("recruiter") || lower.contains("people") -> "HR"
            else -> "Software Engineering"
        }
    }

    companion object {
        private const val BASE_URL = "https://www.themuse.com/"

        fun createDefaultApi(): ExternalSalaryApi {
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("Accept", "application/json")
                        .header("User-Agent", "ResumeAI-CareerAssistant-Android")
                        .build()
                    chain.proceed(req)
                }
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttp)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ExternalSalaryApi::class.java)
        }
    }
}

/**
 * Default singleton access point used by repositories.
 */
object SalaryEstimationApiService {
    private val defaultClient by lazy { SalaryEstimationApiClient() }

    suspend fun calculateSalaryEstimate(
        parsedExperience: String,
        location: String,
        role: String = "",
        skills: List<String> = emptyList(),
        resumeJobTitles: List<String> = emptyList(),
        parsedResume: ParsedResumeData? = null
    ): SalaryEstimation = defaultClient.calculateSalaryEstimate(
        parsedExperience = parsedExperience,
        location = location,
        role = role,
        skills = skills,
        resumeJobTitles = resumeJobTitles,
        parsedResume = parsedResume
    )
}
