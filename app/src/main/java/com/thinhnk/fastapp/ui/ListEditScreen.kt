package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import com.thinhnk.fastapp.data.SavedListEntity
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun ListEditScreen(
    app: FastApp,
    uid: String,
    listId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isNew = listId == "new"
    var name by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(!isNew) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(listId) {
        if (!isNew) {
            app.savedDao.findList(listId)?.let { name = it.name }
        }
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = if (isNew) "Thêm danh sách" else "Sửa danh sách",
            onBack = onBack,
        )

        if (loading) {
            EmptyState("Đang tải…")
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Danh sách đã lưu",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Ví dụ: Nhà, Cơ quan, Đường đi Đà Lạt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên danh sách *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val value = name.trim()
                    if (value.isBlank() || saving) return@Button
                    saving = true
                    scope.launch {
                        try {
                            if (isNew) {
                                val id = "list_${UUID.randomUUID().toString().take(8)}"
                                val createdAt = System.currentTimeMillis()
                                app.savedDao.insertList(SavedListEntity(id, value, createdAt))
                                runCatching {
                                    app.savedRemoteRepository.saveList(uid, id, value, createdAt)
                                }
                            } else {
                                app.savedDao.renameList(listId, value)
                                runCatching {
                                    app.savedRemoteRepository.renameList(uid, listId, value)
                                }
                            }
                            onSaved()
                        } catch (error: Throwable) {
                            message = error.message ?: "Lưu thất bại."
                        } finally {
                            saving = false
                        }
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (saving) "Đang lưu…" else "Lưu danh sách") }
        }
    }
}
