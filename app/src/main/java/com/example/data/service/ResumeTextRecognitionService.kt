package com.example.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.example.data.model.ParsedResumeData
import com.example.data.model.WorkExperienceItem
import com.example.data.repository.ResumeQualityEngine
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

private const val TAG = "ResumeTextRecService"

/**
 * Structured output returned by [ResumeTextRecognitionService] after running on-device
 * ML Kit Text Recognition on a camera-captured or gallery-selected resume image.
 */
data class ResumeOcrExtractionResult(
    val extractedText: String,
    val rawText: String,
    val blockCount: Int,
    val lineCount: Int,
    val detectedSections: List<String> = emptyList(),
    val detectedEmail: String = "",
    val detectedPhone: String = "",
    val processingTimeMs: Long = 0L
) {
    val hasReadableText: Boolean
        get() = extractedText.isNotBlank()

    val isResumeLikely: Boolean
        get() = detectedSections.size >= 2 ||
            (extractedText.length >= 80 && lineCount >= 4)
}

/**
 * Spatial representation of a recognized OCR line used for layout-aware sorting
 * and column/row normalization on physical resume scans.
 */
data class RecognizedTextLine(
    val text: String,
    val top: Int,
    val left: Int,
    val bottom: Int,
    val right: Int
)

/**
 * On-device ML Kit service class for extracting structured text from camera-captured
 * resume images ([ImageProxy]), [Bitmap] frames, or document [Uri]s.
 *
 * Designed with lazy recognizer initialization, automatic camera-frame rotation handling,
 * layout-aware reading-order reconstruction, structured resume field parsing, and [Closeable] cleanup.
 */
class ResumeTextRecognitionService(
    private val recognizerFactory: () -> TextRecognizer = {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
) : Closeable {

    private val lock = Any()

    @Volatile
    private var recognizer: TextRecognizer? = null

    @Volatile
    private var isClosed: Boolean = false

    private fun getOrCreateRecognizer(): TextRecognizer {
        recognizer?.let { return it }
        synchronized(lock) {
            check(!isClosed) { "ResumeTextRecognitionService has already been closed." }
            return recognizer ?: recognizerFactory().also { recognizer = it }
        }
    }

    /**
     * Extracts text from a CameraX [ImageProxy] captured during live scanning.
     * Supports YUV_420_888 / NV21 camera buffers directly via [InputImage.fromMediaImage]
     * as well as JPEG/RGBA frames via [Bitmap] fallback, applying the frame's rotation degrees.
     */
    @OptIn(ExperimentalGetImage::class)
    suspend fun extractTextFromCameraImage(
        imageProxy: ImageProxy,
        closeImageProxy: Boolean = true
    ): Result<ResumeOcrExtractionResult> {
        val startMs = SystemClock.elapsedRealtime()
        return try {
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val mediaImage = imageProxy.image
            val inputImage: InputImage = if (
                mediaImage != null &&
                (imageProxy.format == ImageFormat.YUV_420_888 || imageProxy.format == ImageFormat.NV21)
            ) {
                InputImage.fromMediaImage(mediaImage, rotationDegrees)
            } else {
                val bitmap = decodeImageProxyToBitmap(imageProxy)
                    ?: return Result.failure(IllegalStateException("Unable to decode captured camera frame to Bitmap."))
                InputImage.fromBitmap(bitmap, rotationDegrees)
            }

            val visionText = awaitTextRecognition(inputImage)
            val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            Result.success(buildExtractionResult(visionText, elapsedMs))
        } catch (t: Throwable) {
            Log.w(TAG, "Camera OCR extraction failed: ${t.message}", t)
            Result.failure(t)
        } finally {
            if (closeImageProxy) {
                runCatching { imageProxy.close() }
            }
        }
    }

    /**
     * Extracts resume text from an in-memory [Bitmap] with explicit orientation metadata.
     */
    suspend fun extractTextFromBitmap(
        bitmap: Bitmap,
        rotationDegrees: Int = 0
    ): Result<ResumeOcrExtractionResult> = withContext(Dispatchers.Default) {
        val startMs = SystemClock.elapsedRealtime()
        try {
            val normalizedRotation = normalizeRotationDegrees(rotationDegrees)
            val inputImage = InputImage.fromBitmap(bitmap, normalizedRotation)
            val visionText = awaitTextRecognition(inputImage)
            val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            Result.success(buildExtractionResult(visionText, elapsedMs))
        } catch (t: Throwable) {
            Log.w(TAG, "Bitmap OCR extraction failed: ${t.message}", t)
            Result.failure(t)
        }
    }

    /**
     * Extracts resume text from compressed JPEG/PNG bytes captured by a camera intent or file.
     */
    suspend fun extractTextFromEncodedBytes(
        imageBytes: ByteArray,
        rotationDegrees: Int = 0
    ): Result<ResumeOcrExtractionResult> = withContext(Dispatchers.Default) {
        val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            ?: return@withContext Result.failure(IllegalArgumentException("Unable to decode image byte array."))
        extractTextFromBitmap(bitmap, rotationDegrees)
    }

    /**
     * Extracts resume text from a Photo Picker or FileProvider [Uri] without storage permissions.
     */
    suspend fun extractTextFromUri(
        context: Context,
        uri: Uri
    ): Result<ResumeOcrExtractionResult> = withContext(Dispatchers.IO) {
        val startMs = SystemClock.elapsedRealtime()
        try {
            val inputImage = InputImage.fromFilePath(context, uri)
            val visionText = awaitTextRecognition(inputImage)
            val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            Result.success(buildExtractionResult(visionText, elapsedMs))
        } catch (t: Throwable) {
            Log.w(TAG, "URI OCR extraction failed: ${t.message}", t)
            Result.failure(t)
        }
    }

    /**
     * Runs ML Kit [TextRecognizer.process] using coroutine cancellation support.
     */
    suspend fun awaitTextRecognition(inputImage: InputImage): Text {
        val client = getOrCreateRecognizer()
        return suspendCancellableCoroutine { cont ->
            client.process(inputImage)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { exc ->
                    if (cont.isActive) cont.resumeWithException(exc)
                }
        }
    }

    /**
     * Converts ML Kit [Text] into a [ResumeOcrExtractionResult] with reading-order layout reconstruction
     * and detected resume section metadata.
     */
    fun buildExtractionResult(
        visionText: Text,
        processingTimeMs: Long = 0L
    ): ResumeOcrExtractionResult {
        val recognizedLines = mutableListOf<RecognizedTextLine>()
        visionText.textBlocks.forEach { block ->
            block.lines.forEach { line ->
                val clean = line.text.trim()
                if (clean.isNotEmpty()) {
                    val box: Rect? = line.boundingBox ?: block.boundingBox
                    recognizedLines.add(
                        RecognizedTextLine(
                            text = clean,
                            top = box?.top ?: 0,
                            left = box?.left ?: 0,
                            bottom = box?.bottom ?: 0,
                            right = box?.right ?: 0
                        )
                    )
                }
            }
        }

        return buildExtractionResultFromLines(
            recognizedLines = recognizedLines,
            rawText = visionText.text,
            blockCount = visionText.textBlocks.size,
            processingTimeMs = processingTimeMs
        )
    }

    /**
     * Converts structured [RecognizedTextLine] coordinates into a normalized [ResumeOcrExtractionResult]
     * with reading-order reconstruction and resume section/contact detection.
     */
    fun buildExtractionResultFromLines(
        recognizedLines: List<RecognizedTextLine>,
        rawText: String = recognizedLines.joinToString("\n") { it.text },
        blockCount: Int = recognizedLines.size,
        processingTimeMs: Long = 0L
    ): ResumeOcrExtractionResult {
        val formatted = if (recognizedLines.isNotEmpty()) {
            reconstructReadingOrder(recognizedLines)
        } else {
            normalizeRawText(rawText)
        }

        return ResumeOcrExtractionResult(
            extractedText = formatted,
            rawText = rawText.trim(),
            blockCount = blockCount,
            lineCount = recognizedLines.size.takeIf { it > 0 } ?: formatted.lines().count { it.isNotBlank() },
            detectedSections = detectResumeSections(formatted),
            detectedEmail = extractEmail(formatted),
            detectedPhone = extractPhone(formatted),
            processingTimeMs = processingTimeMs
        )
    }

    private fun decodeImageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
        runCatching {
            return imageProxy.toBitmap()
        }
        val buffer: ByteBuffer = imageProxy.planes.firstOrNull()?.buffer ?: return null
        buffer.rewind()
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    override fun close() {
        synchronized(lock) {
            isClosed = true
            runCatching { recognizer?.close() }
            recognizer = null
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val PHONE_REGEX = Regex("(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(\\d{3}\\)|\\d{3})[\\s.-]?\\d{3}[\\s.-]?\\d{4}")
        private val PROFILE_LINK_REGEX = Regex("(?:https?://)?(?:www\\.)?(?:linkedin\\.com/in/[A-Za-z0-9_-]+|github\\.com/[A-Za-z0-9_-]+)")
        private val YEARS_EXP_REGEX = Regex("\\b(\\d{1,2}\\+?)\\s*(?:years?|yrs?)\\b", RegexOption.IGNORE_CASE)
        private val PERIOD_REGEX = Regex("(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)?\\s*\\d{4}\\s*[-–—to]+\\s*(?:Present|Current|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)?\\s*\\d{4})", RegexOption.IGNORE_CASE)

        private val SECTION_KEYWORDS = listOf(
            "Summary" to listOf("summary", "objective", "profile", "about"),
            "Experience" to listOf("experience", "employment", "work history", "career"),
            "Skills" to listOf("skills", "competencies", "technologies", "tech stack", "tools"),
            "Education" to listOf("education", "university", "college", "degree", "b.s.", "m.s."),
            "Projects" to listOf("projects", "portfolio", "case studies"),
            "Certifications" to listOf("certifications", "licenses", "awards")
        )

        /**
         * Parses OCR-extracted resume text into strongly typed structured fields ([ParsedResumeData])
         * ready for immediate editing and Room persistence.
         */
        fun parseTextToStructuredResume(
            extractedText: String,
            detectedEmail: String = "",
            detectedPhone: String = ""
        ): ParsedResumeData {
            val lines = extractedText.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) return ParsedResumeData(rawText = extractedText)

            val email = detectedEmail.ifBlank { extractEmail(extractedText) }
            val phone = detectedPhone.ifBlank { extractPhone(extractedText) }
            val profileLink = PROFILE_LINK_REGEX.find(extractedText)?.value.orEmpty()
            val yearsExp = YEARS_EXP_REGEX.find(extractedText)?.let { "${it.groupValues[1]} Years" }.orEmpty()

            // Partition lines into named sections
            val sections = linkedMapOf<String, MutableList<String>>()
            var currentSection = "HEADER"
            sections[currentSection] = mutableListOf()

            for (line in lines) {
                val heading = classifySectionHeading(line)
                if (heading != null) {
                    currentSection = heading
                    sections.getOrPut(currentSection) { mutableListOf() }
                    val inlineContent = line.substringAfter(":", "").trim()
                    if (inlineContent.isNotBlank() && !inlineContent.equals(line, ignoreCase = true)) {
                        sections[currentSection]?.add(inlineContent)
                    }
                } else {
                    sections.getOrPut(currentSection) { mutableListOf() }.add(line)
                }
            }

            val headerLines = sections["HEADER"].orEmpty()
            val candidateName = headerLines
                .firstOrNull { line ->
                    val cleaned = line.split("|", "•", "   ").firstOrNull()?.trim().orEmpty()
                    cleaned.length in 3..45 &&
                        !cleaned.contains("@") &&
                        !cleaned.contains("http", ignoreCase = true) &&
                        !PHONE_REGEX.containsMatchIn(cleaned) &&
                        classifySectionHeading(cleaned) == null
                }
                ?.split("|", "•", "   ")
                ?.firstOrNull()
                ?.trim()
                ?: RoleResumeAnalyzerEngine.extractCandidateName(lines)

            val detectedTitles = RoleResumeAnalyzerEngine.extractResumeJobTitles(extractedText)
            val headerRoleLine = headerLines.drop(1).firstOrNull { line ->
                !line.contains("@") &&
                    !PHONE_REGEX.containsMatchIn(line) &&
                    !line.contains("linkedin.com", ignoreCase = true) &&
                    !line.contains("github.com", ignoreCase = true) &&
                    line.length in 4..65
            }?.split("|", "•")?.firstOrNull()?.trim().orEmpty()

            val targetRole = detectedTitles.firstOrNull()
                ?: headerRoleLine.ifBlank { inferTargetRoleFromText(extractedText) }

            val summaryLines = sections["Summary"].orEmpty()
            val summary = if (summaryLines.isNotEmpty()) {
                summaryLines.joinToString(" ").replace(Regex("\\s+"), " ").trim()
            } else {
                ""
            }

            // Skills extraction: combine explicit Skills section tokens + vocabulary match
            val rawSkillSection = sections["Skills"].orEmpty()
            val explicitSkills = rawSkillSection
                .flatMap { line ->
                    val content = if (line.contains(":") && line.substringBefore(":").length <= 28) {
                        line.substringAfter(":")
                    } else {
                        line
                    }
                    content.removePrefix("- ").removePrefix("• ")
                        .split(",", "|", "•", ";")
                }
                .map { it.trim() }
                .filter { it.length in 2..42 && !it.endsWith(":") }

            val vocabSkills = RoleResumeAnalyzerEngine.extractGeneralSkills(extractedText)
            val allTechSkills = (explicitSkills + vocabSkills)
                .distinctBy { it.lowercase() }
                .take(18)

            // Work Experience parsing
            val expLines = sections["Experience"].orEmpty()
            val parsedExperiences = parseWorkExperienceLines(expLines, fallbackRole = targetRole)

            // Education parsing
            val eduLines = sections["Education"].orEmpty()
            val education = eduLines
                .joinToString(" • ") { it.removePrefix("- ").removePrefix("• ").trim() }
                .trim()

            // Certifications parsing
            val certLines = sections["Certifications"].orEmpty()
                .flatMap { it.removePrefix("- ").split(",", "|", "•") }
                .map { it.trim() }
                .filter { it.length >= 3 }
                .distinct()

            val projects = ResumeQualityEngine.extractProjectExperiences(extractedText)

            return ParsedResumeData(
                id = UUID.randomUUID().toString(),
                candidateName = candidateName,
                email = email,
                phone = phone,
                linkedinOrGithub = profileLink,
                targetRole = targetRole,
                summary = summary,
                technicalSkills = allTechSkills,
                softSkills = emptyList(),
                workExperience = parsedExperiences,
                projects = projects,
                education = education,
                certifications = certLines,
                yearsOfExperience = yearsExp.ifBlank {
                    if (parsedExperiences.size >= 2) "${parsedExperiences.size * 2}+ Years" else ""
                },
                rawText = extractedText,
                timestamp = System.currentTimeMillis()
            )
        }

        private fun classifySectionHeading(line: String): String? {
            val clean = line.trim().trimEnd(':').lowercase()
            if (clean.length > 44 && !line.contains(":")) return null
            val prefix = line.substringBefore(":").trim().lowercase()
            return when {
                prefix in listOf("summary", "professional summary", "executive summary", "objective", "profile", "about me") -> "Summary"
                prefix in listOf("experience", "work experience", "professional experience", "employment", "employment history", "work history", "career history") -> "Experience"
                prefix in listOf("skills", "technical skills", "core competencies", "competencies", "key skills", "technologies", "tech stack", "tools") -> "Skills"
                prefix in listOf("education", "academic background", "education & certifications", "academics") -> "Education"
                prefix in listOf("projects", "key projects", "selected projects", "portfolio") -> "Projects"
                prefix in listOf("certifications", "licenses", "licenses & certifications", "awards") -> "Certifications"
                clean == "summary" || clean == "professional summary" || clean == "executive summary" -> "Summary"
                clean == "experience" || clean == "work experience" || clean == "professional experience" -> "Experience"
                clean == "skills" || clean == "technical skills" || clean == "core competencies" -> "Skills"
                clean == "education" -> "Education"
                clean == "projects" -> "Projects"
                clean == "certifications" -> "Certifications"
                else -> null
            }
        }

        private fun parseWorkExperienceLines(
            lines: List<String>,
            fallbackRole: String
        ): List<WorkExperienceItem> {
            if (lines.isEmpty()) return emptyList()
            val items = mutableListOf<WorkExperienceItem>()
            var currentRole = ""
            var currentCompany = ""
            var currentPeriod = ""
            var currentLocation = ""
            val currentBullets = mutableListOf<String>()

            fun flushCurrent() {
                if (currentRole.isNotBlank() || currentCompany.isNotBlank() || currentBullets.isNotEmpty()) {
                    items.add(
                        WorkExperienceItem(
                            roleTitle = currentRole.ifBlank { fallbackRole.ifBlank { "Role" } },
                            company = currentCompany.ifBlank { "Organization" },
                            period = currentPeriod,
                            location = currentLocation,
                            bulletPoints = currentBullets.toList()
                        )
                    )
                }
                currentRole = ""
                currentCompany = ""
                currentPeriod = ""
                currentLocation = ""
                currentBullets.clear()
            }

            for (rawLine in lines) {
                val trimmed = rawLine.trim()
                val isBullet = trimmed.startsWith("- ") || trimmed.startsWith("• ") || trimmed.startsWith("* ")
                if (isBullet) {
                    val bullet = trimmed.drop(2).trim()
                    if (bullet.isNotBlank()) currentBullets.add(bullet)
                    continue
                }

                val hasPipeOrAt = trimmed.contains("|") || trimmed.contains(" at ", ignoreCase = true) || trimmed.contains(" — ") || trimmed.contains(" - ")
                val periodMatch = PERIOD_REGEX.find(trimmed)

                if (hasPipeOrAt || periodMatch != null) {
                    if (currentRole.isNotBlank() || currentCompany.isNotBlank() || currentBullets.isNotEmpty()) {
                        flushCurrent()
                    }
                    val periodText = periodMatch?.value?.trim().orEmpty()
                    val withoutPeriod = if (periodMatch != null) {
                        trimmed.replace(periodMatch.value, "").replace("()", "").trim().trimEnd(',', '|', '-', ' ')
                    } else {
                        trimmed
                    }
                    currentPeriod = periodText

                    when {
                        withoutPeriod.contains("|") -> {
                            val parts = withoutPeriod.split("|").map { it.trim() }.filter { it.isNotBlank() }
                            currentRole = parts.getOrNull(0).orEmpty()
                            currentCompany = parts.getOrNull(1).orEmpty()
                            currentLocation = parts.getOrNull(2).orEmpty()
                        }
                        withoutPeriod.contains(" at ", ignoreCase = true) -> {
                            val idx = withoutPeriod.indexOf(" at ", ignoreCase = true)
                            currentRole = withoutPeriod.substring(0, idx).trim()
                            currentCompany = withoutPeriod.substring(idx + 4).trim()
                        }
                        withoutPeriod.contains(" - ") || withoutPeriod.contains(" — ") -> {
                            val parts = withoutPeriod.split(" - ", " — ").map { it.trim() }.filter { it.isNotBlank() }
                            currentRole = parts.getOrNull(0).orEmpty()
                            currentCompany = parts.getOrNull(1).orEmpty()
                        }
                        else -> {
                            currentRole = withoutPeriod
                        }
                    }
                } else if (currentRole.isBlank()) {
                    currentRole = trimmed
                } else {
                    currentBullets.add(trimmed)
                }
            }
            flushCurrent()
            return items
        }

        private fun inferTargetRoleFromText(text: String): String {
            return when {
                text.contains("Android", ignoreCase = true) -> "Android Engineer"
                text.contains("Full Stack", ignoreCase = true) -> "Full Stack Engineer"
                text.contains("Machine Learning", ignoreCase = true) || text.contains("PyTorch", ignoreCase = true) -> "AI / ML Engineer"
                text.contains("Product Manager", ignoreCase = true) -> "Product Manager"
                text.contains("Data Analyst", ignoreCase = true) || text.contains("Tableau", ignoreCase = true) -> "Data Analyst"
                text.contains("DevOps", ignoreCase = true) || text.contains("Kubernetes", ignoreCase = true) -> "DevOps / SRE"
                else -> "Software Engineer"
            }
        }

        /**
         * Normalizes rotation degrees to valid ML Kit multiples of 90 (0, 90, 180, 270).
         */
        fun normalizeRotationDegrees(rotationDegrees: Int): Int {
            val mod = ((rotationDegrees % 360) + 360) % 360
            return when {
                mod < 45 || mod >= 315 -> 0
                mod < 135 -> 90
                mod < 225 -> 180
                else -> 270
            }
        }

        /**
         * Reconstructs logical top-to-bottom, left-to-right reading order from OCR bounding boxes,
         * merging fragments that sit on the same horizontal row within half a line height.
         */
        fun reconstructReadingOrder(lines: List<RecognizedTextLine>): String {
            if (lines.isEmpty()) return ""
            val hasCoordinates = lines.any { it.top != 0 || it.left != 0 || it.bottom != 0 || it.right != 0 }
            if (!hasCoordinates) {
                return lines.joinToString("\n") { normalizeBulletPrefix(it.text) }.trim()
            }

            val avgHeight = lines
                .mapNotNull { line -> (line.bottom - line.top).takeIf { it > 0 } }
                .takeIf { it.isNotEmpty() }
                ?.average()
                ?: 24.0
            val sameRowTolerance = (avgHeight * 0.55).toInt().coerceAtLeast(8)

            val sortedByTop = lines.sortedWith(compareBy<RecognizedTextLine> { it.top }.thenBy { it.left })
            val rowGroups = mutableListOf<MutableList<RecognizedTextLine>>()

            sortedByTop.forEach { item ->
                val lastGroup = rowGroups.lastOrNull()
                if (lastGroup == null) {
                    rowGroups.add(mutableListOf(item))
                } else {
                    val anchorTop = lastGroup.first().top
                    if (abs(item.top - anchorTop) <= sameRowTolerance) {
                        lastGroup.add(item)
                    } else {
                        rowGroups.add(mutableListOf(item))
                    }
                }
            }

            return rowGroups.joinToString("\n") { row ->
                row.sortedBy { it.left }
                    .joinToString("   ") { normalizeBulletPrefix(it.text) }
                    .trim()
            }.trim()
        }

        fun normalizeRawText(raw: String): String {
            return raw.lines()
                .map { normalizeBulletPrefix(it.trim()) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .trim()
        }

        fun detectResumeSections(text: String): List<String> {
            val lower = text.lowercase()
            return SECTION_KEYWORDS.mapNotNull { (label, triggers) ->
                if (triggers.any { trigger -> lower.contains(trigger) }) label else null
            }
        }

        fun extractEmail(text: String): String = EMAIL_REGEX.find(text)?.value.orEmpty()

        fun extractPhone(text: String): String = PHONE_REGEX.find(text)?.value.orEmpty()

        private fun normalizeBulletPrefix(line: String): String {
            val trimmed = line.trim()
            return when {
                trimmed.startsWith("• ") || trimmed.startsWith("* ") -> "- " + trimmed.drop(2).trimStart()
                trimmed.startsWith("•") && trimmed.length > 1 -> "- " + trimmed.drop(1).trimStart()
                else -> trimmed
            }
        }
    }
}
