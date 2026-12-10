package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AdminHomeScreen(
    onBack: () -> Unit,
    onDashboard: () -> Unit,
    onStations: () -> Unit,
    onContributions: () -> Unit,
    onReports: () -> Unit,
    onUsers: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Quản trị", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Xin chào quản trị viên", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Chọn khu vực cần quản lý. Dữ liệu trạm lấy từ seed EVCS, " +
                            "các thay đổi được ghi lên Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(onClick = onDashboard, modifier = Modifier.fillMaxWidth()) {
                Text("Bảng điều khiển", fontWeight = FontWeight.SemiBold)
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
        }
    }
}
