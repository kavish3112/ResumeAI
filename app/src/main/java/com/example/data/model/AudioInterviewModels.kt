package com.example.data.model

/**
 * Recorded audio clip captured from device microphone for Gemini multimodal evaluation.
 */
data class RecordedAudioClip(
    val filePath: String,
    val bytes: ByteArray,
    val mimeType: String = "audio/mp4",
    val durationSeconds: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RecordedAudioClip) return false
        return filePath == other.filePath &&
            mimeType == other.mimeType &&
            durationSeconds == other.durationSeconds &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = filePath.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + durationSeconds
        return result
    }
}

/**
 * Structured AI evaluation returned by Gemini after analyzing recorded candidate interview audio.
 */
data class AudioInterviewFeedback(
    val evaluatedQuestion: String = "",
    val transcriptSummary: String = "",
    val overallScore: Int = 0,
    val clarityAndPacingScore: Int = 0,
    val technicalDepthScore: Int = 0,
    val starStructureScore: Int = 0,
    val strengths: List<String> = emptyList(),
    val improvementTips: List<String> = emptyList(),
    val fillerWordsOrPacingNote: String = "",
    val modelSuggestedAnswer: String = "",
    val recordedDurationSec: Int = 0
)

/**
 * Sealed UI state for Gemini audio interview evaluation.
 */
sealed interface AudioEvaluationUiState {
    data object Idle : AudioEvaluationUiState
    data class Evaluating(
        val statusMessage: String = "Sending recorded audio to Gemini AI for evaluation..."
    ) : AudioEvaluationUiState
    data class Success(val feedback: AudioInterviewFeedback) : AudioEvaluationUiState
    data class Error(val message: String) : AudioEvaluationUiState
}
