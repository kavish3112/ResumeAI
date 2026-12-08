package com.example.data.model

/**
 * Recorded video clip captured via CameraX front-camera VideoCapture for Gemini multimodal evaluation.
 */
data class RecordedVideoClip(
    val filePath: String,
    val fileSizeBytes: Long,
    val mimeType: String = "video/mp4",
    val durationSeconds: Int
)

/**
 * Structured AI evaluation returned by Gemini after analyzing a candidate's recorded front-camera video response,
 * focusing specifically on communication style, verbal clarity, pacing, and presence.
 */
data class VideoInterviewFeedback(
    val evaluatedQuestion: String = "",
    val overallScore: Int = 0,
    val communicationStyleScore: Int = 0,
    val clarityScore: Int = 0,
    val pacingAndStructureScore: Int = 0,
    val confidenceAndPresenceScore: Int = 0,
    val transcriptSummary: String = "",
    val communicationStyleFeedback: String = "",
    val clarityFeedback: String = "",
    val strengths: List<String> = emptyList(),
    val improvementTips: List<String> = emptyList(),
    val modelSuggestedAnswer: String = "",
    val recordedDurationSec: Int = 0
)

/**
 * Sealed UI state for Gemini video mock interview evaluation.
 */
sealed interface VideoEvaluationUiState {
    data object Idle : VideoEvaluationUiState
    data class Evaluating(
        val statusMessage: String = "Analyzing front-camera video for communication style & clarity..."
    ) : VideoEvaluationUiState
    data class Success(val feedback: VideoInterviewFeedback) : VideoEvaluationUiState
    data class Error(val message: String) : VideoEvaluationUiState
}
