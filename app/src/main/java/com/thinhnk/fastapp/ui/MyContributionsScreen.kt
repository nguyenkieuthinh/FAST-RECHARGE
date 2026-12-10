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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.remote.ContributionDoc
import kotlinx.coroutines.launch

@Composable
fun MyContributionsScreen(
    app: FastApp,
    uid: String,
    onBack: () -> Unit,
    onOpenContribution: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<ContributionDoc>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        loading = true
        scope.launch {
            runCatching { app.contributionRepository.listMine(uid) }
                .onSuccess { items = it }
                .onFailure { message = it.message ?: "Không tải được đóng góp." }
            loading = false
        }
    }

    LaunchedEffect(uid) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Đóng góp của tôi",
            onBack = onBack,
            actions = {
                TextButton(onClick = { refresh() }) { Text("Tải lại") }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (loading) {
                item { EmptyState("Đang tải…") }
            } else if (items.isEmpty()) {
                item { EmptyState("Bạn chưa gửi đóng góp nào. Vào tab Đóng góp để thêm trạm.") }
            } else {
                items(items, key = { it.id }) { item ->
                    Card(
                        onClick = { onOpenContribution(item.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                StatusChip(item.status)
                            }
                            Text(
                                text = item.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = listOfNotNull(
                                    item.operator.takeIf { it.isNotBlank() },
                                    item.powers.takeIf { it.isNotBlank() }?.let { "$it kW" },
                                    item.ports.takeIf { it > 0 }?.let { "$it cổng" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (item.note.isNotBlank()) {
                                Text(item.note, style = MaterialTheme.typography.bodySmall)
                            }
                            if (item.reason.isNotBlank()) {
                                Text(
                                    text = "Lý do: ${item.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Text(
                                text = formatDate(item.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            message?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
    }
}
