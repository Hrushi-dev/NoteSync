package com.example.ui.components

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbDeepBlue
import com.example.ui.theme.OrbPurple
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val INTRO_SECONDS = 1.1f

/**
 * Native Jetpack Compose port of the React Bits `<Orb />` WebGL shader component.
 *
 * Supports all React Bits `<Orb />` props:
 * - [colors]: Two colors that swirl around the ring (`#9c43fe`, `#4cc2e9`), plus the deep glow (`#101499`).
 * - [hoverIntensity]: How far the ring reaches toward the touch/cursor and brightens there.
 * - [trail]: Length of the glowing tail behind the orbiting light.
 * - [rotateOnHover]: Slowly turns the orb while interacted with.
 * - [followCursor]: The orbiting light swings toward the touch/pointer.
 * - [clickPulse]: Tapping the orb makes it pulse, swirl, and emit an echo ring.
 * - [intro]: Powers the orb on with a spring and a swirl.
 * - [wobble], [glow], [bleed], [highlight], [speed], [audioLevel]: Real-time audio-reactive modulation while recording.
 */
@Composable
fun NoteSyncOrb(
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(OrbPurple, OrbCyan, OrbDeepBlue),
    sizeScale: Float = 1f,
    glow: Float = 1f,
    bleed: Float = 1f,
    wobble: Float = 1f,
    highlight: Float = 1f,
    trail: Float = 1f,
    speed: Float = 1f,
    hoverIntensity: Float = 1f,
    rotateOnHover: Boolean = true,
    forceHoverState: Boolean = false,
    followCursor: Boolean = true,
    clickPulse: Boolean = true,
    intro: Boolean = true,
    opacity: Float = 1f,
    paused: Boolean = false,
    audioLevel: Float = 0f
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }

    val color1 = colors.getOrElse(0) { OrbPurple }
    val color2 = colors.getOrElse(1) { OrbCyan }
    val color3 = colors.getOrElse(2) { OrbDeepBlue }

    var simTime by remember { mutableFloatStateOf(0f) }
    var swirl by remember { mutableFloatStateOf(0f) }
    var orbit by remember { mutableFloatStateOf(0f) }
    var echo by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var hover by remember { mutableFloatStateOf(0f) }
    var reachX by remember { mutableFloatStateOf(0f) }
    var reachY by remember { mutableFloatStateOf(0f) }
    var pulse by remember { mutableFloatStateOf(0f) }
    var pulseSpeed by remember { mutableFloatStateOf(0f) }
    var kick by remember { mutableFloatStateOf(if (intro && !reduceMotion) 2.5f else 0f) }
    var reveal by remember { mutableFloatStateOf(if (intro && !reduceMotion) 0f else 1f) }

    var pointerNorm by remember { mutableStateOf(Offset.Zero) }
    var pointerInside by remember { mutableStateOf(false) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(paused, reduceMotion, forceHoverState, audioLevel) {
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = now

                if (paused) {
                    reveal = 1f
                    return@withFrameNanos
                }

                val motion = if (reduceMotion) 0f else 1f
                val activeBoost = 1f + audioLevel.coerceIn(0f, 1f) * 1.15f
                val step = dt * speed * motion * activeBoost

                val targetHover = if (forceHoverState || pointerInside) 1f else 0f
                hover += (targetHover - hover) * (1f - exp(-dt / 0.16f))

                val goalX = if (pointerInside) pointerNorm.x * 0.12f * hoverIntensity else 0f
                val goalY = if (pointerInside) pointerNorm.y * 0.12f * hoverIntensity else 0f
                reachX += (goalX - reachX) * (1f - exp(-dt * 9f))
                reachY += (goalY - reachY) * (1f - exp(-dt * 9f))

                simTime += step
                swirl += step * 2.1f * (1f + kick)
                echo = min(1f, echo + dt / 1.1f)
                if (rotateOnHover) {
                    rotation += dt * 0.35f * hover * motion
                }

                if (followCursor && pointerInside && motion > 0f) {
                    val aim = atan2(pointerNorm.y, pointerNorm.x)
                    val delta = atan2(sin(aim - orbit), cos(aim - orbit))
                    orbit += delta * (1f - exp(-dt * 6f))
                } else {
                    orbit -= step * 1.15f
                }
                orbit = atan2(sin(orbit), cos(orbit))

                pulseSpeed += (-170f * pulse - 11f * pulseSpeed) * dt
                pulse += pulseSpeed * dt
                kick *= exp(-dt * 2.5f)

                if (!intro || reduceMotion) {
                    reveal = 1f
                } else if (reveal < 1f) {
                    reveal = min(1f, reveal + dt / INTRO_SECONDS)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .pointerInput(clickPulse, paused, reduceMotion) {
                detectTapGestures(
                    onPress = { pos ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val side = min(size.width, size.height) / 2f
                        if (side > 0f) {
                            pointerNorm = Offset((pos.x - cx) / side, (pos.y - cy) / side)
                            pointerInside = true
                        }
                        if (clickPulse && !paused && !reduceMotion) {
                            pulseSpeed += 0.9f
                            kick = 2.2f
                            echo = 0f
                        }
                        tryAwaitRelease()
                        pointerInside = false
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val side = min(size.width, size.height) / 2f
                            if (side > 0f) {
                                pointerNorm = Offset(
                                    (change.position.x - cx) / side,
                                    (change.position.y - cy) / side
                                )
                                pointerInside = true
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = min(size.width, size.height)

            val back = reveal - 1f
            val grow = 1f + 2.2f * back * back * back + 1.2f * back * back
            val audioPulse = audioLevel.coerceIn(0f, 1f) * 0.08f
            val baseRadius = minDim * 0.36f * sizeScale * (1f + pulse + audioPulse) * (0.62f + 0.38f * grow)
            val center = Offset(cx + reachX * baseRadius, cy + reachY * baseRadius)
            val alphaScale = (opacity * reveal).coerceIn(0f, 1f)

            // 1. Deep outer atmospheric glow (uColor3 + uGlow + uBleed)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to color3.copy(alpha = 0.36f * bleed.coerceIn(0f, 1.5f) * alphaScale),
                    0.55f to color1.copy(alpha = 0.24f * glow.coerceIn(0.2f, 2f) * alphaScale),
                    0.78f to color2.copy(alpha = 0.16f * glow.coerceIn(0.2f, 2f) * alphaScale),
                    1.0f to Color.Transparent,
                    center = center,
                    radius = baseRadius * 1.55f
                ),
                radius = baseRadius * 1.55f,
                center = center
            )

            // 2. Click-pulse expanding echo wave (uEcho)
            if (echo < 0.98f) {
                val echoAlpha = (1f - echo) * (1f - echo) * 0.65f * alphaScale
                drawCircle(
                    color = color2.copy(alpha = echoAlpha),
                    radius = baseRadius * (1f + echo * 0.55f),
                    center = center,
                    style = Stroke(width = 3.5f * (1f - echo) + 1f)
                )
            }

            // 3. Organic wobbling plasma ring (snoise3 approximation across 96 segments)
            val segments = 96
            val ringPoints = ArrayList<Offset>(segments)
            val activeWobble = wobble * (1f + audioLevel * 1.4f)

            for (i in 0 until segments) {
                val theta = (2f * PI.toFloat() * i) / segments
                val rotTheta = theta + rotation
                val harmonic =
                    sin(theta * 3f + simTime * 1.7f) * 0.45f +
                    cos(theta * 5f - simTime * 2.3f) * 0.35f +
                    sin(theta * 2f + swirl * 0.5f) * 0.2f
                val r = baseRadius * (1f + 0.055f * activeWobble * harmonic)
                ringPoints.add(
                    Offset(
                        x = center.x + cos(rotTheta) * r,
                        y = center.y + sin(rotTheta) * r
                    )
                )
            }

            // Draw soft outer bloom + crisp inner plasma ring segments with swirling color mix
            for (i in 0 until segments) {
                val p0 = ringPoints[i]
                val p1 = ringPoints[(i + 1) % segments]
                val theta = (2f * PI.toFloat() * i) / segments
                val cl = (cos(theta + swirl) * 0.5f + 0.5f).coerceIn(0f, 1f)
                val segColor = lerpColor(color1, color2, cl)

                // Outer bloom stroke
                drawLine(
                    color = segColor.copy(alpha = 0.28f * alphaScale),
                    start = p0,
                    end = p1,
                    strokeWidth = baseRadius * 0.22f * glow.coerceIn(0.5f, 2f),
                    cap = StrokeCap.Round
                )

                // Mid plasma band
                drawLine(
                    color = segColor.copy(alpha = 0.62f * alphaScale),
                    start = p0,
                    end = p1,
                    strokeWidth = baseRadius * 0.095f,
                    cap = StrokeCap.Round
                )

                // Crisp high-energy core filament
                val coreColor = lerpColor(segColor, Color.White, 0.38f)
                drawLine(
                    color = coreColor.copy(alpha = 0.92f * alphaScale),
                    start = p0,
                    end = p1,
                    strokeWidth = baseRadius * 0.032f,
                    cap = StrokeCap.Round
                )
            }

            // 4. Orbiting light highlight + glowing trail (uOrbit, uTrail, uHighlight)
            if (highlight > 0f) {
                val trailSteps = if (trail > 0f) 28 else 1
                val maxLag = 0.95f * trail.coerceIn(0.1f, 2f)
                for (tIdx in trailSteps downTo 0) {
                    val frac = tIdx.toFloat() / max(1, trailSteps)
                    val angle = orbit - frac * maxLag
                    val harmonic =
                        sin(angle * 3f + simTime * 1.7f) * 0.45f +
                        cos(angle * 5f - simTime * 2.3f) * 0.35f
                    val r = baseRadius * (1f + 0.055f * activeWobble * harmonic)
                    val pos = Offset(
                        x = center.x + cos(angle + rotation) * r,
                        y = center.y + sin(angle + rotation) * r
                    )
                    val tailFade = exp(-frac * 2.8f) * highlight.coerceIn(0f, 2f) * alphaScale
                    val tailColor = lerpColor(Color.White, color2, frac)
                    drawCircle(
                        color = tailColor.copy(alpha = (tailFade * 0.65f).coerceIn(0f, 1f)),
                        radius = baseRadius * (0.085f * (1f - frac * 0.65f) + 0.02f),
                        center = pos,
                        blendMode = BlendMode.Plus
                    )
                }
            }

            // 5. Inner dark void vignette so the ring stays crisp and hollow like the shader
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFF05060D).copy(alpha = 0.88f * alphaScale),
                    0.72f to Color(0xFF05060D).copy(alpha = 0.45f * alphaScale),
                    1.0f to Color.Transparent,
                    center = center,
                    radius = baseRadius * 0.88f
                ),
                radius = baseRadius * 0.88f,
                center = center
            )
        }
    }
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
}
