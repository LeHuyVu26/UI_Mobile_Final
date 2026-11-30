package vn.bunalone

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CartTab(vm: AppVm, onOrdered: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("TP. Hồ Chí Minh") }
    var cname by remember { mutableStateOf(vm.user?.fullName.orEmpty()) }
    var cphone by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var localProvider by remember(vm.provider) { mutableStateOf(vm.provider) }

    if (vm.cart.isEmpty()) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Giỏ hàng trống") }
        return
    }
    val address = AddressReq(street, ward, district, city, cname.ifBlank { null }, cphone.ifBlank { null }, lat.ifBlank { null }, lng.ifBlank { null })
    val sub = vm.subtotal()
    val disc = vm.discountEstimate(code)
    val fee = vm.deliveryFee()
    val q = vm.quote

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Giỏ hàng", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        itemsIndexed2(vm.cart) { i, l ->
            val modifierText = l.modifierIds.mapNotNull { id ->
                l.item.modifierGroups.flatMap { it.modifiers }.firstOrNull { it.id == id }?.let { "+${it.name} (+${vnd(money(it.price))})" }
            }.joinToString(", ")
            val linePrice = unitPrice(l.item) + l.modifierIds.sumOf { id -> money(l.item.modifierGroups.flatMap { it.modifiers }.firstOrNull { it.id == id }?.price ?: "0") }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column {
                        Text(l.item.name, fontWeight = FontWeight.SemiBold)
                        if (l.note.isNotBlank()) Text("“${l.note}”", color = MaterialTheme.colorScheme.primary)
                        if (modifierText.isNotBlank()) Text(modifierText, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        if (l.item.allergens.isNotEmpty()) Text("Dị ứng: ${l.item.allergens.joinToString(", ")}", color = Color(0xFFB71C1C), style = MaterialTheme.typography.bodySmall)
                        Text(vnd(linePrice * l.qty))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ vm.changeQty(i, -1) }) { Icon(Icons.Default.Remove, "Giảm") }
                        Text("${l.qty}")
                        IconButton({ vm.changeQty(i, 1) }) { Icon(Icons.Default.Add, "Tăng") }
                    }
                }
            }
        }
        item {
            Text("Địa chỉ nhận hàng", style = MaterialTheme.typography.titleMedium)
            for ((v, set, label) in listOf(
                Triple(street, { s: String -> street = s }, "Số nhà, đường"),
                Triple(ward, { s: String -> ward = s }, "Phường/Xã"),
                Triple(district, { s: String -> district = s }, "Quận/Huyện"),
                Triple(city, { s: String -> city = s }, "Tỉnh/Thành phố"),
                Triple(cname, { s: String -> cname = s }, "Người nhận"),
                Triple(cphone, { s: String -> cphone = s }, "SĐT người nhận"),
                Triple(lat, { s: String -> lat = s }, "Vĩ độ (tuỳ chọn)"),
                Triple(lng, { s: String -> lng = s }, "Kinh độ (tuỳ chọn)"),
            )) OutlinedTextField(v, set, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(note, { note = it }, label = { Text("Ghi chú giao hàng") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(code, { code = it }, label = { Text("Mã giảm giá") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Đơn vị giao hàng", style = MaterialTheme.typography.titleMedium)
            Row {
                for (p in listOf("AHAMOVE" to "AhaMove", "LALAMOVE" to "Lalamove")) {
                    FilterChip(localProvider == p.first, { localProvider = p.first }, { Text(p.second) }, Modifier.padding(end = 8.dp))
                }
            }
            Button({
                if (listOf(street, ward, district, city).any { it.isBlank() }) vm.msg = "Nhập đầy đủ địa chỉ"
                else vm.requestQuote(address, localProvider)
            }, Modifier.fillMaxWidth()) { Text("Báo giá ship") }
            q?.let {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${it.provider} · ${vnd(money(it.fee))}", fontWeight = FontWeight.Bold)
                        Text("${it.distanceKm} km · dự kiến ${it.estimatedDurationMinutes} phút", color = Color.Gray)
                    }
                }
            }
            Row {
                for (m in listOf("CASH" to "Tiền mặt", "MOMO" to "MoMo", "VNPAY" to "VNPay")) {
                    FilterChip(method == m.first, { method = m.first }, { Text(m.second) }, Modifier.padding(end = 8.dp))
                }
            }
        }
        item {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tiền món"); Text(vnd(sub)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Giảm giá"); Text("-" + vnd(disc)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Phí giao hàng"); Text(vnd(fee)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tổng", fontWeight = FontWeight.Bold); Text(vnd(sub - disc + fee), fontWeight = FontWeight.Bold) }
            Button({
                if (listOf(street, ward, district, city).any { it.isBlank() }) vm.msg = "Nhập đầy đủ địa chỉ"
                else vm.placeOrder(address, code, note, method, onOrdered)
            }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Đặt hàng") }
        }
    }
}
