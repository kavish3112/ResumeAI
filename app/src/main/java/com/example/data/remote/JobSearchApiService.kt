package com.example.data.remote

import android.util.Log
import com.example.data.model.ExternalJobPosting
import com.example.data.repository.RoleResumeAnalyzerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "JobSearchApiService"

/**
 * Queries real public external job APIs (Remotive API & Arbeitnow Job Board API)
 * using OkHttp without requiring paid credentials, then strictly filters and ranks postings
 * against BOTH the user's selected target job role and the candidate's parsed resume skills.
 */
object JobSearchApiService {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val NOISE_ROLE_WORDS = setOf(
        "senior", "sr", "junior", "jr", "mid", "level", "entry", "staff", "principal",
        "lead", "head", "chief", "vp", "director", "associate", "intern", "internship",
        "specialist", "of", "the", "and", "for", "with", "in", "at", "i", "ii", "iii", "iv"
    )

    private val GENERIC_TITLE_ONLY_WORDS = setOf(
        "engineer", "developer", "manager", "analyst", "designer", "scientist", "architect", "consultant"
    )

    internal fun extractRoleCoreTokens(query: String): List<String> {
        val rawTokens = query.lowercase()
            .replace(Regex("[^a-z0-9+.#]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }

        val meaningful = rawTokens.filterNot { it in NOISE_ROLE_WORDS }
        return if (meaningful.isNotEmpty()) meaningful.distinct() else rawTokens.distinct()
    }

    internal fun buildSimplifiedRoleQuery(query: String): String {
        val core = extractRoleCoreTokens(query)
        val domainSpecific = core.filterNot { it in GENERIC_TITLE_ONLY_WORDS }
        return when {
            domainSpecific.size >= 2 -> domainSpecific.take(2).joinToString(" ")
            domainSpecific.size == 1 && core.size >= 2 -> core.take(2).joinToString(" ")
            domainSpecific.isNotEmpty() -> domainSpecific.first()
            core.isNotEmpty() -> core.take(2).joinToString(" ")
            else -> query.trim()
        }
    }

    private fun expandRoleSynonyms(coreTokens: List<String>): List<String> {
        val expanded = LinkedHashSet<String>(coreTokens)
        coreTokens.forEach { token ->
            when (token) {
                "android" -> expanded.addAll(listOf("kotlin", "mobile", "jetpack"))
                "ios" -> expanded.addAll(listOf("swift", "mobile"))
                "ml", "ai" -> expanded.addAll(listOf("machine learning", "artificial intelligence", "llm", "deep learning", "nlp", "pytorch"))
                "frontend" -> expanded.addAll(listOf("react", "typescript", "javascript", "ui"))
                "backend" -> expanded.addAll(listOf("api", "microservices", "java", "python", "node", "go"))
                "fullstack", "full" -> expanded.addAll(listOf("full stack", "react", "node", "typescript"))
                "marketing", "growth" -> expanded.addAll(listOf("seo", "paid", "acquisition", "crm", "demand generation", "lifecycle"))
                "product" -> expanded.addAll(listOf("product management", "roadmap", "b2b", "saas"))
                "devops", "sre" -> expanded.addAll(listOf("kubernetes", "docker", "terraform", "ci/cd", "cloud", "aws"))
                "data" -> expanded.addAll(listOf("sql", "analytics", "tableau", "python", "bi", "spark"))
                "ux", "ui" -> expanded.addAll(listOf("figma", "product design", "ux", "ui"))
                "security" -> expanded.addAll(listOf("cybersecurity", "appsec", "infosec", "soc"))
            }
        }
        return expanded.toList()
    }

    private fun inferRemotiveCategory(coreTokens: List<String>): String? {
        val joined = coreTokens.joinToString(" ")
        return when {
            joined.contains("marketing") || joined.contains("growth") || joined.contains("seo") -> "marketing"
            joined.contains("product") -> "product"
            joined.contains("design") || joined.contains("ux") || joined.contains("ui") -> "design"
            joined.contains("data") || joined.contains("analyst") -> "data"
            joined.contains("devops") || joined.contains("sre") -> "devops"
            joined.contains("android") || joined.contains("software") || joined.contains("stack") ||
                joined.contains("developer") || joined.contains("engineer") || joined.contains("ml") ||
                joined.contains("ai") -> "software-dev"
            else -> null
        }
    }

    suspend fun searchExternalJobs(
        query: String,
        candidateSkills: List<String>
    ): Result<List<ExternalJobPosting>> = withContext(Dispatchers.IO) {
        val searchTerm = query.trim().ifBlank {
            candidateSkills.firstOrNull() ?: "Software Engineer"
        }
        val coreTokens = extractRoleCoreTokens(searchTerm)
        val simplifiedQuery = buildSimplifiedRoleQuery(searchTerm)

        var anySuccessfulNetworkResponse = false
        val collected = mutableListOf<ExternalJobPosting>()

        fun executeGet(url: String): String? {
            return try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "ResumeAI-CareerAssistant-Android")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        anySuccessfulNetworkResponse = true
                        response.body?.string()
                    } else {
                        Log.w(TAG, "HTTP ${response.code} for $url")
                        null
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "API query failed ($url): ${e.message}")
                null
            }
        }

        // Attempt 1: Exact Remotive search
        val remotiveUrl1 = "https://remotive.com/api/remote-jobs?search=${URLEncoder.encode(searchTerm, "UTF-8")}&limit=25"
        executeGet(remotiveUrl1)?.let { body ->
            collected += parseRemotiveJson(body, candidateSkills, searchTerm)
        }

        // Attempt 2: Simplified core role keywords on Remotive if full title had < 4 role-matched hits
        if (collected.size < 4 && !simplifiedQuery.equals(searchTerm, ignoreCase = true) && simplifiedQuery.isNotBlank()) {
            val remotiveUrl2 = "https://remotive.com/api/remote-jobs?search=${URLEncoder.encode(simplifiedQuery, "UTF-8")}&limit=25"
            executeGet(remotiveUrl2)?.let { body ->
                collected += parseRemotiveJson(body, candidateSkills, searchTerm)
            }
        }

        // Attempt 3: Remotive category feed filtered strictly against the user's chosen role tokens
        if (collected.size < 4) {
            val category = inferRemotiveCategory(coreTokens)
            if (category != null) {
                val catUrl = "https://remotive.com/api/remote-jobs?category=${URLEncoder.encode(category, "UTF-8")}&limit=50"
                executeGet(catUrl)?.let { body ->
                    collected += parseRemotiveJson(body, candidateSkills, searchTerm)
                }
            }
        }

        // Attempt 4: Arbeitnow Public Job Board API (strictly filtered by chosen role tokens)
        if (collected.size < 8) {
            executeGet("https://www.arbeitnow.com/api/job-board-api")?.let { body ->
                collected += parseArbeitnowJson(body, candidateSkills, searchTerm)
            }
        }

        val deduplicated = collected
            .distinctBy { "${it.title.lowercase().trim()}|${it.companyName.lowercase().trim()}" }
            .sortedByDescending { it.matchPercent }
            .take(18)

        return@withContext when {
            deduplicated.isNotEmpty() -> Result.success(deduplicated)
            anySuccessfulNetworkResponse -> Result.success(emptyList())
            else -> Result.failure(
                IllegalStateException("Could not reach external job APIs (Remotive / Arbeitnow). Check internet connectivity and tap Refresh.")
            )
        }
    }

    internal fun parseRemotiveJson(
        rawJson: String,
        candidateSkills: List<String>,
        searchTerm: String
    ): List<ExternalJobPosting> {
        val list = mutableListOf<ExternalJobPosting>()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("jobs") ?: return emptyList()

        val coreTokens = extractRoleCoreTokens(searchTerm)
        val domainTokens = coreTokens.filterNot { it in GENERIC_TITLE_ONLY_WORDS }.ifEmpty { coreTokens }
        val expandedTokens = expandRoleSynonyms(coreTokens)

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val title = obj.optString("title").ifBlank { continue }
            val company = obj.optString("company_name").ifBlank { "Hiring Company" }
            val location = obj.optString("candidate_required_location").ifBlank { "Remote" }
            val salary = obj.optString("salary").ifBlank { "Not disclosed" }
            val jobType = obj.optString("job_type", "full_time")
                .replace("_", " ")
                .replaceFirstChar { it.uppercase() }
            val url = obj.optString("url", "")
            val pubDate = obj.optString("publication_date", "").take(10)
            val htmlDesc = obj.optString("description", "")
            val plainDesc = htmlDesc.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()

            val apiTags = mutableListOf<String>()
            obj.optJSONArray("tags")?.let { tagArr ->
                for (t in 0 until tagArr.length()) {
                    val tag = tagArr.optString(t).trim()
                    if (tag.isNotBlank() && tag.length <= 28) apiTags.add(tag)
                }
            }

            val titleLower = title.lowercase()
            val tagsAndTitle = "$titleLower ${apiTags.joinToString(" ").lowercase()}"
            val fullHaystack = "$tagsAndTitle ${plainDesc.lowercase()}"

            // Role-specificity gate: ensure the posting actually fits the chosen job role
            val domainHitsInTitleOrTags = domainTokens.count { token -> containsWordOrPhrase(tagsAndTitle, token) }
            val coreHitsInTitle = coreTokens.count { token -> containsWordOrPhrase(titleLower, token) }
            val synonymHitsInHaystack = expandedTokens.count { token -> containsWordOrPhrase(fullHaystack, token) }

            if (domainTokens.isNotEmpty() &&
                domainHitsInTitleOrTags == 0 &&
                coreHitsInTitle == 0 &&
                synonymHitsInHaystack < 2
            ) {
                continue
            }

            // Combine API tags with skill keywords detected inside job title & description
            val detectedDescSkills = RoleResumeAnalyzerEngine.extractGeneralSkills("$title $plainDesc")
            val combinedReqSkills = (apiTags + detectedDescSkills)
                .map { it.trim() }
                .distinctBy { it.lowercase() }
                .take(8)
                .ifEmpty { listOf(searchTerm, "Problem Solving", "Team Collaboration") }

            val matched = combinedReqSkills.filter { req ->
                candidateSkills.any { cand ->
                    cand.equals(req, ignoreCase = true) ||
                        cand.contains(req, ignoreCase = true) ||
                        req.contains(cand, ignoreCase = true)
                }
            }
            val missing = combinedReqSkills.filter { req -> matched.none { it.equals(req, ignoreCase = true) } }

            val skillRatio = if (combinedReqSkills.isNotEmpty()) {
                matched.size.toFloat() / combinedReqSkills.size
            } else 0.5f
            val roleBonus = when {
                domainHitsInTitleOrTags >= 1 && coreHitsInTitle >= 2 -> 18
                domainHitsInTitleOrTags >= 1 || coreHitsInTitle >= 1 -> 12
                else -> 4
            }
            val matchPct = (skillRatio * 56f + roleBonus + 20f).toInt().coerceIn(42, 98)

            list.add(
                ExternalJobPosting(
                    id = obj.optString("id", "$company-$i"),
                    title = title,
                    companyName = company,
                    location = location,
                    salary = salary,
                    jobType = jobType,
                    requiredSkills = combinedReqSkills,
                    matchedSkills = matched,
                    missingSkills = missing,
                    matchPercent = matchPct,
                    descriptionSnippet = plainDesc.take(180) + if (plainDesc.length > 180) "..." else "",
                    url = url,
                    source = "Remotive API",
                    publishedAt = pubDate
                )
            )
        }
        return list
    }

    internal fun parseArbeitnowJson(
        rawJson: String,
        candidateSkills: List<String>,
        searchTerm: String
    ): List<ExternalJobPosting> {
        val list = mutableListOf<ExternalJobPosting>()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("data") ?: return emptyList()

        val coreTokens = extractRoleCoreTokens(searchTerm)
        val domainTokens = coreTokens.filterNot { it in GENERIC_TITLE_ONLY_WORDS }.ifEmpty { coreTokens }
        val expandedRoleTerms = expandRoleSynonyms(domainTokens)

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val title = obj.optString("title").ifBlank { continue }
            val company = obj.optString("company_name").ifBlank { "Company" }
            val location = obj.optString("location").ifBlank { "Europe / Remote" }
            val remote = obj.optBoolean("remote", false)
            val url = obj.optString("url", "")
            val htmlDesc = obj.optString("description", "")
            val plainDesc = htmlDesc.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()

            val apiTags = mutableListOf<String>()
            obj.optJSONArray("tags")?.let { tArr ->
                for (t in 0 until tArr.length()) {
                    val tag = tArr.optString(t).trim()
                    if (tag.isNotBlank()) apiTags.add(tag)
                }
            }

            // Strictly filter by chosen job role & domain terms — NEVER allow unrelated index <= 15 fallback
            val titleLower = title.lowercase()
            val tagsLower = apiTags.joinToString(" ").lowercase()
            val titleAndTags = "$titleLower $tagsLower"
            val haystack = "$titleAndTags ${plainDesc.lowercase()}"

            val titleRoleHits = domainTokens.count { containsWordOrPhrase(titleLower, it) }
            val tagOrTitleHits = domainTokens.count { containsWordOrPhrase(titleAndTags, it) }
            val expandedHits = expandedRoleTerms.count { containsWordOrPhrase(haystack, it) }

            val isRoleRelevant = when {
                domainTokens.isEmpty() -> true
                titleRoleHits >= 1 -> true
                tagOrTitleHits >= 1 -> true
                coreTokens.all { containsWordOrPhrase(haystack, it) } -> true
                expandedHits >= 2 && coreTokens.any { containsWordOrPhrase(titleAndTags, it) } -> true
                else -> false
            }
            if (!isRoleRelevant) continue

            val detectedDescSkills = RoleResumeAnalyzerEngine.extractGeneralSkills("$title $plainDesc")
            val combinedReqSkills = (apiTags + detectedDescSkills)
                .distinctBy { it.lowercase() }
                .take(8)
                .ifEmpty { listOf("Software Delivery", "Cross-Functional Work") }

            val matched = combinedReqSkills.filter { req ->
                candidateSkills.any { cand ->
                    cand.equals(req, true) || cand.contains(req, true) || req.contains(cand, true)
                }
            }
            val missing = combinedReqSkills.filter { req -> matched.none { it.equals(req, ignoreCase = true) } }
            val skillRatio = matched.size.toFloat() / combinedReqSkills.size.coerceAtLeast(1)
            val roleBonus = when {
                titleRoleHits >= 2 -> 18
                titleRoleHits == 1 -> 12
                else -> 6
            }
            val matchPct = (skillRatio * 55f + roleBonus + 20f)
                .toInt()
                .coerceIn(42, 97)

            list.add(
                ExternalJobPosting(
                    id = obj.optString("slug", "$company-$i"),
                    title = title,
                    companyName = company,
                    location = if (remote) "Remote ($location)" else location,
                    salary = "Competitive",
                    jobType = "Full-time",
                    requiredSkills = combinedReqSkills,
                    matchedSkills = matched,
                    missingSkills = missing,
                    matchPercent = matchPct,
                    descriptionSnippet = plainDesc.take(180) + if (plainDesc.length > 180) "..." else "",
                    url = url,
                    source = "Arbeitnow API",
                    publishedAt = "Recent"
                )
            )
            if (list.size >= 15) break
        }
        return list
    }

    private fun containsWordOrPhrase(haystackLower: String, termLower: String): Boolean {
        if (termLower.isBlank()) return false
        return if (termLower.length <= 3 && termLower.all { it.isLetterOrDigit() }) {
            Regex("\\b${Regex.escape(termLower)}\\b").containsMatchIn(haystackLower)
        } else {
            haystackLower.contains(termLower)
        }
    }
}
