package vn.bunalone

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
                // Tạm bận section
                BusyStateSection(restaurant = r, vm = vm)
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
            supportingText = { Text("Nhập địa chỉ đầy đủ (tự điền khi chọn trên bản đồ, có thể sửa") }
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("SĐT quán") },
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

@Composable
fun BusyStateSection(restaurant: RestaurantDto, vm: AppVm) {
    val busyUntil = restaurant.busyUntil
    val isBusy = busyUntil != null
    var showCustomTimeDialog by remember { mutableStateOf(false) }
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(30) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header with status indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Status indicator icon
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            if (isBusy) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        )
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        if (isBusy) "Tạm bận" else "Sẵn sàng nhận đơn",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isBusy) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    if (isBusy) {
                        Text(
                            "Không nhận đơn đến $busyUntil",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Divider
        HorizontalDivider()

        if (isBusy) {
            // Busy state - show countdown and clear button
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Info card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    "Đang bận đến: $busyUntil",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                "Khách hàng không thể đặt đơn trong khoảng thời gian này",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                        OutlinedButton(
                            onClick = { vm.setBusy(null) },
                            modifier = Modifier.padding(start = 8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer)
                        ) {
                            Text("Xoá trạng thái bận")
                        }
                    }
                }
            }
        } else {
            // Not busy - quick actions to set busy
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Chọn thời gian tạm bận nhanh",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick busy buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 60, 1440).forEach { minutes ->
                        val label = if (minutes == 1440) "1 ngày" else "$minutes phút"
                        val color = when (minutes) {
                            15 -> MaterialTheme.colorScheme.tertiaryContainer
                            30 -> MaterialTheme.colorScheme.secondaryContainer
                            60 -> MaterialTheme.colorScheme.primaryContainer
                            1440 -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val contentColor = when (minutes) {
                            15 -> MaterialTheme.colorScheme.onTertiaryContainer
                            30 -> MaterialTheme.colorScheme.onSecondaryContainer
                            60 -> MaterialTheme.colorScheme.onPrimaryContainer
                            1440 -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Button(
                            onClick = { vm.setBusy(minutes) },
                            modifier = Modifier.weight(1f, fill = true).height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = color,
                                contentColor = contentColor
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Custom time button
                OutlinedButton(
                    onClick = { showCustomTimeDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Tuỳ chỉnh thời gian", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }

    // Custom time dialog
    if (showCustomTimeDialog) {
        val totalMinutes = hours * 60 + minutes
        val isValid = totalMinutes > 0
        AlertDialog(
            onDismissRequest = { showCustomTimeDialog = false; hours = 0; minutes = 30 },
            title = { Text("Tuỳ chỉnh thời gian tạm bận") },
            text = {
                Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Chọn thời gian:", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Hours
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Giờ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(
                                value = hours.toString(),
                                onValueChange = { hours = it.toIntOrNull() ?: 0 },
                                label = { Text("Giờ") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        // Minutes
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Phút", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(
                                value = minutes.toString(),
                                onValueChange = { minutes = it.toIntOrNull() ?: 0 },
                                label = { Text("Phút") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (totalMinutes > 0) {
                        val timeText = StringBuilder()
                        if (hours > 0) timeText.append("$hours giờ ")
                        if (minutes > 0) timeText.append("$minutes phút")
                        Text(
                            "Sẽ tạm bận trong $totalMinutes phút (${timeText})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isValid) {
                            vm.setBusy(totalMinutes)
                            showCustomTimeDialog = false
                            hours = 0
                            minutes = 30
                        }
                    },
                    enabled = isValid
                ) {
                    Text("Xác nhận")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimeDialog = false; hours = 0; minutes = 30 }) { Text("Huỷ") }
            }
        )
    }
}