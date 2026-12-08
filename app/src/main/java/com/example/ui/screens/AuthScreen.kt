package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.components.NoteSyncBlueprintPreviewCard
import com.example.ui.components.NoteSyncBrandHeader
import com.example.ui.components.SakugaButton
import com.example.ui.components.SakugaToastHost
import com.example.ui.components.SakugaVariant
import com.example.ui.components.rememberSakugaButtonState
import com.example.ui.components.rememberSakugaToastState
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CyanToVioletGradient
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoLight
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbPurple
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAutoChecking by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val primarySakugaState = rememberSakugaButtonState()
    val guestSakugaState = rememberSakugaButtonState()
    val sakugaToastState = rememberSakugaToastState()

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAutoChecking = false
                primarySakugaState.done()
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAutoChecking = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateAbyss)
    ) {
        // Subtle ambient bottom aurora wave matching Screen 1 reference
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to OrbPurple.copy(alpha = 0.22f),
                    0.55f to LuminousCyan.copy(alpha = 0.10f),
                    1.0f to Color.Transparent,
                    center = Offset(w * 0.5f, h * 0.85f),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * 0.5f, h * 0.85f)
            )
            val wave1 = Path().apply {
                moveTo(0f, h * 0.65f)
                cubicTo(w * 0.28f, h * 0.38f, w * 0.68f, h * 0.85f, w, h * 0.52f)
            }
            drawPath(
                path = wave1,
                brush = Brush.horizontalGradient(
                    listOf(
                        LuminousCyan.copy(alpha = 0.18f),
                        OrbPurple.copy(alpha = 0.32f),
                        LuminousCyan.copy(alpha = 0.14f)
                    )
                ),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Top centered soundwave logo + NoteSync wordmark
                NoteSyncBrandHeader(logoSize = 36.dp)

                Spacer(modifier = Modifier.height(32.dp))

                // Hero headline: "Your lectures.\nUnderstood."
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = ChalkWhite,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("Your lectures.\n")
                        }
                        withStyle(
                            SpanStyle(
                                brush = Brush.horizontalGradient(
                                    listOf(ElectricIndigoLight, ElectricIndigo, LuminousCyan)
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("Understood.")
                        }
                    },
                    style = MaterialTheme.typography.displayMedium.copy(
                        lineHeight = 44.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Turn classroom audio and whiteboard snapshots into study-ready notes.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Center waveform -> glass notes + geometry diagram
                NoteSyncBlueprintPreviewCard()

                Spacer(modifier = Modifier.height(22.dp))

                // 3 Glass Feature Cards in a row matching Screen 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OnboardingFeatureTile(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Clean up\nterminology",
                        modifier = Modifier.weight(1f)
                    )
                    OnboardingFeatureTile(
                        icon = Icons.Rounded.CropFree,
                        title = "Extract\nwhiteboard\ncontent",
                        modifier = Modifier.weight(1f)
                    )
                    OnboardingFeatureTile(
                        icon = Icons.Rounded.Bolt,
                        title = "Build your\nstudy pack",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Bottom Action Area with Sakuga Primary Button & Guest Option
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Sakuga Primary Button: "Get started ->" (Google Sign-In)
                SakugaButton(
                    text = if (isAutoChecking) {
                        "Checking session…"
                    } else if (isSigningIn) {
                        "Signing in…"
                    } else {
                        "Get started"
                    },
                    state = primarySakugaState,
                    variant = SakugaVariant.Primary,
                    enabled = !isSigningIn && !isAutoChecking,
                    isLoading = isSigningIn || isAutoChecking,
                    customBrush = CyanToVioletGradient,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = ChalkWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        errorMessage = null
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                primarySakugaState.done()
                                sakugaToastState.show("Signed in")
                                scope.launch {
                                    delay(300L)
                                    onAuthSuccess()
                                }
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isSigningIn = false
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                )

                // Secondary Option: "Continue as guest"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = !isSigningIn) {
                            errorMessage = null
                            guestSakugaState.done()
                            sakugaToastState.show("Guest session started")
                            onContinueAsGuest()
                        }
                        .testTag("continue_as_guest_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue as guest",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChalkWhite.copy(alpha = 0.86f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Fixed Sakuga Toast status region at bottom-start
        SakugaToastHost(
            state = sakugaToastState,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@Composable
private fun OnboardingFeatureTile(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    SlateOutline.copy(alpha = 0.9f),
                    SlateSurfaceHigh.copy(alpha = 0.4f)
                )
            )
        ),
        modifier = modifier.height(114.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LuminousCyan,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = ChalkWhite.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }
    }
}
