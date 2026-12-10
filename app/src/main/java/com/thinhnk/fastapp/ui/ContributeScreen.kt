package com.thinhnk.fastapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.thinhnk.fastapp.FastApp
import kotlinx.coroutines.launch

@Composable
fun ContributeScreen(app: FastApp, userUid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var lat by rememberSaveable { mutableStateOf("") }
    var lng by rememberSaveable { mutableStateOf("") }
    var operator by rememberSaveable { mutableStateOf("") }
    var powers by rememberSaveable { mutableStateOf("") }
    var ports by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun useCurrentLocation() {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            message = "Chưa có quyền vị trí. Nhập toạ độ thủ công hoặc bật quyền trong Cài đặt."
            isError = true
            return
        }
        val location = runCatching {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
        if (location == null) {
            message = "Chưa lấy được vị trí. Nhập toạ độ thủ công."
            isError = true
        } else {
            lat = location.latitude.toString()
            lng = location.longitude.toString()
            message = "Đã lấy vị trí hiện tại."
            isError = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Gửi đóng góp trạm",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Trạm sẽ ở trạng thái chờ duyệt. Admin kiểm tra rồi mới đưa lên bản đồ.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên trạm *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Địa chỉ *") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = operator,
            onValueChange = { operator = it },
            label = { Text("Nhà vận hành") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = powers,
            onValueChange = { powers = it },
            label = { Text("Công suất (kW), cách nhau dấu phẩy") },
            placeholder = { Text("60,120") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = ports,
            onValueChange = { ports = it.filter(Char::isDigit) },
            label = { Text("Số cổng") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Toạ độ", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { useCurrentLocation() }) {
                Text("Lấy vị trí hiện tại")
            }
            OutlinedTextField(
                value = lat,
                onValueChange = { lat = it },
                label = { Text("Vĩ độ (lat) *") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
            OutlinedTextField(
                value = lng,
                onValueChange = { lng = it },
                label = { Text("Kinh độ (lng) *") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Ghi chú") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )

        message?.let {
            Text(
                text = it,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Button(
            onClick = {
                if (loading) return@Button
                val latValue = lat.toDoubleOrNull()
                val lngValue = lng.toDoubleOrNull()
                if (name.isBlank() || address.isBlank() || latValue == null || lngValue == null) {
                    message = "Nhập đủ tên, địa chỉ, vĩ độ và kinh độ."
                    isError = true
                    return@Button
                }
                loading = true
                message = null
                scope.launch {
                    try {
                        app.contributionRepository.add(
                            uid = userUid,
                            name = name.trim(),
                            address = address.trim(),
                            lat = latValue,
                            lng = lngValue,
                            operator = operator.trim(),
                            powers = powers.trim(),
                            ports = ports.toIntOrNull() ?: 0,
                            note = note.trim(),
                        )
                        name = ""
                        address = ""
                        lat = ""
                        lng = ""
                        operator = ""
                        powers = ""
                        ports = ""
                        note = ""
                        message = "Đã gửi đóng góp. Theo dõi trạng thái ở Hồ sơ → Đóng góp của tôi."
                        isError = false
                    } catch (error: Throwable) {
                        message = error.message ?: "Gửi thất bại. Kiểm tra mạng rồi thử lại."
                        isError = true
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (loading) "Đang gửi…" else "Gửi duyệt")
        }

        Text(
            text = "Đóng góp được lưu trên Firestore ở collection contributions.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
