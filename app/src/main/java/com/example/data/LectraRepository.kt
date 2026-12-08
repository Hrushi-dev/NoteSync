package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

/**
 * Volatile in-memory session store used exclusively when the user selects
 * "Continue as Guest". Nothing in this store is written to disk or cloud,
 * and it is cleared completely when exiting the guest session.
 */
object GuestMemoryStore {
    val subjects = MutableStateFlow<List<Subject>>(emptyList())
    val lectures = MutableStateFlow<List<Lecture>>(emptyList())
    val flashcardsByLecture = MutableStateFlow<Map<String, List<Flashcard>>>(emptyMap())
    val chatByLecture = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())

    fun clear() {
        subjects.value = emptyList()
        lectures.value = emptyList()
        flashcardsByLecture.value = emptyMap()
        chatByLecture.value = emptyMap()
    }
}

class LectraRepository(
    private val db: FirebaseFirestore?,
    private val isGuest: Boolean = false,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        isGuest = false
    )

    companion object {
        fun forGuest(): LectraRepository = LectraRepository(db = null, isGuest = true)
    }

    private fun requireCloudDb(): FirebaseFirestore =
        checkNotNull(db) { "Firestore instance missing for cloud session." }

    private fun requireSignedInUid(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your notebooks.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user access." }
        }
        return uid
    }

    private fun subjectsCollection(uid: String) =
        requireCloudDb().collection("users").document(uid).collection("subjects")

    private fun lecturesCollection(uid: String) =
        requireCloudDb().collection("users").document(uid).collection("lectures")

    private fun flashcardsCollection(uid: String, lectureId: String) =
        lecturesCollection(uid).document(lectureId).collection("flashcards")

    private fun chatMessagesCollection(uid: String, lectureId: String) =
        lecturesCollection(uid).document(lectureId).collection("chatMessages")

    private fun newGuestId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun guestTimestamp(): Timestamp = Timestamp(Date())

    // --- Real-time Observations ---

    fun observeSubjects(userId: String): Flow<List<Subject>> {
        if (isGuest) {
            return GuestMemoryStore.subjects.map { list ->
                list.sortedBy { it.name.lowercase() }
            }
        }
        return flow {
            require(userId.isNotBlank()) { "User ID must not be blank" }
            val path = "users/$userId/subjects"
            emitAll(
                subjectsCollection(userId)
                    .orderBy("name", Query.Direction.ASCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Subject::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                        throw error
                    }
            )
        }
    }

    fun observeLectures(userId: String): Flow<List<Lecture>> {
        if (isGuest) {
            return GuestMemoryStore.lectures.map { list ->
                list.sortedWith(
                    compareByDescending<Lecture> { it.pinned }
                        .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                )
            }
        }
        return flow {
            require(userId.isNotBlank()) { "User ID must not be blank" }
            val path = "users/$userId/lectures"
            emitAll(
                lecturesCollection(userId)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Lecture::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareByDescending<Lecture> { it.pinned }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                    }
                    .catch { error ->
                        logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                        throw error
                    }
            )
        }
    }

    fun observeLecture(userId: String, lectureId: String): Flow<Lecture?> {
        if (isGuest) {
            return GuestMemoryStore.lectures.map { list ->
                list.firstOrNull { it.id == lectureId }
            }
        }
        return flow {
            require(userId.isNotBlank() && VALID_ID_REGEX.matches(lectureId)) {
                "Valid userId and lectureId required"
            }
            val path = "users/$userId/lectures/$lectureId"
            emitAll(
                lecturesCollection(userId).document(lectureId)
                    .snapshots()
                    .map { snapshot ->
                        if (snapshot.exists()) {
                            snapshot.toObject(
                                Lecture::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        } else null
                    }
                    .catch { error ->
                        logStreamErrorIfAuthenticated(error, OperationType.GET, path, userId)
                        throw error
                    }
            )
        }
    }

    fun observeFlashcards(userId: String, lectureId: String): Flow<List<Flashcard>> {
        if (isGuest) {
            return GuestMemoryStore.flashcardsByLecture.map { map ->
                map[lectureId].orEmpty()
            }
        }
        return flow {
            require(userId.isNotBlank() && VALID_ID_REGEX.matches(lectureId)) {
                "Valid userId and lectureId required"
            }
            val path = "users/$userId/lectures/$lectureId/flashcards"
            emitAll(
                flashcardsCollection(userId, lectureId)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Flashcard::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                    }
                    .catch { error ->
                        logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                        throw error
                    }
            )
        }
    }

    fun observeChatMessages(userId: String, lectureId: String): Flow<List<ChatMessage>> {
        if (isGuest) {
            return GuestMemoryStore.chatByLecture.map { map ->
                map[lectureId].orEmpty()
            }
        }
        return flow {
            require(userId.isNotBlank() && VALID_ID_REGEX.matches(lectureId)) {
                "Valid userId and lectureId required"
            }
            val path = "users/$userId/lectures/$lectureId/chatMessages"
            emitAll(
                chatMessagesCollection(userId, lectureId)
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            ChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                        throw error
                    }
            )
        }
    }

    // --- Subject Mutations ---

    suspend fun createSubject(
        userId: String,
        name: String,
        courseCode: String,
        colorHex: String
    ): Result<String> {
        val cleanName = name.trim().take(60)
        val cleanCode = courseCode.trim().take(20)
        val cleanHex = if (HEX_COLOR_REGEX.matches(colorHex)) colorHex else "#5E6AD2"
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Subject name cannot be empty."))
        }

        if (isGuest) {
            val id = newGuestId("subj")
            val now = guestTimestamp()
            val subject = Subject(
                id = id,
                userId = userId,
                name = cleanName,
                courseCode = cleanCode,
                colorHex = cleanHex,
                createdAt = now,
                updatedAt = now
            )
            GuestMemoryStore.subjects.update { it + subject }
            return Result.success(id)
        }

        var path = "users/$userId/subjects"
        return try {
            val uid = requireSignedInUid(userId)
            val docRef = subjectsCollection(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "courseCode" to cleanCode,
                "colorHex" to cleanHex,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(userId: String, subjectId: String): Result<Unit> {
        if (isGuest) {
            GuestMemoryStore.subjects.update { list -> list.filterNot { it.id == subjectId } }
            return Result.success(Unit)
        }

        val path = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(subjectId)) { "Invalid subject ID." }
            subjectsCollection(uid).document(subjectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Lecture + Flashcards Atomic Save ---

    suspend fun saveGeneratedLecture(
        userId: String,
        subjectId: String,
        subjectName: String,
        tags: List<String>,
        durationSeconds: Long,
        whiteboardCount: Int,
        rawTranscript: String,
        studyPack: GeneratedStudyPack
    ): Result<String> {
        val safeSubjectId = if (VALID_ID_REGEX.matches(subjectId)) subjectId else ""
        val safeSubjectName = subjectName.trim().take(60)
        val safeTitle = studyPack.title.trim().ifBlank { "Untitled Lecture" }.take(140)
        val mergedTags = (tags + studyPack.suggestedTags)
            .map { it.trim().lowercase().take(28) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(12)
        val safeCards = studyPack.flashcards
            .filter { it.front.isNotBlank() && it.back.isNotBlank() }
            .take(40)

        if (isGuest) {
            val lectureId = newGuestId("lec")
            val now = guestTimestamp()
            val guestLecture = Lecture(
                id = lectureId,
                userId = userId,
                subjectId = safeSubjectId,
                subjectName = safeSubjectName,
                title = safeTitle,
                tags = mergedTags,
                durationSeconds = durationSeconds.coerceIn(0L, 86400L),
                whiteboardCount = whiteboardCount.coerceIn(0, 20).toLong(),
                rawTranscript = rawTranscript.trim().take(50000),
                summary = studyPack.summary.trim().take(6000),
                noteSections = studyPack.noteSections.take(40),
                wordCorrections = studyPack.wordCorrections.take(100),
                formulas = studyPack.formulas.take(50),
                definitions = studyPack.definitions.take(60),
                examHighlights = studyPack.examHighlights
                    .map { it.trim().take(400) }
                    .filter { it.isNotEmpty() }
                    .take(40),
                mindMapNodes = studyPack.mindMapNodes.take(60),
                flashcardCount = safeCards.size.toLong(),
                masteredCount = 0L,
                pinned = false,
                createdAt = now,
                updatedAt = now
            )
            val guestCards = safeCards.map { draft ->
                Flashcard(
                    id = newGuestId("card"),
                    userId = userId,
                    front = draft.front.trim().take(500),
                    back = draft.back.trim().take(1500),
                    hint = draft.hint.trim().take(300),
                    mastered = false,
                    reviewCount = 0L,
                    createdAt = now,
                    updatedAt = now
                )
            }
            GuestMemoryStore.lectures.update { listOf(guestLecture) + it }
            GuestMemoryStore.flashcardsByLecture.update { it + (lectureId to guestCards) }
            return Result.success(lectureId)
        }

        var path = "users/$userId/lectures"
        return try {
            val uid = requireSignedInUid(userId)
            val lectureRef = lecturesCollection(uid).document()
            path = lectureRef.path

            val lecturePayload = mapOf(
                "userId" to uid,
                "subjectId" to safeSubjectId,
                "subjectName" to safeSubjectName,
                "title" to safeTitle,
                "tags" to mergedTags,
                "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                "whiteboardCount" to whiteboardCount.coerceIn(0, 20).toLong(),
                "rawTranscript" to rawTranscript.trim().take(50000),
                "summary" to studyPack.summary.trim().take(6000),
                "noteSections" to studyPack.noteSections.take(40).map { section ->
                    mapOf(
                        "heading" to section.heading.trim().take(120),
                        "bullets" to section.bullets.take(20).map { it.trim().take(600) }
                    )
                },
                "wordCorrections" to studyPack.wordCorrections.take(100).map { fix ->
                    mapOf(
                        "heard" to fix.heard.trim().take(120),
                        "corrected" to fix.corrected.trim().take(120),
                        "reason" to fix.reason.trim().take(240)
                    )
                },
                "formulas" to studyPack.formulas.take(50).map { formula ->
                    mapOf(
                        "label" to formula.label.trim().take(100),
                        "expression" to formula.expression.trim().take(300),
                        "explanation" to formula.explanation.trim().take(400)
                    )
                },
                "definitions" to studyPack.definitions.take(60).map { def ->
                    mapOf(
                        "term" to def.term.trim().take(120),
                        "definition" to def.definition.trim().take(500)
                    )
                },
                "examHighlights" to studyPack.examHighlights
                    .map { it.trim().take(400) }
                    .filter { it.isNotEmpty() }
                    .take(40),
                "mindMapNodes" to studyPack.mindMapNodes.take(60).map { node ->
                    mapOf(
                        "nodeId" to node.nodeId.trim().take(40),
                        "parentId" to node.parentId.trim().take(40),
                        "label" to node.label.trim().take(80),
                        "detail" to node.detail.trim().take(300),
                        "branchIndex" to node.branchIndex.coerceIn(0L, 12L)
                    )
                },
                "flashcardCount" to safeCards.size.toLong(),
                "masteredCount" to 0L,
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = requireCloudDb().batch()
            batch.set(lectureRef, lecturePayload)

            val cardsCol = flashcardsCollection(uid, lectureRef.id)
            for (card in safeCards) {
                val cardRef = cardsCol.document()
                batch.set(
                    cardRef,
                    mapOf(
                        "userId" to uid,
                        "front" to card.front.trim().take(500),
                        "back" to card.back.trim().take(1500),
                        "hint" to card.hint.trim().take(300),
                        "mastered" to false,
                        "reviewCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(lectureRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLectureMetadata(
        userId: String,
        lectureId: String,
        title: String,
        subjectId: String,
        subjectName: String,
        tags: List<String>,
        pinned: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lecture title cannot be empty."))
        }
        val safeSubjectId = if (VALID_ID_REGEX.matches(subjectId)) subjectId else ""
        val cleanTags = tags.map { it.trim().lowercase().take(28) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(12)

        if (isGuest) {
            val now = guestTimestamp()
            GuestMemoryStore.lectures.update { list ->
                list.map { lec ->
                    if (lec.id == lectureId) {
                        lec.copy(
                            title = cleanTitle,
                            subjectId = safeSubjectId,
                            subjectName = subjectName.trim().take(60),
                            tags = cleanTags,
                            pinned = pinned,
                            updatedAt = now
                        )
                    } else lec
                }
            }
            return Result.success(Unit)
        }

        val path = "users/$userId/lectures/$lectureId"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId)) { "Invalid lecture ID." }
            lecturesCollection(uid).document(lectureId).update(
                mapOf(
                    "title" to cleanTitle,
                    "subjectId" to safeSubjectId,
                    "subjectName" to subjectName.trim().take(60),
                    "tags" to cleanTags,
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLecturePinned(
        userId: String,
        lectureId: String,
        pinned: Boolean
    ): Result<Unit> {
        if (isGuest) {
            val now = guestTimestamp()
            GuestMemoryStore.lectures.update { list ->
                list.map { lec ->
                    if (lec.id == lectureId) lec.copy(pinned = pinned, updatedAt = now) else lec
                }
            }
            return Result.success(Unit)
        }

        val path = "users/$userId/lectures/$lectureId"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId)) { "Invalid lecture ID." }
            lecturesCollection(uid).document(lectureId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLecture(userId: String, lectureId: String): Result<Unit> {
        if (isGuest) {
            GuestMemoryStore.lectures.update { list -> list.filterNot { it.id == lectureId } }
            GuestMemoryStore.flashcardsByLecture.update { it - lectureId }
            GuestMemoryStore.chatByLecture.update { it - lectureId }
            return Result.success(Unit)
        }

        val path = "users/$userId/lectures/$lectureId"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId)) { "Invalid lecture ID." }
            val lectureRef = lecturesCollection(uid).document(lectureId)
            val cardsSnap = flashcardsCollection(uid, lectureId).get().await()
            val chatSnap = chatMessagesCollection(uid, lectureId).get().await()
            val batch = requireCloudDb().batch()
            cardsSnap.documents.forEach { batch.delete(it.reference) }
            chatSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(lectureRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Flashcard Mutations ---

    suspend fun setFlashcardMastery(
        userId: String,
        lectureId: String,
        card: Flashcard,
        mastered: Boolean,
        allCards: List<Flashcard>
    ): Result<Unit> {
        val newMasteredCount = allCards.count {
            if (it.id == card.id) mastered else it.mastered
        }.toLong().coerceIn(0L, 200L)
        val totalCount = allCards.size.toLong().coerceIn(0L, 200L)

        if (isGuest) {
            val now = guestTimestamp()
            GuestMemoryStore.flashcardsByLecture.update { map ->
                val updated = map[lectureId].orEmpty().map { existing ->
                    if (existing.id == card.id) {
                        existing.copy(
                            mastered = mastered,
                            reviewCount = (existing.reviewCount + 1L).coerceAtMost(100000L),
                            updatedAt = now
                        )
                    } else existing
                }
                map + (lectureId to updated)
            }
            GuestMemoryStore.lectures.update { list ->
                list.map { lec ->
                    if (lec.id == lectureId) {
                        lec.copy(
                            flashcardCount = totalCount,
                            masteredCount = newMasteredCount,
                            updatedAt = now
                        )
                    } else lec
                }
            }
            return Result.success(Unit)
        }

        val path = "users/$userId/lectures/$lectureId/flashcards/${card.id}"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId) && VALID_ID_REGEX.matches(card.id)) {
                "Invalid lecture or flashcard ID."
            }
            val batch = requireCloudDb().batch()
            batch.update(
                flashcardsCollection(uid, lectureId).document(card.id),
                mapOf(
                    "mastered" to mastered,
                    "reviewCount" to (card.reviewCount + 1L).coerceAtMost(100000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                lecturesCollection(uid).document(lectureId),
                mapOf(
                    "flashcardCount" to totalCount,
                    "masteredCount" to newMasteredCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFlashcard(
        userId: String,
        lectureId: String,
        front: String,
        back: String,
        hint: String,
        currentCards: List<Flashcard>
    ): Result<Unit> {
        val cleanFront = front.trim().take(500)
        val cleanBack = back.trim().take(1500)
        if (cleanFront.isEmpty() || cleanBack.isEmpty()) {
            return Result.failure(IllegalArgumentException("Flashcard front and back are required."))
        }

        if (isGuest) {
            val now = guestTimestamp()
            val newCard = Flashcard(
                id = newGuestId("card"),
                userId = userId,
                front = cleanFront,
                back = cleanBack,
                hint = hint.trim().take(300),
                mastered = false,
                reviewCount = 0L,
                createdAt = now,
                updatedAt = now
            )
            GuestMemoryStore.flashcardsByLecture.update { map ->
                val updated = map[lectureId].orEmpty() + newCard
                map + (lectureId to updated)
            }
            GuestMemoryStore.lectures.update { list ->
                list.map { lec ->
                    if (lec.id == lectureId) {
                        lec.copy(
                            flashcardCount = (currentCards.size + 1).toLong().coerceAtMost(200L),
                            masteredCount = currentCards.count { it.mastered }.toLong().coerceAtMost(200L),
                            updatedAt = now
                        )
                    } else lec
                }
            }
            return Result.success(Unit)
        }

        var path = "users/$userId/lectures/$lectureId/flashcards"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId)) { "Invalid lecture ID." }
            val cardRef = flashcardsCollection(uid, lectureId).document()
            path = cardRef.path
            val batch = requireCloudDb().batch()
            batch.set(
                cardRef,
                mapOf(
                    "userId" to uid,
                    "front" to cleanFront,
                    "back" to cleanBack,
                    "hint" to hint.trim().take(300),
                    "mastered" to false,
                    "reviewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                lecturesCollection(uid).document(lectureId),
                mapOf(
                    "flashcardCount" to (currentCards.size + 1).toLong().coerceAtMost(200L),
                    "masteredCount" to currentCards.count { it.mastered }.toLong().coerceAtMost(200L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcard(
        userId: String,
        lectureId: String,
        cardId: String,
        currentCards: List<Flashcard>
    ): Result<Unit> {
        val remaining = currentCards.filterNot { it.id == cardId }
        if (isGuest) {
            val now = guestTimestamp()
            GuestMemoryStore.flashcardsByLecture.update { map ->
                map + (lectureId to remaining)
            }
            GuestMemoryStore.lectures.update { list ->
                list.map { lec ->
                    if (lec.id == lectureId) {
                        lec.copy(
                            flashcardCount = remaining.size.toLong().coerceAtMost(200L),
                            masteredCount = remaining.count { it.mastered }.toLong().coerceAtMost(200L),
                            updatedAt = now
                        )
                    } else lec
                }
            }
            return Result.success(Unit)
        }

        val path = "users/$userId/lectures/$lectureId/flashcards/$cardId"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId) && VALID_ID_REGEX.matches(cardId)) {
                "Invalid ID."
            }
            val batch = requireCloudDb().batch()
            batch.delete(flashcardsCollection(uid, lectureId).document(cardId))
            batch.update(
                lecturesCollection(uid).document(lectureId),
                mapOf(
                    "flashcardCount" to remaining.size.toLong().coerceAtMost(200L),
                    "masteredCount" to remaining.count { it.mastered }.toLong().coerceAtMost(200L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Notebook Chat Mutations ---

    suspend fun addChatMessage(
        userId: String,
        lectureId: String,
        role: String,
        text: String
    ): Result<Unit> {
        val cleanText = text.trim().take(12000)
        if (cleanText.isEmpty() || (role != "user" && role != "model")) {
            return Result.failure(IllegalArgumentException("Invalid chat message."))
        }

        if (isGuest) {
            val msg = ChatMessage(
                id = newGuestId("msg"),
                userId = userId,
                role = role,
                text = cleanText,
                createdAt = guestTimestamp()
            )
            GuestMemoryStore.chatByLecture.update { map ->
                map + (lectureId to (map[lectureId].orEmpty() + msg))
            }
            return Result.success(Unit)
        }

        var path = "users/$userId/lectures/$lectureId/chatMessages"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId)) { "Invalid lecture ID." }
            val msgRef = chatMessagesCollection(uid, lectureId).document()
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to role,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(userId: String, lectureId: String): Result<Unit> {
        if (isGuest) {
            GuestMemoryStore.chatByLecture.update { map -> map - lectureId }
            return Result.success(Unit)
        }

        val path = "users/$userId/lectures/$lectureId/chatMessages"
        return try {
            val uid = requireSignedInUid(userId)
            require(VALID_ID_REGEX.matches(lectureId)) { "Invalid lecture ID." }
            val snap = chatMessagesCollection(uid, lectureId).get().await()
            if (!snap.isEmpty) {
                val batch = requireCloudDb().batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
