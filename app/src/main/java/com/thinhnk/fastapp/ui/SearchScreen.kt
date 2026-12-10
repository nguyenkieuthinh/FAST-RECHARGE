package com.thinhnk.fastapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinhnk.fastapp.FastApp
import com.thinhnk.fastapp.data.StationEntity

@Composable
fun SearchScreen(
    app: FastApp,
    onBack: () -> Unit,
    onOpenStation: (String) -> Unit,
    onOpenList: (String) -> Unit,
) {
    val allStations by app.stationDao.observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current

    var query by rememberSaveable { mutableStateOf("") }
    var onlyDc by rememberSaveable { mutableStateOf(false) }
    var onlyActive by rememberSaveable { mutableStateOf(false) }
    var operator by rememberSaveable { mutableStateOf("") }
    var powerMode by rememberSaveable { mutableStateOf("all") }
    var radiusKm by rememberSaveable { mutableStateOf(0) }
    var userLat by remember { mutableStateOf<Double?>(null) }
    var userLng by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val location = runCatching {
                manager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: manager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }.getOrNull()
            userLat = location?.latitude
            userLng = location?.longitude
        }
    }

    val operators = remember(allStations) {
        allStations.map { it.operator }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.take(8).map { it.key }
    }

    val results = remember(
        allStations, query, onlyDc, onlyActive, operator, powerMode, radiusKm, userLat, userLng,
    ) {
        val text = query.trim()
        allStations.asSequence()
            .filter { station ->
                val distance = if (userLat != null && userLng != null) {
                    haversineMeters(userLat!!, userLng!!, station.lat, station.lng)
                } else {
                    null
                }
                val powerOk = when (powerMode) {
                    "ac" -> station.powerList.isNotEmpty() && station.powerList.max() < 60
                    "dc" -> station.powerList.any { it >= 60 }
                    "fast" -> station.powerList.any { it >= 150 }
                    else -> true
                }
                val radiusOk = radiusKm == 0 || (distance != null && distance <= radiusKm * 1000.0)
                station.status != "hidden" &&
                    (!onlyDc || station.isDc) &&
                    (!onlyActive || station.status == "active") &&
                    (operator.isBlank() || station.operator == operator) &&
                    powerOk &&
                    radiusOk &&
                    (text.isBlank() ||
                        station.name.contains(text, ignoreCase = true) ||
                        station.address.contains(text, ignoreCase = true) ||
                        station.operator.contains(text, ignoreCase = true))
            }
            .take(300)
            .toList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Tìm kiếm & lọc", onBack = onBack)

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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = onlyDc,
                        onClick = { onlyDc = !onlyDc },
                        label = { Text("DC nhanh") },
                    )
                    FilterChip(
                        selected = onlyActive,
                        onClick = { onlyActive = !onlyActive },
                        label = { Text("Đang hoạt động") },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(0 to "Tất cả", 5 to "5 km", 10 to "10 km", 20 to "20 km").forEach { (km, label) ->
                        FilterChip(
                            selected = radiusKm == km,
                            onClick = { radiusKm = km },
                            label = { Text("Bán kính: $label") },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "all" to "Mọi công suất",
                        "ac" to "AC ≤ 22 kW",
                        "dc" to "DC ≥ 60 kW",
                        "fast" to "DC ≥ 150 kW",
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = powerMode == value,
                            onClick = { powerMode = value },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (radiusKm > 0 && userLat == null) {
                item {
                    Text(
                        text = "Chưa lấy được vị trí nên lọc bán kính chưa áp dụng. " +
                            "Bật GPS hoặc chọn “Tất cả”.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            if (operators.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        operators.forEach { name ->
                            FilterChip(
                                selected = operator == name,
                                onClick = { operator = if (operator == name) "" else name },
                                label = { Text(name) },
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${results.size} trạm",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(
                        onClick = {
                            query = ""
                            onlyDc = false
                            onlyActive = false
                            operator = ""
                            powerMode = "all"
                            radiusKm = 0
                        },
                    ) { Text("Xóa lọc") }
                }
            }

            item {
                androidx.compose.material3.Button(
                    onClick = { onOpenList(query) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Xem danh sách ${results.size} trạm")
                }
            }

            if (results.isEmpty()) {
                item { EmptyState("Không tìm thấy trạm phù hợp. Thử xóa bộ lọc.") }
            } else {
                items(results, key = { it.id }) { station ->
                    StationResultCard(station = station, onClick = { onOpenStation(station.id) })
                }
            }
        }
    }
}

@Composable
fun StationResultCard(station: StationEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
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
                Text(text = operatorLine(station), style = MaterialTheme.typography.bodySmall)
                StatusChip(station.status)
            }
        }
    }
}
