package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.R
import com.thinhnk.fastapp.auth.AuthRepository
import com.thinhnk.fastapp.auth.authErrorMessage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val GITHUB_URL = "https://github.com/nguyenkieuthinh/FAST-RECHARGE"

@Composable
fun ProfileScreen(
    app: FastApp,
    user: FirebaseUser,
    onMyContributions: () -> Unit,
    onMyReviews: () -> Unit,
    onVerifyEmail: () -> Unit,
    onAdmin: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val auth = app.authRepository

    var message by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf("user") }
    var savedCount by remember { mutableIntStateOf(0) }
    var reviewCount by remember { mutableIntStateOf(0) }
    var contributionCount by remember { mutableIntStateOf(0) }
    var editName by remember { mutableStateOf(false) }
    var nameText by remember { mutableStateOf(user.displayName.orEmpty()) }
    var deleteAccount by remember { mutableStateOf(false) }

    val googleIdToken = rememberGoogleIdTokenProvider()
    val isGuest = user.isAnonymous
    val hasGoogle = auth.hasProvider(AuthRepository.PROVIDER_GOOGLE)
    val hasPassword = auth.hasProvider(AuthRepository.PROVIDER_PASSWORD)

    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    LaunchedEffect(user.uid) {
        role = runCatching { app.userRemoteRepository.getRole(user.uid) }.getOrDefault("user")
        savedCount = runCatching { app.savedDao.countItems() }.getOrDefault(0)
        reviewCount = runCatching { app.reviewRepository.listMine(user.uid).size }.getOrDefault(0)
        contributionCount = runCatching {
            app.contributionRepository.listMine(user.uid).size
        }.getOrDefault(0)
    }

    fun run(block: suspend () -> String?) {
        if (loading) return
        loading = true
        message = null
        scope.launch {
            try {
                message = block()
            } catch (error: Throwable) {
                message = authErrorMessage(error)
            } finally {
                loading = false
            }
        }
    }

    fun startGoogle(link: Boolean) {
        if (loading) return
        loading = true
        googleBusy = true
        message = null
        scope.launch {
            try {
                val idToken = googleIdToken(context)
                if (link) {
                    auth.linkGoogleWithIdToken(idToken)
                    message = "Đã liên kết Google."
                } else {
                    auth.signInWithGoogleIdToken(idToken)
                }
            } catch (cancel: GoogleSignInCancelled) {
                message = cancel.message
            } catch (error: Throwable) {
                message = authErrorMessage(error)
            } finally {
                googleBusy = false
                loading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Hồ sơ",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = when {
                        !user.displayName.isNullOrBlank() -> user.displayName!!
                        !user.email.isNullOrBlank() -> user.email!!
                        isGuest -> "Khách"
                        else -> "Người dùng"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                user.email?.let { email ->
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!user.isEmailVerified && hasPassword) {
                        Text(
                            text = "Email chưa xác minh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Text(
                    text = "Vai trò: ${if (role == "admin") "Quản trị" else "Người dùng"}",
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = { editName = true }) { Text("Sửa tên hiển thị") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("Đã lưu", savedCount, Modifier.weight(1f))
            StatBox("Đánh giá", reviewCount, Modifier.weight(1f))
            StatBox("Đóng góp", contributionCount, Modifier.weight(1f))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Dữ liệu Firebase",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Trạm đã lưu, đánh giá và đóng góp được đồng bộ qua Cloud Firestore. " +
                        "Bản đồ vẫn xem được khi mất mạng nhờ Room.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        OutlinedButton(onClick = onMyContributions, modifier = Modifier.fillMaxWidth()) {
            Text("Đóng góp của tôi")
        }
        OutlinedButton(onClick = onMyReviews, modifier = Modifier.fillMaxWidth()) {
            Text("Đánh giá của tôi")
        }
        if (role == "admin") {
            Button(onClick = onAdmin, modifier = Modifier.fillMaxWidth()) {
                Text("Quản trị hệ thống")
            }
        }

        if (hasPassword && !hasGoogle) {
            OutlinedButton(
                onClick = { startGoogle(link = true) },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (googleBusy) "Đang mở Google…" else "Liên kết tài khoản Google") }
        }

        if (hasPassword && !user.isEmailVerified) {
            OutlinedButton(
                onClick = onVerifyEmail,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Xác minh email") }
        }

        if (isGuest) {
            OutlinedButton(
                onClick = { startGoogle(link = false) },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (googleBusy) "Đang mở Google…" else stringResource(R.string.continue_google)) }
        }

        message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        HorizontalDivider()

        OutlinedButton(
            onClick = { runCatching { uriHandler.openUri(GITHUB_URL) } },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_github),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Mã nguồn trên GitHub")
        }

        Text(
            text = GITHUB_URL,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        HorizontalDivider()

        OutlinedButton(
            onClick = { auth.signOut() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isGuest) "Thoát chế độ khách" else "Đăng xuất") }

        if (!isGuest) {
            TextButton(
                onClick = { deleteAccount = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Xóa tài khoản", color = MaterialTheme.colorScheme.error) }
        }

        Text(
            text = stringResource(R.string.data_credit),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (versionName.isNotBlank()) {
            Text(
                text = "Phiên bản $versionName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (editName) {
        AlertDialog(
            onDismissRequest = { editName = false },
            title = { Text("Sửa tên hiển thị") },
            text = {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Tên") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = nameText.trim()
                        if (name.isBlank()) return@Button
                        scope.launch {
                            runCatching {
                                app.userRemoteRepository.updateDisplayName(user.uid, name)
                                app.profileRepository.updateDisplayName(user, name)
                            }.onFailure { message = it.message }
                            editName = false
                        }
                    },
                ) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { editName = false }) { Text("Hủy") } },
        )
    }

    if (deleteAccount) {
        AlertDialog(
            onDismissRequest = { deleteAccount = false },
            title = { Text("Xóa tài khoản?") },
            text = { Text("Tài khoản Firebase sẽ bị xóa. Dữ liệu Firestore có thể còn lại.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            runCatching { user.delete().await() }
                                .onFailure { message = authErrorMessage(it) }
                            deleteAccount = false
                        }
                    },
                ) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteAccount = false }) { Text("Hủy") } },
        )
    }
}

@Composable
private fun StatBox(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(value.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
