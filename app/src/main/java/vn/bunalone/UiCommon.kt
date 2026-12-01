package vn.bunalone

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable

val STATUS_VI = mapOf(
    "PENDING" to "Chờ quán xác nhận", "CONFIRMED" to "Quán đang chuẩn bị món", "PREPARING" to "Đang chế biến",
    "READY_FOR_PICKUP" to "Đã đóng gói - tìm tài xế", "DISPATCHED" to "Tài xế đã nhận đơn", "DELIVERING" to "Đang giao",
    "DELIVERED" to "Giao thành công", "CANCELLED" to "Đã huỷ / bị từ chối", "REFUNDED" to "Đã hoàn tiền",
)

fun statusVi(s: String) = STATUS_VI[s] ?: s

fun validHhMm(s: String?) = s.isNullOrBlank() || Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(s.trim())

val NEXT = mapOf(
    "PENDING" to ("CONFIRMED" to "Nhận đơn"), "CONFIRMED" to ("PREPARING" to "Bắt đầu làm"),
    "PREPARING" to ("READY_FOR_PICKUP" to "Đã đóng gói · gọi Shipper"), "READY_FOR_PICKUP" to ("DISPATCHED" to "Tài xế đã lấy món"),
    "DISPATCHED" to ("DELIVERING" to "Bắt đầu giao"), "DELIVERING" to ("DELIVERED" to "Giao thành công"),
)

val WEEKDAYS = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
val WEEKDAY_VI = listOf("Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật")

fun <T> LazyListScope.itemsIndexed2(list: List<T>, content: @Composable (Int, T) -> Unit) {
    items(list.size) { i -> content(i, list[i]) }
}
