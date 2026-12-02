package vn.bunalone

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class CartLine(val item: MenuItemDto, val qty: Int, val note: String, val modifierIds: List<String> = emptyList())

fun money(s: String?): Double = s?.toDoubleOrNull() ?: 0.0
fun vnd(d: Double): String = "%,.0fđ".format(d).replace(',', '.')
fun unitPrice(i: MenuItemDto): Double = i.discounted?.let { money(it) } ?: money(i.price)

class AppVm(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("bun", 0)

    var user by mutableStateOf<UserDto?>(null)
    var restaurants by mutableStateOf(listOf<RestaurantDto>())
    var rest by mutableStateOf<RestaurantDto?>(null)
    var cats by mutableStateOf(listOf<CategoryDto>())
    var items by mutableStateOf(listOf<MenuItemDto>())
    var promos by mutableStateOf(listOf<PromoDto>())
    var orders by mutableStateOf(listOf<OrderDto>())
    val deliveries = mutableStateMapOf<String, DeliveryDto>()
    var quote by mutableStateOf<DeliveryQuoteRes?>(null)
    var quoteAddress by mutableStateOf<AddressBody?>(null)
    var provider by mutableStateOf("AHAMOVE")
    var lastNotification by mutableStateOf<NotificationEventDto?>(null)
    val cart = mutableStateListOf<CartLine>()
    var loading by mutableStateOf(false)
    var msg by mutableStateOf<String?>(null)

    init {
        Net.token = prefs.getString("token", null)
        if (Net.token != null) run { user = Net.api.me(); afterLogin() }
    }

    private fun run(block: suspend () -> Unit) = viewModelScope.launch {
        loading = true
        try { block() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; msg = Net.err(e); if (user != null && e is retrofit2.HttpException && e.code() == 401) logout() }
        loading = false
    }

    private suspend fun afterLogin() {
        if (user?.role == "OWNER") {
            restaurants = Net.api.myRestaurants(); rest = restaurants.firstOrNull()
        } else {
            restaurants = Net.api.restaurants().items
            rest = restaurants.firstOrNull { it.id == prefs.getString("rest", null) } ?: restaurants.firstOrNull()
        }
        loadMenu(); loadOrders(); startNotifications()
    }

    private fun startNotifications() {
        NotificationClient.stop()
        NotificationClient.start(Net.token) { event ->
            lastNotification = event
            AppNotifier.show(getApplication<Application>(), event)
            when (event.type) {
                "NEW_ORDER" -> {
                    msg = event.message
                    refreshOrders()
                }
                "ORDER_STATUS" -> {
                    msg = event.message
                    refreshOrders()
                }
                "DELIVERY_STATUS" -> {
                    msg = event.message
                    refreshOrders(); loadDelivery(event.orderId)
                }
            }
        }
    }

    fun login(email: String, pw: String) = run {
        val t = Net.api.login(LoginReq(email.trim(), pw))
        Net.token = t.access; prefs.edit().putString("token", t.access).apply()
        user = Net.api.me(); afterLogin()
    }

    fun register(email: String, phone: String, pw: String, name: String, role: String) = run {
        Net.api.register(RegisterReq(email.trim(), phone.trim(), pw, name.trim(), role))
        login(email, pw)
    }

    fun logout() {
        NotificationClient.stop()
        Net.token = null; prefs.edit().remove("token").apply()
        user = null; rest = null; orders = emptyList(); cart.clear(); items = emptyList(); cats = emptyList()
        quote = null; quoteAddress = null; deliveries.clear(); lastNotification = null
    }

    fun createRestaurant(b: RestaurantReq) = run {
        val r = Net.api.createRestaurant(b)
        restaurants = listOf(r); rest = r; loadMenu(); msg = "Đã tạo quán"
    }

    fun pickRestaurant(r: RestaurantDto) {
        rest = r; prefs.edit().putString("rest", r.id).apply(); cart.clear()
        quote = null; quoteAddress = null
        run { loadMenu() }
    }

    private suspend fun loadMenu() {
        val r = rest ?: return
        cats = Net.api.categories(r.id).items; items = Net.api.items(r.id).items; promos = Net.api.promotions(r.id).items
    }

    fun refreshOrders() = run { loadOrders() }

    fun refreshMenu() = run { loadMenu() }

    /** Khi chủ quán nhấn vào đơn: tải lại đơn mới nhất từ backend */
    fun refreshOrder(orderId: String) = viewModelScope.launch {
        val fresh = try { Net.api.order(orderId) } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            msg = "Không tải được đơn: ${Net.err(e)}"
            return@launch
        }
        val old = orders.firstOrNull { it.id == orderId }
        orders = if (old == null) orders + fresh else orders.map { if (it.id == orderId) fresh else it }
        if (old != null && old.status != fresh.status) msg = "Đơn #${orderId.take(6)}: ${statusVi(fresh.status)}"
    }

    private suspend fun loadOrders() {
        orders = Net.api.orders().items.map { Net.api.order(it.id) }
    }

    //giỏ hàng
    fun addToCart(item: MenuItemDto, note: String, modifierIds: List<String> = emptyList()) {
        if (item.status != "AVAILABLE") {
            msg = "Món ${item.name} đã hết, không thể thêm vào giỏ"
            return
        }
        val n = note.trim()
        val i = cart.indexOfFirst { it.item.id == item.id && it.note == n && it.modifierIds == modifierIds }
        if (i >= 0) cart[i] = cart[i].copy(qty = cart[i].qty + 1) else cart.add(CartLine(item, 1, n, modifierIds))
    }
    fun changeQty(index: Int, d: Int) { val l = cart[index]; if (l.qty + d <= 0) cart.removeAt(index) else cart[index] = l.copy(qty = l.qty + d) }
    fun subtotal() = cart.sumOf { (unitPrice(it.item) + it.modifierIds.sumOf { modId -> money(it.item.modifierGroups.flatMap { it.modifiers }.firstOrNull { it.id == modId }?.price ?: "0") }) * it.qty }
    fun deliveryFee() = quote?.fee?.let { money(it) } ?: money(rest?.deliveryFee)

    fun requestQuote(address: AddressBody, selectedProvider: String = provider) = run {
        var r = rest ?: return@run
        // Danh sách quán của khách chỉ trả bản tóm tắt (không có địa chỉ) -> lấy bản đầy đủ trước khi báo giá
        if (r.addressLine.isBlank()) { r = Net.api.restaurant(r.id); rest = r }
        provider = selectedProvider
        quote = Net.api.deliveryQuote(
            DeliveryQuoteReq(
                pickup = AddressBody(r.addressLine),
                dropoff = address,
                provider = selectedProvider,
            )
        )
        quoteAddress = address
        msg = "Báo giá ship: ${vnd(deliveryFee())}"
    }

    private fun promoInWindow(p: PromoDto): Boolean = runCatching {
        fun parse(s: String): java.time.Instant = try {
            java.time.OffsetDateTime.parse(s).toInstant()
        } catch (_: Exception) {
            java.time.LocalDateTime.parse(s).toInstant(java.time.ZoneOffset.UTC)
        }
        val now = java.time.Instant.now()
        (p.start.isBlank() || !now.isBefore(parse(p.start))) && (p.end.isBlank() || !now.isAfter(parse(p.end)))
    }.getOrDefault(true)

    fun discountEstimate(code: String): Double {
        val p = promos.firstOrNull { it.code.equals(code.trim(), true) && it.status == "ACTIVE" } ?: return 0.0
        if (!promoInWindow(p)) return 0.0
        val s = subtotal()
        if (s < money(p.minOrder)) return 0.0
        var d = when (p.type) { "PERCENTAGE" -> s * money(p.value) / 100; "FIXED_AMOUNT" -> money(p.value); else -> 0.0 }
        p.maxDiscount?.let { if (money(it) > 0) d = minOf(d, money(it)) }
        return minOf(d, s)
    }

    fun placeOrder(a: AddressBody, code: String, note: String, method: String, onDone: () -> Unit) = run {
        val r = rest ?: return@run
        if (quote == null || quoteAddress != a) {
            msg = "Vui lòng bấm Báo giá ship trước khi đặt hàng"
            return@run
        }
        val body = OrderReq(
            r.id, cart.map { OrderItemReq(it.item.id, it.qty, it.note.ifBlank { null }, it.modifierIds) },
            a, code.trim().ifBlank { null }, note.ifBlank { null }, provider,
        )
        val o = Net.api.createOrder(body)
        Net.api.pay(o.id, PayReq(method))
        cart.clear(); quote = null; quoteAddress = null
        loadOrders(); msg = "Đặt hàng thành công"; onDone()
    }

    fun reorder(o: OrderDto) {
        cart.clear(); var miss = 0
        o.items.forEach { l ->
            val it = items.firstOrNull { x -> x.id == l.menuItemId && x.status == "AVAILABLE" }
            val modIds = l.modifiers.map { it.id }
            if (it == null) miss++ else cart.add(CartLine(it, l.quantity, l.note.orEmpty(), modIds))
        }
        msg = if (miss > 0) "Đã thêm lại, $miss món hiện không bán" else "Đã thêm lại các món vào giỏ"
    }

    fun deliveryFor(orderId: String): DeliveryDto? = deliveries[orderId]

    fun loadDelivery(orderId: String) = viewModelScope.launch {
        val d = try { Net.api.delivery(orderId) } catch (e: Exception) { null }
        if (d == null) deliveries.remove(orderId) else deliveries[orderId] = d
    }

    /** Lấy báo giá ship cho đơn hàng (dùng địa chỉ quán làm pickup, địa chỉ đơn làm dropoff) */
    fun getOrderQuote(order: OrderDto, selectedProvider: String = provider) = viewModelScope.launch {
        val r = rest ?: return@launch
        if (order.address == null || order.address!!.address.isBlank()) {
            msg = "Đơn hàng thiếu địa chỉ giao"
            return@launch
        }
        try {
            val quote = Net.api.deliveryQuote(
                DeliveryQuoteReq(
                    pickup = AddressBody(r.addressLine, r.latitude?.toDoubleOrNull(), r.longitude?.toDoubleOrNull()),
                    dropoff = order.address!!,
                    provider = selectedProvider,
                )
            )
            deliveries[order.id] = deliveries[order.id]?.copy(
                fee = quote.fee,
                distanceKm = quote.distanceKm,
                estimatedDurationMinutes = quote.estimatedDurationMinutes,
                provider = quote.provider
            ) ?: DeliveryDto(
                status = "PENDING_DISPATCH",
                provider = quote.provider,
                fee = quote.fee,
                distanceKm = quote.distanceKm,
                estimatedDurationMinutes = quote.estimatedDurationMinutes,
                pickupAddress = AddressBody(r.addressLine, r.latitude?.toDoubleOrNull(), r.longitude?.toDoubleOrNull()),
                dropoffAddress = order.address,
            )
            msg = "Đã lấy báo giá ship"
        } catch (e: Exception) {
            msg = "Lỗi báo giá: ${Net.err(e)}"
        }
    }

    fun dispatch(orderId: String, selectedProvider: String = provider) = run {
        deliveries[orderId] = Net.api.dispatchDelivery(orderId, DeliveryDispatchReq(selectedProvider))
        loadOrders(); msg = "Đã gọi shipper"
    }

    fun setBusy(minutes: Int?) = run {
        val r = rest ?: return@run
        rest = Net.api.setBusy(r.id, BusyReq(minutes))
        msg = if (minutes == null) "Đã xoá trạng thái bận" else "Quán bận ${minutes} phút"
    }

    fun setStatus(id: String, status: String, reason: String? = null) = run {
        val before = orders.firstOrNull { it.id == id }
        Net.api.setStatus(id, StatusReq(status, reason))
        // Giao xong -> xác nhận đã thu tiền; từ chối đơn đã trả trước -> hoàn tiền (đúng đề bài)
        if (status == "DELIVERED") runCatching { val p = Net.api.payment(id); if (p.status != "COMPLETED") Net.api.confirmPayment(p.id) }
        if (status == "CANCELLED" && before?.paymentStatus == "COMPLETED") runCatching { Net.api.refundPayment(Net.api.payment(id).id) }
        loadOrders()
        msg = if (status == "CANCELLED") "Đã báo lý do cho khách" else "Đã cập nhật đơn"
    }

    fun rate(id: String, stars: Int, comment: String) = run { Net.api.review(id, ReviewReq(stars, comment.ifBlank { null })); msg = "Cảm ơn bạn đã đánh giá" }

    fun toggleItem(i: MenuItemDto) = run {
        Net.api.patchItem(i.id, ItemPatch(status = if (i.status == "AVAILABLE") "UNAVAILABLE" else "AVAILABLE")); loadMenu()
    }

    //thực đơn
    fun addCat(name: String) = run { val r = rest ?: return@run; Net.api.addCategory(r.id, CatReq(name.trim(), cats.size)); loadMenu(); msg = "Đã thêm danh mục" }
    fun delCat(id: String) = run { Net.api.delCategory(id); loadMenu(); msg = "Đã xoá danh mục" }
    fun addItem(catId: String, name: String, desc: String, price: Double, allergens: List<String> = emptyList(), groups: List<ModifierGroupReq> = emptyList()) = run {
        val r = rest ?: return@run
        Net.api.addItem(r.id, ItemReq(catId, name.trim(), desc.trim().ifBlank { null }, price, allergens = allergens, modifierGroups = groups))
        loadMenu(); msg = "Đã thêm món"
    }
    fun patchItem(id: String, patch: ItemPatch) = run { Net.api.patchItem(id, patch); loadMenu(); msg = "Đã cập nhật món" }
    fun setPrice(id: String, price: Double) = patchItem(id, ItemPatch(price = price))
    fun delItem(id: String) = run { Net.api.delItem(id); loadMenu(); msg = "Đã xoá món" }

    //khuyến mãi
    fun addPromo(b: PromoReq) = run { val r = rest ?: return@run; Net.api.addPromo(r.id, b); loadMenu(); msg = "Đã tạo mã ${b.code}" }
    fun togglePromo(p: PromoDto) = run { Net.api.patchPromo(p.id, PromoPatch(if (p.status == "ACTIVE") "INACTIVE" else "ACTIVE")); loadMenu() }
    fun delPromo(id: String) = run { Net.api.delPromo(id); loadMenu(); msg = "Đã xoá mã" }

    //thông tin quán
    fun saveShop(fee: Double, min: Double, open: String, close: String) = saveShop(RestPatch(fee, min, open, close))
    fun saveShop(patch: RestPatch) = run {
        val r = rest ?: return@run
        rest = Net.api.patchRestaurant(r.id, patch); msg = "Đã lưu thay đổi"
    }
    fun toggleShop() = run {
        val r = rest ?: return@run
        rest = Net.api.patchRestaurant(r.id, RestPatch(status = if (r.status == "ACTIVE") "SUSPENDED" else "ACTIVE"))
    }
}