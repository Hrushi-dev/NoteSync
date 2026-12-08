package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val courseCode: String = "",
    val colorHex: String = "#6366F1",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteSection(
    val heading: String = "",
    val bullets: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class WordCorrection(
    val heard: String = "",
    val corrected: String = "",
    val reason: String = ""
)

@Keep
@IgnoreExtraProperties
data class FormulaItem(
    val label: String = "",
    val expression: String = "",
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class DefinitionItem(
    val term: String = "",
    val definition: String = ""
)

@Keep
@IgnoreExtraProperties
data class MindMapNode(
    val nodeId: String = "",
    val parentId: String = "",
    val label: String = "",
    val detail: String = "",
    val branchIndex: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class Lecture(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val title: String = "",
    val tags: List<String> = emptyList(),
    val durationSeconds: Long = 0L,
    val whiteboardCount: Long = 0L,
    val rawTranscript: String = "",
    val summary: String = "",
    val noteSections: List<NoteSection> = emptyList(),
    val wordCorrections: List<WordCorrection> = emptyList(),
    val formulas: List<FormulaItem> = emptyList(),
    val definitions: List<DefinitionItem> = emptyList(),
    val examHighlights: List<String> = emptyList(),
    val mindMapNodes: List<MindMapNode> = emptyList(),
    val flashcardCount: Long = 0L,
    val masteredCount: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val front: String = "",
    val back: String = "",
    val hint: String = "",
    val mastered: Boolean = false,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GeneratedFlashcardDraft(
    val front: String,
    val back: String,
    val hint: String
)

data class GeneratedStudyPack(
    val title: String,
    val suggestedTags: List<String>,
    val summary: String,
    val noteSections: List<NoteSection>,
    val wordCorrections: List<WordCorrection>,
    val formulas: List<FormulaItem>,
    val definitions: List<DefinitionItem>,
    val examHighlights: List<String>,
    val mindMapNodes: List<MindMapNode>,
    val flashcards: List<GeneratedFlashcardDraft>
)
