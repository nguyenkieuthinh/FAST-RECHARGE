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
import androidx.compose.material3.Button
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.DEFAULT_LIST_ID
import com.thinhnk.fastapp.data.SavedListEntity
import kotlinx.coroutines.launch

@Composable
fun SavedListsScreen(
    app: FastApp,
    uid: String,
    onBack: () -> Unit,
    onAddList: () -> Unit,
    onEditList: (SavedListEntity) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lists by app.savedDao.observeLists()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var deleteTarget by remember { mutableStateOf<SavedListEntity?>(null) }

    LaunchedEffect(lists) {
        counts = lists.associate { list ->
            list.id to runCatching { app.savedDao.countItemsOfList(list.id) }.getOrDefault(0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Quản lý danh sách", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = onAddList, modifier = Modifier.fillMaxWidth()) {
                Text("Thêm danh sách")
            }
            Text(
                text = "Mỗi danh sách gom các trạm đã lưu theo nhu cầu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(lists, key = { it.id }) { list ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = list.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${counts[list.id] ?: 0} trạm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            TextButton(onClick = { onEditList(list) }) { Text("Sửa") }
                            if (list.id != DEFAULT_LIST_ID) {
                                TextButton(onClick = { deleteTarget = list }) { Text("Xóa") }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { list ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa danh sách?") },
            text = { Text("Các trạm trong ${list.name} sẽ bị bỏ lưu.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            app.savedDao.deleteItemsOfList(list.id)
                            app.savedDao.deleteList(list.id)
                            runCatching { app.savedRemoteRepository.deleteList(uid, list.id) }
                            deleteTarget = null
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
