package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LectureAiService
import com.example.data.ChatMessage
import com.example.data.Flashcard
import com.example.data.LectraRepository
import com.example.data.Lecture
import com.example.data.Subject
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LectureStudioVM"
private const val STOP_TIMEOUT_MS = 5000L

class LectureStudioViewModel(
    private val repository: LectraRepository,
    private val aiService: LectureAiService,
    private val currentUserId: String,
    private val lectureId: String
) : ViewModel() {

    val lectureState: StateFlow<UiState<Lecture?>> = repository.observeLecture(currentUserId, lectureId)
        .map<Lecture?, UiState<Lecture?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing lecture", root)
            emit(UiState.Error(root.message ?: "Failed to load lecture."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val flashcardsState: StateFlow<UiState<List<Flashcard>>> =
        repository.observeFlashcards(currentUserId, lectureId)
            .map<List<Flashcard>, UiState<List<Flashcard>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing flashcards", root)
                emit(UiState.Error(root.message ?: "Failed to load flashcards."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val chatMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeChatMessages(currentUserId, lectureId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing chat messages", root)
                emit(UiState.Error(root.message ?: "Failed to load chat history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val subjectsState: StateFlow<List<Subject>> = repository.observeSubjects(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _isStreamingChat = MutableStateFlow(false)
    val isStreamingChat: StateFlow<Boolean> = _isStreamingChat.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun setFlashcardMastery(card: Flashcard, mastered: Boolean) {
        val currentCards = (flashcardsState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setFlashcardMastery(currentUserId, lectureId, card, mastered, currentCards)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to save card progress."
                }
        }
    }

    fun addFlashcard(front: String, back: String, hint: String) {
        val currentCards = (flashcardsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            repository.addFlashcard(currentUserId, lectureId, front, back, hint, currentCards)
                .onSuccess { _snackbarMessage.value = "Flashcard added & synced" }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to add flashcard."
                }
        }
    }

    fun deleteFlashcard(card: Flashcard) {
        val currentCards = (flashcardsState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.deleteFlashcard(currentUserId, lectureId, card.id, currentCards)
                .onSuccess { _snackbarMessage.value = "Flashcard deleted" }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to delete flashcard."
                }
        }
    }

    fun updateLectureMetadata(
        title: String,
        subjectId: String,
        subjectName: String,
        tags: List<String>,
        pinned: Boolean
    ) {
        viewModelScope.launch {
            repository.updateLectureMetadata(
                currentUserId,
                lectureId,
                title,
                subjectId,
                subjectName,
                tags,
                pinned
            ).onSuccess {
                _snackbarMessage.value = "Notebook updated"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update notebook."
            }
        }
    }

    fun togglePinned() {
        val lecture = (lectureState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.toggleLecturePinned(currentUserId, lectureId, !lecture.pinned)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to update pin."
                }
        }
    }

    fun deleteLecture(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteLecture(currentUserId, lectureId)
                .onSuccess { onDeleted() }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to delete notebook."
                }
        }
    }

    fun sendChatQuestion(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _isStreamingChat.value) return
        val lecture = (lectureState.value as? UiState.Success)?.data ?: return
        val history = (chatMessagesState.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            _isStreamingChat.value = true
            _streamingReply.value = ""
            _chatError.value = null

            val saveUser = repository.addChatMessage(currentUserId, lectureId, "user", clean)
            if (saveUser.isFailure) {
                _isStreamingChat.value = false
                _chatError.value = saveUser.exceptionOrNull()?.localizedMessage
                    ?: "Failed to send message."
                return@launch
            }

            try {
                val reply = aiService.streamNotebookChat(
                    lecture = lecture,
                    history = history,
                    userQuestion = clean,
                    onStreamText = { partial ->
                        _streamingReply.value = partial
                    }
                )
                repository.addChatMessage(currentUserId, lectureId, "model", reply)
                    .onFailure { err ->
                        _chatError.value = err.localizedMessage ?: "Could not sync AI reply."
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatError.value = "Response timed out. Please try asking again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to generate answer."
            } finally {
                _isStreamingChat.value = false
                _streamingReply.value = ""
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory(currentUserId, lectureId)
                .onSuccess { _snackbarMessage.value = "Chat history cleared" }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to clear chat."
                }
        }
    }
}
