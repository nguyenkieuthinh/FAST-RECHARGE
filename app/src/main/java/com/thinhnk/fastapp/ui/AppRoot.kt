package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.R
import kotlinx.coroutines.delay

private const val KEY_ONBOARDING = "onboarding_seen"
private const val KEY_STATION_SYNC = "station_sync"

@Composable
fun AppRoot() {
    val app = LocalContext.current.applicationContext as FastApp

    if (!app.firebaseReady) {
        SetupScreen()
        return
    }

    val auth = remember { app.authRepository }
    val user by auth.authState.collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var splashDone by remember { mutableStateOf(false) }
    var onboardingSeen by remember { mutableStateOf(app.prefs.getBoolean(KEY_ONBOARDING, false)) }

    LaunchedEffect(Unit) {
        delay(850)
        splashDone = true
    }

    // Đồng bộ thay đổi trạm từ Firestore vào Room (không cần đăng nhập).
    LaunchedEffect(Unit) {
        app.ensureSeedLoaded()
        val since = app.prefs.getLong(KEY_STATION_SYNC, 0L)
        runCatching { app.stationRemoteRepository.pullChanges(since, app.stationDao) }
        val latest = runCatching { app.stationDao.maxRemoteUpdatedAt() }.getOrNull() ?: since
        app.prefs.edit().putLong(KEY_STATION_SYNC, latest).apply()
    }

    LaunchedEffect(user?.uid) {
        val current = user ?: return@LaunchedEffect
        runCatching { app.profileRepository.ensureProfile(current) }
        runCatching { app.savedRemoteRepository.pull(current.uid, app.savedDao) }
    }

    when {
        !splashDone -> SplashScreen()
        !onboardingSeen -> OnboardingScreen(
            onDone = {
                app.prefs.edit().putBoolean(KEY_ONBOARDING, true).apply()
                onboardingSeen = true
            },
        )
        user == null -> AuthScreen(auth)
        else -> AppNavHost(app = app, user = user!!)
    }
}

@Composable
private fun SetupScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = LocalContext.current.getString(R.string.firebase_missing_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = LocalContext.current.getString(R.string.firebase_missing_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
