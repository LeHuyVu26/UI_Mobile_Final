package vn.bunalone

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OwnerShop(vm: AppVm) {
    val r = vm.rest ?: return
    var fee by remember(r.id, r.deliveryFee) { mutableStateOf(money(r.deliveryFee).toLong().toString()) }
    var min by remember(r.id, r.minOrder) { mutableStateOf(money(r.minOrder).toLong().toString()) }
    var open by remember(r.id, r.opening) { mutableStateOf(r.opening.take(5)) }
    var close by remember(r.id, r.closing) { mutableStateOf(r.closing.take(5)) }
    var lat by remember(r.id, r.latitude) { mutableStateOf(r.latitude.orEmpty()) }
    var lng by remember(r.id, r.longitude) { mutableStateOf(r.longitude.orEmpty()) }
    val weekly = remember(r.id, r.weeklySchedule) {
        mutableStateMapOf<String, DayScheduleDto>().apply { putAll(r.weeklySchedule) }
    }
    val custom = remember(r.id, r.customSchedules) { mutableStateListOf<CustomScheduleDto>().apply { addAll(r.customSchedules) } }
    var cDate by remember { mutableStateOf("") }
    var cOpen by remember { mutableStateOf("09:00") }
    var cClose by remember { mutableStateOf("21:00") }
    var cClosed by remember { mutableStateOf(false) }
    val on = r.status == "ACTIVE"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(r.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(if (on) "Đang mở cửa, nhận đơn" else "Đã đóng cửa, không nhận đơn", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (on) OutlinedButton({ vm.toggleShop() }) { Text("Đóng cửa") } else Button({ vm.toggleShop() }) { Text("Mở cửa") }
                }
                Text(listOf(r.street, r.ward, r.district, r.city).filter { it.isNotBlank() }.joinToString(", "), color = MaterialTheme.colorScheme.outline)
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
                    OutlinedTextField(open, { open = it }, label = { Text("Mở cửa (HH:MM)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(close, { close = it }, label = { Text("Đóng cửa (HH:MM)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(lat, { lat = it }, label = { Text("Vĩ độ (ship)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(lng, { lng = it }, label = { Text("Kinh độ (ship)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Button({
                    val badWeekly = weekly.values.any { it.closed != true && (!validHhMm(it.open) || !validHhMm(it.close)) }
                    val badCustom = custom.any { it.closed != true && (!validHhMm(it.open) || !validHhMm(it.close)) }
                    if (!validHhMm(open) || !validHhMm(close)) vm.msg = "Giờ theo dạng HH:MM, ví dụ 06:00"
                    else if (badWeekly || badCustom) vm.msg = "Kiểm tra giờ mở/đóng trong lịch"
                    else vm.saveShop(
                        RestPatch(
                            money(fee), money(min), open.trim(), close.trim(),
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
    var name by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("TP. Hồ Chí Minh") }
    var phone by remember { mutableStateOf("") }
    var open by remember { mutableStateOf("06:00") }
    var close by remember { mutableStateOf("21:00") }
    var fee by remember { mutableStateOf("15000") }
    var min by remember { mutableStateOf("0") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text("Tạo quán của bạn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            TextButton({ vm.logout() }) { Text("Đăng xuất") }
        }
        for ((v, set, label) in listOf(
            Triple(name, { s: String -> name = s }, "Tên quán"), Triple(street, { s: String -> street = s }, "Số nhà, đường"),
            Triple(ward, { s: String -> ward = s }, "Phường/Xã"), Triple(district, { s: String -> district = s }, "Quận/Huyện"),
            Triple(city, { s: String -> city = s }, "Tỉnh/Thành phố"), Triple(phone, { s: String -> phone = s }, "SĐT quán (10–15 số)"),
            Triple(open, { s: String -> open = s }, "Giờ mở cửa (HH:MM)"), Triple(close, { s: String -> close = s }, "Giờ đóng cửa (HH:MM)"),
            Triple(fee, { s: String -> fee = s }, "Phí giao hàng (đ)"), Triple(min, { s: String -> min = s }, "Đơn tối thiểu (đ)"),
            Triple(lat, { s: String -> lat = s }, "Vĩ độ (tuỳ chọn)"), Triple(lng, { s: String -> lng = s }, "Kinh độ (tuỳ chọn)"),
        )) OutlinedTextField(v, set, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button({
            if (listOf(name, street, ward, district, city, phone).any { it.isBlank() }) vm.msg = "Nhập đầy đủ tên và địa chỉ quán"
            else if (!Regex("^(\\+84|0)[35789]\\d{8}$").matches(phone.trim())) vm.msg = "SĐT không hợp lệ (VD 0912345678)"
            else vm.createRestaurant(
                RestaurantReq(
                    name.trim(), street.trim(), ward.trim(), district.trim(), city.trim(), phone.trim(),
                    open.trim(), close.trim(), 10.0, money(min), money(fee), "ACTIVE", lat.ifBlank { null }, lng.ifBlank { null },
                )
            )
        }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Tạo quán") }
    }
}
