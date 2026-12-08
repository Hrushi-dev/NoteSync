package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Lecture
import com.example.data.Subject
import com.example.data.UiState
import com.example.ui.components.SakugaButton
import com.example.ui.components.SakugaToastHost
import com.example.ui.components.SakugaVariant
import com.example.ui.components.rememberSakugaButtonState
import com.example.ui.components.rememberSakugaToastState
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CyanToVioletGradient
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.RecordBannerGradient
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateOutlineVariant
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.SubjectPaletteHexes
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.LibraryViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    userDisplayName: String,
    userEmail: String,
    isGuest: Boolean = false,
    onOpenCapture: (subjectId: String?, subjectName: String?) -> Unit,
    onOpenLecture: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val filteredLecturesState by viewModel.filteredLectures.collectAsStateWithLifecycle()
    val allLecturesState by viewModel.lecturesState.collectAsStateWithLifecycle()
    val selectedSubjectId by viewModel.selectedSubjectId.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val availableTags by viewModel.availableTags.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val sakugaToastState = rememberSakugaToastState()
    var activeBottomTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Home, 1 = Library
    var showNewSubjectDialog by remember { mutableStateOf(false) }
    var subjectToDelete by remember { mutableStateOf<Subject?>(null) }
    var lectureToDelete by remember { mutableStateOf<Lecture?>(null) }
    var showAccountMenu by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            sakugaToastState.show(msg)
            viewModel.clearSnackbar()
        }
    }

    val subjects = (subjectsState as? UiState.Success)?.data ?: emptyList()
    val allLectures = (allLecturesState as? UiState.Success)?.data ?: emptyList()
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateAbyss)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NoteSyncDashboardBottomBar(
                    selectedTab = activeBottomTab,
                    onSelectTab = { tab ->
                        if (tab == 2) {
                            showAccountMenu = true
                        } else {
                            activeBottomTab = tab
                        }
                    },
                    onRecordClick = {
                        val activeSubject = selectedSubjectId?.let { subjectMap[it] }
                        onOpenCapture(activeSubject?.id, activeSubject?.name)
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 14.dp,
                        bottom = 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Greeting Header ("Good evening,\nStudent" + Crown + Notification Bell)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Good evening,",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MutedSlate
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isGuest) "Guest" else userDisplayName.ifBlank { "Student" },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = ChalkWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricIndigo,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = SlateSurface,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .clickable { showAccountMenu = true }
                                        .testTag("account_menu_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsNone,
                                            contentDescription = "Account and status",
                                            tint = ChalkWhite,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 10.dp, end = 11.dp)
                                                .size(7.dp)
                                                .background(
                                                    if (isGuest) WarmAmber else RoseError,
                                                    CircleShape
                                                )
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showAccountMenu,
                                    onDismissRequest = { showAccountMenu = false },
                                    containerColor = SlateSurfaceHigh
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = if (isGuest) "Guest Session" else userDisplayName.ifBlank { "Student" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ChalkWhite
                                        )
                                        Text(
                                            text = if (isGuest) "Volatile memory (not saved)" else userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSlate
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (isGuest) "Exit Guest / Sign In"
                                                else stringResource(R.string.sign_out)
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isGuest) Icons.AutoMirrored.Rounded.Login
                                                else Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            onSignOut()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Volatile Guest Banner when in Guest Mode
                    if (isGuest) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SlateSurface,
                                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guest_mode_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "VOLATILE GUEST MODE",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmAmber
                                        )
                                        Text(
                                            text = "History is kept in memory only and clears when you exit.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSlate
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, SlateOutline),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Sign in",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ChalkWhite
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Section Title: "Your study space"
                    item {
                        Text(
                            text = "Your study space",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 3. "Continue learning" Hero Card (matches Screen 2 top card)
                    item {
                        val featuredLecture = allLectures.firstOrNull()
                        ContinueLearningHeroCard(
                            lecture = featuredLecture,
                            onClick = {
                                if (featuredLecture != null) {
                                    onOpenLecture(featuredLecture.id)
                                } else {
                                    val activeSubject = selectedSubjectId?.let { subjectMap[it] }
                                    onOpenCapture(activeSubject?.id, activeSubject?.name)
                                }
                            }
                        )
                    }

                    // 4. "Record a lecture" Prominent Electric Violet-Cyan Gradient Banner
                    item {
                        RecordLectureBannerCard(
                            onClick = {
                                val activeSubject = selectedSubjectId?.let { subjectMap[it] }
                                onOpenCapture(activeSubject?.id, activeSubject?.name)
                            },
                            modifier = Modifier.testTag("record_lecture_fab")
                        )
                    }

                    // 5. Search & Subject Folder Controls (always available, expanded when Library tab is active)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AnimatedVisibility(visible = activeBottomTab == 1 || searchQuery.isNotBlank()) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = viewModel::updateSearchQuery,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.search_lectures_hint),
                                            color = MutedSlate
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Search",
                                            tint = MutedSlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Clear search",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = SlateSurface,
                                        unfocusedContainerColor = SlateSurface,
                                        focusedBorderColor = ElectricIndigo,
                                        unfocusedBorderColor = SlateOutline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("library_search_input")
                                )
                            }

                            // Compact Subject Folder Pill Strip
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    val isAll = selectedSubjectId == null
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isAll) ElectricIndigo.copy(alpha = 0.24f) else SlateSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isAll) ElectricIndigo else SlateOutline
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { viewModel.selectSubject(null) }
                                    ) {
                                        Text(
                                            text = "All (${allLectures.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isAll) ChalkWhite else MutedSlate,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                items(subjects, key = { it.id }) { subject ->
                                    val isSelected = selectedSubjectId == subject.id
                                    val accent = parseHexColor(subject.colorHex)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isSelected) accent.copy(alpha = 0.24f) else SlateSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) accent else SlateOutline
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { viewModel.selectSubject(subject.id) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(
                                                start = 14.dp,
                                                end = if (isSelected) 8.dp else 14.dp,
                                                top = 8.dp,
                                                bottom = 8.dp
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(accent, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = subject.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) ChalkWhite else MutedSlate
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Delete subject ${subject.name}",
                                                    tint = MutedSlate,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { subjectToDelete = subject }
                                                )
                                            }
                                        }
                                    }
                                }

                                item {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SlateSurface,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { showNewSubjectDialog = true }
                                            .testTag("add_subject_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = LuminousCyan,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.new_subject),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ChalkWhite
                                            )
                                        }
                                    }
                                }
                            }

                            if (availableTags.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(availableTags, key = { it }) { tag ->
                                        val isSelected = selectedTag == tag
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.selectTag(tag) },
                                            label = {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricIndigo.copy(alpha = 0.22f),
                                                selectedLabelColor = ChalkWhite,
                                                containerColor = SlateSurface,
                                                labelColor = MutedSlate
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. "Recent notebooks" Section Header + "See all ->"
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Recent notebooks",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChalkWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        activeBottomTab = if (activeBottomTab == 0) 1 else 0
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (activeBottomTab == 1) "Collapse" else "See all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MutedSlate
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MutedSlate,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // 7. Notebooks List matching Screen 2 glass cards
                    when (val state = filteredLecturesState) {
                        is UiState.Loading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = ElectricIndigo, strokeWidth = 2.dp)
                                }
                            }
                        }
                        is UiState.Error -> {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                item {
                                    EmptyLibraryCard(
                                        isFiltered = selectedSubjectId != null ||
                                            selectedTag != null ||
                                            searchQuery.isNotBlank(),
                                        onClearFilters = {
                                            viewModel.selectSubject(null)
                                            viewModel.selectTag(null)
                                            viewModel.updateSearchQuery("")
                                        },
                                        onStartCapture = {
                                            val activeSubject = selectedSubjectId?.let { subjectMap[it] }
                                            onOpenCapture(activeSubject?.id, activeSubject?.name)
                                        }
                                    )
                                }
                            } else {
                                items(state.data, key = { it.id }) { lecture ->
                                    val subjectColor = subjectMap[lecture.subjectId]
                                        ?.let { parseHexColor(it.colorHex) }
                                        ?: ElectricIndigo
                                    RecentNotebookRowCard(
                                        lecture = lecture,
                                        accentColor = subjectColor,
                                        onClick = { onOpenLecture(lecture.id) },
                                        onTogglePin = {
                                            viewModel.toggleLecturePin(lecture)
                                            sakugaToastState.show(
                                                if (lecture.pinned) "Unpinned" else "Saved to pinned"
                                            )
                                        },
                                        onDeleteClick = { lectureToDelete = lecture }
                                    )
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
                .padding(bottom = 72.dp)
        )
    }

    if (showNewSubjectDialog) {
        CreateSubjectDialog(
            onDismiss = { showNewSubjectDialog = false },
            onConfirm = { name, code, hex ->
                viewModel.createSubject(name, code, hex)
                sakugaToastState.show("Saved subject folder")
                showNewSubjectDialog = false
            }
        )
    }

    subjectToDelete?.let { subject ->
        AlertDialog(
            onDismissRequest = { subjectToDelete = null },
            containerColor = SlateSurfaceHigh,
            title = { Text("Remove subject folder?") },
            text = {
                Text(
                    "\"${subject.name}\" will be removed. Your lectures inside it will stay in All Lectures."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSubject(subject)
                        sakugaToastState.show("Removed subject")
                        subjectToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { subjectToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    lectureToDelete?.let { lecture ->
        AlertDialog(
            onDismissRequest = { lectureToDelete = null },
            containerColor = SlateSurfaceHigh,
            title = { Text("Delete lecture notebook?") },
            text = {
                Text(
                    "This permanently deletes \"${lecture.title}\", its flashcards, and its chat history."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteLecture(lecture)
                        sakugaToastState.show("Notebook deleted")
                        lectureToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { lectureToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Screen 2 "Continue learning" Hero Card with top-left pill badge, top-right neural constellation,
 * subject + lecture title, glowing violet progress bar, and circular arrow button.
 */
@Composable
private fun ContinueLearningHeroCard(
    lecture: Lecture?,
    onClick: () -> Unit
) {
    val progress = remember(lecture) {
        if (lecture == null) {
            0.42f
        } else if (lecture.flashcardCount > 0) {
            (lecture.masteredCount.toFloat() / lecture.flashcardCount.toFloat()).coerceIn(0.25f, 1f)
        } else {
            0.65f
        }
    }

    val processedSubtitle = remember(lecture) {
        if (lecture == null) {
            "Ready to capture your first lecture"
        } else {
            val mins = (lecture.durationSeconds / 60).coerceAtLeast(1)
            "${mins} min processed"
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SlateSurface,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    ElectricIndigo.copy(alpha = 0.45f),
                    SlateOutline,
                    LuminousCyan.copy(alpha = 0.30f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // "▶ Continue learning" pill badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SlateSurfaceHigh,
                    border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = LuminousCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Continue learning",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChalkWhite
                        )
                    }
                }

                // Title: Subject · Lecture Title
                Text(
                    text = buildAnnotatedString {
                        val subjectPart = lecture?.subjectName?.ifBlank { "Neural Networks" } ?: "Neural Networks"
                        val titlePart = lecture?.title ?: "Start Lecture 01"
                        withStyle(SpanStyle(color = ChalkWhite, fontWeight = FontWeight.Bold)) {
                            append(subjectPart)
                        }
                        withStyle(SpanStyle(color = MutedSlate, fontWeight = FontWeight.Normal)) {
                            append(" · $titlePart")
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Progress bar + "18 min processed" + circular arrow button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Gradient progress track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SlateSurfaceHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CyanToVioletGradient)
                            )
                        }

                        Text(
                            text = processedSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = SlateSurfaceHigh,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open notebook",
                                tint = ChalkWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen 2 "Record a lecture / Capture. Process. Learn." vibrant electric violet-to-blue card
 * with concentric acoustic rings.
 */
@Composable
private fun RecordLectureBannerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(brush = RecordBannerGradient)
            .clickable(onClick = onClick)
    ) {
        // Subtle concentric acoustic wave rings matching Screen 2 banner
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            for (r in listOf(0.28f, 0.42f, 0.56f, 0.72f)) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.width * r,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Record a lecture",
                        tint = ChalkWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "Record a lecture",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChalkWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Capture. Process. Learn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkWhite.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * Screen 2 Recent Notebook row card with left violet/cyan icon badge, title, metadata subtitle,
 * right thumbnail preview, pin/delete actions, and chevron.
 */
@Composable
private fun RecentNotebookRowCard(
    lecture: Lecture,
    accentColor: Color,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateLabel = remember(lecture.createdAt, lecture.updatedAt) {
        val ts = lecture.createdAt ?: lecture.updatedAt
        ts?.toDate()?.let {
            SimpleDateFormat("MMM d", Locale.getDefault()).format(it)
        } ?: "Just now"
    }

    val pagesCount = remember(lecture) {
        (lecture.noteSections.size * 2 + lecture.formulas.size + lecture.definitions.size).coerceAtLeast(4)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateSurface,
        border = BorderStroke(
            1.dp,
            if (lecture.pinned) ElectricIndigo.copy(alpha = 0.65f) else SlateOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("lecture_card_${lecture.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left rounded icon badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (lecture.mindMapNodes.isNotEmpty()) Icons.Rounded.Hub
                        else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Center title + metadata subtitle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = lecture.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalkWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateLabel · $pagesCount pages" +
                        if (lecture.wordCorrections.isNotEmpty()) " · ${lecture.wordCorrections.size} fixes" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (lecture.pinned) "Unpin lecture" else "Pin lecture",
                    tint = if (lecture.pinned) ElectricIndigoLight else MutedSlate.copy(alpha = 0.6f),
                    modifier = Modifier.size(15.dp)
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete lecture",
                    tint = MutedSlate.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MutedSlate,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Screen 2 Bottom Navigation Bar:
 * Home | Library | Elevated Violet Circle Mic Button | Profile
 */
@Composable
private fun NoteSyncDashboardBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onRecordClick: () -> Unit
) {
    Surface(
        color = SlateSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(
                icon = Icons.Rounded.Home,
                label = "Home",
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) }
            )

            BottomNavItem(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                label = "Library",
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) }
            )

            // Center Elevated Violet Circle Mic Button
            Surface(
                shape = CircleShape,
                color = OrbPurple.copy(alpha = 0.25f),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(LuminousCyan, OrbPurple))
                ),
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRecordClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Record lecture",
                        tint = ElectricIndigoLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            BottomNavItem(
                icon = Icons.Rounded.PersonOutline,
                label = "Profile",
                selected = false,
                onClick = { onSelectTab(2) }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) ElectricIndigoLight else MutedSlate,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ElectricIndigoLight else MutedSlate
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    isFiltered: Boolean,
    onClearFilters: () -> Unit,
    onStartCapture: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isFiltered) "No matching notebooks" else "No lecture notebooks yet",
                style = MaterialTheme.typography.titleLarge,
                color = ChalkWhite
            )
            Text(
                text = if (isFiltered) {
                    "Clear your active search query or subject filter to view all notebooks."
                } else {
                    "Start a voice recording during class or attach a whiteboard snapshot. NoteSync repairs misheard terms and builds your study pack."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )

            if (isFiltered) {
                SakugaButton(
                    text = "Reset filters",
                    variant = SakugaVariant.Secondary,
                    onClick = onClearFilters
                )
            } else {
                SakugaButton(
                    text = "Record first lecture",
                    variant = SakugaVariant.Primary,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = ChalkWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = onStartCapture
                )
            }
        }
    }
}

@Composable
private fun CreateSubjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, courseCode: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var courseCode by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(SubjectPaletteHexes.first()) }
    val createBtnState = rememberSakugaButtonState()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurfaceHigh,
        title = {
            Text(
                text = "New Subject Folder",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Subject Name") },
                    placeholder = { Text("e.g., Neural Networks") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input")
                )
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it.take(20) },
                    label = { Text("Course Code (optional)") },
                    placeholder = { Text("e.g., CS 231N") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "ACCENT COLOR",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SubjectPaletteHexes.take(6).forEach { hex ->
                        val color = parseHexColor(hex)
                        val isSelected = selectedHex == hex
                        Surface(
                            shape = CircleShape,
                            color = color,
                            border = if (isSelected) BorderStroke(2.dp, Color.White) else null,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { selectedHex = hex }
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            SakugaButton(
                text = "Create",
                state = createBtnState,
                enabled = name.trim().isNotEmpty(),
                autoDoneOnClick = true,
                onClick = { onConfirm(name.trim(), courseCode.trim(), selectedHex) },
                modifier = Modifier.testTag("confirm_create_subject")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSlate)
            }
        }
    )
}

fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        ElectricIndigo
    }
}

fun formatDurationShort(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}
