package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import kotlinx.coroutines.launch

private val reportTypes = listOf("Trạm hỏng", "Đã đóng cửa", "Sai vị trí", "Khác")

@Composable
fun WriteReviewScreen(
    app: FastApp,
    stationId: String,
    mode: String,
    reviewId: String?,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val station by app.stationDao.observeById(stationId)
        .collectAsStateWithLifecycle(initialValue = null)

    var tab by rememberSaveable { mutableIntStateOf(if (mode == "report") 1 else 0) }
    var stars by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }
    var reportType by rememberSaveable { mutableStateOf(reportTypes.first()) }
    var note by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val editing = !reviewId.isNullOrBlank()

    LaunchedEffect(reviewId) {
        if (editing) {
            runCatching { app.reviewRepository.get(reviewId!!) }.getOrNull()?.let { review ->
                stars = review.stars
                comment = review.comment
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = if (editing) "Sửa đánh giá" else "Đánh giá & báo lỗi",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = station?.name ?: "Trạm $stationId",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            if (!editing) {
                TabRow(selectedTabIndex = tab) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("Đánh giá") },
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("Báo lỗi") },
                    )
                }
            }

            if (tab == 0 || editing) {
                Text("Số sao", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { value ->
                        TextButton(onClick = { stars = value }) {
                            Text(
                                text = if (value <= stars) "★" else "☆",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Bình luận") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )

                Button(
                    onClick = {
                        if (loading) return@Button
                        if (stars <= 0) {
                            message = "Chọn số sao trước khi gửi."
                            return@Button
                        }
                        loading = true
                        message = null
                        scope.launch {
                            try {
                                val uid = app.authRepository.currentUser?.uid
                                if (uid == null) {
                                    message = "Cần đăng nhập để đánh giá."
                                    return@launch
                                }
                                if (editing) {
                                    app.reviewRepository.update(reviewId!!, stars, comment.trim())
                                } else {
                                    val name = app.authRepository.currentUser?.displayName
                                        ?: app.authRepository.currentUser?.email
                                        ?: "Người dùng"
                                    app.reviewRepository.add(
                                        stationId = stationId,
                                        uid = uid,
                                        userName = name,
                                        stars = stars,
                                        comment = comment.trim(),
                                    )
                                }
                                onDone()
                            } catch (error: Throwable) {
                                message = error.message ?: "Gửi thất bại."
                            } finally {
                                loading = false
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (loading) "Đang gửi…" else if (editing) "Cập nhật" else "Gửi đánh giá") }
            } else {
                Text("Loại báo lỗi", style = MaterialTheme.typography.titleSmall)
                reportTypes.forEach { type ->
                    FilterChip(
                        selected = reportType == type,
                        onClick = { reportType = type },
                        label = { Text(type) },
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Mô tả thêm") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )

                Button(
                    onClick = {
                        if (loading) return@Button
                        loading = true
                        message = null
                        scope.launch {
                            try {
                                val uid = app.authRepository.currentUser?.uid
                                if (uid == null) {
                                    message = "Cần đăng nhập để báo lỗi."
                                    return@launch
                                }
                                app.reportRepository.add(
                                    stationId = stationId,
                                    uid = uid,
                                    type = reportType,
                                    note = note.trim(),
                                )
                                onDone()
                            } catch (error: Throwable) {
                                message = error.message ?: "Gửi thất bại."
                            } finally {
                                loading = false
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (loading) "Đang gửi…" else "Gửi báo lỗi") }
            }

            message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
