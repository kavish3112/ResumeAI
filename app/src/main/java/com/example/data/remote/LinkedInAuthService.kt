package com.example.data.remote

import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.LinkedInAuthState
import com.example.data.model.LinkedInImportSelection
import com.example.data.model.LinkedInSyncedProfile
import com.example.data.model.WorkExperienceItem
import com.example.data.repository.RoleResumeAnalyzerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

private const val TAG = "LinkedInAuthService"

sealed interface LinkedInCallbackResult {
    data class Success(val code: String, val state: String) : LinkedInCallbackResult
    data class Error(val errorCode: String, val message: String) : LinkedInCallbackResult
    data object Ignored : LinkedInCallbackResult
}

interface LinkedInOAuthTokenRetrofitApi {
    @FormUrlEncoded
    @POST("oauth/v2/accessToken")
    suspend fun exchangeAuthorizationCode(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("code_verifier") codeVerifier: String? = null
    ): Response<ResponseBody>
}

interface LinkedInProfileRetrofitApi {
    @GET("v2/userinfo")
    suspend fun getUserInfo(
        @Header("Authorization") bearerAuthorization: String
    ): Response<ResponseBody>
}

/**
 * LinkedIn OAuth 2.0 + OpenID Connect authentication & profile ingestion service.
 *
 * Uses Authorization Code Flow with PKCE + CSRF state validation against LinkedIn's
 * official OAuth 2.0 endpoints, and also provides structured parsing for exported
 * LinkedIn profile JSON / text into [LinkedInSyncedProfile].
 */
object LinkedInAuthService {

    const val REDIRECT_URI = "resumeai://linkedin/callback"
    const val LEGACY_HTTPS_REDIRECT_HOST = "resumeai.app"
    const val AUTH_ENDPOINT = "https://www.linkedin.com/oauth/v2/authorization"
    const val TOKEN_BASE_URL = "https://www.linkedin.com/"
    const val API_BASE_URL = "https://api.linkedin.com/"
    const val OAUTH_SCOPES = "openid profile email"

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private val tokenApi: LinkedInOAuthTokenRetrofitApi by lazy {
        Retrofit.Builder()
            .baseUrl(TOKEN_BASE_URL)
            .client(okHttpClient)
            .build()
            .create(LinkedInOAuthTokenRetrofitApi::class.java)
    }

    private val profileApi: LinkedInProfileRetrofitApi by lazy {
        Retrofit.Builder()
            .baseUrl(API_BASE_URL)
            .client(okHttpClient)
            .build()
            .create(LinkedInProfileRetrofitApi::class.java)
    }

    fun isClientIdConfigured(clientId: String = BuildConfig.LINKEDIN_CLIENT_ID): Boolean {
        val trimmed = clientId.trim()
        return trimmed.isNotBlank() && !trimmed.startsWith("YOUR_", ignoreCase = true)
    }

    fun isOAuthFullyConfigured(
        clientId: String = BuildConfig.LINKEDIN_CLIENT_ID,
        clientSecret: String = BuildConfig.LINKEDIN_CLIENT_SECRET
    ): Boolean {
        val trimmedSecret = clientSecret.trim()
        return isClientIdConfigured(clientId) &&
            trimmedSecret.isNotBlank() &&
            !trimmedSecret.startsWith("YOUR_", ignoreCase = true)
    }

    fun generateCsrfState(): String {
        val bytes = ByteArray(24)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateCodeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun buildAuthorizationUrl(
        clientId: String = BuildConfig.LINKEDIN_CLIENT_ID,
        redirectUri: String = REDIRECT_URI,
        state: String,
        codeChallenge: String? = null,
        scopes: String = OAUTH_SCOPES
    ): String {
        val builder = Uri.parse(AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId.trim())
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", scopes)

        if (!codeChallenge.isNullOrBlank()) {
            builder.appendQueryParameter("code_challenge", codeChallenge)
            builder.appendQueryParameter("code_challenge_method", "S256")
        }
        return builder.build().toString()
    }

    fun isLinkedInCallbackUri(uri: Uri?): Boolean {
        if (uri == null) return false
        val isCustomScheme = uri.scheme.equals("resumeai", ignoreCase = true) &&
            uri.host.equals("linkedin", ignoreCase = true) &&
            (uri.path.orEmpty().startsWith("/callback"))
        val isHttpsAppLink = uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals(LEGACY_HTTPS_REDIRECT_HOST, ignoreCase = true) &&
            (uri.path.orEmpty().startsWith("/linkedin/callback"))
        return isCustomScheme || isHttpsAppLink
    }

    fun parseOAuthCallbackUri(
        uri: Uri?,
        expectedState: String? = null
    ): LinkedInCallbackResult {
        if (!isLinkedInCallbackUri(uri) || uri == null) {
            return LinkedInCallbackResult.Ignored
        }

        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            val desc = uri.getQueryParameter("error_description")
                ?: "LinkedIn authorization was cancelled or denied ($error)."
            return LinkedInCallbackResult.Error(error, desc)
        }

        val code = uri.getQueryParameter("code").orEmpty()
        val state = uri.getQueryParameter("state").orEmpty()

        if (code.isBlank()) {
            return LinkedInCallbackResult.Error(
                errorCode = "missing_code",
                message = "LinkedIn callback did not include an authorization code."
            )
        }

        if (!expectedState.isNullOrBlank() && state != expectedState) {
            return LinkedInCallbackResult.Error(
                errorCode = "state_mismatch",
                message = "Security state mismatch on LinkedIn callback. Please retry sign-in."
            )
        }

        return LinkedInCallbackResult.Success(code = code, state = state)
    }

    suspend fun completeOAuthExchange(
        code: String,
        codeVerifier: String? = null,
        clientId: String = BuildConfig.LINKEDIN_CLIENT_ID,
        clientSecret: String = BuildConfig.LINKEDIN_CLIENT_SECRET,
        redirectUri: String = REDIRECT_URI
    ): Result<Pair<LinkedInAuthState, LinkedInSyncedProfile>> = withContext(Dispatchers.IO) {
        if (!isOAuthFullyConfigured(clientId, clientSecret)) {
            return@withContext Result.failure(
                IllegalStateException(
                    "LinkedIn OAuth requires LINKEDIN_CLIENT_ID and LINKEDIN_CLIENT_SECRET in AI Studio Secrets."
                )
            )
        }

        try {
            val tokenResponse = tokenApi.exchangeAuthorizationCode(
                code = code,
                redirectUri = redirectUri,
                clientId = clientId.trim(),
                clientSecret = clientSecret.trim(),
                codeVerifier = codeVerifier?.takeIf { it.isNotBlank() }
            )

            val tokenBodyStr = tokenResponse.body()?.string()
                ?: tokenResponse.errorBody()?.string().orEmpty()

            if (!tokenResponse.isSuccessful) {
                val errJson = runCatching { JSONObject(tokenBodyStr) }.getOrNull()
                val errDesc = errJson?.optString("error_description")
                    ?.ifBlank { errJson.optString("error") }
                    ?: "HTTP ${tokenResponse.code()}"
                return@withContext Result.failure(
                    IllegalStateException("LinkedIn token exchange failed: $errDesc")
                )
            }

            val tokenJson = JSONObject(tokenBodyStr)
            val accessToken = tokenJson.optString("access_token")
            val expiresIn = tokenJson.optLong("expires_in", 5184000L)
            if (accessToken.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("LinkedIn token response did not contain an access_token.")
                )
            }

            val userInfoResp = profileApi.getUserInfo("Bearer $accessToken")
            val userInfoStr = userInfoResp.body()?.string()
                ?: userInfoResp.errorBody()?.string().orEmpty()

            if (!userInfoResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("Failed to fetch LinkedIn user profile (HTTP ${userInfoResp.code()}).")
                )
            }

            val userJson = JSONObject(userInfoStr)
            val fullName = userJson.optString("name").ifBlank {
                listOf(userJson.optString("given_name"), userJson.optString("family_name"))
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
            }.ifBlank { "LinkedIn Member" }

            val email = userJson.optString("email", "")
            val picture = userJson.optString("picture", "")
            val sub = userJson.optString("sub", "")
            val localeObj = userJson.optJSONObject("locale")
            val localeStr = if (localeObj != null) {
                listOf(localeObj.optString("language"), localeObj.optString("country"))
                    .filter { it.isNotBlank() }
                    .joinToString("-")
            } else {
                userJson.optString("locale", "")
            }

            val authState = LinkedInAuthState(
                isConnected = true,
                isAuthenticating = false,
                accessToken = accessToken,
                expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000L,
                memberSub = sub,
                fullName = fullName,
                email = email,
                pictureUrl = picture,
                locale = localeStr,
                statusMessage = "Authenticated via LinkedIn OAuth 2.0 ($fullName)"
            )

            val syncedProfile = LinkedInSyncedProfile(
                fullName = fullName,
                email = email,
                headline = "",
                targetRole = "",
                location = localeStr,
                summary = "",
                skills = emptyList(),
                workExperience = emptyList(),
                education = "",
                certifications = emptyList(),
                pictureUrl = picture,
                fetchedViaOAuthApi = true,
                rawSourceText = userInfoStr
            )

            Result.success(authState to syncedProfile)
        } catch (e: Exception) {
            Log.e(TAG, "LinkedIn OAuth exchange exception: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Parses a LinkedIn profile JSON export OR pasted/exported LinkedIn profile text
     * into a structured [LinkedInSyncedProfile], enriching it with any authenticated
     * OAuth 2.0 identity fields when present.
     */
    fun parseLinkedInProfileInput(
        rawInput: String,
        authState: LinkedInAuthState? = null
    ): LinkedInSyncedProfile {
        val trimmed = rawInput.trim()
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            parseLinkedInJson(trimmed, authState)?.let { return it }
        }
        return parseLinkedInPlainText(trimmed, authState)
    }

    private fun parseLinkedInJson(
        jsonStr: String,
        authState: LinkedInAuthState?
    ): LinkedInSyncedProfile? = runCatching {
        val root = JSONObject(jsonStr)
        val first = root.optString("firstName").ifBlank { root.optString("given_name") }
        val last = root.optString("lastName").ifBlank { root.optString("family_name") }
        val parsedName = root.optString("fullName")
            .ifBlank { root.optString("name") }
            .ifBlank { listOf(first, last).filter { it.isNotBlank() }.joinToString(" ") }
            .ifBlank { authState?.fullName.orEmpty() }
            .ifBlank { "LinkedIn Candidate" }

        val email = root.optString("email").ifBlank { authState?.email.orEmpty() }
        val headline = root.optString("headline").ifBlank { root.optString("targetRole") }
        val summary = root.optString("summary").ifBlank { root.optString("about") }
        val location = root.optString("location").ifBlank { root.optString("geoLocation") }
        val profileUrl = root.optString("profileUrl").ifBlank { root.optString("publicProfileUrl") }
        val pictureUrl = root.optString("picture").ifBlank { authState?.pictureUrl.orEmpty() }

        val skillsList = extractStringList(root.optJSONArray("skills")).toMutableList()
        if (skillsList.isEmpty()) {
            skillsList.addAll(RoleResumeAnalyzerEngine.extractGeneralSkills("$headline $summary"))
        }

        val expArray = root.optJSONArray("workExperience")
            ?: root.optJSONArray("positions")
            ?: root.optJSONArray("experience")
        val experiences = mutableListOf<WorkExperienceItem>()
        if (expArray != null) {
            for (i in 0 until expArray.length()) {
                val item = expArray.optJSONObject(i) ?: continue
                val company = item.optString("company").ifBlank { item.optString("companyName") }
                val title = item.optString("roleTitle")
                    .ifBlank { item.optString("title") }
                    .ifBlank { "Role" }
                val period = item.optString("period")
                    .ifBlank {
                        val s = item.optString("startDate")
                        val e = item.optString("endDate").ifBlank { "Present" }
                        if (s.isNotBlank()) "$s - $e" else ""
                    }
                val bullets = extractStringList(item.optJSONArray("bulletPoints")).ifEmpty {
                    val desc = item.optString("description")
                    desc.lines().map { it.trim().trimStart('-', '•', '*').trim() }.filter { it.length > 5 }
                }
                experiences.add(
                    WorkExperienceItem(
                        company = company.ifBlank { "Organization" },
                        roleTitle = title,
                        period = period,
                        bulletPoints = bullets
                    )
                )
            }
        }

        val education = when (val eduRaw = root.opt("education") ?: root.opt("educations")) {
            is String -> eduRaw
            is JSONArray -> buildString {
                for (i in 0 until eduRaw.length()) {
                    val obj = eduRaw.optJSONObject(i)
                    if (obj != null) {
                        val school = obj.optString("schoolName").ifBlank { obj.optString("school") }
                        val degree = obj.optString("degreeName").ifBlank { obj.optString("degree") }
                        val field = obj.optString("fieldOfStudy")
                        val entry = listOf(degree, field, school).filter { it.isNotBlank() }.joinToString(" • ")
                        if (entry.isNotBlank()) appendLine(entry)
                    } else {
                        val s = eduRaw.optString(i)
                        if (s.isNotBlank()) appendLine(s)
                    }
                }
            }.trim()
            else -> ""
        }

        val certifications = extractStringList(root.optJSONArray("certifications"))
        val resolvedRole = headline.split("|", "•", " at ").firstOrNull()?.trim().orEmpty()
            .ifBlank { experiences.firstOrNull()?.roleTitle.orEmpty() }
            .ifBlank { "Software Engineer" }

        LinkedInSyncedProfile(
            fullName = parsedName,
            email = email,
            headline = headline,
            targetRole = resolvedRole,
            location = location,
            summary = summary,
            skills = skillsList.distinct(),
            workExperience = experiences,
            education = education,
            certifications = certifications,
            profileUrl = profileUrl,
            pictureUrl = pictureUrl,
            fetchedViaOAuthApi = authState?.isConnected == true,
            rawSourceText = jsonStr
        )
    }.getOrNull()

    private fun extractStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
            val str = obj?.optString("name")?.ifBlank { obj.optString("title") } ?: arr.optString(i)
            if (str.isNotBlank() && str != "null") list.add(str.trim())
        }
        return list.distinct()
    }

    private fun parseLinkedInPlainText(
        rawText: String,
        authState: LinkedInAuthState?
    ): LinkedInSyncedProfile {
        val lines = rawText.lines().map { it.trim() }
        val nonBlankLines = lines.filter { it.isNotBlank() }

        val emailRegex = Regex("[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        val urlRegex = Regex("https?://(?:www\\.)?linkedin\\.com/in/[A-Za-z0-9_-]+/?")
        val extractedEmail = emailRegex.find(rawText)?.value
            ?: authState?.email.orEmpty()
        val extractedUrl = urlRegex.find(rawText)?.value.orEmpty()

        val headerSet = setOf(
            "ABOUT", "SUMMARY", "EXPERIENCE", "WORK EXPERIENCE",
            "EDUCATION", "SKILLS", "TOP SKILLS", "CERTIFICATIONS",
            "LICENSES & CERTIFICATIONS", "PROJECTS", "HEADLINE"
        )

        fun isSectionHeader(line: String): String? {
            val clean = line.trim().trimEnd(':').uppercase()
            return when {
                clean == "HEADLINE" -> "HEADLINE"
                clean == "ABOUT" || clean == "SUMMARY" || clean == "EXECUTIVE SUMMARY" -> "SUMMARY"
                clean == "EXPERIENCE" || clean == "WORK EXPERIENCE" || clean == "PROFESSIONAL EXPERIENCE" -> "EXPERIENCE"
                clean == "EDUCATION" -> "EDUCATION"
                clean == "SKILLS" || clean == "TOP SKILLS" || clean == "TECHNICAL SKILLS" || clean == "CORE COMPETENCIES" -> "SKILLS"
                clean == "CERTIFICATIONS" || clean == "LICENSES & CERTIFICATIONS" -> "CERTIFICATIONS"
                else -> null
            }
        }

        val sections = mutableMapOf<String, MutableList<String>>()
        var currentSection = "TOP"
        sections[currentSection] = mutableListOf()

        for (line in lines) {
            if (line.isBlank()) continue
            val inlineColon = line.indexOf(':')
            if (inlineColon in 4..28) {
                val prefixHeader = isSectionHeader(line.substring(0, inlineColon))
                if (prefixHeader != null) {
                    currentSection = prefixHeader
                    val remainder = line.substring(inlineColon + 1).trim()
                    val list = sections.getOrPut(currentSection) { mutableListOf() }
                    if (remainder.isNotBlank()) list.add(remainder)
                    continue
                }
            }
            val detectedHeader = isSectionHeader(line)
            if (detectedHeader != null) {
                currentSection = detectedHeader
                sections.getOrPut(currentSection) { mutableListOf() }
            } else {
                sections.getOrPut(currentSection) { mutableListOf() }.add(line)
            }
        }

        val topLines = sections["TOP"].orEmpty().filter { !headerSet.contains(it.uppercase()) }
        val guessedName = authState?.fullName?.takeIf { it.isNotBlank() }
            ?: topLines.firstOrNull { !it.contains("@") && !it.startsWith("http", ignoreCase = true) }
            ?: nonBlankLines.firstOrNull()
            ?: "LinkedIn Candidate"

        val headline = sections["HEADLINE"]?.joinToString(" ").orEmpty().ifBlank {
            topLines.drop(1).firstOrNull {
                !it.contains("@") && !it.startsWith("http", ignoreCase = true)
            }.orEmpty()
        }

        val summary = sections["SUMMARY"]?.joinToString("\n").orEmpty()
        val education = sections["EDUCATION"]?.joinToString("\n").orEmpty()
        val certifications = sections["CERTIFICATIONS"].orEmpty()
            .map { it.trimStart('-', '•', '*', '▸').trim() }
            .filter { it.isNotBlank() }

        val rawSkillTokens = sections["SKILLS"].orEmpty()
            .flatMap { it.split(",", "|", "•", "·") }
            .map { it.trimStart('-', '•', '*', '▸').trim() }
            .filter { it.length in 2..42 }
        val detectedSkills = RoleResumeAnalyzerEngine.extractGeneralSkills(rawText)
        val combinedSkills = (rawSkillTokens + detectedSkills).distinct().take(18)

        val expLines = sections["EXPERIENCE"].orEmpty()
        val experiences = mutableListOf<WorkExperienceItem>()
        var currentRole = ""
        var currentCompany = ""
        var currentPeriod = ""
        val currentBullets = mutableListOf<String>()

        fun flushExp() {
            if (currentRole.isNotBlank() || currentCompany.isNotBlank()) {
                experiences.add(
                    WorkExperienceItem(
                        company = currentCompany.ifBlank { "Organization" },
                        roleTitle = currentRole.ifBlank { "Team Member" },
                        period = currentPeriod,
                        bulletPoints = currentBullets.toList()
                    )
                )
            }
            currentRole = ""
            currentCompany = ""
            currentPeriod = ""
            currentBullets.clear()
        }

        val dateRangeRegex = Regex("(20\\d{2}|19\\d{2})\\s*[-–—to]+\\s*(Present|Current|20\\d{2})", RegexOption.IGNORE_CASE)
        for (line in expLines) {
            val isBullet = line.startsWith("-") || line.startsWith("•") || line.startsWith("*") || line.startsWith("▸")
            if (isBullet) {
                val cleanBullet = line.trimStart('-', '•', '*', '▸').trim()
                if (cleanBullet.isNotBlank()) {
                    if (currentRole.isBlank() && currentCompany.isBlank()) {
                        currentRole = "Experience Highlight"
                    }
                    currentBullets.add(cleanBullet)
                }
            } else if (line.contains("|") || line.contains(" at ", ignoreCase = true) || dateRangeRegex.containsMatchIn(line)) {
                flushExp()
                val periodMatch = dateRangeRegex.find(line)?.value.orEmpty()
                val strippedPeriod = if (periodMatch.isNotBlank()) {
                    line.replace(periodMatch, "").replace("()", "").trim().trimEnd('-', '|', ',')
                } else {
                    line
                }
                currentPeriod = periodMatch
                when {
                    strippedPeriod.contains("|") -> {
                        val parts = strippedPeriod.split("|", limit = 2)
                        currentRole = parts[0].trim()
                        currentCompany = parts.getOrNull(1)?.trim().orEmpty()
                    }
                    strippedPeriod.contains(" at ", ignoreCase = true) -> {
                        val idx = strippedPeriod.indexOf(" at ", ignoreCase = true)
                        currentRole = strippedPeriod.substring(0, idx).trim()
                        currentCompany = strippedPeriod.substring(idx + 4).trim()
                    }
                    else -> {
                        currentRole = strippedPeriod
                    }
                }
            } else {
                if (currentRole.isBlank()) {
                    currentRole = line
                } else if (currentCompany.isBlank() && currentBullets.isEmpty()) {
                    currentCompany = line
                } else {
                    currentBullets.add(line)
                }
            }
        }
        flushExp()

        val inferredTargetRole = headline.split("|", "•", " at ").firstOrNull()?.trim().orEmpty()
            .ifBlank { experiences.firstOrNull()?.roleTitle.orEmpty() }
            .ifBlank { "Software Engineer" }

        return LinkedInSyncedProfile(
            fullName = guessedName,
            email = extractedEmail,
            headline = headline,
            targetRole = inferredTargetRole,
            location = authState?.locale.orEmpty(),
            summary = summary,
            skills = combinedSkills,
            workExperience = experiences,
            education = education,
            certifications = certifications,
            profileUrl = extractedUrl,
            pictureUrl = authState?.pictureUrl.orEmpty(),
            fetchedViaOAuthApi = authState?.isConnected == true,
            rawSourceText = rawText
        )
    }

    /**
     * Converts the synced LinkedIn profile & user's selective section checkboxes into
     * clean, ATS-structured resume text ready for ResumeAI editing and analysis.
     */
    fun buildResumeTextFromSelection(
        profile: LinkedInSyncedProfile,
        selection: LinkedInImportSelection
    ): String = buildString {
        appendLine(profile.fullName.ifBlank { "LinkedIn Candidate" })
        val contactParts = listOf(profile.location, profile.email, profile.profileUrl)
            .filter { it.isNotBlank() }
        if (contactParts.isNotEmpty()) {
            appendLine(contactParts.joinToString(" | "))
        }
        if (profile.headline.isNotBlank()) {
            appendLine(profile.headline)
        }

        if (selection.includeSummary && profile.summary.isNotBlank()) {
            appendLine()
            appendLine("PROFESSIONAL SUMMARY")
            appendLine(profile.summary.trim())
        }

        if (selection.includeSkills && profile.skills.isNotEmpty()) {
            appendLine()
            appendLine("TECHNICAL SKILLS")
            appendLine(profile.skills.joinToString(", "))
        }

        if (selection.includeExperience && profile.workExperience.isNotEmpty()) {
            appendLine()
            appendLine("WORK EXPERIENCE")
            profile.workExperience.forEach { exp ->
                val periodSuffix = if (exp.period.isNotBlank()) " (${exp.period})" else ""
                appendLine("${exp.roleTitle} | ${exp.company}$periodSuffix")
                exp.bulletPoints.forEach { bullet ->
                    appendLine("- $bullet")
                }
                appendLine()
            }
        }

        if (selection.includeEducation && (profile.education.isNotBlank() || profile.certifications.isNotEmpty())) {
            appendLine()
            appendLine("EDUCATION & CERTIFICATIONS")
            if (profile.education.isNotBlank()) {
                appendLine(profile.education.trim())
            }
            profile.certifications.forEach { cert ->
                appendLine("- $cert")
            }
        }
    }.trim()
}
