package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LectraRepository
import com.example.data.Lecture
import com.example.data.Subject
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LibraryVM"
private const val STOP_TIMEOUT_MS = 5000L

class LibraryViewModel(
    private val repository: LectraRepository,
    private val currentUserId: String
) : ViewModel() {

    val subjectsState: StateFlow<UiState<List<Subject>>> = repository.observeSubjects(currentUserId)
        .map<List<Subject>, UiState<List<Subject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing subjects", root)
            emit(UiState.Error(root.message ?: "Failed to load subjects."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val lecturesState: StateFlow<UiState<List<Lecture>>> = repository.observeLectures(currentUserId)
        .map<List<Lecture>, UiState<List<Lecture>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing lectures", root)
            emit(UiState.Error(root.message ?: "Failed to load lectures."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private val _selectedSubjectId = MutableStateFlow<String?>(null)
    val selectedSubjectId: StateFlow<String?> = _selectedSubjectId.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val availableTags: StateFlow<List<String>> = lecturesState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data
                    .flatMap { it.tags }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .map { it.key }
                    .take(16)
                else -> emptyList()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val filteredLectures: StateFlow<UiState<List<Lecture>>> = combine(
        lecturesState,
        _selectedSubjectId,
        _selectedTag,
        _searchQuery
    ) { state, subjectId, tag, query ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { lecture ->
                    val matchesSubject = subjectId == null || lecture.subjectId == subjectId
                    val matchesTag = tag == null || lecture.tags.contains(tag)
                    val matchesQuery = q.isEmpty() ||
                        lecture.title.lowercase().contains(q) ||
                        lecture.subjectName.lowercase().contains(q) ||
                        lecture.summary.lowercase().contains(q) ||
                        lecture.tags.any { it.lowercase().contains(q) } ||
                        lecture.noteSections.any { sec ->
                            sec.heading.lowercase().contains(q) ||
                                sec.bullets.any { it.lowercase().contains(q) }
                        }
                    matchesSubject && matchesTag && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    fun selectSubject(subjectId: String?) {
        _selectedSubjectId.value = subjectId
    }

    fun selectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun createSubject(name: String, courseCode: String, colorHex: String) {
        viewModelScope.launch {
            val result = repository.createSubject(currentUserId, name, courseCode, colorHex)
            result.onSuccess {
                _snackbarMessage.value = "Subject \"$name\" created"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to create subject"
            }
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch {
            val result = repository.deleteSubject(currentUserId, subject.id)
            result.onSuccess {
                if (_selectedSubjectId.value == subject.id) {
                    _selectedSubjectId.value = null
                }
                _snackbarMessage.value = "Removed subject \"${subject.name}\""
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to remove subject"
            }
        }
    }

    fun toggleLecturePin(lecture: Lecture) {
        viewModelScope.launch {
            val result = repository.toggleLecturePinned(currentUserId, lecture.id, !lecture.pinned)
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update pin"
            }
        }
    }

    fun deleteLecture(lecture: Lecture) {
        viewModelScope.launch {
            val result = repository.deleteLecture(currentUserId, lecture.id)
            result.onSuccess {
                _snackbarMessage.value = "Deleted \"${lecture.title}\""
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to delete lecture"
            }
        }
    }
}
