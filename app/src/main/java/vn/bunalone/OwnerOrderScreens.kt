package vn.bunalone

import android.media.RingtoneManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OwnerApp(vm: AppVm) {
    var tab by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val pending = vm.orders.count { it.status == "PENDING" }
    val lastEvent = remember { mutableStateOf<String?>(null) }
    val event = vm.lastNotification
    LaunchedEffect(event?.id) {
        if (event?.type == "NEW_ORDER" && lastEvent.value != event.id) {
            runCatching {
                RingtoneManager.getRingtone(ctx, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)).play()
            }
        }
        lastEvent.value = event?.id
    }
    Scaffold(bottomBar = {
        NavigationBar {
            NavigationBarItem(tab == 0, { tab = 0 }, { BadgedBox({ if (pending > 0) Badge { Text("$pending") } }) { Icon(Icons.Default.Notifications, null) } }, label = { Text("Đơn") })
            NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Default.Restaurant, null) }, label = { Text("Thực đơn") })
            NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Default.LocalOffer, null) }, label = { Text("Khuyến mãi") })
            NavigationBarItem(tab == 3, { tab = 3 }, { Icon(Icons.Default.Store, null) }, label = { Text("Quán") })
        }
    }) { pad ->
        Box(Modifier.padding(pad)) {
            if (vm.rest == null) CreateRestaurant(vm) else when (tab) {
                0 -> OwnerOrders(vm); 1 -> OwnerMenu(vm); 2 -> OwnerPromos(vm); else -> OwnerShop(vm)
            }
        }
    }
}

@Composable
fun OwnerOrders(vm: AppVm) {
    var reject by remember { mutableStateOf<OrderDto?>(null) }
    val active = vm.orders.filter { it.status !in listOf("DELIVERED", "CANCELLED", "REFUNDED") }
    val done = vm.orders.filter { it.status in listOf("DELIVERED", "CANCELLED", "REFUNDED") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Đơn đang xử lý (${active.size})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Chạm vào đơn để cập nhật trạng thái mới nhất", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        }
        if (active.isEmpty()) item { Text("Chưa có đơn nào cần xử lý.", color = Color.Gray) }
        items(active) { o -> OwnerOrderCard(vm, o) { reject = o } }
        if (done.isNotEmpty()) item { Text("Đã hoàn tất", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
        items(done) { o -> OwnerOrderCard(vm, o) { } }
    }
    reject?.let { o ->
        var reason by remember { mutableStateOf("Hết nguyên liệu") }
        AlertDialog(
            onDismissRequest = { reject = null },
            title = { Text(if (o.status == "PENDING") "Từ chối đơn" else "Huỷ đơn") },
            text = { OutlinedTextField(reason, { reason = it }, label = { Text("Lý do gửi khách") }) },
            confirmButton = { Button({ vm.setStatus(o.id, "CANCELLED", reason); reject = null }) { Text("Xác nhận") } },
            dismissButton = { TextButton({ reject = null }) { Text("Đóng") } },
        )
    }
}

@Composable
fun OwnerOrderCard(vm: AppVm, o: OrderDto, onReject: () -> Unit) {
    val nx = NEXT[o.status]
    val pay = when (o.paymentStatus) {
        "COMPLETED" -> "Đã thanh toán"; "REFUNDED" -> "Đã hoàn tiền"; "FAILED" -> "Thanh toán lỗi"; else -> "Chờ thanh toán"
    }
    val needShip = o.status in listOf("READY_FOR_PICKUP", "DISPATCHED", "DELIVERING")
    val canQuote = o.status in listOf("CONFIRMED", "PREPARING", "READY_FOR_PICKUP")
    LaunchedEffect(o.id, o.status) { if (needShip) vm.loadDelivery(o.id) }
    val delivery = vm.deliveryFor(o.id)

    Card(
        Modifier
            .fillMaxWidth()
            .clickable { vm.refreshOrder(o.id) },
        colors = CardDefaults.cardColors(containerColor = if (o.status == "PENDING") Color(0xFFFFF3CD) else MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Đơn #${o.id.take(6)}", fontWeight = FontWeight.Bold)
                Text(statusVi(o.status), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            o.address?.address?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
            o.items.forEach { l ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("${l.quantity}× ${l.name}", fontWeight = FontWeight.SemiBold)
                    Text(vnd(money(l.subtotal)))
                }
                l.note?.takeIf { it.isNotBlank() }?.let {
                    Surface(color = Color(0xFFFFE082), shape = MaterialTheme.shapes.small) {
                        Text("⚠ Yêu cầu: $it", Modifier.padding(6.dp), fontWeight = FontWeight.Bold)
                    }
                }
                if (l.allergens.isNotEmpty()) {
                    Surface(color = Color(0xFFFFCDD2), shape = MaterialTheme.shapes.small) {
                        Text("⚠ Dị ứng: ${l.allergens.joinToString(", ")}", Modifier.padding(6.dp), fontWeight = FontWeight.Bold)
                    }
                }
            }
            o.notes?.takeIf { it.isNotBlank() }?.let { Text("Khách ghi chú: $it", color = Color.Gray) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(pay); Text(vnd(money(o.total)), fontWeight = FontWeight.Bold) }
            
            // Delivery quote section
            if (canQuote && delivery?.fee == null) {
                OutlinedButton({ vm.getOrderQuote(o, o.deliveryProvider) }, Modifier.fillMaxWidth()) {
                    Text("📍 Lấy báo giá ship (phí, km, thời gian)")
                }
            }
            
            delivery?.let { d ->
                (d.distanceKm?.isNotBlank() == true || d.estimatedDurationMinutes != null).let { hasDetails ->
                    if (hasDetails) {
                        Card(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Text("🚚 Báo giá giao hàng", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(d.provider?.uppercase() ?: "AHAMOVE", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodySmall)
                                }
                                d.fee?.let { Text("Phí ship: ${vnd(money(it))}", color = MaterialTheme.colorScheme.onPrimaryContainer) }
                                d.distanceKm?.let { Text("Quãng đường: $it km", color = MaterialTheme.colorScheme.onPrimaryContainer) }
                                d.estimatedDurationMinutes?.let { Text("Thời gian dự kiến: $it phút", color = MaterialTheme.colorScheme.onPrimaryContainer) }
                            }
                        }
                    }
                }
                d.driverName?.let { Text("Tài xế: $it · ${d.driverPhone.orEmpty()} · ${d.driverLicensePlate.orEmpty()}") }
                if (d.fee == null && d.distanceKm == null && d.estimatedDurationMinutes == null && d.driverName == null) {
                    Button({ vm.dispatch(o.id, o.deliveryProvider) }, Modifier.fillMaxWidth()) { Text("Gọi Shipper") }
                }
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (o.status in listOf("PENDING", "CONFIRMED", "PREPARING")) OutlinedButton(onReject) {
                    Text(if (o.status == "PENDING") "Từ chối" else "Huỷ")
                }
                nx?.let { Button({ vm.setStatus(o.id, it.first) }) { Text(it.second) } }
            }
        }
    }
}