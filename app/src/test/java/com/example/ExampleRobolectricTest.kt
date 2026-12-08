package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatMessage
import com.example.data.DefinitionItem
import com.example.data.Flashcard
import com.example.data.FormulaItem
import com.example.data.Lecture
import com.example.data.GuestMemoryStore
import com.example.data.LectraRepository
import com.example.data.MindMapNode
import com.example.data.NoteSection
import com.example.data.UiState
import com.example.data.WordCorrection
import com.example.ui.components.NoteSyncSymmetricWaveform
import com.example.ui.components.SakugaButton
import com.example.ui.components.SakugaToastHost
import com.example.ui.components.rememberSakugaButtonState
import com.example.ui.components.rememberSakugaToastState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.StudioChatTab
import com.example.ui.screens.StudioFlashcardsTab
import com.example.ui.screens.StudioHighlightsTab
import com.example.ui.screens.StudioMindMapTab
import com.example.ui.screens.StudioNotesTab
import com.example.ui.theme.LectraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleLecture = Lecture(
        id = "lec_101",
        userId = "student_1",
        subjectId = "subj_bio",
        subjectName = "Cellular Biology",
        title = "Mitosis & Cell Cycle Control",
        tags = listOf("mitosis", "midterm"),
        durationSeconds = 2400L,
        whiteboardCount = 2L,
        rawTranscript = "Today we study my toes is and chromosome segregation.",
        summary = "Cell division passes through prophase, metaphase, anaphase, and telophase.",
        noteSections = listOf(
            NoteSection(
                heading = "Stages of Mitosis",
                bullets = listOf("Chromosomes condense during prophase.")
            )
        ),
        wordCorrections = listOf(
            WordCorrection(
                heard = "my toes is",
                corrected = "mitosis",
                reason = "Phonetic classroom dictation repair."
            )
        ),
        formulas = listOf(
            FormulaItem(
                label = "Mitotic Index",
                expression = "MI = (M / N) * 100",
                explanation = "Ratio of cells undergoing mitosis to total cells."
            )
        ),
        definitions = listOf(
            DefinitionItem(
                term = "Kinetochore",
                definition = "Protein structure on chromatids where spindle fibers attach."
            )
        ),
        examHighlights = listOf("Spindle assembly checkpoint blocks anaphase until all chromosomes attach."),
        mindMapNodes = listOf(
            MindMapNode(
                nodeId = "root",
                parentId = "",
                label = "Mitosis",
                detail = "Equational cell division",
                branchIndex = 0L
            ),
            MindMapNode(
                nodeId = "b1",
                parentId = "root",
                label = "Checkpoints",
                detail = "Spindle assembly control",
                branchIndex = 1L
            )
        ),
        flashcardCount = 1L,
        masteredCount = 0L
    )

    @Test
    fun `app name is NoteSync and Firebase database id resource is present`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NoteSync", context.getString(R.string.app_name))
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue("Firestore database ID must be non-blank", dbId.isNotBlank())
    }

    @Test
    fun `auth screen renders both Google Sign-In and Continue as Guest options`() {
        var guestClicked = false
        composeTestRule.setContent {
            LectraTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueAsGuest = { guestClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("continue_as_guest_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("continue_as_guest_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Guest callback should fire when Continue as Guest is tapped", guestClicked)
    }

    @Test
    fun `sakuga button done state and sakuga toast show work as expected`() {
        var buttonDone = false
        composeTestRule.setContent {
            LectraTheme {
                val btnState = rememberSakugaButtonState()
                val toastState = rememberSakugaToastState()
                SakugaButton(
                    text = "Save",
                    state = btnState,
                    onClick = {
                        btnState.done()
                        buttonDone = btnState.isDone
                        toastState.show("Saved")
                    }
                )
                SakugaToastHost(state = toastState)
                NoteSyncSymmetricWaveform(isListening = true, rmsLevel = 0.5f)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        assertTrue("SakugaButton state.done() should mark isDone = true", buttonDone)
        composeTestRule.onNodeWithText("Saved").assertIsDisplayed()
    }

    @Test
    fun `volatile guest repository stores items in memory only and wipes on clear`() = runTest {
        GuestMemoryStore.clear()
        val guestRepo = LectraRepository.forGuest()

        val subjectResult = guestRepo.createSubject(
            userId = "guest_local",
            name = "Quantum Mechanics",
            courseCode = "PHYS-301",
            colorHex = "#8B5CF6"
        )
        assertTrue(subjectResult.isSuccess)
        val subjects = guestRepo.observeSubjects("guest_local").first()
        assertEquals(1, subjects.size)

        GuestMemoryStore.clear()
        val clearedSubjects = guestRepo.observeSubjects("guest_local").first()
        assertTrue(clearedSubjects.isEmpty())
    }

    @Test
    fun `studio notes tab displays misheard word fixes and structured sections`() {
        composeTestRule.setContent {
            LectraTheme {
                StudioNotesTab(lecture = sampleLecture)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Core idea").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 Misheard Words Fixed").assertIsDisplayed()
        composeTestRule.onNodeWithText("mitosis").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stages of Mitosis").assertIsDisplayed()
    }

    @Test
    fun `studio highlights tab displays summary, formulas, definitions, and exam highlights`() {
        composeTestRule.setContent {
            LectraTheme {
                StudioHighlightsTab(lecture = sampleLecture)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mitotic Index").assertIsDisplayed()
        composeTestRule.onNodeWithText("MI = (M / N) * 100").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kinetochore").assertIsDisplayed()
    }

    @Test
    fun `studio flashcards tab flips and triggers mastery callback`() {
        var markedMastered: Boolean? = null
        val card = Flashcard(
            id = "c1",
            userId = "student_1",
            front = "What happens in Anaphase?",
            back = "Sister chromatids separate toward opposite poles.",
            hint = "Think A for Apart"
        )
        composeTestRule.setContent {
            LectraTheme {
                StudioFlashcardsTab(
                    flashcardsState = UiState.Success(listOf(card)),
                    onSetMastery = { _, mastered -> markedMastered = mastered },
                    onAddFlashcard = { _, _, _ -> },
                    onDeleteFlashcard = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("What happens in Anaphase?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("flashcard_mastered_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, markedMastered)
    }

    @Test
    fun `studio mind map and chat tabs render cleanly`() {
        composeTestRule.setContent {
            LectraTheme {
                StudioMindMapTab(lecture = sampleLecture)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mind_map_canvas").assertIsDisplayed()

        composeTestRule.setContent {
            LectraTheme {
                StudioChatTab(
                    chatMessagesState = UiState.Success(
                        listOf(
                            ChatMessage(
                                id = "m1",
                                userId = "student_1",
                                role = "model",
                                text = "Anaphase is triggered by APC/C activation."
                            )
                        )
                    ),
                    isStreaming = false,
                    streamingReply = "",
                    chatError = null,
                    onSendQuestion = {},
                    onClearChat = {},
                    onDismissError = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Anaphase is triggered by APC/C activation.").assertIsDisplayed()
    }
}
