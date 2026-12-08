package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.DefinitionItem
import com.example.data.FormulaItem
import com.example.data.GeneratedFlashcardDraft
import com.example.data.GeneratedStudyPack
import com.example.data.Lecture
import com.example.data.MindMapNode
import com.example.data.NoteSection
import com.example.data.WordCorrection
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "LectureAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class LectureAiService {

    private val studyPackSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(
                    description = "Clear, concise academic title for this lecture (max 80 chars)."
                ),
                "suggestedTags" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 concise lowercase topic tags."
                ),
                "summary" to Schema.string(
                    description = "Crisp 3-5 sentence executive summary synthesizing spoken lecture and any whiteboard content."
                ),
                "wordCorrections" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "heard" to Schema.string(description = "The misheard or garbled phrase from raw voice transcript."),
                            "corrected" to Schema.string(description = "The accurate domain/academic term meant by the teacher."),
                            "reason" to Schema.string(description = "Brief explanation of why this correction fits the lecture context.")
                        )
                    ),
                    description = "List of speech-to-text misheard words repaired using subject context and whiteboard visuals."
                ),
                "noteSections" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "heading" to Schema.string(description = "Section heading"),
                            "bullets" to Schema.array(
                                items = Schema.string(),
                                description = "Well-structured study bullet points with corrected terminology."
                            )
                        )
                    ),
                    description = "3 to 6 structured lecture note sections."
                ),
                "formulas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "label" to Schema.string(description = "Name of formula, rule, law, or equation."),
                            "expression" to Schema.string(description = "Clean symbolic formula or rule expression."),
                            "explanation" to Schema.string(description = "Brief explanation of variables and when to apply it.")
                        )
                    ),
                    description = "Key formulas, equations, algorithms, or laws from the lecture or whiteboard (empty list if none apply)."
                ),
                "definitions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "term" to Schema.string(description = "Key academic term"),
                            "definition" to Schema.string(description = "Clear, exam-ready definition")
                        )
                    ),
                    description = "3 to 8 core definitions from the lecture."
                ),
                "examHighlights" to Schema.array(
                    items = Schema.string(),
                    description = "4 to 6 high-yield exam takeaways, common pitfalls, or likely test questions."
                ),
                "flashcards" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "front" to Schema.string(description = "Clear active-recall question or concept prompt."),
                            "back" to Schema.string(description = "Accurate, concise answer."),
                            "hint" to Schema.string(description = "Short memory cue or hint.")
                        )
                    ),
                    description = "5 to 10 high-value study flashcards."
                ),
                "mindMapNodes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "nodeId" to Schema.string(description = "Unique short ID like 'root', 'b1', 'b1_1'."),
                            "parentId" to Schema.string(description = "Empty string for 'root', otherwise parent's nodeId."),
                            "label" to Schema.string(description = "Short node label (2-5 words)."),
                            "detail" to Schema.string(description = "1-2 sentence explanation shown when student taps the node."),
                            "branchIndex" to Schema.integer(description = "Branch color index 0..5 matching top-level branch.")
                        )
                    ),
                    description = "Hierarchical mind map: 1 root node (nodeId='root', parentId=''), 3-5 main branches (parentId='root'), and 2-3 leaf nodes per branch (total 10-18 nodes)."
                )
            )
        )
    }

    private val studyPackSystemInstruction by lazy {
        content {
            text(
                """
                You are NoteSync, an expert academic lecture processor and study coach.
                Your job is to transform messy classroom speech-to-text transcripts and any attached whiteboard photos into an accurate, exam-ready NotebookLM-style study studio pack.
                CRITICAL RULES:
                1. Actively detect and repair phonetic speech-recognition errors (misheard jargon, homophones, formulas, proper names, acronyms) using the subject context and any whiteboard photos. List every significant word repair in `wordCorrections`.
                2. Extract equations, diagrams, labels, and key text visible in whiteboard photos and seamlessly merge them into `noteSections`, `formulas`, `definitions`, and `flashcards`.
                3. Keep every mind map node label crisp (2-5 words) and ensure every non-root node references a valid `parentId` leading back to `nodeId = "root"`.
                4. Never invent unrelated filler; ground every detail in the provided transcript and whiteboard images.
                """.trimIndent()
            )
        }
    }

    private fun createStudyPackModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studyPackSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyPackSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStudyPackModel by lazy {
        createStudyPackModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackStudyPackModel by lazy {
        createStudyPackModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        lectureContext: String
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    """
                    You are NoteSync Notebook Assistant — a concise, clear, encouraging academic tutor grounded strictly in the student's lecture notebook below.
                    Answer questions accurately using the lecture notes, summary, formulas, definitions, exam highlights, and transcript.
                    If the student asks something outside the lecture notes, briefly mention that it wasn't covered in this lecture before offering a helpful clarification.
                    Keep answers scannable with short paragraphs and clean bullet points.

                    === LECTURE NOTEBOOK CONTEXT ===
                    $lectureContext
                    """.trimIndent()
                )
            },
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateStudyPack(
        subjectName: String,
        titleHint: String,
        rawTranscript: String,
        whiteboardBitmaps: List<Bitmap>,
        onProgressStage: (String) -> Unit
    ): GeneratedStudyPack {
        onProgressStage("Repairing misheard lecture words & reading whiteboards…")

        val promptContent = content {
            val header = buildString {
                appendLine("Subject / Course: ${subjectName.ifBlank { "General Academic" }}")
                if (titleHint.isNotBlank()) {
                    appendLine("Topic Hint: $titleHint")
                }
                appendLine("Whiteboard Photos Attached: ${whiteboardBitmaps.size}")
                appendLine()
                appendLine("RAW CLASSROOM TRANSCRIPT:")
                appendLine(rawTranscript.ifBlank { "(No spoken transcript — extract all study content from the attached whiteboard photos.)" })
            }
            text(header)
            whiteboardBitmaps.take(4).forEach { bitmap ->
                image(bitmap)
            }
        }

        val jsonString = runWithFallback(
            primary = primaryStudyPackModel,
            fallback = fallbackStudyPackModel
        ) { model ->
            val buffer = StringBuilder()
            var stageIndex = 0
            val stages = listOf(
                "Repairing misheard lecture words & reading whiteboards…",
                "Structuring notes, formulas & exam highlights…",
                "Generating flashcards & interactive mind map…"
            )
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val len = buffer.length
                    val nextStage = when {
                        len > 2500 -> 2
                        len > 900 -> 1
                        else -> 0
                    }
                    if (nextStage > stageIndex) {
                        stageIndex = nextStage
                        onProgressStage(stages[stageIndex])
                    }
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        return parseStudyPackJson(jsonString, titleHint)
    }

    suspend fun streamNotebookChat(
        lecture: Lecture,
        history: List<ChatMessage>,
        userQuestion: String,
        onStreamText: (String) -> Unit
    ): String {
        val contextText = buildLectureContext(lecture)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, contextText)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, contextText)

        val chatHistory = history.takeLast(16).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val reply = runWithFallback(primary = primary, fallback = fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userQuestion).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamText(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Model returned an empty reply.")
        }
        return reply
    }

    private fun buildLectureContext(lecture: Lecture): String = buildString {
        appendLine("Title: ${lecture.title}")
        if (lecture.subjectName.isNotBlank()) appendLine("Subject: ${lecture.subjectName}")
        if (lecture.summary.isNotBlank()) {
            appendLine("\nSummary:\n${lecture.summary}")
        }
        if (lecture.noteSections.isNotEmpty()) {
            appendLine("\nStructured Notes:")
            lecture.noteSections.forEach { sec ->
                appendLine("## ${sec.heading}")
                sec.bullets.forEach { b -> appendLine("- $b") }
            }
        }
        if (lecture.formulas.isNotEmpty()) {
            appendLine("\nKey Formulas:")
            lecture.formulas.forEach { f ->
                appendLine("- ${f.label}: ${f.expression} (${f.explanation})")
            }
        }
        if (lecture.definitions.isNotEmpty()) {
            appendLine("\nDefinitions:")
            lecture.definitions.forEach { d ->
                appendLine("- ${d.term}: ${d.definition}")
            }
        }
        if (lecture.examHighlights.isNotEmpty()) {
            appendLine("\nExam Highlights:")
            lecture.examHighlights.forEach { h -> appendLine("- $h") }
        }
        if (lecture.rawTranscript.isNotBlank()) {
            appendLine("\nOriginal Transcript Excerpt:\n${lecture.rawTranscript.take(4000)}")
        }
    }

    private fun parseStudyPackJson(rawJson: String, titleHint: String): GeneratedStudyPack {
        val json = JSONObject(rawJson)

        val title = json.optString("title").ifBlank {
            titleHint.ifBlank { "Lecture Notes" }
        }
        val tags = json.optJSONArray("suggestedTags").toStringList()
        val summary = json.optString("summary")

        val corrections = mutableListOf<WordCorrection>()
        val correctionsArr = json.optJSONArray("wordCorrections")
        if (correctionsArr != null) {
            for (i in 0 until correctionsArr.length()) {
                val obj = correctionsArr.optJSONObject(i) ?: continue
                val heard = obj.optString("heard").trim()
                val corrected = obj.optString("corrected").trim()
                if (heard.isNotEmpty() && corrected.isNotEmpty() && !heard.equals(corrected, ignoreCase = true)) {
                    corrections.add(
                        WordCorrection(
                            heard = heard,
                            corrected = corrected,
                            reason = obj.optString("reason").trim()
                        )
                    )
                }
            }
        }

        val sections = mutableListOf<NoteSection>()
        val sectionsArr = json.optJSONArray("noteSections")
        if (sectionsArr != null) {
            for (i in 0 until sectionsArr.length()) {
                val obj = sectionsArr.optJSONObject(i) ?: continue
                val heading = obj.optString("heading").trim()
                val bullets = obj.optJSONArray("bullets").toStringList()
                if (heading.isNotEmpty() || bullets.isNotEmpty()) {
                    sections.add(NoteSection(heading = heading.ifBlank { "Key Notes" }, bullets = bullets))
                }
            }
        }

        val formulas = mutableListOf<FormulaItem>()
        val formulasArr = json.optJSONArray("formulas")
        if (formulasArr != null) {
            for (i in 0 until formulasArr.length()) {
                val obj = formulasArr.optJSONObject(i) ?: continue
                val expr = obj.optString("expression").trim()
                if (expr.isNotEmpty()) {
                    formulas.add(
                        FormulaItem(
                            label = obj.optString("label").trim().ifBlank { "Formula" },
                            expression = expr,
                            explanation = obj.optString("explanation").trim()
                        )
                    )
                }
            }
        }

        val definitions = mutableListOf<DefinitionItem>()
        val defArr = json.optJSONArray("definitions")
        if (defArr != null) {
            for (i in 0 until defArr.length()) {
                val obj = defArr.optJSONObject(i) ?: continue
                val term = obj.optString("term").trim()
                val def = obj.optString("definition").trim()
                if (term.isNotEmpty() && def.isNotEmpty()) {
                    definitions.add(DefinitionItem(term = term, definition = def))
                }
            }
        }

        val examHighlights = json.optJSONArray("examHighlights").toStringList()

        val flashcards = mutableListOf<GeneratedFlashcardDraft>()
        val cardsArr = json.optJSONArray("flashcards")
        if (cardsArr != null) {
            for (i in 0 until cardsArr.length()) {
                val obj = cardsArr.optJSONObject(i) ?: continue
                val front = obj.optString("front").trim()
                val back = obj.optString("back").trim()
                if (front.isNotEmpty() && back.isNotEmpty()) {
                    flashcards.add(
                        GeneratedFlashcardDraft(
                            front = front,
                            back = back,
                            hint = obj.optString("hint").trim()
                        )
                    )
                }
            }
        }

        val nodes = mutableListOf<MindMapNode>()
        val nodesArr = json.optJSONArray("mindMapNodes")
        if (nodesArr != null) {
            for (i in 0 until nodesArr.length()) {
                val obj = nodesArr.optJSONObject(i) ?: continue
                val nodeId = obj.optString("nodeId").trim()
                val label = obj.optString("label").trim()
                if (nodeId.isNotEmpty() && label.isNotEmpty()) {
                    nodes.add(
                        MindMapNode(
                            nodeId = nodeId,
                            parentId = obj.optString("parentId").trim(),
                            label = label,
                            detail = obj.optString("detail").trim(),
                            branchIndex = obj.optLong("branchIndex", 0L).coerceIn(0L, 5L)
                        )
                    )
                }
            }
        }

        return GeneratedStudyPack(
            title = title,
            suggestedTags = tags,
            summary = summary,
            noteSections = sections,
            wordCorrections = corrections,
            formulas = formulas,
            definitions = definitions,
            examHighlights = examHighlights,
            mindMapNodes = nodes,
            flashcards = flashcards
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }
}
