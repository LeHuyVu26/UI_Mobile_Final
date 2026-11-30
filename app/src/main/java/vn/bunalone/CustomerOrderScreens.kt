package vn.bunalone

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OrdersTab(vm: AppVm, onOpen: (OrderDto) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Đơn hàng", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        if (vm.orders.isEmpty()) item { Text("Chưa có đơn", color = Color.Gray) }
        items(vm.orders) { o ->
            Card(onClick = { onOpen(o) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(o.restaurantName, fontWeight = FontWeight.SemiBold)
                    Text(statusVi(o.status), color = MaterialTheme.colorScheme.primary)
                    Text(vnd(money(o.total)))
                }
            }
        }
    }
}

@Composable
fun OrderDetail(vm: AppVm, o: OrderDto, onBack: () -> Unit) {
    var stars by remember { mutableIntStateOf(5) }
    var cmt by remember { mutableStateOf("") }
    val cur = vm.orders.firstOrNull { it.id == o.id } ?: o
    val d = vm.deliveryFor(cur.id)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            TextButton(onBack) { Text("← Quay lại") }
            Text(statusVi(cur.status), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            vm.lastNotification?.takeIf { it.orderId == cur.id }?.let {
                Surface(color = Color(0xFFE8F5E9), shape = MaterialTheme.shapes.small) {
                    Text(it.message, Modifier.padding(10.dp), fontWeight = FontWeight.SemiBold)
                }
            }
            d?.let {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Đơn vị: ${it.provider ?: cur.deliveryProvider}", fontWeight = FontWeight.SemiBold)
                        it.driverName?.let { n -> Text("Tài xế: $n") }
                        it.driverPhone?.let { p -> Text("SĐT: $p") }
                        it.driverVehicle?.let { v -> Text("Phương tiện: $v") }
                        it.driverLicensePlate?.let { plate -> Text("Biển số: $plate", fontWeight = FontWeight.Bold) }
                        it.distanceKm?.let { km -> Text("Quãng đường: $km km · ${it.estimatedDurationMinutes ?: "?"} phút") }
                        it.trackingUrl?.let { url -> Text("Theo dõi: $url", color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
        items(cur.items) { l ->
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("${l.quantity}× ${l.name}")
                    Text(vnd(money(l.subtotal)))
                }
                l.note?.takeIf { it.isNotBlank() }?.let { Text("“$it”", color = Color.Gray) }
                if (l.modifiers.isNotEmpty()) {
                    Text(l.modifiers.joinToString(", ") { "+${it.name}" }, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                }
                if (l.allergens.isNotEmpty()) {
                    Text("Dị ứng: ${l.allergens.joinToString(", ")}", color = Color(0xFFB71C1C), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Giảm giá"); Text("-" + vnd(money(cur.discount))) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Phí giao hàng"); Text(vnd(money(cur.deliveryFee))) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tổng", fontWeight = FontWeight.Bold); Text(vnd(money(cur.total)), fontWeight = FontWeight.Bold) }
            if (cur.status == "DELIVERED") {
                Button({ vm.reorder(cur) }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Đặt lại đơn này") }
                Text("Đánh giá", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                Row {
                    for (n in 1..5) IconButton({ stars = n }) {
                        Icon(if (n <= stars) Icons.Default.Star else Icons.Default.StarBorder, null, tint = Color(0xFFF5B301))
                    }
                }
                OutlinedTextField(cmt, { cmt = it }, label = { Text("Nhận xét") }, modifier = Modifier.fillMaxWidth())
                Button({ vm.rate(cur.id, stars, cmt) }, Modifier.fillMaxWidth()) { Text("Gửi đánh giá") }
            }
        }
    }
}
