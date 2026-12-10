package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.remote.ContributionDoc

@Composable
fun ContributionDetailScreen(
    app: FastApp,
    contributionId: String,
    onBack: () -> Unit,
) {
    var item by remember { mutableStateOf<ContributionDoc?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(contributionId) {
        item = runCatching { app.contributionRepository.get(contributionId) }.getOrNull()
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Chi tiết đóng góp", onBack = onBack)

        when {
            loading -> EmptyState("Đang tải…")
            item == null -> EmptyState("Không tìm thấy đóng góp.")
            else -> {
                val data = item!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(data.name, style = MaterialTheme.typography.headlineSmall)
                            StatusChip(data.status)
                            Text(
                                text = data.address,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    SectionTitle("Thông tin gửi")
                    LabelValue("Nhà vận hành", data.operator)
                    LabelValue("Công suất", data.powers + if (data.powers.isBlank()) "" else " kW")
                    LabelValue("Số cổng", if (data.ports > 0) "${data.ports} cổng" else "")
                    LabelValue("Toạ độ", "%.5f, %.5f".format(data.lat, data.lng))
                    LabelValue("Thời gian", formatDate(data.createdAt))
                    if (data.note.isNotBlank()) LabelValue("Ghi chú", data.note)
                    if (data.reason.isNotBlank()) LabelValue("Lý do từ chối", data.reason)

                    HorizontalDivider()
                    Text(
                        text = "Đóng góp do người dùng gửi, admin kiểm tra trước khi đưa lên bản đồ.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
