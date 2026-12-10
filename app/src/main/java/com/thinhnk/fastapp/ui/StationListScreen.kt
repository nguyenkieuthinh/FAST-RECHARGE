package com.thinhnk.fastapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp

@Composable
fun StationListScreen(
    app: FastApp,
    initialQuery: String,
    onBack: () -> Unit,
    onOpenStation: (String) -> Unit,
) {
    val allStations by app.stationDao.observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var query by rememberSaveable { mutableStateOf(initialQuery) }

    val results = remember(allStations, query) {
        val text = query.trim()
        allStations.asSequence()
            .filter {
                it.status != "hidden" &&
                    (text.isBlank() ||
                        it.name.contains(text, ignoreCase = true) ||
                        it.address.contains(text, ignoreCase = true) ||
                        it.operator.contains(text, ignoreCase = true))
            }
            .take(500)
            .toList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Danh sách trạm", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Tên trạm, địa chỉ, nhà vận hành") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                )
            }
            item {
                Text(
                    text = "${results.size} trạm",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (results.isEmpty()) {
                item { EmptyState("Không có trạm phù hợp.") }
            } else {
                items(results, key = { it.id }) { station ->
                    StationResultCard(station = station, onClick = { onOpenStation(station.id) })
                }
            }
        }
    }
}
