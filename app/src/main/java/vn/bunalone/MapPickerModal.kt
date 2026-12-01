package vn.bunalone

import android.location.Geocoder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

data class LocationAddressResult(
    val street: String = "",
    val ward: String = "",
    val district: String = "",
    val city: String = "",
    val fullAddress: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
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

    val defaultLat = initialLat?.toDoubleOrNull() ?: 10.7769
    val defaultLng = initialLng?.toDoubleOrNull() ?: 106.7009

    var selectedPoint by remember { mutableStateOf(GeoPoint(defaultLat, defaultLng)) }
    var searchQuery by remember { mutableStateOf("") }
    var addressResult by remember { mutableStateOf(LocationAddressResult()) }
    var isGeocoding by remember { mutableStateOf(false) }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var markerRef by remember { mutableStateOf<Marker?>(null) }

    fun updateAddressForPoint(point: GeoPoint) {
        scope.launch {
            isGeocoding = true
            val result = withContext(Dispatchers.IO) {
                try {
                    if (Geocoder.isPresent()) {
                        val geocoder = Geocoder(context, Locale("vi", "VN"))
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(point.latitude, point.longitude, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val a = addresses[0]
                            val streetStr = listOfNotNull(a.subThoroughfare, a.thoroughfare).filter { it.isNotBlank() }.joinToString(" ")
                                .ifBlank { a.featureName.orEmpty() }
                            LocationAddressResult(
                                street = streetStr,
                                ward = a.subLocality.orEmpty(),
                                district = a.subAdminArea ?: a.locality.orEmpty(),
                                city = a.adminArea.orEmpty(),
                                fullAddress = (0..a.maxAddressLineIndex).mapNotNull { a.getAddressLine(it) }.joinToString(", ")
                            )
                        } else LocationAddressResult()
                    } else LocationAddressResult()
                } catch (e: Exception) {
                    LocationAddressResult()
                }
            }
            addressResult = result
            isGeocoding = false
        }
    }

    LaunchedEffect(selectedPoint) {
        updateAddressForPoint(selectedPoint)
    }

    fun searchAddress() {
        if (searchQuery.isBlank()) return
        scope.launch {
            isGeocoding = true
            val foundPoint = withContext(Dispatchers.IO) {
                try {
                    if (Geocoder.isPresent()) {
                        val geocoder = Geocoder(context, Locale("vi", "VN"))
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocationName(searchQuery, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val a = addresses[0]
                            GeoPoint(a.latitude, a.longitude)
                        } else null
                    } else null
                } catch (e: Exception) {
                    null
                }
            }
            if (foundPoint != null) {
                selectedPoint = foundPoint
                mapViewRef?.controller?.animateTo(foundPoint)
                markerRef?.position = foundPoint
                mapViewRef?.invalidate()
            }
            isGeocoding = false
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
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
                                    override fun onMarkerDrag(m: Marker?) {}
                                    override fun onMarkerDragStart(m: Marker?) {}
                                    override fun onMarkerDragEnd(m: Marker?) {
                                        m?.position?.let { p ->
                                            selectedPoint = p
                                        }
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
                            "Vĩ độ: ${String.format(Locale.US, "%.6f", selectedPoint.latitude)} | Kinh độ: ${String.format(Locale.US, "%.6f", selectedPoint.longitude)}",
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
                                    val latStr = String.format(Locale.US, "%.6f", selectedPoint.latitude)
                                    val lngStr = String.format(Locale.US, "%.6f", selectedPoint.longitude)
                                    onLocationSelected(latStr, lngStr, addressResult)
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
