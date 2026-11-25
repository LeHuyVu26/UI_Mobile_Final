package vn.bunalone

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class CartLine(val item: MenuItemDto, val qty: Int, val note: String)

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
    var delivery by mutableStateOf<DeliveryDto?>(null)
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
        loadMenu(); loadOrders()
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
        Net.token = null; prefs.edit().remove("token").apply()
        user = null; rest = null; orders = emptyList(); cart.clear(); items = emptyList(); cats = emptyList()
    }

    fun createRestaurant(b: RestaurantReq) = run {
        val r = Net.api.createRestaurant(b)
        restaurants = listOf(r); rest = r; loadMenu(); msg = "Đã tạo quán"
    }

    fun pickRestaurant(r: RestaurantDto) { rest = r; prefs.edit().putString("rest", r.id).apply(); cart.clear(); run { loadMenu() } }

    private suspend fun loadMenu() {
        val r = rest ?: return
        cats = Net.api.categories(r.id).items; items = Net.api.items(r.id).items; promos = Net.api.promotions(r.id).items
    }

    fun refreshOrders() = run { loadOrders() }

    private suspend fun loadOrders() {
        orders = Net.api.orders().items.map { Net.api.order(it.id) }
    }

    //giỏ hàng
    fun addToCart(item: MenuItemDto, note: String) {
        val n = note.trim()
        val i = cart.indexOfFirst { it.item.id == item.id && it.note == n }
        if (i >= 0) cart[i] = cart[i].copy(qty = cart[i].qty + 1) else cart.add(CartLine(item, 1, n))
    }
    fun changeQty(index: Int, d: Int) { val l = cart[index]; if (l.qty + d <= 0) cart.removeAt(index) else cart[index] = l.copy(qty = l.qty + d) }
    fun subtotal() = cart.sumOf { unitPrice(it.item) * it.qty }
    fun deliveryFee() = money(rest?.deliveryFee)

    fun discountEstimate(code: String): Double {
        val p = promos.firstOrNull { it.code.equals(code.trim(), true) && it.status == "ACTIVE" } ?: return 0.0
        val s = subtotal()
        if (s < money(p.minOrder)) return 0.0
        var d = when (p.type) { "PERCENTAGE" -> s * money(p.value) / 100; "FIXED_AMOUNT" -> money(p.value); else -> 0.0 }
        p.maxDiscount?.let { if (money(it) > 0) d = minOf(d, money(it)) }
        return minOf(d, s)
    }

    fun placeOrder(a: AddressReq, code: String, note: String, method: String, onDone: () -> Unit) = run {
        val r = rest ?: return@run
        val body = OrderReq(r.id, cart.map { OrderItemReq(it.item.id, it.qty, it.note.ifBlank { null }) }, a, code.trim().ifBlank { null }, note.ifBlank { null })
        val o = Net.api.createOrder(body)
        Net.api.pay(o.id, PayReq(method))
        cart.clear(); loadOrders(); msg = "Đặt hàng thành công"; onDone()
    }

    fun reorder(o: OrderDto) {
        cart.clear(); var miss = 0
        o.items.forEach { l ->
            val it = items.firstOrNull { x -> x.id == l.menuItemId && x.status == "AVAILABLE" }
            if (it == null) miss++ else cart.add(CartLine(it, l.quantity, l.note.orEmpty()))
        }
        msg = if (miss > 0) "Đã thêm lại, $miss món hiện không bán" else "Đã thêm lại các món vào giỏ"
    }

    fun loadDelivery(orderId: String) = viewModelScope.launch {
        delivery = try { Net.api.delivery(orderId) } catch (e: Exception) { null }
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
    fun addItem(catId: String, name: String, desc: String, price: Double) = run {
        val r = rest ?: return@run
        Net.api.addItem(r.id, ItemReq(catId, name.trim(), desc.trim().ifBlank { null }, price)); loadMenu(); msg = "Đã thêm món"
    }
    fun setPrice(id: String, price: Double) = run { Net.api.patchItem(id, ItemPatch(price = price)); loadMenu(); msg = "Đã đổi giá" }
    fun delItem(id: String) = run { Net.api.delItem(id); loadMenu(); msg = "Đã xoá món" }

    //khuyến mãi
    fun addPromo(b: PromoReq) = run { val r = rest ?: return@run; Net.api.addPromo(r.id, b); loadMenu(); msg = "Đã tạo mã ${b.code}" }
    fun togglePromo(p: PromoDto) = run { Net.api.patchPromo(p.id, PromoPatch(if (p.status == "ACTIVE") "INACTIVE" else "ACTIVE")); loadMenu() }
    fun delPromo(id: String) = run { Net.api.delPromo(id); loadMenu(); msg = "Đã xoá mã" }

    //thông tin quán
    fun saveShop(fee: Double, min: Double, open: String, close: String) = run {
        val r = rest ?: return@run
        rest = Net.api.patchRestaurant(r.id, RestPatch(fee, min, open, close)); msg = "Đã lưu thay đổi"
    }
    fun toggleShop() = run {
        val r = rest ?: return@run
        rest = Net.api.patchRestaurant(r.id, RestPatch(status = if (r.status == "ACTIVE") "SUSPENDED" else "ACTIVE"))
    }
}