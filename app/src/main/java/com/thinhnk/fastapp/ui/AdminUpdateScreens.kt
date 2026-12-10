package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.thinhnk.fastapp.data.remote.ReportDoc
import kotlinx.coroutines.launch

@Composable
fun AdminContributionUpdateScreen(
    app: FastApp,
    contributionId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var item by remember { mutableStateOf<ContributionDoc?>(null) }
    var status by remember { mutableStateOf("pending") }
    var reason by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(contributionId) {
        item = runCatching { app.contributionRepository.get(contributionId) }.getOrNull()
        item?.let {
            status = it.status
            reason = it.reason
        }
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Cập nhật đóng góp", onBack = onBack)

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
                    Text(data.name, style = MaterialTheme.typography.headlineSmall)
                    Text(data.address, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LabelValue("Người gửi", data.uid)
                    LabelValue("Toạ độ", "%.5f, %.5f".format(data.lat, data.lng))
                    LabelValue("Công suất", data.powers)
                    LabelValue("Số cổng", data.ports.toString())

                    SectionTitle("Trạng thái")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("pending" to "Chờ duyệt", "approved" to "Đã duyệt", "rejected" to "Từ chối")
                            .forEach { (value, label) ->
                                FilterChip(
                                    selected = status == value,
                                    onClick = { status = value },
                                    label = { Text(label) },
                                )
                            }
                    }

                    if (status == "rejected") {
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Lý do từ chối") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                        )
                    }

                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

                    Button(
                        onClick = {
                            if (saving) return@Button
                            saving = true
                            scope.launch {
                                runCatching {
                                    app.contributionRepository.updateStatus(
                                        contributionId,
                                        status,
                                        reason,
                                    )
                                    message = "Đã cập nhật trạng thái."
                                    onSaved()
                                }.onFailure { message = it.message ?: "Cập nhật thất bại." }
                                saving = false
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (saving) "Đang lưu…" else "Lưu trạng thái") }
                }
            }
        }
    }
}

@Composable
fun AdminReportUpdateScreen(
    app: FastApp,
    reportId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var item by remember { mutableStateOf<ReportDoc?>(null) }
    var status by remember { mutableStateOf("new") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reportId) {
        item = runCatching { app.reportRepository.get(reportId) }.getOrNull()
        item?.let { status = it.status }
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Cập nhật báo lỗi", onBack = onBack)

        when {
            loading -> EmptyState("Đang tải…")
            item == null -> EmptyState("Không tìm thấy báo lỗi.")
            else -> {
                val data = item!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(data.type, style = MaterialTheme.typography.headlineSmall)
                    Text("Trạm: ${data.stationId}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LabelValue("Người báo", data.uid)
                    LabelValue("Thời gian", formatDate(data.createdAt))
                    if (data.note.isNotBlank()) LabelValue("Mô tả", data.note)

                    SectionTitle("Trạng thái")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("new" to "Mới", "processing" to "Đang xử lý", "resolved" to "Đã xử lý")
                            .forEach { (value, label) ->
                                FilterChip(
                                    selected = status == value,
                                    onClick = { status = value },
                                    label = { Text(label) },
                                )
                            }
                    }

                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

                    Button(
                        onClick = {
                            if (saving) return@Button
                            saving = true
                            scope.launch {
                                runCatching {
                                    app.reportRepository.updateStatus(reportId, status)
                                    message = "Đã cập nhật trạng thái."
                                    onSaved()
                                }.onFailure { message = it.message ?: "Cập nhật thất bại." }
                                saving = false
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (saving) "Đang lưu…" else "Lưu trạng thái") }
                }
            }
        }
    }
}

@Composable
fun AdminReportFilterScreen(
    current: String,
    onBack: () -> Unit,
    onApply: (String) -> Unit,
) {
    var selected by remember { mutableStateOf(current) }
    val options = listOf(
        "all" to "Tất cả",
        "new" to "Mới",
        "processing" to "Đang xử lý",
        "resolved" to "Đã xử lý",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Lọc báo cáo", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Chọn trạng thái báo lỗi cần xem.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            options.forEach { (value, label) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { selected = value },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                )
            }
            Button(
                onClick = { onApply(selected) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Xem kết quả") }
        }
    }
}
