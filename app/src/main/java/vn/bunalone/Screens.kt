package vn.bunalone

import android.media.RingtoneManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.delay

val STATUS_VI = mapOf(
    "PENDING" to "Chờ quán xác nhận", "CONFIRMED" to "Quán đang chuẩn bị món", "PREPARING" to "Đang chế biến",
    "READY_FOR_PICKUP" to "Đã đóng gói - tìm tài xế", "DISPATCHED" to "Tài xế đã nhận đơn", "DELIVERING" to "Đang giao",
    "DELIVERED" to "Giao thành công", "CANCELLED" to "Đã huỷ / bị từ chối", "REFUNDED" to "Đã hoàn tiền",
)
fun statusVi(s: String) = STATUS_VI[s] ?: s

// ĐĂNG NHẬP
@Composable
fun AuthScreen(vm: AppVm) {
    var reg by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }; var pw by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("CUSTOMER") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("🍜 FoodApp", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(if (reg) "Tạo tài khoản" else "Đăng nhập", Modifier.padding(bottom = 16.dp))
        if (reg) Row { for (r in listOf("CUSTOMER" to "Khách hàng", "OWNER" to "Chủ quán")) FilterChip(role == r.first, { role = r.first }, { Text(r.second) }, Modifier.padding(end = 8.dp)) }
        if (reg) {
            OutlinedTextField(name, { name = it }, label = { Text("Họ tên") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại") }, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pw, { pw = it }, label = { Text("Mật khẩu (≥ 8 ký tự)" ) }, modifier = Modifier.fillMaxWidth(),
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
        Button({ if (reg) vm.register(email, phone, pw, name, role) else vm.login(email, pw) }, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text(if (reg) "Đăng ký" else "Đăng nhập")
        }
        TextButton({ reg = !reg }) { Text(if (reg) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký") }
    }
}

// KHÁCH HÀNG
@Composable
fun CustomerApp(vm: AppVm) {
    var tab by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<OrderDto?>(null) }
    Scaffold(bottomBar = {
        NavigationBar {
            NavigationBarItem(tab == 0, { tab = 0; detail = null }, { Icon(Icons.Default.Restaurant, null) }, label = { Text("Thực đơn") })
            NavigationBarItem(tab == 1, { tab = 1; detail = null }, { BadgedBox({ if (vm.cart.isNotEmpty()) Badge { Text("${vm.cart.sumOf { it.qty }}") } }) { Icon(Icons.Default.ShoppingCart, null) } }, label = { Text("Giỏ hàng") })
            NavigationBarItem(tab == 2, { tab = 2; vm.refreshOrders() }, { Icon(Icons.Default.Receipt, null) }, label = { Text("Đơn hàng") })
        }
    }) { pad ->
        Box(Modifier.padding(pad)) {
            when {
                tab == 0 -> MenuTab(vm)
                tab == 1 -> CartTab(vm) { tab = 2 }
                detail != null -> OrderDetail(vm, detail!!) { detail = null }
                else -> OrdersTab(vm) { detail = it; vm.loadDelivery(it.id) }
            }
        }
    }
}

@Composable
fun MenuTab(vm: AppVm) {
    var pick by remember { mutableStateOf<MenuItemDto?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(vm.rest?.name ?: "Chưa có quán", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Xin chào, ${vm.user?.fullName ?: "Khách hàng"}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                TextButton({ vm.logout() }) { Text("Đăng xuất") }
            }
            vm.rest?.let { Text("Phí giao ${vnd(money(it.deliveryFee))} · đơn tối thiểu ${vnd(money(it.minOrder))}", color = Color.Gray) }
            vm.promos.filter { it.status == "ACTIVE" }.forEach { Text("🎟️ ${it.code}: ${it.title}", color = MaterialTheme.colorScheme.primary) }
        }
        vm.cats.forEach { c ->
            val list = vm.items.filter { it.categoryId == c.id }
            if (list.isNotEmpty()) {
                item { Text(c.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
                items(list) { m ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.name, fontWeight = FontWeight.SemiBold)
                                m.description?.let { Text(it, color = Color.Gray, style = MaterialTheme.typography.bodySmall) }
                                Text(vnd(unitPrice(m)), color = MaterialTheme.colorScheme.primary)
                            }
                            if (m.status == "AVAILABLE") FilledTonalIconButton({ pick = m }) { Icon(Icons.Default.Add, "Thêm") }
                            else Text("Hết món", color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
    pick?.let { m ->
        var note by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { pick = null }, title = { Text(m.name) },
            text = { OutlinedTextField(note, { note = it }, label = { Text("Yêu cầu (không hành, ít cay, dị ứng…)") }) },
            confirmButton = { Button({ vm.addToCart(m, note); pick = null }) { Text("Thêm · ${vnd(unitPrice(m))}") } },
            dismissButton = { TextButton({ pick = null }) { Text("Huỷ") } })
    }
}

@Composable
fun CartTab(vm: AppVm, onOrdered: () -> Unit) {
    var code by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }; var ward by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }; var city by remember { mutableStateOf("TP. Hồ Chí Minh") }
    var cname by remember { mutableStateOf(vm.user?.fullName.orEmpty()) }; var cphone by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    if (vm.cart.isEmpty()) { Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Giỏ hàng trống") }; return }
    val sub = vm.subtotal(); val disc = vm.discountEstimate(code); val fee = vm.deliveryFee()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Giỏ hàng", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        // Mỗi cấu hình/ghi chú là một dòng riêng
        itemsIndexed2(vm.cart) { i, l ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(l.item.name, fontWeight = FontWeight.SemiBold)
                        if (l.note.isNotBlank()) Text("“${l.note}”", color = MaterialTheme.colorScheme.primary)
                        Text(vnd(unitPrice(l.item) * l.qty))
                    }
                    IconButton({ vm.changeQty(i, -1) }) { Icon(Icons.Default.Remove, "Giảm") }
                    Text("${l.qty}"); IconButton({ vm.changeQty(i, 1) }) { Icon(Icons.Default.Add, "Tăng") }
                }
            }
        }
        item {
            Text("Địa chỉ nhận hàng", style = MaterialTheme.typography.titleMedium)
            for ((v, set, label) in listOf(Triple(street, { s: String -> street = s }, "Số nhà, đường"), Triple(ward, { s: String -> ward = s }, "Phường/Xã"), Triple(district, { s: String -> district = s }, "Quận/Huyện"), Triple(city, { s: String -> city = s }, "Tỉnh/Thành phố"), Triple(cname, { s: String -> cname = s }, "Người nhận"), Triple(cphone, { s: String -> cphone = s }, "SĐT người nhận")))
                OutlinedTextField(v, set, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(note, { note = it }, label = { Text("Ghi chú giao hàng") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(code, { code = it }, label = { Text("Mã giảm giá") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row { for (m in listOf("CASH" to "Tiền mặt", "MOMO" to "MoMo", "VNPAY" to "VNPay")) FilterChip(method == m.first, { method = m.first }, { Text(m.second) }, Modifier.padding(end = 8.dp)) }
        }
        item {
            Divider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tiền món"); Text(vnd(sub)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Giảm giá"); Text("-" + vnd(disc)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Phí giao hàng"); Text(vnd(fee)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tổng", fontWeight = FontWeight.Bold); Text(vnd(sub - disc + fee), fontWeight = FontWeight.Bold) }
            Button({
                if (listOf(street, ward, district, city).any { it.isBlank() }) vm.msg = "Nhập đầy đủ địa chỉ"
                else vm.placeOrder(AddressReq(street, ward, district, city, cname.ifBlank { null }, cphone.ifBlank { null }), code, note, method, onOrdered)
            }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Đặt hàng") }
        }
    }
}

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
    var stars by remember { mutableIntStateOf(5) }; var cmt by remember { mutableStateOf("") }
    // làm mới trạng thái định kỳ (thay cho push notification, xem README)
    LaunchedEffect(o.id) { while (true) { delay(8000); vm.refreshOrders(); vm.loadDelivery(o.id) } }
    val cur = vm.orders.firstOrNull { it.id == o.id } ?: o
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            TextButton(onBack) { Text("← Quay lại") }
            Text(statusVi(cur.status), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            vm.delivery?.let { d ->
                if (d.driverName != null) Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text("Tài xế: ${d.driverName}", fontWeight = FontWeight.SemiBold); d.driverPhone?.let { Text("SĐT: $it") }
                } }
            }
        }
        items(cur.items) { l -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Column { Text("${l.quantity}× ${l.name}"); l.note?.let { Text("“$it”", color = Color.Gray) } }; Text(vnd(money(l.subtotal))) } }
        item {
            Divider()
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Giảm giá"); Text("-" + vnd(money(cur.discount))) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Phí giao hàng"); Text(vnd(money(cur.deliveryFee))) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tổng", fontWeight = FontWeight.Bold); Text(vnd(money(cur.total)), fontWeight = FontWeight.Bold) }
            if (cur.status == "DELIVERED") {
                Button({ vm.reorder(cur) }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Đặt lại đơn này") }
                Text("Đánh giá", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                Row { for (n in 1..5) IconButton({ stars = n }) { Icon(if (n <= stars) Icons.Default.Star else Icons.Default.StarBorder, null, tint = Color(0xFFF5B301)) } }
                OutlinedTextField(cmt, { cmt = it }, label = { Text("Nhận xét") }, modifier = Modifier.fillMaxWidth())
                Button({ vm.rate(cur.id, stars, cmt) }, Modifier.fillMaxWidth()) { Text("Gửi đánh giá") }
            }
        }
    }
}

// CHỦ QUÁN
val NEXT = mapOf(
    "PENDING" to ("CONFIRMED" to "Nhận đơn"), "CONFIRMED" to ("PREPARING" to "Bắt đầu làm"),
    "PREPARING" to ("READY_FOR_PICKUP" to "Món xong · gọi tài xế"), "READY_FOR_PICKUP" to ("DISPATCHED" to "Tài xế đã lấy món"),
    "DISPATCHED" to ("DELIVERING" to "Bắt đầu giao"), "DELIVERING" to ("DELIVERED" to "Giao thành công"),
)

@Composable
fun OwnerApp(vm: AppVm) {
    var tab by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val pending = vm.orders.count { it.status == "PENDING" }
    var last by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(10000); vm.refreshOrders() } }
    LaunchedEffect(pending) {
        if (pending > last) runCatching { RingtoneManager.getRingtone(ctx, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)).play() }
        last = pending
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
            if (vm.rest == null) CreateRestaurant(vm) else when (tab) { 0 -> OwnerOrders(vm); 1 -> OwnerMenu(vm); 2 -> OwnerPromos(vm); else -> OwnerShop(vm) }
        }
    }
}

@Composable
fun OwnerOrders(vm: AppVm) {
    var reject by remember { mutableStateOf<OrderDto?>(null) }
    val active = vm.orders.filter { it.status !in listOf("DELIVERED", "CANCELLED", "REFUNDED") }
    val done = vm.orders.filter { it.status in listOf("DELIVERED", "CANCELLED", "REFUNDED") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Đơn đang xử lý (${active.size})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        if (active.isEmpty()) item { Text("Chưa có đơn nào cần xử lý. Màn hình tự cập nhật mỗi 10 giây.", color = Color.Gray) }
        items(active) { o -> OwnerOrderCard(vm, o) { reject = o } }
        if (done.isNotEmpty()) item { Text("Đã hoàn tất", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
        items(done) { o -> OwnerOrderCard(vm, o) { } }
    }
    reject?.let { o ->
        var reason by remember { mutableStateOf("Hết nguyên liệu") }
        AlertDialog(onDismissRequest = { reject = null }, title = { Text(if (o.status == "PENDING") "Từ chối đơn" else "Huỷ đơn") },
            text = { OutlinedTextField(reason, { reason = it }, label = { Text("Lý do gửi khách") }) },
            confirmButton = { Button({ vm.setStatus(o.id, "CANCELLED", reason); reject = null }) { Text("Xác nhận") } },
            dismissButton = { TextButton({ reject = null }) { Text("Đóng") } })
    }
}

@Composable
fun OwnerOrderCard(vm: AppVm, o: OrderDto, onReject: () -> Unit) {
    val nx = NEXT[o.status]
    val pay = when (o.paymentStatus) { "COMPLETED" -> "Đã thanh toán"; "REFUNDED" -> "Đã hoàn tiền"; "FAILED" -> "Thanh toán lỗi"; else -> "Chờ thanh toán" }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (o.status == "PENDING") Color(0xFFFFF3CD) else MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Đơn #${o.id.take(6)}", fontWeight = FontWeight.Bold)
                Text(statusVi(o.status), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            o.address?.let { Text(listOf(it.street, it.ward, it.district, it.city).filter { x -> x.isNotBlank() }.joinToString(", "), color = Color.Gray, style = MaterialTheme.typography.bodySmall) }
            o.items.forEach { l ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("${l.quantity}× ${l.name}", fontWeight = FontWeight.SemiBold); Text(vnd(money(l.subtotal))) }
                // Làm nổi bật yêu cầu đặc biệt cho bếp
                l.note?.takeIf { it.isNotBlank() }?.let { Surface(color = Color(0xFFFFE082), shape = MaterialTheme.shapes.small) { Text("⚠ $it", Modifier.padding(6.dp), fontWeight = FontWeight.Bold) } }
            }
            o.notes?.takeIf { it.isNotBlank() }?.let { Text("Khách ghi chú: $it", color = Color.Gray) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(pay); Text(vnd(money(o.total)), fontWeight = FontWeight.Bold) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (o.status in listOf("PENDING", "CONFIRMED", "PREPARING")) OutlinedButton(onReject) { Text(if (o.status == "PENDING") "Từ chối" else "Huỷ") }
                nx?.let { Button({ vm.setStatus(o.id, it.first) }) { Text(it.second) } }
            }
        }
    }
}

@Composable
fun OwnerMenu(vm: AppVm) {
    var catName by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf("") }
    var iname by remember { mutableStateOf("") }; var iprice by remember { mutableStateOf("") }; var idesc by remember { mutableStateOf("") }
    var priceEdit by remember { mutableStateOf<MenuItemDto?>(null) }
    val catId = vm.cats.firstOrNull { it.id == sel }?.id ?: vm.cats.firstOrNull()?.id
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Thực đơn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(catName, { catName = it }, label = { Text("Tên danh mục mới (VD Món chính)") }, modifier = Modifier.weight(1f), singleLine = true)
                Button({ if (catName.isBlank()) vm.msg = "Nhập tên danh mục" else { vm.addCat(catName); catName = "" } }) { Text("Thêm") }
            }
        }
        vm.cats.forEach { c ->
            val list = vm.items.filter { it.categoryId == c.id }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton({ vm.delCat(c.id) }) { Text("Xoá danh mục", color = MaterialTheme.colorScheme.error) }
                }
                if (list.isEmpty()) Text("Chưa có món.", color = Color.Gray)
            }
            items(list) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(m.name, fontWeight = FontWeight.SemiBold)
                        Text("${vnd(unitPrice(m))} · ${if (m.status == "AVAILABLE") "Đang bán" else "Tạm hết"}", color = Color.Gray)
                        Row {
                            TextButton({ vm.toggleItem(m) }) { Text(if (m.status == "AVAILABLE") "Báo hết" else "Bán lại") }
                            TextButton({ priceEdit = m }) { Text("Đổi giá") }
                            TextButton({ vm.delItem(m.id) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
        item {
            Text("Thêm món mới", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            if (catId == null) Text("Tạo danh mục trước khi thêm món.", color = Color.Gray)
            else {
                Row(Modifier.horizontalScroll(rememberScrollState())) { vm.cats.forEach { c -> FilterChip(c.id == catId, { sel = c.id }, { Text(c.name) }, Modifier.padding(end = 8.dp)) } }
                OutlinedTextField(iname, { iname = it }, label = { Text("Tên món") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(iprice, { iprice = it }, label = { Text("Giá (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(idesc, { idesc = it }, label = { Text("Mô tả ngắn") }, modifier = Modifier.fillMaxWidth())
                Button({
                    if (iname.isBlank() || money(iprice) <= 0) vm.msg = "Nhập tên món và giá lớn hơn 0"
                    else { vm.addItem(catId, iname, idesc, money(iprice)); iname = ""; iprice = ""; idesc = "" }
                }, Modifier.fillMaxWidth()) { Text("Thêm món") }
            }
        }
    }
    priceEdit?.let { m ->
        var v by remember { mutableStateOf(money(m.price).toLong().toString()) }
        AlertDialog(onDismissRequest = { priceEdit = null }, title = { Text("Đổi giá · ${m.name}") },
            text = { OutlinedTextField(v, { v = it }, label = { Text("Giá mới (đ)") }, singleLine = true) },
            confirmButton = { Button({ if (money(v) > 0) { vm.setPrice(m.id, money(v)); priceEdit = null } }) { Text("Lưu") } },
            dismissButton = { TextButton({ priceEdit = null }) { Text("Đóng") } })
    }
}

@Composable
fun OwnerPromos(vm: AppVm) {
    val today = java.time.LocalDate.now()
    var code by remember { mutableStateOf("") }; var type by remember { mutableStateOf("PERCENTAGE") }
    var value by remember { mutableStateOf("") }; var minO by remember { mutableStateOf("") }; var maxD by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("") }
    var start by remember { mutableStateOf(today.toString()) }; var end by remember { mutableStateOf(today.plusDays(30).toString()) }
    val dateOk = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("Tạo mã giảm giá", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(code, { code = it }, label = { Text("Mã, ví dụ GIAM15") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row { for (t in listOf("PERCENTAGE" to "Giảm theo %", "FIXED_AMOUNT" to "Giảm số tiền")) FilterChip(type == t.first, { type = t.first }, { Text(t.second) }, Modifier.padding(end = 8.dp)) }
            OutlinedTextField(value, { value = it }, label = { Text(if (type == "PERCENTAGE") "Giá trị (%)" else "Giá trị (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(minO, { minO = it }, label = { Text("Đơn tối thiểu (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(maxD, { maxD = it }, label = { Text("Giảm tối đa (đ, bỏ trống = không giới hạn)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(limit, { limit = it }, label = { Text("Tổng số lượt dùng (bỏ trống = không giới hạn)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it }, label = { Text("Từ ngày") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(end, { end = it }, label = { Text("Đến ngày") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Button({
                val c = code.trim().uppercase()
                if (c.isBlank() || money(value) <= 0) vm.msg = "Nhập mã và giá trị giảm"
                else if (!dateOk.matches(start.trim()) || !dateOk.matches(end.trim())) vm.msg = "Ngày theo dạng yyyy-MM-dd"
                else if (type == "PERCENTAGE" && money(value) > 100) vm.msg = "Giảm % tối đa 100"
                else {
                    vm.addPromo(PromoReq(c, c, type, money(value), money(minO), money(maxD).takeIf { it > 0 }, limit.trim().toIntOrNull()?.takeIf { it > 0 }, start.trim(), end.trim()))
                    code = ""; value = ""; minO = ""; maxD = ""; limit = ""
                }
            }, Modifier.fillMaxWidth()) { Text("Tạo mã") }
            Text("Mã hiện có", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            if (vm.promos.isEmpty()) Text("Chưa có mã nào.", color = Color.Gray)
        }
        items(vm.promos) { p ->
            val expired = p.end.isNotBlank() && p.end < today.toString()
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(p.code, fontWeight = FontWeight.Bold)
                        Text(if (expired) "Hết hạn" else if (p.status == "ACTIVE") "Đang chạy" else "Đã tắt", color = if (expired || p.status != "ACTIVE") MaterialTheme.colorScheme.error else Color(0xFF2E7D32))
                    }
                    Text((if (p.type == "PERCENTAGE") "Giảm ${money(p.value).toLong()}%" else "Giảm ${vnd(money(p.value))}") + " · đơn từ ${vnd(money(p.minOrder))}")
                    Text("${p.start} → ${p.end}" + (p.usageLimit?.let { " · tối đa $it lượt" } ?: ""), color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton({ vm.togglePromo(p) }) { Text(if (p.status == "ACTIVE") "Tắt mã" else "Bật mã") }
                        TextButton({ vm.delPromo(p.id) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerShop(vm: AppVm) {
    val r = vm.rest ?: return
    var fee by remember(r.id, r.deliveryFee) { mutableStateOf(money(r.deliveryFee).toLong().toString()) }
    var min by remember(r.id, r.minOrder) { mutableStateOf(money(r.minOrder).toLong().toString()) }
    var open by remember(r.id, r.opening) { mutableStateOf(r.opening.take(5)) }
    var close by remember(r.id, r.closing) { mutableStateOf(r.closing.take(5)) }
    val on = r.status == "ACTIVE"
    val hm = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(r.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(if (on) "Đang mở cửa, nhận đơn" else "Đã đóng cửa, không nhận đơn", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (on) OutlinedButton({ vm.toggleShop() }) { Text("Đóng cửa") } else Button({ vm.toggleShop() }) { Text("Mở cửa") }
                }
                Text(listOf(r.street, r.ward, r.district, r.city).filter { it.isNotBlank() }.joinToString(", "), color = Color.Gray)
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
                Button({
                    if (!hm.matches(open.trim()) || !hm.matches(close.trim())) vm.msg = "Giờ theo dạng HH:MM, ví dụ 06:00"
                    else vm.saveShop(money(fee), money(min), open.trim(), close.trim())
                }, Modifier.fillMaxWidth()) { Text("Lưu thay đổi") }
            }
        }
        OutlinedButton({ vm.logout() }, Modifier.fillMaxWidth()) { Text("Đăng xuất") }
    }
}

// itemsIndexed gọn cho SnapshotStateList
fun <T> androidx.compose.foundation.lazy.LazyListScope.itemsIndexed2(list: List<T>, content: @Composable (Int, T) -> Unit) {
    items(list.size) { i -> content(i, list[i]) }
}

// Chủ quán mới đăng ký: tự tạo quán của mình (POST /restaurant/)
@Composable
fun CreateRestaurant(vm: AppVm) {
    var name by remember { mutableStateOf("") }; var street by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }; var district by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("TP. Hồ Chí Minh") }; var phone by remember { mutableStateOf("") }
    var open by remember { mutableStateOf("06:00") }; var close by remember { mutableStateOf("21:00") }
    var fee by remember { mutableStateOf("15000") }; var min by remember { mutableStateOf("0") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Tạo quán của bạn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); TextButton({ vm.logout() }) { Text("Đăng xuất") } }
            for ((v, set, label) in listOf(
                Triple(name, { s: String -> name = s }, "Tên quán"), Triple(street, { s: String -> street = s }, "Số nhà, đường"),
                Triple(ward, { s: String -> ward = s }, "Phường/Xã"), Triple(district, { s: String -> district = s }, "Quận/Huyện"),
                Triple(city, { s: String -> city = s }, "Tỉnh/Thành phố"), Triple(phone, { s: String -> phone = s }, "SĐT quán (10–15 số)"),
                Triple(open, { s: String -> open = s }, "Giờ mở cửa (HH:MM)"), Triple(close, { s: String -> close = s }, "Giờ đóng cửa (HH:MM)"),
                Triple(fee, { s: String -> fee = s }, "Phí giao hàng (đ)"), Triple(min, { s: String -> min = s }, "Đơn tối thiểu (đ)"),
            )) OutlinedTextField(v, set, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button({
                if (listOf(name, street, ward, district, city, phone).any { it.isBlank() }) vm.msg = "Nhập đầy đủ tên và địa chỉ quán"
                else if (!Regex("^(\\+84|0)[35789]\\d{8}$").matches(phone.trim())) vm.msg = "SĐT không hợp lệ (VD 0912345678)"
                else vm.createRestaurant(RestaurantReq(name.trim(), street.trim(), ward.trim(), district.trim(), city.trim(), phone.trim(), open.trim(), close.trim(), 10.0, money(min), money(fee)))
            }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Tạo quán") }
        }
    }
}