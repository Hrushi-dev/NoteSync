package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LectureAiService
import com.example.capture.WhiteboardImageUtils
import com.example.data.LectraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "CaptureVM"

data class CaptureUiState(
    val titleHint: String = "",
    val subjectId: String = "",
    val subjectName: String = "General",
    val tagsText: String = "",
    val rawTranscript: String = "",
    val partialTranscript: String = "",
    val whiteboardUris: List<Uri> = emptyList(),
    val durationSeconds: Long = 0L,
    val isProcessing: Boolean = false,
    val processingStage: String = "",
    val statusBanner: String? = null,
    val errorMessage: String? = null
)

class CaptureViewModel(
    private val repository: LectraRepository,
    private val aiService: LectureAiService,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    fun setSubject(subjectId: String, subjectName: String) {
        _uiState.update {
            it.copy(
                subjectId = subjectId,
                subjectName = subjectName.ifBlank { "General" }
            )
        }
    }

    fun updateTitleHint(value: String) {
        _uiState.update { it.copy(titleHint = value.take(120)) }
    }

    fun updateTagsText(value: String) {
        _uiState.update { it.copy(tagsText = value.take(140)) }
    }

    fun updateRawTranscript(value: String) {
        _uiState.update { it.copy(rawTranscript = value.take(50000), errorMessage = null) }
    }

    fun appendSpokenSegment(segment: String) {
        val clean = segment.trim()
        if (clean.isEmpty()) return
        _uiState.update { current ->
            val joined = if (current.rawTranscript.isBlank()) {
                clean
            } else {
                "${current.rawTranscript.trimEnd()} $clean"
            }
            current.copy(
                rawTranscript = joined.take(50000),
                partialTranscript = "",
                statusBanner = null,
                errorMessage = null
            )
        }
    }

    fun setPartialTranscript(partial: String) {
        _uiState.update { it.copy(partialTranscript = partial) }
    }

    fun incrementDuration() {
        _uiState.update { it.copy(durationSeconds = it.durationSeconds + 1L) }
    }

    fun addWhiteboardUri(uri: Uri) {
        _uiState.update { current ->
            if (current.whiteboardUris.size >= 4) {
                current.copy(statusBanner = "Up to 4 whiteboard photos can be analyzed per lecture.")
            } else {
                current.copy(
                    whiteboardUris = current.whiteboardUris + uri,
                    errorMessage = null
                )
            }
        }
    }

    fun removeWhiteboardUri(uri: Uri) {
        _uiState.update { current ->
            current.copy(whiteboardUris = current.whiteboardUris.filterNot { it == uri })
        }
    }

    fun setStatusBanner(message: String?) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun processLecture(
        context: Context,
        onLectureCreated: (String) -> Unit
    ) {
        val snapshot = _uiState.value
        val fullTranscript = buildString {
            append(snapshot.rawTranscript.trim())
            if (snapshot.partialTranscript.isNotBlank()) {
                if (isNotEmpty()) append(" ")
                append(snapshot.partialTranscript.trim())
            }
        }.trim()

        if (fullTranscript.isBlank() && snapshot.whiteboardUris.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Record your lecture, type notes, or attach a whiteboard photo before processing.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    processingStage = "Preparing transcript & whiteboard photos…",
                    errorMessage = null,
                    statusBanner = null
                )
            }

            try {
                val bitmaps = withContext(Dispatchers.IO) {
                    snapshot.whiteboardUris.take(4).mapNotNull { uri ->
                        WhiteboardImageUtils.decodeScaledBitmap(context.applicationContext, uri)
                    }
                }

                val studyPack = aiService.generateStudyPack(
                    subjectName = snapshot.subjectName,
                    titleHint = snapshot.titleHint,
                    rawTranscript = fullTranscript,
                    whiteboardBitmaps = bitmaps,
                    onProgressStage = { stage ->
                        _uiState.update { it.copy(processingStage = stage) }
                    }
                )

                _uiState.update { it.copy(processingStage = "Syncing study studio to cloud…") }

                val userTags = snapshot.tagsText
                    .split(",", "#")
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() }

                val saveResult = repository.saveGeneratedLecture(
                    userId = currentUserId,
                    subjectId = snapshot.subjectId,
                    subjectName = snapshot.subjectName,
                    tags = userTags,
                    durationSeconds = snapshot.durationSeconds,
                    whiteboardCount = bitmaps.size,
                    rawTranscript = fullTranscript,
                    studyPack = studyPack
                )

                bitmaps.forEach { bmp ->
                    if (!bmp.isRecycled) bmp.recycle()
                }

                saveResult.onSuccess { lectureId ->
                    _uiState.value = CaptureUiState()
                    onLectureCreated(lectureId)
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            processingStage = "",
                            errorMessage = err.localizedMessage ?: "Failed to save lecture to cloud."
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Lecture AI processing timed out", e)
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingStage = "",
                        errorMessage = "Gemini took too long to respond. Please check your connection and tap Process Lecture again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lecture AI processing failed", e)
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingStage = "",
                        errorMessage = e.localizedMessage ?: "AI processing failed. Please try again."
                    )
                }
            }
        }
    }
}
