package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Lecture
import com.example.data.Subject
import com.example.data.UiState
import com.example.ui.components.SakugaButton
import com.example.ui.components.SakugaToastHost
import com.example.ui.components.rememberSakugaButtonState
import com.example.ui.components.rememberSakugaToastState
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.viewmodel.LectureStudioViewModel

private data class StudioSegmentedTab(
    val title: String,
    val testTag: String
)

private val STUDIO_PILL_TABS = listOf(
    StudioSegmentedTab("Notes", "studio_tab_notes"),
    StudioSegmentedTab("Flashcards", "studio_tab_flashcards"),
    StudioSegmentedTab("Mind Map", "studio_tab_mindmap"),
    StudioSegmentedTab("Q&A", "studio_tab_chat")
)

@Composable
fun LectureStudioScreen(
    viewModel: LectureStudioViewModel,
    onBack: () -> Unit
) {
    val lectureState by viewModel.lectureState.collectAsStateWithLifecycle()
    val flashcardsState by viewModel.flashcardsState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val subjects by viewModel.subjectsState.collectAsStateWithLifecycle()
    val isStreamingChat by viewModel.isStreamingChat.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var quickAskText by remember { mutableStateOf("") }
    val sakugaToastState = rememberSakugaToastState()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            sakugaToastState.show(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler { onBack() }

    val currentLecture = (lectureState as? UiState.Success)?.data
    val firstFlashcard = (flashcardsState as? UiState.Success)?.data?.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateAbyss)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Screen 4 Top Bar: < Back chevron | Bookmark icon + ••• menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back to library",
                            tint = ChalkWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    if (currentLecture != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    viewModel.togglePinned()
                                    sakugaToastState.show(
                                        if (currentLecture.pinned) "Removed bookmark" else "Saved"
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentLecture.pinned) Icons.Rounded.Bookmark
                                    else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (currentLecture.pinned) "Bookmarked" else "Bookmark",
                                    tint = if (currentLecture.pinned) ElectricIndigoLight else ChalkWhite
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier.testTag("studio_overflow_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "Notebook options",
                                        tint = ChalkWhite
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                    containerColor = SlateSurfaceHigh
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Edit title, folder & tags") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showEditDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Delete notebook",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showDeleteDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                // Screen 4 Persistent Bottom "Ask your lecture..." Bar (shown on Notes/Flashcards/MindMap tabs)
                AnimatedVisibility(visible = currentLecture != null && selectedTab != 3) {
                    Surface(
                        color = SlateAbyss.copy(alpha = 0.94f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SlateSurface,
                                border = BorderStroke(
                                    1.dp,
                                    Brush.horizontalGradient(
                                        listOf(
                                            ElectricIndigo.copy(alpha = 0.45f),
                                            SlateOutline
                                        )
                                    )
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp)
                                    .height(52.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 16.dp, end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricIndigoLight,
                                        modifier = Modifier.size(18.dp)
                                    )

                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (quickAskText.isEmpty()) {
                                            Text(
                                                text = "Ask your lecture…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedSlate
                                            )
                                        }
                                        BasicTextField(
                                            value = quickAskText,
                                            onValueChange = { quickAskText = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = ChalkWhite
                                            ),
                                            cursorBrush = SolidColor(ElectricIndigoLight),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = OrbPurple.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, ElectricIndigoLight.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val q = quickAskText.trim()
                                                if (q.isNotEmpty()) {
                                                    quickAskText = ""
                                                    selectedTab = 3
                                                    viewModel.sendChatQuestion(q)
                                                } else {
                                                    selectedTab = 3
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Ask lecture",
                                                tint = ChalkWhite,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    when (val state = lectureState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = LuminousCyan)
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is UiState.Success -> {
                            val lecture = state.data
                            if (lecture == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "This lecture notebook could not be found.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MutedSlate
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Screen 4 Hero Header: Title + Subtitle + Pill Tabs
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = lecture.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = ChalkWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = ElectricIndigoLight,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${lecture.subjectName.ifBlank { "LECTURE" }.uppercase()}  ·  JUST NOW",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MutedSlate
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Segmented Pill Tab Bar matching Screen 4: Notes | Flashcards | Mind Map | Q&A
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = SlateSurface,
                                            border = BorderStroke(1.dp, SlateOutline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                STUDIO_PILL_TABS.forEachIndexed { idx, tab ->
                                                    val isSelected = selectedTab == idx
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(36.dp)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .then(
                                                                if (isSelected) {
                                                                    Modifier.background(
                                                                        brush = Brush.horizontalGradient(
                                                                            listOf(OrbPurple, ElectricIndigo)
                                                                        ),
                                                                        shape = RoundedCornerShape(999.dp)
                                                                    )
                                                                } else {
                                                                    Modifier
                                                                }
                                                            )
                                                            .clickable { selectedTab = idx }
                                                            .testTag(tab.testTag),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = tab.title,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) ChalkWhite else MutedSlate,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                    }

                                    // Active Tab Content
                                    Box(modifier = Modifier.weight(1f)) {
                                        when (selectedTab) {
                                            0 -> StudioNotesTab(
                                                lecture = lecture,
                                                previewFlashcard = firstFlashcard,
                                                onOpenFlashcards = { selectedTab = 1 }
                                            )
                                            1 -> StudioFlashcardsTab(
                                                flashcardsState = flashcardsState,
                                                onSetMastery = { card, mastered ->
                                                    viewModel.setFlashcardMastery(card, mastered)
                                                    sakugaToastState.show(
                                                        if (mastered) "Saved mastery" else "Marked for review"
                                                    )
                                                },
                                                onAddFlashcard = { front, back, hint ->
                                                    viewModel.addFlashcard(front, back, hint)
                                                    sakugaToastState.show("Saved flashcard")
                                                },
                                                onDeleteFlashcard = { cardId ->
                                                    viewModel.deleteFlashcard(cardId)
                                                    sakugaToastState.show("Deleted flashcard")
                                                }
                                            )
                                            2 -> StudioMindMapTab(lecture = lecture)
                                            3 -> StudioChatTab(
                                                chatMessagesState = chatMessagesState,
                                                isStreaming = isStreamingChat,
                                                streamingReply = streamingReply,
                                                chatError = chatError,
                                                onSendQuestion = viewModel::sendChatQuestion,
                                                onClearChat = viewModel::clearChatHistory,
                                                onDismissError = viewModel::clearChatError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed Sakuga Toast Host
        SakugaToastHost(
            state = sakugaToastState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 84.dp)
        )
    }

    if (showEditDialog && currentLecture != null) {
        EditLectureDialog(
            lecture = currentLecture,
            subjects = subjects,
            onDismiss = { showEditDialog = false },
            onSave = { title, subjectId, subjectName, tags ->
                viewModel.updateLectureMetadata(
                    title = title,
                    subjectId = subjectId,
                    subjectName = subjectName,
                    tags = tags,
                    pinned = currentLecture.pinned
                )
                sakugaToastState.show("Saved")
                showEditDialog = false
            }
        )
    }

    if (showDeleteDialog && currentLecture != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SlateSurfaceHigh,
            title = { Text("Delete lecture notebook?") },
            text = {
                Text("This permanently deletes \"${currentLecture.title}\" and all synced flashcards and chat history.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteLecture(onDeleted = onBack)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EditLectureDialog(
    lecture: Lecture,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (title: String, subjectId: String, subjectName: String, tags: List<String>) -> Unit
) {
    var title by remember(lecture.id) { mutableStateOf(lecture.title) }
    var selectedSubjectId by remember(lecture.id) { mutableStateOf(lecture.subjectId) }
    var selectedSubjectName by remember(lecture.id) {
        mutableStateOf(lecture.subjectName.ifBlank { "General" })
    }
    var tagsInput by remember(lecture.id) { mutableStateOf(lecture.tags.joinToString(", ")) }
    val saveSakugaState = rememberSakugaButtonState()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurfaceHigh,
        title = { Text("Edit Notebook Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(140) },
                    label = { Text("Lecture Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "SUBJECT FOLDER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSubjectId.isBlank(),
                            onClick = {
                                selectedSubjectId = ""
                                selectedSubjectName = "General"
                            },
                            label = { Text("General") }
                        )
                    }
                    items(subjects, key = { it.id }) { subject ->
                        FilterChip(
                            selected = selectedSubjectId == subject.id,
                            onClick = {
                                selectedSubjectId = subject.id
                                selectedSubjectName = subject.name
                            },
                            label = { Text(subject.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it.take(160) },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            SakugaButton(
                text = "Save",
                state = saveSakugaState,
                enabled = title.trim().isNotEmpty(),
                autoDoneOnClick = true,
                onClick = {
                    val parsedTags = tagsInput
                        .split(",", "#")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotEmpty() }
                    onSave(title.trim(), selectedSubjectId, selectedSubjectName, parsedTags)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
