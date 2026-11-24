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
 * using OkHttp without requiring paid credentials, then ranks and extracts skill matches
 * and skill gaps against the candidate's parsed resume skills.
 */
object JobSearchApiService {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    suspend fun searchExternalJobs(
        query: String,
        candidateSkills: List<String>
    ): Result<List<ExternalJobPosting>> = withContext(Dispatchers.IO) {
        val searchTerm = query.trim().ifBlank {
            candidateSkills.firstOrNull() ?: "Software Engineer"
        }

        // Attempt 1: Remotive Public Jobs API
        try {
            val encoded = URLEncoder.encode(searchTerm, "UTF-8")
            val remotiveUrl = "https://remotive.com/api/remote-jobs?search=$encoded&limit=18"
            val request = Request.Builder()
                .url(remotiveUrl)
                .header("Accept", "application/json")
                .header("User-Agent", "ResumeAI-CareerAssistant-Android")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    val jobs = parseRemotiveJson(bodyStr, candidateSkills, searchTerm)
                    if (jobs.isNotEmpty()) {
                        return@withContext Result.success(jobs.sortedByDescending { it.matchPercent })
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remotive API query failed ($searchTerm): ${e.message}")
        }

        // Attempt 2: Arbeitnow Public Job Board API
        try {
            val arbeitnowUrl = "https://www.arbeitnow.com/api/job-board-api"
            val request = Request.Builder()
                .url(arbeitnowUrl)
                .header("Accept", "application/json")
                .header("User-Agent", "ResumeAI-CareerAssistant-Android")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    val jobs = parseArbeitnowJson(bodyStr, candidateSkills, searchTerm)
                    if (jobs.isNotEmpty()) {
                        return@withContext Result.success(jobs.sortedByDescending { it.matchPercent })
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Arbeitnow API query failed ($searchTerm): ${e.message}")
        }

        return@withContext Result.failure(
            IllegalStateException("Could not reach external job APIs (Remotive / Arbeitnow). Check internet connectivity and tap Refresh.")
        )
    }

    private fun parseRemotiveJson(
        rawJson: String,
        candidateSkills: List<String>,
        searchTerm: String
    ): List<ExternalJobPosting> {
        val list = mutableListOf<ExternalJobPosting>()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("jobs") ?: return emptyList()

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

            val matchPct = if (combinedReqSkills.isNotEmpty()) {
                ((matched.size.toFloat() / combinedReqSkills.size) * 70f + 25f).toInt().coerceIn(45, 97)
            } else 75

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

    private fun parseArbeitnowJson(
        rawJson: String,
        candidateSkills: List<String>,
        searchTerm: String
    ): List<ExternalJobPosting> {
        val list = mutableListOf<ExternalJobPosting>()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("data") ?: return emptyList()

        val terms = (listOf(searchTerm) + candidateSkills.take(4))
            .flatMap { it.split(" ") }
            .map { it.lowercase().trim() }
            .filter { it.length >= 2 }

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

            // Filter by relevance to query/skills when pulling global board feed
            val haystack = "$title ${apiTags.joinToString(" ")} $plainDesc".lowercase()
            val relevanceHits = terms.count { haystack.contains(it) }
            if (relevanceHits == 0 && i > 15) continue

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
            val matchPct = ((matched.size.toFloat() / combinedReqSkills.size.coerceAtLeast(1)) * 65f + 28f)
                .toInt()
                .coerceIn(42, 95)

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
}
