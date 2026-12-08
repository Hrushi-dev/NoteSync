package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CyanToVioletGradient
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sakuga VFX color palette matching `--sk-*` CSS variables:
 * --sk-accent-1: #9C43FE (Electric Violet)
 * --sk-accent-2: #38BDF8 (Luminous Cyan)
 * --sk-success:  #10B981 (Emerald Check)
 * --sk-spark:    #F8FAFC (Alabaster Spark)
 */
object SakugaColors {
    val AccentViolet = OrbPurple
    val AccentCyan = LuminousCyan
    val Success = EmeraldSuccess
    val SparkWhite = ChalkWhite
}

enum class SakugaVariant {
    Primary,
    Secondary,
    Danger
}

private data class SakugaParticle(
    val angleRad: Float,
    val speedPx: Float,
    val sizePx: Float,
    val color: Color,
    val isShard: Boolean
)

/**
 * Controller for `<sakuga-button>` behavior in Jetpack Compose.
 * Call [done] ONLY when the async/sync action has actually succeeded to land a spring
 * checkmark on the button and emit celebratory Sakuga particles that fly outside the control.
 */
@Stable
class SakugaButtonState {
    var isDone by mutableStateOf(false)
        private set
    var burstTicket by mutableIntStateOf(0)
        private set
    var clickTicket by mutableIntStateOf(0)
        private set

    fun triggerClickVfx() {
        clickTicket++
    }

    /**
     * Lands an animated checkmark on the button and triggers a Sakuga particle burst.
     * Call only when the action succeeds.
     */
    fun done() {
        isDone = true
        burstTicket++
    }

    fun resetDone() {
        isDone = false
    }
}

@Composable
fun rememberSakugaButtonState(): SakugaButtonState {
    return remember { SakugaButtonState() }
}

/**
 * Native Jetpack Compose implementation of `<sakuga-button>` with `primary`, `secondary`,
 * and `danger` variants, `done()` checkmark landing, and unconstrained canvas VFX particles
 * that fly outside the button's bounds (respecting reduced-motion preferences).
 */
@Composable
fun SakugaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: SakugaButtonState = rememberSakugaButtonState(),
    variant: SakugaVariant = SakugaVariant.Primary,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    autoDoneOnClick: Boolean = false,
    shape: Shape = RoundedCornerShape(999.dp),
    customBrush: Brush? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val prefersReducedMotion = remember(context) {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sakuga_press_scale"
    )

    val burstProgress = remember { Animatable(0f) }
    val particles = remember { mutableStateListOf<SakugaParticle>() }

    // Auto-clear the landed checkmark after 2.2s so the button remains reusable
    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            delay(2200L)
            state.resetDone()
        }
    }

    // Trigger Sakuga particle burst on click or .done()
    LaunchedEffect(state.clickTicket, state.burstTicket) {
        if ((state.clickTicket > 0 || state.burstTicket > 0) && !prefersReducedMotion) {
            particles.clear()
            val count = if (state.isDone) 18 else 12
            val palette = if (state.isDone) {
                listOf(SakugaColors.Success, SakugaColors.AccentCyan, SakugaColors.SparkWhite)
            } else {
                listOf(SakugaColors.AccentCyan, SakugaColors.AccentViolet, SakugaColors.SparkWhite)
            }
            repeat(count) { i ->
                val baseAngle = (2f * PI.toFloat() * i) / count
                val jitter = (Random.nextFloat() - 0.5f) * 0.35f
                particles.add(
                    SakugaParticle(
                        angleRad = baseAngle + jitter,
                        speedPx = Random.nextFloat() * 95f + 55f,
                        sizePx = Random.nextFloat() * 7f + 4f,
                        color = palette[i % palette.size],
                        isShard = i % 2 == 0
                    )
                )
            }
            burstProgress.snapTo(0.01f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560)
            )
            burstProgress.snapTo(0f)
        }
    }

    val backgroundBrush = when {
        !enabled -> Brush.horizontalGradient(
            listOf(SlateSurfaceHigh.copy(alpha = 0.7f), SlateSurfaceHigh.copy(alpha = 0.7f))
        )
        customBrush != null -> customBrush
        variant == SakugaVariant.Primary -> CyanToVioletGradient
        variant == SakugaVariant.Danger -> Brush.horizontalGradient(
            listOf(Color(0xFF3A101E), Color(0xFF280B16))
        )
        else -> Brush.horizontalGradient(
            listOf(SlateSurfaceHigh.copy(alpha = 0.9f), SlateSurface.copy(alpha = 0.9f))
        )
    }

    val borderStroke = when (variant) {
        SakugaVariant.Primary -> BorderStroke(
            1.dp,
            if (enabled) Color.White.copy(alpha = 0.22f) else SlateOutline
        )
        SakugaVariant.Danger -> BorderStroke(
            1.5.dp,
            Color(0xFFF43F5E)
        )
        SakugaVariant.Secondary -> BorderStroke(
            1.dp,
            SlateOutline
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                clip = false
            }
            .drawBehind {
                // Unconstrained Sakuga VFX canvas drawing outside the control bounds
                val p = burstProgress.value
                if (p > 0f && !prefersReducedMotion) {
                    drawSakugaBurst(
                        progress = p,
                        particles = particles,
                        ringColor = if (state.isDone) SakugaColors.Success else SakugaColors.AccentCyan
                    )
                }
            }
            .clip(shape)
            .background(brush = backgroundBrush, shape = shape)
            .border(borderStroke, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !isLoading,
                role = Role.Button,
                onClick = {
                    state.triggerClickVfx()
                    if (autoDoneOnClick) {
                        state.done()
                    }
                    onClick()
                }
            )
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = ChalkWhite,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else if (state.isDone) {
                Surface(
                    shape = CircleShape,
                    color = SakugaColors.Success,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = SlateAbyss,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) ChalkWhite else MutedSlate
            )

            if (!isLoading && !state.isDone && trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingIcon()
            }
        }
    }
}

/**
 * Controller for `<sakuga-toast>` in Jetpack Compose.
 * Call `show("Saved")` when there is something to say.
 * Stays for `durationMs` (2600ms by default), or until `hide()`.
 */
@Stable
class SakugaToastState {
    var message by mutableStateOf<String?>(null)
        private set
    var isVisible by mutableStateOf(false)
        private set
    var defaultDurationMs by mutableLongStateOf(2600L)
    var showTicket by mutableIntStateOf(0)
        private set

    fun show(text: String, durationMs: Long = defaultDurationMs) {
        message = text
        defaultDurationMs = durationMs
        isVisible = true
        showTicket++
    }

    fun hide() {
        isVisible = false
    }
}

@Composable
fun rememberSakugaToastState(defaultDurationMs: Long = 2600L): SakugaToastState {
    return remember {
        SakugaToastState().apply {
            this.defaultDurationMs = defaultDurationMs
        }
    }
}

/**
 * Native Jetpack Compose implementation of `<sakuga-toast>`:
 * - Keeps its place on screen (e.g., bottom-start 24.dp) while hidden.
 * - Announces messages as an accessible polite status region (`LiveRegionMode.Polite`).
 * - Auto-hides after 2.6 seconds (`2600ms`) or when `hide()` / the close button is tapped.
 * - Draws flying Sakuga spark particles on an unconstrained canvas that can fly outside the toast.
 * - Switches off effects when `prefers-reduced-motion` (Animator duration scale 0) is active.
 */
@Composable
fun SakugaToastHost(
    state: SakugaToastState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefersReducedMotion = remember(context) {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }

    val burstProgress = remember { Animatable(0f) }
    val particles = remember { mutableStateListOf<SakugaParticle>() }

    LaunchedEffect(state.showTicket, state.isVisible) {
        if (state.isVisible && state.showTicket > 0) {
            if (!prefersReducedMotion) {
                particles.clear()
                val palette = listOf(
                    SakugaColors.AccentCyan,
                    SakugaColors.AccentViolet,
                    SakugaColors.Success,
                    SakugaColors.SparkWhite
                )
                repeat(16) { i ->
                    val angle = (2f * PI.toFloat() * i) / 16f + (Random.nextFloat() - 0.5f) * 0.25f
                    particles.add(
                        SakugaParticle(
                            angleRad = angle,
                            speedPx = Random.nextFloat() * 85f + 45f,
                            sizePx = Random.nextFloat() * 6f + 4f,
                            color = palette[i % palette.size],
                            isShard = i % 2 == 0
                        )
                    )
                }
                burstProgress.snapTo(0.01f)
                burstProgress.animateTo(1f, tween(540))
                burstProgress.snapTo(0f)
            }
            delay(state.defaultDurationMs)
            state.hide()
        }
    }

    // The element keeps its place on the page even while hidden
    Box(
        modifier = modifier
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
            .graphicsLayer { clip = false }
            .drawBehind {
                val p = burstProgress.value
                if (p > 0f && !prefersReducedMotion) {
                    drawSakugaBurst(
                        progress = p,
                        particles = particles,
                        ringColor = SakugaColors.AccentCyan
                    )
                }
            }
    ) {
        AnimatedVisibility(
            visible = state.isVisible && !state.message.isNullOrBlank(),
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f)
        ) {
            val currentMsg = state.message.orEmpty()
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SlateSurfaceHigh.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(SakugaColors.AccentCyan, SakugaColors.AccentViolet)
                    )
                ),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = "Status: $currentMsg"
                    }
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SakugaColors.Success.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, SakugaColors.Success),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = SakugaColors.Success,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Text(
                        text = currentMsg,
                        style = MaterialTheme.typography.labelLarge,
                        color = ChalkWhite,
                        fontWeight = FontWeight.SemiBold
                    )

                    Surface(
                        shape = CircleShape,
                        color = SlateSurface,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable { state.hide() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss notification",
                                tint = MutedSlate,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSakugaBurst(
    progress: Float,
    particles: List<SakugaParticle>,
    ringColor: Color
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseRadius = minOf(size.width, size.height) * 0.45f
    val alpha = (1f - progress).coerceIn(0f, 1f)

    // Expanding shockwave ring flying outside the control bounds
    drawCircle(
        color = ringColor.copy(alpha = alpha * 0.55f),
        radius = baseRadius + progress * 72f,
        center = center,
        style = Stroke(width = (1f - progress) * 4.5f + 1f)
    )

    // Flying Sakuga anime sparks & diamond shards
    val easeOut = 1f - (1f - progress) * (1f - progress)
    particles.forEach { particle ->
        val dist = baseRadius * 0.65f + particle.speedPx * easeOut
        val px = center.x + cos(particle.angleRad) * dist
        val py = center.y + sin(particle.angleRad) * dist
        val pSize = particle.sizePx * (1f - progress * 0.65f)

        if (particle.isShard) {
            val path = Path().apply {
                moveTo(px + cos(particle.angleRad) * pSize * 1.6f, py + sin(particle.angleRad) * pSize * 1.6f)
                lineTo(px - sin(particle.angleRad) * pSize * 0.6f, py + cos(particle.angleRad) * pSize * 0.6f)
                lineTo(px - cos(particle.angleRad) * pSize * 1.2f, py - sin(particle.angleRad) * pSize * 1.2f)
                lineTo(px + sin(particle.angleRad) * pSize * 0.6f, py - cos(particle.angleRad) * pSize * 0.6f)
                close()
            }
            drawPath(
                path = path,
                color = particle.color.copy(alpha = alpha)
            )
        } else {
            drawCircle(
                color = particle.color.copy(alpha = alpha),
                radius = pSize,
                center = Offset(px, py)
            )
        }
    }
}
