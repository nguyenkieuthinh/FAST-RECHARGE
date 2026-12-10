package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.DEFAULT_LIST_ID
import com.thinhnk.fastapp.data.SavedListEntity
import com.thinhnk.fastapp.data.ensureDefaultList
import java.util.UUID
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun SavedScreen(
    app: FastApp,
    uid: String,
    onOpenStation: (String) -> Unit,
    onAddList: () -> Unit,
    onEditList: (SavedListEntity) -> Unit,
    onManageLists: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lists by app.savedDao.observeLists()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedId by remember { mutableStateOf(DEFAULT_LIST_ID) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<SavedListEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SavedListEntity?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        selectedId = runCatching { app.savedDao.ensureDefaultList().id }.getOrDefault(DEFAULT_LIST_ID)
    }
    LaunchedEffect(lists) {
        if (lists.isNotEmpty() && lists.none { it.id == selectedId }) {
            selectedId = lists.first().id
        }
    }

    val stationFlow = remember(selectedId) {
        if (selectedId.isBlank()) flowOf(emptyList()) else app.savedDao.observeStations(selectedId)
    }
    val stations by stationFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentList = lists.firstOrNull { it.id == selectedId }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Trạm đã lưu",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedButton(onClick = onAddList) { Text("Tạo danh sách") }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onManageLists) { Text("Quản lý danh sách") }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            lists.forEach { list ->
                FilterChip(
                    selected = list.id == selectedId,
                    onClick = { selectedId = list.id },
                    label = { Text(list.name) },
                )
            }
        }

        currentList?.let { list ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(onClick = { onEditList(list) }) { Text("Đổi tên") }
                if (list.id != DEFAULT_LIST_ID) {
                    TextButton(onClick = { deleteTarget = list }) { Text("Xóa danh sách") }
                }
            }
        }

        message?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (stations.isEmpty()) {
                item { EmptyState("Chưa lưu trạm nào trong danh sách này.") }
            } else {
                items(stations, key = { it.id }) { station ->
                    Card(
                        onClick = { onOpenStation(station.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (station.address.isNotBlank()) {
                                Text(
                                    text = station.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(operatorLine(station), style = MaterialTheme.typography.bodySmall)
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            app.savedDao.removeItem(selectedId, station.id)
                                            runCatching {
                                                app.savedRemoteRepository.remove(uid, station.id)
                                            }
                                            message = "Đã bỏ lưu ${station.name}."
                                        }
                                    },
                                ) { Text("Bỏ lưu") }
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    text = "Danh sách được đồng bộ với Firestore khi có mạng.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Tạo danh sách") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Tên danh sách") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = newName.trim()
                        if (name.isBlank()) return@Button
                        val id = "list_${UUID.randomUUID().toString().take(8)}"
                        scope.launch {
                            val createdAt = System.currentTimeMillis()
                            app.savedDao.insertList(SavedListEntity(id, name, createdAt))
                            runCatching { app.savedRemoteRepository.saveList(uid, id, name, createdAt) }
                            selectedId = id
                            newName = ""
                            showCreate = false
                            message = "Đã tạo danh sách $name."
                        }
                    },
                ) { Text("Tạo") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Hủy") } },
        )
    }

    renameTarget?.let { list ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Đổi tên danh sách") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Tên mới") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = renameText.trim()
                        if (name.isBlank()) return@Button
                        scope.launch {
                            app.savedDao.renameList(list.id, name)
                            runCatching { app.savedRemoteRepository.renameList(uid, list.id, name) }
                            renameTarget = null
                            message = "Đã đổi tên danh sách."
                        }
                    },
                ) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Hủy") } },
        )
    }

    deleteTarget?.let { list ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa danh sách?") },
            text = { Text("Các trạm trong danh sách sẽ bị bỏ lưu.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            app.savedDao.deleteItemsOfList(list.id)
                            app.savedDao.deleteList(list.id)
                            runCatching { app.savedRemoteRepository.deleteList(uid, list.id) }
                            deleteTarget = null
                            message = "Đã xóa danh sách ${list.name}."
                        }
                    },
                ) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Hủy") } },
        )
    }
}
