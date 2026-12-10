package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.StationEntity
import com.thinhnk.fastapp.data.remote.ContributionDoc
import com.thinhnk.fastapp.data.remote.ReportDoc
import com.thinhnk.fastapp.data.remote.UserDoc
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun AdminDashboardScreen(
    app: FastApp,
    onBack: () -> Unit,
    onStations: () -> Unit,
    onContributions: () -> Unit,
    onReports: () -> Unit,
    onUsers: () -> Unit,
) {
    var stations by remember { mutableStateOf(0) }
    var contributions by remember { mutableStateOf(0) }
    var reports by remember { mutableStateOf(0) }
    var users by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        stations = runCatching { app.stationDao.count() }.getOrDefault(0)
        contributions = runCatching { app.contributionRepository.listAll().size }.getOrDefault(0)
        reports = runCatching { app.reportRepository.listAll().size }.getOrDefault(0)
        users = runCatching { app.userRemoteRepository.listUsers().size }.getOrDefault(0)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Quản trị", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Tổng quan", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Trạm", stations, Modifier.weight(1f))
                StatCard("Đóng góp", contributions, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Báo lỗi", reports, Modifier.weight(1f))
                StatCard("Người dùng", users, Modifier.weight(1f))
            }
            OutlinedButton(onClick = onStations, modifier = Modifier.fillMaxWidth()) {
                Text("Quản lý trạm")
            }
            OutlinedButton(onClick = onContributions, modifier = Modifier.fillMaxWidth()) {
                Text("Duyệt đóng góp")
            }
            OutlinedButton(onClick = onReports, modifier = Modifier.fillMaxWidth()) {
                Text("Xử lý báo lỗi")
            }
            OutlinedButton(onClick = onUsers, modifier = Modifier.fillMaxWidth()) {
                Text("Người dùng và phân quyền")
            }
            Text(
                text = "Quyền admin được kiểm tra bằng trường role trong users/{uid} và Firestore Rules.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun AdminStationsScreen(
    app: FastApp,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val stations by app.stationDao.observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var query by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<StationEntity?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val filtered = remember(stations, query) {
        val text = query.trim()
        stations.asSequence()
            .filter {
                text.isBlank() ||
                    it.name.contains(text, ignoreCase = true) ||
                    it.address.contains(text, ignoreCase = true) ||
                    it.operator.contains(text, ignoreCase = true)
            }
            .take(300)
            .toList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Quản lý trạm",
            onBack = onBack,
            actions = { TextButton(onClick = { onEdit("new") }) { Text("Thêm") } },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Tìm trạm") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            item {
                Text(
                    text = "Hiển thị ${filtered.size}/${stations.size} trạm",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            items(filtered.size, key = { filtered[it].id }) { index ->
                val station = filtered[index]
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(station.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = station.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StatusChip(station.status)
                            Row {
                                TextButton(onClick = { onEdit(station.id) }) { Text("Sửa") }
                                TextButton(onClick = { deleteTarget = station }) { Text("Xóa") }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { station ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Ẩn trạm?") },
            text = { Text("Trạm sẽ bị ẩn khỏi bản đồ và danh sách. Có thể khôi phục bằng cách sửa status.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                app.stationRemoteRepository.hide(station.id)
                                app.stationDao.deleteById(station.id)
                                message = "Đã ẩn ${station.name}."
                            }.onFailure { message = it.message ?: "Không ẩn được trạm." }
                            deleteTarget = null
                        }
                    },
                ) { Text("Ẩn") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Hủy") }
            },
        )
    }
}

@Composable
fun AdminStationEditScreen(
    app: FastApp,
    stationId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isNew = stationId == "new"

    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var operator by remember { mutableStateOf("") }
    var powers by remember { mutableStateOf("") }
    var ports by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("active") }
    var openHours by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("admin") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(isNew) }

    LaunchedEffect(stationId) {
        if (!isNew) {
            val station = runCatching { app.stationDao.findById(stationId) }.getOrNull()
            if (station != null) {
                name = station.name
                address = station.address
                lat = station.lat.toString()
                lng = station.lng.toString()
                operator = station.operator
                powers = station.powers
                ports = station.ports.toString()
                status = station.status
                openHours = station.openHours
                source = station.source
            }
            loaded = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = if (isNew) "Thêm trạm" else "Sửa trạm", onBack = onBack)

        if (!loaded) {
            EmptyState("Đang tải trạm…")
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên trạm *") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Địa chỉ") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = lat,
                    onValueChange = { lat = it },
                    label = { Text("Vĩ độ *") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = lng,
                    onValueChange = { lng = it },
                    label = { Text("Kinh độ *") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
            OutlinedTextField(
                value = operator,
                onValueChange = { operator = it },
                label = { Text("Nhà vận hành") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = powers,
                onValueChange = { powers = it },
                label = { Text("Công suất (kW), cách nhau dấu phẩy") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ports,
                onValueChange = { ports = it.filter(Char::isDigit) },
                label = { Text("Số cổng") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            OutlinedTextField(
                value = openHours,
                onValueChange = { openHours = it },
                label = { Text("Giờ mở cửa") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                label = { Text("Nguồn dữ liệu") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = status == "active",
                    onClick = { status = "active" },
                    label = { Text("Hoạt động") },
                )
                FilterChip(
                    selected = status == "closed",
                    onClick = { status = "closed" },
                    label = { Text("Đã đóng") },
                )
            }

            message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (loading) return@Button
                    val latValue = lat.toDoubleOrNull()
                    val lngValue = lng.toDoubleOrNull()
                    if (name.isBlank() || latValue == null || lngValue == null) {
                        message = "Nhập tên, vĩ độ và kinh độ."
                        return@Button
                    }
                    loading = true
                    message = null
                    scope.launch {
                        try {
                            val entity = StationEntity(
                                id = if (isNew) "st_admin_${UUID.randomUUID().toString().take(8)}" else stationId,
                                name = name.trim(),
                                address = address.trim(),
                                lat = latValue,
                                lng = lngValue,
                                operator = operator.trim(),
                                powers = powers.trim(),
                                powerPorts = "",
                                ports = ports.toIntOrNull() ?: 0,
                                status = status,
                                openHours = openHours.trim(),
                                updatedAt = "",
                                source = source.trim().ifBlank { "admin" },
                            )
                            app.stationRemoteRepository.upsert(entity)
                            app.stationDao.upsert(entity)
                            onSaved()
                        } catch (error: Throwable) {
                            message = error.message ?: "Lưu thất bại. Kiểm tra quyền admin."
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (loading) "Đang lưu…" else "Lưu trạm") }
        }
    }
}

@Composable
fun AdminContributionsScreen(
    app: FastApp,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<ContributionDoc>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var rejectTarget by remember { mutableStateOf<ContributionDoc?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    fun refresh() {
        loading = true
        scope.launch {
            items = runCatching { app.contributionRepository.listAll() }.getOrDefault(emptyList())
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Duyệt đóng góp",
            onBack = onBack,
            actions = { TextButton(onClick = { refresh() }) { Text("Tải lại") } },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            if (loading) {
                item { EmptyState("Đang tải…") }
            } else if (items.isEmpty()) {
                item { EmptyState("Không có đóng góp nào.") }
            } else {
                items(items.size, key = { items[it].id }) { index ->
                    val item = items[index]
                    Card(
                        onClick = { onOpen(item.id) },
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
                                Text(item.name, fontWeight = FontWeight.SemiBold)
                                StatusChip(item.status)
                            }
                            Text(item.address, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = listOfNotNull(
                                    item.operator.takeIf { it.isNotBlank() },
                                    item.powers.takeIf { it.isNotBlank() }?.let { "$it kW" },
                                    item.ports.takeIf { it > 0 }?.let { "$it cổng" },
                                    "%.5f, %.5f".format(item.lat, item.lng),
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (item.note.isNotBlank()) {
                                Text(item.note, style = MaterialTheme.typography.bodySmall)
                            }
                            if (item.status == "pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    val station = StationEntity(
                                                        id = "st_c_${item.id.take(8)}",
                                                        name = item.name,
                                                        address = item.address,
                                                        lat = item.lat,
                                                        lng = item.lng,
                                                        operator = item.operator,
                                                        powers = item.powers,
                                                        powerPorts = "",
                                                        ports = item.ports,
                                                        status = "active",
                                                        openHours = "24/7 • Cộng đồng",
                                                        updatedAt = "",
                                                        source = "contribution",
                                                    )
                                                    app.stationRemoteRepository.upsert(station)
                                                    app.stationDao.upsert(station)
                                                    app.contributionRepository.updateStatus(item.id, "approved")
                                                    message = "Đã duyệt ${item.name}."
                                                    refresh()
                                                }.onFailure {
                                                    message = it.message ?: "Duyệt thất bại."
                                                }
                                            }
                                        },
                                    ) { Text("Duyệt") }
                                    TextButton(onClick = {
                                        rejectTarget = item
                                        rejectReason = ""
                                    }) { Text("Từ chối") }
                                }
                            }
                            if (item.reason.isNotBlank()) {
                                Text("Lý do: ${item.reason}", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Từ chối đóng góp") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Lý do") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                app.contributionRepository.updateStatus(item.id, "rejected", rejectReason)
                                message = "Đã từ chối ${item.name}."
                                refresh()
                            }.onFailure { message = it.message ?: "Từ chối thất bại." }
                            rejectTarget = null
                        }
                    },
                ) { Text("Từ chối") }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Hủy") }
            },
        )
    }
}

@Composable
fun AdminReportsScreen(
    app: FastApp,
    onBack: () -> Unit,
    initialFilter: String = "all",
    onFilter: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val stations by app.stationDao.observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var reports by remember { mutableStateOf<List<ReportDoc>>(emptyList()) }
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            reports = runCatching { app.reportRepository.listAll() }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val names = remember(stations) { stations.associate { it.id to it.name } }
    val filtered = remember(reports, filter) {
        if (filter == "all") reports else reports.filter { it.status == filter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Xử lý báo lỗi",
            onBack = onBack,
            actions = { TextButton(onClick = onFilter) { Text("Bộ lọc") } },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("all" to "Tất cả", "new" to "Mới", "processing" to "Đang xử lý", "resolved" to "Đã xử lý")
                .forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                    )
                }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            if (filtered.isEmpty()) {
                item { EmptyState("Không có báo lỗi.") }
            } else {
                items(filtered.size, key = { filtered[it].id }) { index ->
                    val report = filtered[index]
                    Card(
                        onClick = { onOpen(report.id) },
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
                                    text = names[report.stationId] ?: report.stationId,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                StatusChip(report.status)
                            }
                            Text(report.type, style = MaterialTheme.typography.bodySmall)
                            if (report.note.isNotBlank()) Text(report.note)
                            Text(
                                text = formatDate(report.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (report.status == "new") {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    app.reportRepository.updateStatus(report.id, "processing")
                                                    message = "Đã chuyển sang Đang xử lý."
                                                    refresh()
                                                }.onFailure { message = it.message }
                                            }
                                        },
                                    ) { Text("Nhận xử lý") }
                                }
                                if (report.status != "resolved") {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    app.reportRepository.updateStatus(report.id, "resolved")
                                                    message = "Đã đánh dấu Đã xử lý."
                                                    refresh()
                                                }.onFailure { message = it.message }
                                            }
                                        },
                                    ) { Text("Đã xử lý") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUsersScreen(
    app: FastApp,
    currentUid: String,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<UserDoc>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        loading = true
        scope.launch {
            users = runCatching { app.userRemoteRepository.listUsers() }.getOrDefault(emptyList())
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Người dùng",
            onBack = onBack,
            actions = { TextButton(onClick = { refresh() }) { Text("Tải lại") } },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            if (loading) {
                item { EmptyState("Đang tải…") }
            } else {
                items(users.size, key = { users[it].id }) { index ->
                    val user = users[index]
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(user.email.ifBlank { user.id }, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = listOfNotNull(
                                    user.displayName.takeIf { it.isNotBlank() },
                                    "vai trò: ${user.role}",
                                    if (user.disabled) "đã khóa" else null,
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (user.id != currentUid) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                val next = if (user.role == "admin") "user" else "admin"
                                                runCatching {
                                                    app.userRemoteRepository.updateRole(user.id, next)
                                                    message = "Đã đổi ${user.email} thành $next."
                                                    refresh()
                                                }.onFailure { message = it.message }
                                            }
                                        },
                                    ) { Text(if (user.role == "admin") "Hạ quyền" else "Cấp admin") }
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    app.userRemoteRepository.setDisabled(user.id, !user.disabled)
                                                    message = "Đã cập nhật trạng thái khóa."
                                                    refresh()
                                                }.onFailure { message = it.message }
                                            }
                                        },
                                    ) { Text(if (user.disabled) "Mở khóa" else "Khóa") }
                                }
                            } else {
                                Text("Tài khoản đang đăng nhập", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
