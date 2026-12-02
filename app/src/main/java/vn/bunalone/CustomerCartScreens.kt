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
    var address by remember { mutableStateOf("") }
    var cname by remember { mutableStateOf(vm.user?.fullName.orEmpty()) }
    var cphone by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var showMapPicker by remember { mutableStateOf(false) }

    if (vm.cart.isEmpty()) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Giỏ hàng trống") }
        return
    }

    if (showMapPicker) {
        LocationPickerModal(
            initialLat = lat,
            initialLng = lng,
            onDismissRequest = { showMapPicker = false },
            onLocationSelected = { newLat, newLng, locAddress ->
                lat = newLat
                lng = newLng
                if (locAddress.fullAddress.isNotBlank()) address = locAddress.fullAddress
            }
        )
    }

    // Backend dùng 1 value object Address duy nhất cho mọi endpoint: {address, latitude, longitude}
    val addrBody = AddressBody(address.trim(), lat.toDoubleOrNull(), lng.toDoubleOrNull())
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
            OutlinedTextField(
                address, { address = it },
                label = { Text("Địa chỉ giao hàng") },
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Nhập địa chỉ đầy đủ (số nhà, đường, phường/xã, quận/huyện, tỉnh/thành)") }
            )
            Button(
                onClick = { showMapPicker = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) { Text("📍 Chọn vị trí trên bản đồ") }
            if (lat.isNotBlank() && lng.isNotBlank()) {
                Text(
                    "📍 Vĩ độ $lat · Kinh độ $lng",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedTextField(cname, { cname = it }, label = { Text("Người nhận") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(cphone, { cphone = it }, label = { Text("SĐT người nhận") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(note, { note = it }, label = { Text("Ghi chú giao hàng") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(code, { code = it }, label = { Text("Mã giảm giá") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button({
                if (address.isBlank()) vm.msg = "Nhập địa chỉ giao hàng"
                else vm.requestQuote(addrBody, "AHAMOVE")
            }, Modifier.fillMaxWidth()) { Text("Báo giá ship") }
            q?.let {
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("🚚 Báo giá ship: ${vnd(money(it.fee))}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Quãng đường: ${it.distanceKm} km · Thời gian dự kiến: ${it.estimatedDurationMinutes} phút", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyMedium)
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
                if (address.isBlank()) vm.msg = "Nhập địa chỉ giao hàng"
                else vm.placeOrder(addrBody, code, note, method, onOrdered)
            }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Đặt hàng") }
        }
    }
}