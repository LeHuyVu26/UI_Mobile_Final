package vn.bunalone

import android.content.Context
import android.location.Geocoder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

/** Toạ độ mặc định khi chưa có vị trí ban đầu (TP. Hồ Chí Minh). */
private const val DEFAULT_LAT = 10.7769
private const val DEFAULT_LNG = 106.7009

/** Kết quả geocode: backend chỉ cần 1 chuỗi địa chỉ đầy đủ + toạ độ. */
data class LocationAddressResult(val fullAddress: String = "")

/** Reverse-geocode toạ độ thành địa chỉ đầy đủ. Chạy trên IO, trả về rỗng nếu lỗi/không có Geocoder. */
private suspend fun reverseGeocode(context: Context, point: GeoPoint): String = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext ""
    try {
        val geocoder = Geocoder(context, Locale("vi", "VN"))
        @Suppress("DEPRECATION")
        val results = geocoder.getFromLocation(point.latitude, point.longitude, 1)
        val a = results?.firstOrNull() ?: return@withContext ""
        (0..a.maxAddressLineIndex)
            .mapNotNull { a.getAddressLine(it) }
            .joinToString(", ")
            .ifBlank {
                listOfNotNull(a.subThoroughfare, a.thoroughfare, a.subLocality, a.subAdminArea, a.adminArea)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
            }
    } catch (_: Exception) {
        ""
    }
}

/** Forward-geocode một chuỗi địa chỉ thành toạ độ. Trả về null nếu không tìm thấy. */
private suspend fun geocodeQuery(context: Context, query: String): GeoPoint? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    try {
        val geocoder = Geocoder(context, Locale("vi", "VN"))
        @Suppress("DEPRECATION")
        val results = geocoder.getFromLocationName(query, 1)
        results?.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun LocationPickerModal(
    initialLat: String?,
    initialLng: String?,
    onDismissRequest: () -> Unit,
    onLocationSelected: (lat: String, lng: String, address: LocationAddressResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
    }

    val defaultPoint = remember(initialLat, initialLng) {
        GeoPoint(
            initialLat?.toDoubleOrNull() ?: DEFAULT_LAT,
            initialLng?.toDoubleOrNull() ?: DEFAULT_LNG
        )
    }

    var selectedPoint by remember { mutableStateOf(defaultPoint) }
    var searchQuery by remember { mutableStateOf("") }
    var addressResult by remember { mutableStateOf(LocationAddressResult()) }
    var isGeocoding by remember { mutableStateOf(false) }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var markerRef by remember { mutableStateOf<Marker?>(null) }

    // Di chuyển marker + map tới vị trí mới (dùng chung cho tap, kéo marker và tìm kiếm).
    fun moveMapTo(point: GeoPoint) {
        selectedPoint = point
        markerRef?.position = point
        mapViewRef?.controller?.animateTo(point)
        mapViewRef?.invalidate()
    }

    LaunchedEffect(selectedPoint) {
        isGeocoding = true
        addressResult = LocationAddressResult(reverseGeocode(context, selectedPoint))
        isGeocoding = false
    }

    fun searchAddress() {
        val query = searchQuery.trim()
        if (query.isBlank()) return
        scope.launch {
            isGeocoding = true
            geocodeQuery(context, query)?.let { moveMapTo(it) }
            isGeocoding = false
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(16.0)
                            controller.setCenter(selectedPoint)

                            val marker = Marker(this).apply {
                                position = selectedPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = "Vị trí cửa hàng"
                                isDraggable = true
                                setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                                    override fun onMarkerDrag(m: Marker?) = Unit
                                    override fun onMarkerDragStart(m: Marker?) = Unit
                                    override fun onMarkerDragEnd(m: Marker?) {
                                        m?.position?.let { selectedPoint = it }
                                    }
                                })
                            }
                            overlays.add(marker)
                            markerRef = marker

                            val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                    if (p != null) {
                                        selectedPoint = p
                                        marker.position = p
                                        invalidate()
                                    }
                                    return true
                                }

                                override fun longPressHelper(p: GeoPoint?): Boolean = false
                            })
                            overlays.add(0, eventsOverlay)

                            mapViewRef = this
                        }
                    },
                    update = { mv ->
                        markerRef?.position = selectedPoint
                        mv.invalidate()
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            IconButton(onClick = onDismissRequest) {
                                Icon(Icons.Default.Close, contentDescription = "Đóng")
                            }
                        }
                        Card(
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "Chọn vị trí cửa hàng",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Tìm địa chỉ (VD: Nguyễn Huệ, Q1)...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                )
                            )
                            IconButton(onClick = { searchAddress() }) {
                                Icon(Icons.Default.Search, contentDescription = "Tìm kiếm")
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tọa độ đã chọn:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Vĩ độ: ${String.format(Locale.US, "%.6f", selectedPoint.latitude)} | " +
                                "Kinh độ: ${String.format(Locale.US, "%.6f", selectedPoint.longitude)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (isGeocoding) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        } else if (addressResult.fullAddress.isNotBlank()) {
                            Text(
                                "Gợi ý địa chỉ: ${addressResult.fullAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Hủy")
                            }
                            Button(
                                onClick = {
                                    onLocationSelected(
                                        String.format(Locale.US, "%.6f", selectedPoint.latitude),
                                        String.format(Locale.US, "%.6f", selectedPoint.longitude),
                                        addressResult
                                    )
                                    onDismissRequest()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Xác nhận vị trí")
                            }
                        }
                    }
                }
            }
        }
    }
}
