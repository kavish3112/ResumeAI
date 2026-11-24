package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.ImageProxy
import com.example.data.service.ResumeOcrExtractionResult
import com.example.data.service.ResumeTextRecognitionService

/**
 * Convenience entry point delegating to [ResumeTextRecognitionService] for
 * on-device ML Kit Text Recognition on physical or digital resume images.
 */
object ResumeOcrHelper {

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): String {
        return ResumeTextRecognitionService().use { service ->
            service.extractTextFromUri(context, uri).getOrThrow().extractedText
        }
    }

    suspend fun recognizeTextFromBitmap(bitmap: Bitmap, rotationDegrees: Int = 0): String {
        return ResumeTextRecognitionService().use { service ->
            service.extractTextFromBitmap(bitmap, rotationDegrees).getOrThrow().extractedText
        }
    }

    suspend fun recognizeFromCameraImage(imageProxy: ImageProxy): ResumeOcrExtractionResult {
        return ResumeTextRecognitionService().use { service ->
            service.extractTextFromCameraImage(imageProxy).getOrThrow()
        }
    }
}
