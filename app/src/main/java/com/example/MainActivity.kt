package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CurrentAffairsRepository
import com.example.data.GameKeys
import com.example.data.HamzyornRepository
import com.example.data.ThemePreferences
import com.example.data.VaultRepository
import com.example.ui.HamzyornApp
import com.example.ui.HamzyornViewModel
import com.example.ui.components.HamzyornSplashOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.HamzyornPlayTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themePreferences = ThemePreferences(applicationContext)
        setContent {
            val isDarkMode by themePreferences.isDarkMode.collectAsStateWithLifecycle(initialValue = true)
            val soundEnabled by themePreferences.isSoundEnabled.collectAsStateWithLifecycle(initialValue = true)
            val lastGameKey by themePreferences.lastGameKey.collectAsStateWithLifecycle(initialValue = GameKeys.MATH)
            val lastLessonId by themePreferences.lastLessonId.collectAsStateWithLifecycle(initialValue = "lesson_math_1")

            HamzyornPlayTheme(darkTheme = isDarkMode) {
                AppRoot(
                    themePreferences = themePreferences,
                    isDarkMode = isDarkMode,
                    soundEnabled = soundEnabled,
                    lastGameKey = lastGameKey,
                    lastLessonId = lastLessonId
                )
            }
        }
    }
}

@Composable
private fun AppRoot(
    themePreferences: ThemePreferences,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    lastGameKey: String,
    lastLessonId: String
) {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Render lightweight splash first so MainActivity commits its initial frame well under 1000ms
    // and Credential Manager / Firestore listeners never race against the window startup sync.
    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 320),
        modifier = Modifier.fillMaxSize(),
        label = "app_root_splash"
    ) { splashActive ->
        if (splashActive) {
            HamzyornSplashOverlay()
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                } else {
                    val uid = user.uid
                    key(uid) {
                        val vm: HamzyornViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    HamzyornViewModel(
                                        HamzyornRepository(db),
                                        VaultRepository(db),
                                        CurrentAffairsRepository(db),
                                        uid
                                    )
                                }
                            }
                        )
                        HamzyornApp(
                            viewModel = vm,
                            themePreferences = themePreferences,
                            isDarkMode = isDarkMode,
                            soundEnabled = soundEnabled,
                            lastGameKey = lastGameKey,
                            lastLessonId = lastLessonId
                        )
                    }
                }
            }
        }
    }
}
