package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.capture.VoiceCaptureManager
import com.example.capture.WhiteboardImageUtils
import com.example.data.Subject
import com.example.ui.components.NoteSyncLogoMark
import com.example.ui.components.NoteSyncSymmetricWaveform
import com.example.ui.components.SakugaButton
import com.example.ui.components.SakugaToastHost
import com.example.ui.components.SakugaVariant
import com.example.ui.components.rememberSakugaButtonState
import com.example.ui.components.rememberSakugaToastState
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.CaptureViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CaptureScreen(
    viewModel: CaptureViewModel,
    subjects: List<Subject>,
    initialSubjectId: String?,
    initialSubjectName: String?,
    onBack: () -> Unit,
    onLectureCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val finishSakugaState = rememberSakugaButtonState()
    val sakugaToastState = rememberSakugaToastState()
    var showManualEditor by remember { mutableStateOf(false) }
    var showBoardDrawer by remember { mutableStateOf(false) }

    LaunchedEffect(initialSubjectId, initialSubjectName) {
        if (!initialSubjectId.isNullOrBlank()) {
            viewModel.setSubject(initialSubjectId, initialSubjectName ?: "General")
        }
    }

    val voiceManager = remember(context) {
        VoiceCaptureManager(
            context = context.applicationContext,
            onFinalSegment = { segment -> viewModel.appendSpokenSegment(segment) },
            onPartialText = { partial -> viewModel.setPartialTranscript(partial) },
            onStatusError = { msg -> viewModel.setStatusBanner(msg) }
        )
    }

    val isListening by voiceManager.isListening.collectAsStateWithLifecycle()
    val rmsLevel by voiceManager.rmsLevel.collectAsStateWithLifecycle()

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.destroy() }
    }

    LaunchedEffect(isListening) {
        while (isListening) {
            delay(1000L)
            viewModel.incrementDuration()
        }
    }

    BackHandler(enabled = !uiState.isProcessing) {
        voiceManager.stopListening()
        onBack()
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setStatusBanner(null)
            voiceManager.startListening()
        } else {
            showManualEditor = true
            viewModel.setStatusBanner(
                "Microphone permission denied. Type or paste lecture notes below, or attach whiteboard photos."
            )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addWhiteboardUri(uri)
            sakugaToastState.show("Saved board scan")
        }
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (success && captured != null) {
            viewModel.addWhiteboardUri(captured)
            sakugaToastState.show("Saved board scan")
        }
    }

    val cursorTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    val canFinish = !uiState.isProcessing &&
        (uiState.rawTranscript.isNotBlank() ||
            uiState.partialTranscript.isNotBlank() ||
            uiState.whiteboardUris.isNotEmpty())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateAbyss)
    ) {
        // Bottom ambient cyan-violet horizon glow matching Screen 3
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to LuminousCyan.copy(alpha = 0.22f),
                    0.5f to OrbPurple.copy(alpha = 0.10f),
                    1.0f to Color.Transparent,
                    center = Offset(w * 0.5f, h * 1.05f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.5f, h * 1.05f)
            )
            val arc = Path().apply {
                moveTo(0f, h * 0.88f)
                quadraticTo(w * 0.5f, h * 0.48f, w, h * 0.88f)
            }
            drawPath(
                path = arc,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        LuminousCyan.copy(alpha = 0.45f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Screen 3 Header: Close X | Recording lecture pill | AI Cleanup ON badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Circular X button
                    Surface(
                        shape = CircleShape,
                        color = SlateSurface,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !uiState.isProcessing) {
                                voiceManager.stopListening()
                                onBack()
                            }
                            .testTag("capture_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close recording",
                                tint = ChalkWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Center status pill: "● Recording lecture"
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SlateSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isListening) RoseError.copy(alpha = 0.5f) else SlateOutline
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening) RoseError else ElectricIndigo)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isListening) "Recording lecture" else "Ready to record",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChalkWhite
                            )
                        }
                    }

                    // Right badge: "✨ AI Cleanup ON"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A2422),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "AI\nCleanup",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp
                                    ),
                                    color = ChalkWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "ON",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                // Screen 3 Bottom Controls: Circular Pause/Record button + Pill Finish button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 28.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Left: Circular Pause / Record button with subtle concentric rings
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.45f)),
                                modifier = Modifier.size(82.dp)
                            ) {}

                            Surface(
                                shape = CircleShape,
                                color = SlateSurface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isListening) ElectricIndigo else LuminousCyan.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (isListening) {
                                            voiceManager.stopListening()
                                            sakugaToastState.show("Recording paused")
                                        } else {
                                            val hasPermission = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPermission) {
                                                voiceManager.startListening()
                                            } else {
                                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    }
                                    .testTag("toggle_voice_capture_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Rounded.Pause else Icons.Rounded.Mic,
                                        contentDescription = if (isListening) "Pause recording" else "Start recording",
                                        tint = ChalkWhite,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isListening) "Pause" else "Record",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkWhite
                        )
                    }

                    // Right: Pill-shaped crimson-bordered Sakuga Finish button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SakugaButton(
                            text = if (uiState.isProcessing) "Processing…" else "Finish",
                            state = finishSakugaState,
                            variant = SakugaVariant.Danger,
                            enabled = canFinish,
                            isLoading = uiState.isProcessing,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(RoseError)
                                )
                            },
                            onClick = {
                                voiceManager.stopListening()
                                viewModel.processLecture(context) { newLectureId ->
                                    finishSakugaState.done()
                                    sakugaToastState.show("Saved")
                                    scope.launch {
                                        delay(280L)
                                        onLectureCreated(newLectureId)
                                    }
                                }
                            },
                            modifier = Modifier
                                .width(136.dp)
                                .height(68.dp)
                                .testTag("process_lecture_button")
                        )

                        Text(
                            text = "Finish",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkWhite
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .widthIn(max = 620.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Large Centered Timer ("00:42:18") + Symmetric Soundwave
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = formatTimerHhMmSs(uiState.durationSeconds),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 1.5.sp
                        ),
                        color = ChalkWhite
                    )

                    NoteSyncSymmetricWaveform(
                        isListening = isListening,
                        rmsLevel = rmsLevel,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // 2. Live Transcription Glass Card (matches Screen 3 center card)
                val liveDisplayTranscript = remember(uiState.rawTranscript, uiState.partialTranscript) {
                    buildString {
                        if (uiState.rawTranscript.isNotBlank()) {
                            append(uiState.rawTranscript.trim())
                        }
                        if (uiState.partialTranscript.isNotBlank()) {
                            if (isNotEmpty()) append(" ")
                            append(uiState.partialTranscript.trim())
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SlateSurface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                ElectricIndigo.copy(alpha = 0.45f),
                                SlateOutline,
                                LuminousCyan.copy(alpha = 0.35f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { showManualEditor = !showManualEditor }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NoteSyncLogoMark(
                                size = 28.dp,
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildAnnotatedString {
                                        val shown = if (liveDisplayTranscript.isNotBlank()) {
                                            liveDisplayTranscript.takeLast(180)
                                        } else {
                                            "A convolution applies a filter across the input… (Tap Record or type your lecture notes here)"
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = if (liveDisplayTranscript.isNotBlank()) ChalkWhite
                                                else ChalkWhite.copy(alpha = 0.78f)
                                            )
                                        ) {
                                            append(shown)
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = ElectricIndigo.copy(alpha = cursorAlpha),
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(" |")
                                        }
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        lineHeight = 25.sp
                                    )
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Edit transcript",
                                tint = MutedSlate,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Always keep the editable transcript field accessible for typing/pasting & automated tests
                        AnimatedVisibility(visible = showManualEditor || !isListening) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = uiState.rawTranscript,
                                    onValueChange = viewModel::updateRawTranscript,
                                    label = { Text("Live Transcript & Classroom Notes") },
                                    placeholder = {
                                        Text("Type or paste classroom notes here, or use live microphone recording…")
                                    },
                                    minLines = 3,
                                    maxLines = 6,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = SlateSurfaceHigh,
                                        unfocusedContainerColor = SlateSurfaceHigh,
                                        focusedBorderColor = ElectricIndigo,
                                        unfocusedBorderColor = SlateOutline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("capture_transcript_input")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = uiState.titleHint,
                                        onValueChange = viewModel::updateTitleHint,
                                        label = { Text("Lecture Title (optional)") },
                                        placeholder = { Text("Convolutional Neural Networks") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = SlateSurfaceHigh,
                                            unfocusedContainerColor = SlateSurfaceHigh,
                                            focusedBorderColor = ElectricIndigo,
                                            unfocusedBorderColor = SlateOutline
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = uiState.tagsText,
                                        onValueChange = viewModel::updateTagsText,
                                        label = { Text("Tags") },
                                        placeholder = { Text("cnn, lecture04") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = SlateSurfaceHigh,
                                            unfocusedContainerColor = SlateSurfaceHigh,
                                            focusedBorderColor = ElectricIndigo,
                                            unfocusedBorderColor = SlateOutline
                                        ),
                                        modifier = Modifier.weight(0.75f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Board Scan Card matching Screen 3 ("Board scan / Detected >")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SlateSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showBoardDrawer = !showBoardDrawer }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Left: Board thumbnail or schematic preview matching Screen 3
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFD6D3CD),
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.size(width = 68.dp, height = 52.dp)
                            ) {
                                val firstUri = uiState.whiteboardUris.firstOrNull()
                                if (firstUri != null) {
                                    AsyncImage(
                                        model = firstUri,
                                        contentDescription = "Board scan preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(7.dp)
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val tri = Path().apply {
                                            moveTo(w * 0.5f, h * 0.1f)
                                            lineTo(w * 0.14f, h * 0.88f)
                                            lineTo(w * 0.86f, h * 0.88f)
                                            close()
                                        }
                                        drawPath(
                                            path = tri,
                                            color = Color(0xFF2B2D38),
                                            style = Stroke(width = 1.4.dp.toPx())
                                        )
                                        drawLine(
                                            color = Color(0xFF4B5563),
                                            start = Offset(w * 0.5f, h * 0.1f),
                                            end = Offset(w * 0.5f, h * 0.88f),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Board scan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChalkWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (uiState.whiteboardUris.isNotEmpty()) EmeraldSuccess
                                        else LuminousCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (uiState.whiteboardUris.isNotEmpty()) {
                                            "Detected (${uiState.whiteboardUris.size} attached)"
                                        } else {
                                            "Ready · Tap to snap or upload board"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Expand board scan options",
                                tint = MutedSlate,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Camera & Photo Library buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SakugaButton(
                                text = "Snap Board",
                                variant = SakugaVariant.Secondary,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = null,
                                        tint = LuminousCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    val uri = WhiteboardImageUtils.createTempCameraUri(context)
                                    pendingCameraUri = uri
                                    cameraCaptureLauncher.launch(uri)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("capture_camera_button")
                            )

                            SakugaButton(
                                text = "From Gallery",
                                variant = SakugaVariant.Secondary,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = ElectricIndigoLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("capture_gallery_button")
                            )
                        }

                        if (uiState.whiteboardUris.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(top = 4.dp)
                            ) {
                                items(uiState.whiteboardUris, key = { it.toString() }) { uri ->
                                    Box(
                                        modifier = Modifier
                                            .size(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = "Attached whiteboard photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = SlateAbyss.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.removeWhiteboardUri(uri) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove whiteboard photo",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Compact Subject Folder Context Pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        val selected = uiState.subjectId.isBlank()
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setSubject("", "General") },
                            label = { Text("General") },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricIndigo.copy(alpha = 0.24f),
                                selectedLabelColor = ChalkWhite,
                                containerColor = SlateSurface,
                                labelColor = MutedSlate
                            )
                        )
                    }
                    items(subjects, key = { it.id }) { subject ->
                        val selected = uiState.subjectId == subject.id
                        val accent = parseHexColor(subject.colorHex)
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setSubject(subject.id, subject.name) },
                            label = { Text(subject.name) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = ChalkWhite,
                                containerColor = SlateSurface,
                                labelColor = MutedSlate
                            )
                        )
                    }
                }

                // Status & Error Banners
                uiState.statusBanner?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmAmber,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                uiState.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Full-screen AI Processing Overlay
            if (uiState.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SlateAbyss.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = SlateSurface),
                        border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 360.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = LuminousCyan,
                                trackColor = SlateSurfaceHigh,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Understanding Lecture…",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChalkWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.processingStage.ifBlank { "Analyzing lecture with Gemini…" },
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminousCyan
                            )
                            Text(
                                text = "Cleaning up misheard terminology, extracting board equations, and building your study pack.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Fixed Sakuga Toast status region
        SakugaToastHost(
            state = sakugaToastState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 108.dp)
        )
    }
}

private fun formatTimerHhMmSs(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return "%02d:%02d:%02d".format(hrs, mins, secs)
}
