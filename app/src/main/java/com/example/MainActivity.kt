package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.LectureAiService
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.GuestMemoryStore
import com.example.data.LectraRepository
import com.example.data.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaptureScreen
import com.example.ui.screens.LectureStudioScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.theme.LectraTheme
import com.example.ui.theme.SlateAbyss
import com.example.ui.viewmodel.CaptureViewModel
import com.example.ui.viewmodel.LectureStudioViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val GUEST_SESSION_UID = "guest_volatile_session"

private sealed interface LectraRoute {
    data object Library : LectraRoute
    data class Capture(val subjectId: String?, val subjectName: String?) : LectraRoute
    data class Studio(val lectureId: String) : LectraRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(SlateAbyss.toArgb())
        )

        setContent {
            LectraTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = SlateAbyss
                ) {
                    NoteSyncAppRoot()
                }
            }
        }
    }
}

@Composable
private fun NoteSyncAppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    // Volatile in-memory guest flag (not persisted across process death)
    var isGuestSession by remember { mutableStateOf(false) }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                AuthenticatedNoteSyncApp(
                    currentUserId = uid,
                    userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Student",
                    userEmail = user.email.orEmpty(),
                    isGuest = false,
                    onExitGuest = {}
                )
            }
        }
        isGuestSession -> {
            key(GUEST_SESSION_UID) {
                AuthenticatedNoteSyncApp(
                    currentUserId = GUEST_SESSION_UID,
                    userDisplayName = "Guest",
                    userEmail = "Volatile session (not saved)",
                    isGuest = true,
                    onExitGuest = {
                        GuestMemoryStore.clear()
                        isGuestSession = false
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestSession = false
                },
                onContinueAsGuest = {
                    GuestMemoryStore.clear()
                    isGuestSession = true
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedNoteSyncApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    isGuest: Boolean,
    onExitGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var route by remember(currentUserId) { mutableStateOf<LectraRoute>(LectraRoute.Library) }

    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_${currentUserId}_$isGuest",
        factory = viewModelFactory {
            initializer {
                val repo = if (isGuest) {
                    LectraRepository.forGuest()
                } else {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(
                        app.getString(R.string.firestore_database_id)
                    )
                    LectraRepository(db)
                }
                LibraryViewModel(repo, currentUserId)
            }
        }
    )

    val subjectsState by libraryViewModel.subjectsState.collectAsStateWithLifecycle()
    val subjects = (subjectsState as? UiState.Success)?.data ?: emptyList()

    when (val activeRoute = route) {
        is LectraRoute.Library -> {
            LibraryScreen(
                viewModel = libraryViewModel,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                isGuest = isGuest,
                onOpenCapture = { subjId, subjName ->
                    route = LectraRoute.Capture(subjId, subjName)
                },
                onOpenLecture = { lectureId ->
                    route = LectraRoute.Studio(lectureId)
                },
                onSignOut = {
                    if (isGuest) {
                        onExitGuest()
                    } else {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                }
            )
        }

        is LectraRoute.Capture -> {
            val captureViewModel: CaptureViewModel = viewModel(
                key = "capture_${currentUserId}_$isGuest",
                factory = viewModelFactory {
                    initializer {
                        val repo = if (isGuest) {
                            LectraRepository.forGuest()
                        } else {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(
                                app.getString(R.string.firestore_database_id)
                            )
                            LectraRepository(db)
                        }
                        CaptureViewModel(
                            repository = repo,
                            aiService = LectureAiService(),
                            currentUserId = currentUserId
                        )
                    }
                }
            )
            CaptureScreen(
                viewModel = captureViewModel,
                subjects = subjects,
                initialSubjectId = activeRoute.subjectId,
                initialSubjectName = activeRoute.subjectName,
                onBack = { route = LectraRoute.Library },
                onLectureCreated = { newLectureId ->
                    route = LectraRoute.Studio(newLectureId)
                }
            )
        }

        is LectraRoute.Studio -> {
            val studioViewModel: LectureStudioViewModel = viewModel(
                key = "studio_${currentUserId}_${isGuest}_${activeRoute.lectureId}",
                factory = viewModelFactory {
                    initializer {
                        val repo = if (isGuest) {
                            LectraRepository.forGuest()
                        } else {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(
                                app.getString(R.string.firestore_database_id)
                            )
                            LectraRepository(db)
                        }
                        LectureStudioViewModel(
                            repository = repo,
                            aiService = LectureAiService(),
                            currentUserId = currentUserId,
                            lectureId = activeRoute.lectureId
                        )
                    }
                }
            )
            LectureStudioScreen(
                viewModel = studioViewModel,
                onBack = { route = LectraRoute.Library }
            )
        }
    }
}
