package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.remote.ReviewDoc
import kotlinx.coroutines.launch

@Composable
fun MyReviewsScreen(
    app: FastApp,
    uid: String,
    onBack: () -> Unit,
    onEdit: (stationId: String, reviewId: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val stations by app.stationDao.observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var reviews by remember { mutableStateOf<List<ReviewDoc>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var deleteTarget by remember { mutableStateOf<ReviewDoc?>(null) }

    fun refresh() {
        loading = true
        scope.launch {
            reviews = runCatching { app.reviewRepository.listMine(uid) }.getOrDefault(emptyList())
            loading = false
        }
    }

    LaunchedEffect(uid) { refresh() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val names = remember(stations) { stations.associate { it.id to it.name } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Đánh giá của tôi",
            onBack = onBack,
            actions = { TextButton(onClick = { refresh() }) { Text("Tải lại") } },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (loading) {
                item { EmptyState("Đang tải…") }
            } else if (reviews.isEmpty()) {
                item { EmptyState("Bạn chưa viết đánh giá nào.") }
            } else {
                items(reviews, key = { it.id }) { review ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = names[review.stationId] ?: review.stationId,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("${review.stars} ★")
                            }
                            if (review.comment.isNotBlank()) {
                                Text(review.comment, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = formatDate(review.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onEdit(review.stationId, review.id) }) {
                                    Text("Sửa")
                                }
                                TextButton(onClick = { deleteTarget = review }) {
                                    Text("Xóa")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { review ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa đánh giá?") },
            text = { Text("Đánh giá này sẽ bị xóa khỏi Firestore.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            runCatching { app.reviewRepository.delete(review.id) }
                            deleteTarget = null
                            refresh()
                        }
                    },
                ) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Hủy") }
            },
        )
    }
}
