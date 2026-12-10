package com.thinhnk.fastapp.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.DEFAULT_LIST_ID
import com.thinhnk.fastapp.data.SavedItemEntity
import com.thinhnk.fastapp.data.ensureDefaultList
import com.thinhnk.fastapp.data.remote.ReviewDoc
import kotlinx.coroutines.launch

@Composable
fun StationDetailScreen(
    app: FastApp,
    stationId: String,
    onBack: () -> Unit,
    onWriteReview: (String) -> Unit,
    onReport: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val station by app.stationDao.observeById(stationId)
        .collectAsStateWithLifecycle(initialValue = null)

    var listId by remember { mutableStateOf(DEFAULT_LIST_ID) }
    var reviews by remember { mutableStateOf<List<ReviewDoc>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        listId = runCatching { app.savedDao.ensureDefaultList().id }.getOrDefault(DEFAULT_LIST_ID)
    }

    val savedIds by remember(listId) { app.savedDao.observeItemIds(listId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(stationId) {
        reviews = runCatching { app.reviewRepository.listForStation(stationId) }
            .getOrDefault(emptyList())
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, stationId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    reviews = runCatching { app.reviewRepository.listForStation(stationId) }
                        .getOrDefault(emptyList())
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Chi tiết trạm", onBack = onBack)

        val current = station
        if (current == null) {
            EmptyState("Đang tải trạm…")
            return@Column
        }

        val isSaved = stationId in savedIds
        val average = if (reviews.isEmpty()) 0.0 else reviews.map { it.stars }.average()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = current.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(current.status)
                Text(
                    text = if (current.operator.isBlank()) "Khác" else current.operator,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (current.address.isNotBlank()) {
                Text(
                    text = current.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val uri = Uri.parse(
                            "geo:${current.lat},${current.lng}" +
                                "?q=${current.lat},${current.lng}(${Uri.encode(current.name)})",
                        )
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                ) { Text("Chỉ đường") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val uid = app.authRepository.currentUser?.uid
                            if (isSaved) {
                                app.savedDao.removeItem(listId, stationId)
                                if (uid != null) {
                                    runCatching { app.savedRemoteRepository.remove(uid, stationId) }
                                }
                            } else {
                                app.savedDao.addItem(
                                    SavedItemEntity(
                                        listId = listId,
                                        stationId = stationId,
                                        addedAt = System.currentTimeMillis(),
                                    ),
                                )
                                if (uid != null) {
                                    val list = app.savedDao.findList(listId)
                                    runCatching {
                                        app.savedRemoteRepository.save(
                                            uid = uid,
                                            listId = listId,
                                            listName = list?.name ?: "Trạm đã lưu",
                                            stationId = stationId,
                                        )
                                    }
                                }
                            }
                            message = if (isSaved) "Đã bỏ lưu trạm." else "Đã lưu trạm."
                        }
                    },
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                    )
                    Text(if (isSaved) "  Đã lưu" else "  Lưu trạm")
                }

                TextButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${current.name}\n${current.address}\n" +
                                    "https://www.google.com/maps/search/?api=1&query=" +
                                    "${current.lat},${current.lng}",
                            )
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(share, "Chia sẻ trạm"))
                        }
                    },
                ) { Text("Chia sẻ") }
            }

            HorizontalDivider()

            SectionTitle("Thông số trạm")
            LabelValue("Mở cửa", current.openHours)
            LabelValue("Số cổng", if (current.ports > 0) "${current.ports} cổng" else "")
            LabelValue("Công suất", current.powerList.joinToString(", ") { formatPowerValue(it) } + if (current.powerList.isEmpty()) "" else " kW")
            LabelValue("Cập nhật", current.updatedAt)
            LabelValue("Nguồn", "EVCS (${current.source})")

            if (current.powerPortList.isNotEmpty()) {
                SectionTitle("Cổng theo công suất")
                current.powerPortList.forEach { (power, count) ->
                    LabelValue("${power} kW", "$count cổng")
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionTitle("Đánh giá")
                Text(
                    text = if (reviews.isEmpty()) "Chưa có" else String.format("%.1f ★ (%d)", average, reviews.size),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onWriteReview(stationId) }) { Text("Viết đánh giá") }
                OutlinedButton(onClick = { onReport(stationId) }) { Text("Báo lỗi") }
            }

            reviews.take(5).forEach { review ->
                InfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = review.userName.ifBlank { "Người dùng" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("${review.stars} ★", style = MaterialTheme.typography.bodySmall)
                    }
                    if (review.comment.isNotBlank()) {
                        Text(review.comment, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = formatDate(review.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            Text(
                text = "Khoảng cách và trạng thái cổng có thể thay đổi. Kiểm tra app của hãng trước khi đi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
