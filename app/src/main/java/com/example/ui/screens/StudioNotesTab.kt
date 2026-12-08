package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.DefinitionItem
import com.example.data.Flashcard
import com.example.data.FormulaItem
import com.example.data.Lecture
import com.example.data.NoteSection
import com.example.data.WordCorrection
import com.example.ui.components.SakugaButton
import com.example.ui.components.SakugaVariant
import com.example.ui.components.rememberSakugaButtonState
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateOutlineVariant
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.WarmAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioNotesTab(
    lecture: Lecture,
    previewFlashcard: Flashcard? = null,
    onOpenFlashcards: () -> Unit = {}
) {
    var showWordFixes by remember { mutableStateOf(true) }
    var showRawTranscript by remember { mutableStateOf(false) }
    var selectedTerm by remember { mutableStateOf<DefinitionItem?>(null) }
    var revealInlineAnswer by remember { mutableStateOf(false) }
    val revealSakugaState = rememberSakugaButtonState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. "💡 Core idea" Section matching Screen 4 top block
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = WarmAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Core idea",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkWhite,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = lecture.summary.ifBlank {
                        lecture.noteSections.firstOrNull()?.bullets?.firstOrNull()
                            ?: "Structured study notes compiled from classroom audio and board snapshots."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChalkWhite.copy(alpha = 0.88f),
                    modifier = Modifier.padding(start = 30.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = SlateOutlineVariant)
            }
        }

        // 2. "🪟 Formulas / How it works" Section matching Screen 4 formula block
        if (lecture.formulas.isNotEmpty()) {
            items(lecture.formulas) { formula ->
                FormulaShowcaseBlock(formula = formula)
            }
        }

        // 3. "🏷️ Key terms" Section matching Screen 4 pill chips
        if (lecture.definitions.isNotEmpty() || lecture.tags.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = ElectricIndigoLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Key terms",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        lecture.definitions.forEach { def ->
                            val isSelected = selectedTerm?.term == def.term
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) ElectricIndigo.copy(alpha = 0.25f) else SlateSurfaceHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ElectricIndigo else SlateOutline
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        selectedTerm = if (isSelected) null else def
                                    }
                            ) {
                                Text(
                                    text = def.term,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChalkWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (lecture.definitions.isEmpty()) {
                            lecture.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SlateSurfaceHigh,
                                    border = BorderStroke(1.dp, SlateOutline)
                                ) {
                                    Text(
                                        text = tag.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ChalkWhite,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = selectedTerm != null) {
                        selectedTerm?.let { activeDef ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SlateSurface,
                                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = activeDef.term,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = LuminousCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = activeDef.definition,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChalkWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Inline Flashcard Preview Card matching Screen 4 ("Reveal answer")
        item {
            val questionText = previewFlashcard?.front
                ?: lecture.examHighlights.firstOrNull()
                ?: "What is the key mechanism covered in ${lecture.title}?"
            val answerText = previewFlashcard?.back
                ?: lecture.summary.ifBlank { "Tap Flashcards above to practice active recall." }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SlateSurfaceHigh,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            OrbPurple.copy(alpha = 0.55f),
                            LuminousCyan.copy(alpha = 0.35f)
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    OrbPurple.copy(alpha = 0.18f),
                                    SlateSurface.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OrbPurple.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, OrbPurple.copy(alpha = 0.45f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Style,
                                    contentDescription = null,
                                    tint = ElectricIndigoLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = questionText,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(visible = revealInlineAnswer) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.dp, LuminousCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = answerText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChalkWhite,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        SakugaButton(
                            text = if (revealInlineAnswer) "Hide answer" else "Reveal answer",
                            state = revealSakugaState,
                            variant = SakugaVariant.Primary,
                            customBrush = Brush.horizontalGradient(
                                listOf(
                                    ElectricIndigo.copy(alpha = 0.75f),
                                    OrbPurple.copy(alpha = 0.85f)
                                )
                            ),
                            onClick = {
                                revealInlineAnswer = !revealInlineAnswer
                                if (revealInlineAnswer) {
                                    revealSakugaState.done()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(42.dp)
                        )
                    }
                }
            }
        }

        // 5. Structured Note Sections
        if (lecture.noteSections.isNotEmpty()) {
            items(lecture.noteSections) { section ->
                NoteSectionCard(section)
            }
        }

        // 6. Misheard Word Corrections Card
        if (lecture.wordCorrections.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    border = BorderStroke(1.dp, LuminousCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showWordFixes = !showWordFixes }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = LuminousCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${lecture.wordCorrections.size} Misheard Words Fixed",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LuminousCyan
                                    )
                                    Text(
                                        text = "Repaired automatically from speech context",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showWordFixes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle word fixes",
                                tint = MutedSlate
                            )
                        }

                        AnimatedVisibility(visible = showWordFixes) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                lecture.wordCorrections.forEachIndexed { idx, fix ->
                                    WordCorrectionRow(fix)
                                    if (idx < lecture.wordCorrections.lastIndex) {
                                        HorizontalDivider(color = SlateOutlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Collapsible Original Raw Transcript
        if (lecture.rawTranscript.isNotBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showRawTranscript = !showRawTranscript }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = MutedSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Original Raw Transcript",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MutedSlate
                                )
                            }
                            Icon(
                                imageVector = if (showRawTranscript) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle raw transcript",
                                tint = MutedSlate
                            )
                        }
                        AnimatedVisibility(visible = showRawTranscript) {
                            Text(
                                text = lecture.rawTranscript,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(28.dp)) }
    }
}

@Composable
private fun FormulaShowcaseBlock(formula: FormulaItem) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GridOn,
                contentDescription = null,
                tint = ElectricIndigoLight,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = formula.label.ifBlank { "Key formula" },
                style = MaterialTheme.typography.titleMedium,
                color = ChalkWhite,
                fontWeight = FontWeight.Bold
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SlateSurfaceHigh,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formula.expression,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalkWhite,
                    textAlign = TextAlign.Center
                )
                if (formula.explanation.isNotBlank()) {
                    Text(
                        text = formula.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun WordCorrectionRow(fix: WordCorrection) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = RoseError.copy(alpha = 0.14f)
            ) {
                Text(
                    text = fix.heard,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    textDecoration = TextDecoration.LineThrough,
                    color = RoseError,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "corrected to",
                tint = MutedSlate,
                modifier = Modifier.size(15.dp)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = LuminousCyan.copy(alpha = 0.16f)
            ) {
                Text(
                    text = fix.corrected,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = LuminousCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        if (fix.reason.isNotBlank()) {
            Text(
                text = fix.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }
    }
}

@Composable
private fun NoteSectionCard(section: NoteSection) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = section.heading,
                style = MaterialTheme.typography.titleLarge,
                color = ElectricIndigoLight,
                fontWeight = FontWeight.Bold
            )
            section.bullets.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyLarge,
                        color = LuminousCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChalkWhite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
