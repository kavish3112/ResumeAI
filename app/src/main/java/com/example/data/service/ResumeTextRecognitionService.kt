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
 * layout-aware reading-order reconstruction, and [Closeable] resource cleanup.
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
     *
     * @param imageProxy Captured camera frame.
     * @param closeImageProxy Automatically closes [imageProxy] after processing completes.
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

        private val SECTION_KEYWORDS = listOf(
            "Summary" to listOf("summary", "objective", "profile", "about"),
            "Experience" to listOf("experience", "employment", "work history", "career"),
            "Skills" to listOf("skills", "competencies", "technologies", "tech stack", "tools"),
            "Education" to listOf("education", "university", "college", "degree", "b.s.", "m.s."),
            "Projects" to listOf("projects", "portfolio", "case studies"),
            "Certifications" to listOf("certifications", "licenses", "awards")
        )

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
