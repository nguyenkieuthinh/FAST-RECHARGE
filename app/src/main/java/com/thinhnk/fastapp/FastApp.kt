package com.thinhnk.fastapp

import android.app.Application
import com.thinhnk.fastapp.auth.AuthRepository
import com.thinhnk.fastapp.auth.UserProfileRepository
import com.thinhnk.fastapp.data.AppDatabase
import com.thinhnk.fastapp.data.SavedDao
import com.thinhnk.fastapp.data.SeedImporter
import com.thinhnk.fastapp.data.StationDao
import com.thinhnk.fastapp.data.remote.ContributionRemoteRepository
import com.thinhnk.fastapp.data.remote.ReportRemoteRepository
import com.thinhnk.fastapp.data.remote.ReviewRemoteRepository
import com.thinhnk.fastapp.data.remote.SavedRemoteRepository
import com.thinhnk.fastapp.data.remote.StationRemoteRepository
import com.thinhnk.fastapp.data.remote.UserRemoteRepository
import com.google.firebase.FirebaseApp
import org.maplibre.android.MapLibre
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FastApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var seedJob: Job? = null

    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val stationDao: StationDao by lazy { database.stationDao() }
    val savedDao: SavedDao by lazy { database.savedDao() }

    /** false khi chưa đặt app/google-services.json */
    val firebaseReady: Boolean by lazy { FirebaseApp.getApps(this).isNotEmpty() }

    val authRepository: AuthRepository by lazy { AuthRepository() }
    val profileRepository: UserProfileRepository by lazy { UserProfileRepository() }

    val prefs by lazy { getSharedPreferences("fast_sync", MODE_PRIVATE) }

    val savedRemoteRepository by lazy { SavedRemoteRepository() }
    val stationRemoteRepository by lazy { StationRemoteRepository() }
    val reviewRepository by lazy { ReviewRemoteRepository() }
    val reportRepository by lazy { ReportRemoteRepository() }
    val contributionRepository by lazy { ContributionRemoteRepository() }
    val userRemoteRepository by lazy { UserRemoteRepository() }

    override fun onCreate() {
        super.onCreate()

        // Bắt buộc trước khi tạo MapView của MapLibre.
        MapLibre.getInstance(this)

        seedJob = appScope.launch {
            runCatching { SeedImporter(this@FastApp, stationDao).importIfNeeded() }
        }
    }

    /** Chờ seed JSON nạp xong trước khi đồng bộ Firestore để không ghi đè dữ liệu. */
    suspend fun ensureSeedLoaded() {
        seedJob?.join()
    }
}
