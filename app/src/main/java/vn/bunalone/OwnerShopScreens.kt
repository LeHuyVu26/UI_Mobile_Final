package vn.bunalone

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

private fun showTimePicker(context: android.content.Context, initialTime: String, onTimeSelected: (String) -> Unit) {
    val parts = initialTime.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 6
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    TimePickerDialog(
        context,
        { _, h, m ->
            val formatted = String.format(Locale.US, "%02d:%02d", h, m)
            onTimeSelected(formatted)
        },
        hour,
        minute,
        true
    ).show()
}

@Composable
fun OwnerShop(vm: AppVm) {
    val context = LocalContext.current
    val r = vm.rest ?: return
    var fee by remember(r.id, r.deliveryFee) { mutableStateOf(money(r.deliveryFee).toLong().toString()) }
    var min by remember(r.id, r.minOrder) { mutableStateOf(money(r.minOrder).toLong().toString()) }
    var open by remember(r.id, r.opening) { mutableStateOf(r.opening.take(5).ifBlank { "06:00" }) }
    var close by remember(r.id, r.closing) { mutableStateOf(r.closing.take(5).ifBlank { "21:00" }) }
    var lat by remember(r.id, r.latitude) { mutableStateOf(r.latitude.orEmpty()) }
    var lng by remember(r.id, r.longitude) { mutableStateOf(r.longitude.orEmpty()) }
    // Backend chỉ lưu 1 trường địa chỉ đầy đủ (không tách xã/quận/thành phố)
    var addr by remember(r.id, r.addressLine) { mutableStateOf(r.addressLine) }
    var showMapPicker by remember { mutableStateOf(false) }

    val weekly = remember(r.id, r.weeklySchedule) {
        mutableStateMapOf<String, DayScheduleDto>().apply { putAll(r.weeklySchedule) }
    }
    val custom = remember(r.id, r.customSchedules) { mutableStateListOf<CustomScheduleDto>().apply { addAll(r.customSchedules) } }
    var cDate by remember { mutableStateOf("") }
    var cOpen by remember { mutableStateOf("09:00") }
    var cClose by remember { mutableStateOf("21:00") }
    var cClosed by remember { mutableStateOf(false) }
    val on = r.status == "ACTIVE"

    if (showMapPicker) {
        LocationPickerModal(
            initialLat = lat,
            initialLng = lng,
            onDismissRequest = { showMapPicker = false },
            onLocationSelected = { newLat, newLng, locAddress ->
                lat = newLat
                lng = newLng
                if (locAddress.fullAddress.isNotBlank()) addr = locAddress.fullAddress
            }
        )
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(r.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(if (on) "Đang mở cửa, nhận đơn" else "Đã đóng cửa, không nhận đơn", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (on) OutlinedButton({ vm.toggleShop() }) { Text("Đóng cửa") } else Button({ vm.toggleShop() }) { Text("Mở cửa") }
                }
                if (addr.isNotBlank()) {
                    Text("📍 $addr", color = MaterialTheme.colorScheme.outline)
                }
                r.busyUntil?.let { Text("Đang bận đến: $it", color = MaterialTheme.colorScheme.error) }
                Text("Tạm bận (không nhận đơn)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in listOf(15, 30, 60, 1440)) Button({ vm.setBusy(m) }) { Text(if (m == 1440) "1 ngày" else "$m phút") }
                }
                TextButton({ vm.setBusy(null) }) { Text("Xoá trạng thái bận") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Cài đặt giao hàng", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(fee, { fee = it }, label = { Text("Phí giao hàng (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(min, { min = it }, label = { Text("Đơn tối thiểu (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f).clickable { showTimePicker(context, open) { open = it } }) {
                        OutlinedTextField(
                            value = open,
                            onValueChange = {},
                            label = { Text("Mở cửa (HH:MM)") },
                            trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Chọn giờ mở") },
                            readOnly = true,
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    Box(modifier = Modifier.weight(1f).clickable { showTimePicker(context, close) { close = it } }) {
                        OutlinedTextField(
                            value = close,
                            onValueChange = {},
                            label = { Text("Đóng cửa (HH:MM)") },
                            trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Chọn giờ đóng") },
                            readOnly = true,
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                if (lat.isNotBlank() && lng.isNotBlank()) {
                    Text(
                        "📍 Vị trí bản đồ: Vĩ độ $lat, Kinh độ $lng",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = { showMapPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                ) {
                    Text("📍 Chọn / Đổi vị trí trên bản đồ")
                }

                OutlinedTextField(
                    value = addr,
                    onValueChange = { addr = it },
                    label = { Text("Địa chỉ quán") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = { Text("Nhập địa chỉ đầy đủ (tự điền khi chọn trên bản đồ, có thể sửa)") }
                )

                Button({
                    val badWeekly = weekly.values.any { it.closed != true && (!validHhMm(it.open) || !validHhMm(it.close)) }
                    val badCustom = custom.any { it.closed != true && (!validHhMm(it.open) || !validHhMm(it.close)) }
                    if (!validHhMm(open) || !validHhMm(close)) vm.msg = "Giờ theo dạng HH:MM, ví dụ 06:00"
                    else if (badWeekly || badCustom) vm.msg = "Kiểm tra giờ mở/đóng trong lịch"
                    else if (addr.isBlank()) vm.msg = "Nhập địa chỉ quán"
                    else vm.saveShop(
                        RestPatch(
                            money(fee), money(min), open.trim(), close.trim(),
                            address = AddressBody(
                                address = addr.trim(),
                                latitude = lat.toDoubleOrNull(),
                                longitude = lng.toDoubleOrNull(),
                            ),
                            latitude = lat.ifBlank { null }, longitude = lng.ifBlank { null },
                            weeklySchedule = weekly.toMap(), customSchedules = custom.toList(),
                        )
                    )
                }, Modifier.fillMaxWidth()) { Text("Lưu thay đổi") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Lịch mở cửa hằng tuần", style = MaterialTheme.typography.titleMedium)
                WEEKDAYS.forEachIndexed { i, day ->
                    val cfg = weekly[day] ?: DayScheduleDto()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(WEEKDAY_VI[i], Modifier.weight(1f))
                        Checkbox(cfg.closed == true, { c -> weekly[day] = cfg.copy(closed = c) })
                        OutlinedTextField(cfg.open.orEmpty(), { v -> weekly[day] = cfg.copy(open = v) }, label = { Text("Mở") }, modifier = Modifier.width(100.dp), singleLine = true, enabled = cfg.closed != true)
                        OutlinedTextField(cfg.close.orEmpty(), { v -> weekly[day] = cfg.copy(close = v) }, label = { Text("Đóng") }, modifier = Modifier.width(100.dp), singleLine = true, enabled = cfg.closed != true)
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Lịch đặc biệt (ngày lễ)", style = MaterialTheme.typography.titleMedium)
                custom.forEachIndexed { i, c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${c.date} ${if (c.closed == true) "đóng" else "${c.open}-${c.close}"}", Modifier.weight(1f))
                        TextButton({ custom.removeAt(i) }) { Text("Xoá") }
                    }
                }
                OutlinedTextField(cDate, { cDate = it }, label = { Text("Ngày yyyy-MM-dd") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(cClosed, { cClosed = it })
                    Text("Đóng cửa", Modifier.weight(1f))
                    OutlinedTextField(cOpen, { cOpen = it }, label = { Text("Mở") }, modifier = Modifier.width(110.dp), singleLine = true, enabled = !cClosed)
                    OutlinedTextField(cClose, { cClose = it }, label = { Text("Đóng") }, modifier = Modifier.width(110.dp), singleLine = true, enabled = !cClosed)
                }
                Button({
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cDate.trim())) vm.msg = "Ngày theo dạng yyyy-MM-dd"
                    else if (!cClosed && (!validHhMm(cOpen) || !validHhMm(cClose))) vm.msg = "Giờ theo dạng HH:MM, ví dụ 06:00"
                    else {
                        custom.add(CustomScheduleDto(cDate.trim(), cClosed, if (cClosed) null else cOpen.trim(), if (cClosed) null else cClose.trim()))
                        cDate = ""
                    }
                }) { Text("Thêm ngày đặc biệt") }
            }
        }
        OutlinedButton({ vm.logout() }, Modifier.fillMaxWidth()) { Text("Đăng xuất") }
    }
}

@Composable
fun CreateRestaurant(vm: AppVm) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var open by remember { mutableStateOf("06:00") }
    var close by remember { mutableStateOf("21:00") }
    var fee by remember { mutableStateOf("15000") }
    var min by remember { mutableStateOf("0") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var showMapPicker by remember { mutableStateOf(false) }

    if (showMapPicker) {
        LocationPickerModal(
            initialLat = lat,
            initialLng = lng,
            onDismissRequest = { showMapPicker = false },
            onLocationSelected = { newLat, newLng, locAddress ->
                lat = newLat
                lng = newLng
                if (locAddress.fullAddress.isNotBlank()) {
                    address = locAddress.fullAddress
                }
            }
        )
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Tạo quán của bạn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            TextButton({ vm.logout() }) { Text("Đăng xuất") }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên quán") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = { showMapPicker = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
        ) {
            Text("📍 Chọn vị trí trên bản đồ")
        }

        if (lat.isNotBlank() && lng.isNotBlank()) {
            Text(
                "📍 Vị trí bản đồ: Vĩ độ $lat, Kinh độ $lng",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Địa chỉ cửa hàng") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            supportingText = { Text("Nhập địa chỉ đầy đủ (tự điền khi chọn trên bản đồ, có thể sửa)") }
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("SĐT quán (10–15 số)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f).clickable { showTimePicker(context, open) { open = it } }) {
                OutlinedTextField(
                    value = open,
                    onValueChange = {},
                    label = { Text("Giờ mở (HH:MM)") },
                    trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Chọn giờ mở") },
                    readOnly = true,
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
            Box(modifier = Modifier.weight(1f).clickable { showTimePicker(context, close) { close = it } }) {
                OutlinedTextField(
                    value = close,
                    onValueChange = {},
                    label = { Text("Giờ đóng (HH:MM)") },
                    trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Chọn giờ đóng") },
                    readOnly = true,
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fee,
                onValueChange = { fee = it },
                label = { Text("Phí giao hàng (đ)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = min,
                onValueChange = { min = it },
                label = { Text("Đơn tối thiểu (đ)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Button({
            if (listOf(name, address, phone).any { it.isBlank() }) vm.msg = "Nhập đầy đủ tên, địa chỉ và SĐT quán"
            else if (!Regex("^(\\+84|0)[35789]\\d{8}$").matches(phone.trim())) vm.msg = "SĐT không hợp lệ (VD 0912345678)"
            else vm.createRestaurant(
                RestaurantReq(
                    name = name.trim(),
                    address = AddressBody(
                        address = address.trim(),
                        latitude = lat.toDoubleOrNull(),
                        longitude = lng.toDoubleOrNull(),
                    ),
                    phone = phone.trim(),
                    opening = open.trim(),
                    closing = close.trim(),
                    radiusKm = 10.0,
                    minOrder = money(min),
                    deliveryFee = money(fee),
                    status = "ACTIVE"
                )
            )
        }, Modifier.fillMaxWidth().padding(top = 4.dp)) { Text("Tạo quán") }
    }
}
