package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Flashcard
import com.example.data.UiState
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.WarmAmber

@Composable
fun StudioFlashcardsTab(
    flashcardsState: UiState<List<Flashcard>>,
    onSetMastery: (Flashcard, Boolean) -> Unit,
    onAddFlashcard: (front: String, back: String, hint: String) -> Unit,
    onDeleteFlashcard: (Flashcard) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    when (flashcardsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LuminousCyan)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = flashcardsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        is UiState.Success -> {
            val cards = flashcardsState.data
            var shuffledIds by remember { mutableStateOf<List<String>?>(null) }
            val orderedCards = remember(cards, shuffledIds) {
                val ids = shuffledIds
                if (ids == null) cards
                else {
                    val map = cards.associateBy { it.id }
                    ids.mapNotNull { map[it] } + cards.filterNot { it.id in ids }
                }
            }

            var currentIndex by remember { mutableIntStateOf(0) }
            var flipped by remember { mutableStateOf(false) }
            var showHint by remember { mutableStateOf(false) }

            LaunchedEffect(orderedCards.size) {
                if (orderedCards.isNotEmpty() && currentIndex >= orderedCards.size) {
                    currentIndex = orderedCards.lastIndex
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header & Mastery Bar
                val masteredCount = cards.count { it.mastered }
                val progress = if (cards.isEmpty()) 0f else masteredCount.toFloat() / cards.size.toFloat()

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "MASTERY PROGRESS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$masteredCount of ${cards.size} cards mastered",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EmeraldSuccess
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        shuffledIds = cards.map { it.id }.shuffled()
                                        currentIndex = 0
                                        flipped = false
                                        showHint = false
                                    },
                                    enabled = cards.size > 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle deck",
                                        tint = LuminousCyan
                                    )
                                }
                                IconButton(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier.testTag("add_flashcard_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add flashcard",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = EmeraldSuccess,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                if (orderedCards.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No flashcards yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Create your own active-recall study card for this lecture.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { showAddDialog = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Flashcard")
                            }
                        }
                    }
                } else {
                    val activeCard = orderedCards[currentIndex.coerceIn(0, orderedCards.lastIndex)]
                    val rotation by animateFloatAsState(
                        targetValue = if (flipped) 180f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "card_flip"
                    )
                    val density = LocalDensity.current.density

                    // 3D Flip Card
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (rotation <= 90f) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            }
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (activeCard.mastered) EmeraldSuccess.copy(alpha = 0.65f)
                            else if (rotation <= 90f) ElectricIndigo.copy(alpha = 0.55f)
                            else LuminousCyan.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .graphicsLayer {
                                rotationY = rotation
                                cameraDistance = 12f * density
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .clickable { flipped = !flipped }
                            .testTag("flashcard_flip_surface")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(22.dp)
                                .graphicsLayer {
                                    if (rotation > 90f) rotationY = 180f
                                }
                        ) {
                            val showingAnswer = rotation > 90f
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (showingAnswer) LuminousCyan.copy(alpha = 0.2f)
                                    else ElectricIndigo.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = if (showingAnswer) "ANSWER" else "QUESTION ${currentIndex + 1}/${orderedCards.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (showingAnswer) LuminousCyan else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (activeCard.mastered) {
                                        Surface(
                                            shape = CircleShape,
                                            color = EmeraldSuccess.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "MASTERED",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteFlashcard(activeCard) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete flashcard",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.Center)
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (showingAnswer) activeCard.back else activeCard.front,
                                    style = if (showingAnswer) MaterialTheme.typography.bodyLarge
                                    else MaterialTheme.typography.headlineSmall,
                                    fontWeight = if (showingAnswer) FontWeight.Medium else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showingAnswer) "Tap to flip back" else "Tap card to reveal answer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Optional Hint Pill
                    if (activeCard.hint.isNotBlank() && !flipped) {
                        if (showHint) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WarmAmber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = WarmAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = activeCard.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmAmber
                                    )
                                }
                            }
                        } else {
                            TextButton(
                                onClick = { showHint = true },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = WarmAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Show study hint", color = WarmAmber)
                            }
                        }
                    }

                    // Self-rating Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSetMastery(activeCard, false)
                                flipped = false
                                showHint = false
                                if (orderedCards.size > 1) {
                                    currentIndex = (currentIndex + 1) % orderedCards.size
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("flashcard_review_again_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Review Again", color = WarmAmber)
                        }

                        Button(
                            onClick = {
                                onSetMastery(activeCard, true)
                                flipped = false
                                showHint = false
                                if (orderedCards.size > 1) {
                                    currentIndex = (currentIndex + 1) % orderedCards.size
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccess,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("flashcard_mastered_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mastered", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Prev / Next Deck Navigator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                currentIndex = if (currentIndex == 0) orderedCards.lastIndex else currentIndex - 1
                                flipped = false
                                showHint = false
                            },
                            enabled = orderedCards.size > 1
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Previous")
                        }
                        Text(
                            text = "${currentIndex + 1} / ${orderedCards.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                currentIndex = (currentIndex + 1) % orderedCards.size
                                flipped = false
                                showHint = false
                            },
                            enabled = orderedCards.size > 1
                        ) {
                            Text("Next")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddFlashcardDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { front, back, hint ->
                onAddFlashcard(front, back, hint)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddFlashcardDialog(
    onDismiss: () -> Unit,
    onAdd: (front: String, back: String, hint: String) -> Unit
) {
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("New Flashcard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it.take(500) },
                    label = { Text("Front (Question / Term)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it.take(1500) },
                    label = { Text("Back (Answer)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it.take(300) },
                    label = { Text("Hint (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = front.trim().isNotEmpty() && back.trim().isNotEmpty(),
                onClick = { onAdd(front.trim(), back.trim(), hint.trim()) }
            ) {
                Text("Save Card", color = LuminousCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
