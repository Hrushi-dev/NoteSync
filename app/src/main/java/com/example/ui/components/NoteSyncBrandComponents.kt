package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoLight
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soundwave bar logo mark matching the attached NoteSync app logo:
 * 7 vertical pill bars transitioning from electric violet on the left
 * through periwinkle-indigo in the center to luminous cyan on the right.
 */
@Composable
fun NoteSyncLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barHeights = floatArrayOf(0.16f, 0.34f, 0.56f, 0.92f, 0.62f, 0.36f, 0.16f)
        val barTopColors = listOf(
            Color(0xFF9B4DFF),
            Color(0xFF9356FF),
            Color(0xFF8C62FF),
            Color(0xFFA580FF),
            Color(0xFF7B96FF),
            Color(0xFF4FB8FF),
            Color(0xFF38C8FF)
        )
        val barBottomColors = listOf(
            Color(0xFF7B2BFF),
            Color(0xFF6E35FF),
            Color(0xFF6342FF),
            Color(0xFF5658FF),
            Color(0xFF4778FF),
            Color(0xFF359EFF),
            Color(0xFF28B5FF)
        )
        val barCount = barHeights.size
        val barWidth = w * 0.092f
        val gap = (w - barCount * barWidth) / (barCount + 1)

        for (i in 0 until barCount) {
            val barH = h * barHeights[i]
            val x = gap + i * (barWidth + gap)
            val y = (h - barH) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(barTopColors[i], barBottomColors[i]),
                    startY = y,
                    endY = y + barH
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Centered or inline NoteSync brand header with the soundwave emblem + "NoteSync" two-tone wordmark.
 */
@Composable
fun NoteSyncBrandHeader(
    modifier: Modifier = Modifier,
    logoSize: Dp = 34.dp
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NoteSyncLogoMark(size = logoSize)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = ChalkWhite, fontWeight = FontWeight.Bold)) {
                    append("Note")
                }
                withStyle(SpanStyle(color = ElectricIndigoLight, fontWeight = FontWeight.Bold)) {
                    append("Sync")
                }
            },
            style = MaterialTheme.typography.titleLarge
        )
    }
}

/**
 * Screen 1 Hero Diagram from the visual reference:
 * Cyan-to-violet soundwave on the left -> arrow -> floating glass document cards + geometry whiteboard card on the right.
 */
@Composable
fun NoteSyncBlueprintPreviewCard(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "onboarding_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Left: Luminous cyan-to-violet acoustic waveform
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(104.dp)
        ) {
            val w = size.width
            val h = size.height
            val bars = floatArrayOf(
                0.18f, 0.30f, 0.50f, 0.78f, 0.48f, 0.95f, 0.68f,
                0.85f, 0.56f, 0.40f, 0.62f, 0.32f, 0.18f
            )
            val count = bars.size
            val barW = (w / (count * 2.1f)).coerceAtLeast(3.dp.toPx())
            val totalW = count * barW + (count - 1) * barW * 0.95f
            val startX = (w - totalW) / 2f

            for (i in 0 until count) {
                val frac = i.toFloat() / (count - 1)
                val breathe = 0.85f + 0.15f * sin(phase + i * 0.55f)
                val bh = (h * bars[i] * breathe).coerceIn(barW, h)
                val x = startX + i * barW * 1.95f
                val y = (h - bh) / 2f

                // Soft glow behind taller bars
                if (bars[i] > 0.55f) {
                    drawRoundRect(
                        color = LuminousCyan.copy(alpha = 0.18f),
                        topLeft = Offset(x - barW * 0.6f, y - 4f),
                        size = Size(barW * 2.2f, bh + 8f),
                        cornerRadius = CornerRadius(barW, barW)
                    )
                }

                val barBrush = Brush.verticalGradient(
                    colors = listOf(
                        LuminousCyan,
                        Color(0xFF6366F1),
                        OrbPurple
                    ),
                    startY = y,
                    endY = y + bh
                )
                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(x, y),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }

        // Center arrow
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = "Transforms into",
            tint = ChalkWhite.copy(alpha = 0.75f),
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(22.dp)
        )

        // Right: Layered glass document card + geometry diagram thumbnail card
        Box(
            modifier = Modifier
                .weight(1.15f)
                .height(132.dp),
            contentAlignment = Alignment.Center
        ) {
            // Back tilted glass sheet
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateSurfaceHigh.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.25f)),
                modifier = Modifier
                    .size(width = 116.dp, height = 104.dp)
                    .offset(x = (-10).dp, y = (-8).dp)
            ) {}

            // Main glass document card with note lines
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateSurface.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(LuminousCyan.copy(alpha = 0.5f), ElectricIndigo.copy(alpha = 0.4f))
                    )
                ),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(width = 122.dp, height = 108.dp)
                    .offset(x = (-6).dp, y = (-2).dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(5.dp)
                            .background(ElectricIndigoLight.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(4.dp)
                            .background(MutedSlate.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(4.dp)
                            .background(MutedSlate.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .height(4.dp)
                            .background(MutedSlate.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(4.dp)
                            .background(LuminousCyan.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                    )
                }
            }

            // Bottom-right overlapping whiteboard geometry diagram card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateSurfaceHigh,
                border = BorderStroke(1.dp, LuminousCyan.copy(alpha = 0.55f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(width = 64.dp, height = 54.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = (-4).dp, y = (-4).dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val top = Offset(w * 0.5f, h * 0.1f)
                    val bl = Offset(w * 0.12f, h * 0.88f)
                    val br = Offset(w * 0.88f, h * 0.88f)

                    val triangle = Path().apply {
                        moveTo(top.x, top.y)
                        lineTo(bl.x, bl.y)
                        lineTo(br.x, br.y)
                        close()
                    }
                    drawPath(
                        path = triangle,
                        color = ChalkWhite.copy(alpha = 0.85f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Altitude & bisector lines like the reference diagram
                    drawLine(
                        color = LuminousCyan.copy(alpha = 0.7f),
                        start = top,
                        end = Offset(w * 0.5f, h * 0.88f),
                        strokeWidth = 1.1.dp.toPx()
                    )
                    drawLine(
                        color = ElectricIndigoLight.copy(alpha = 0.65f),
                        start = bl,
                        end = Offset(w * 0.69f, h * 0.49f),
                        strokeWidth = 1.1.dp.toPx()
                    )
                }
            }
        }
    }
}

/**
 * Symmetric cyan-to-violet live acoustic waveform matching Screen 3 ("00:42:18").
 */
@Composable
fun NoteSyncSymmetricWaveform(
    isListening: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_waveform")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live_wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
    ) {
        val w = size.width
        val h = size.height
        val barCount = 31
        val barWidth = (w / (barCount * 2.15f)).coerceIn(2.5.dp.toPx(), 5.dp.toPx())
        val gap = barWidth * 1.05f
        val totalW = barCount * barWidth + (barCount - 1) * gap
        val startX = (w - totalW) / 2f
        val centerIdx = barCount / 2

        // Envelope matching the dual-burst wave pattern in Screen 3
        val profile = FloatArray(barCount) { idx ->
            val distFromCenter = abs(idx - centerIdx).toFloat() / centerIdx
            val primaryPeak = (1f - distFromCenter * 1.1f).coerceAtLeast(0.12f)
            val subPeak = 0.48f * sin(idx * 0.65f) * sin(idx * 0.65f)
            (primaryPeak * 0.65f + subPeak * 0.55f).coerceIn(0.14f, 1.0f)
        }

        for (i in 0 until barCount) {
            val frac = i.toFloat() / (barCount - 1)
            val animFactor = if (isListening) {
                val liveBoost = 0.65f + rmsLevel.coerceIn(0.1f, 1f) * 0.75f
                val ripple = 0.72f + 0.28f * sin(wavePhase + i * 0.45f)
                (profile[i] * liveBoost * ripple).coerceIn(0.12f, 1f)
            } else {
                val idleRipple = 0.88f + 0.12f * sin(wavePhase * 0.5f + i * 0.35f)
                (profile[i] * 0.78f * idleRipple).coerceIn(0.12f, 0.92f)
            }

            val barH = (h * animFactor).coerceAtLeast(barWidth * 1.3f)
            val x = startX + i * (barWidth + gap)
            val y = (h - barH) / 2f

            val topColor = Color(
                red = OrbCyan.red + (OrbPurple.red - OrbCyan.red) * frac,
                green = OrbCyan.green + (OrbPurple.green - OrbCyan.green) * frac,
                blue = OrbCyan.blue + (OrbPurple.blue - OrbCyan.blue) * frac,
                alpha = 0.95f
            )
            val bottomColor = Color(
                red = OrbPurple.red + (OrbCyan.red - OrbPurple.red) * (1f - frac) * 0.5f,
                green = OrbPurple.green + (OrbCyan.green - OrbPurple.green) * (1f - frac) * 0.5f,
                blue = OrbPurple.blue + (OrbCyan.blue - OrbPurple.blue) * (1f - frac) * 0.5f,
                alpha = 0.85f
            )

            // Subtle ambient glow on taller bars
            if (animFactor > 0.52f) {
                drawRoundRect(
                    color = topColor.copy(alpha = 0.20f),
                    topLeft = Offset(x - barWidth * 0.5f, y - 3f),
                    size = Size(barWidth * 2f, barH + 6f),
                    cornerRadius = CornerRadius(barWidth, barWidth)
                )
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = y,
                    endY = y + barH
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

