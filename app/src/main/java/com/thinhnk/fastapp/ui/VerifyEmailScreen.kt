package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun VerifyEmailScreen(user: FirebaseUser, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Xác minh email", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("📧", style = MaterialTheme.typography.displayMedium)
            Text(
                text = if (user.isEmailVerified) {
                    "Email đã được xác minh."
                } else {
                    "Mở hộp thư ${user.email.orEmpty()} và bấm liên kết xác minh. " +
                        "Kiểm tra cả mục Spam."
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Start,
            )

            if (!user.isEmailVerified) {
                Button(
                    onClick = {
                        scope.launch {
                            runCatching { user.sendEmailVerification().await() }
                                .onSuccess { message = "Đã gửi lại email xác minh." }
                                .onFailure { message = it.message ?: "Gửi thất bại." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Gửi lại email") }

                OutlinedButton(
                    onClick = {
                        loading = true
                        scope.launch {
                            runCatching { user.reload().await() }
                                .onSuccess {
                                    message = if (user.isEmailVerified) {
                                        "Đã xác minh thành công."
                                    } else {
                                        "Chưa xác minh. Hãy bấm liên kết trong email."
                                    }
                                }
                                .onFailure { message = it.message ?: "Không kiểm tra được." }
                            loading = false
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (loading) "Đang kiểm tra…" else "Tôi đã xác minh") }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(if (user.isEmailVerified) "Tiếp tục" else "Để sau")
            }

            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
