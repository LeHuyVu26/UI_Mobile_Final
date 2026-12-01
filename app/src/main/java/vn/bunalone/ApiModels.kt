package vn.bunalone

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class PageDto<T>(val items: List<T> = emptyList())
@Serializable data class TokenDto(@SerialName("access_token") val access: String, @SerialName("refresh_token") val refresh: String)
@Serializable data class UserDto(val id: String, val email: String, @SerialName("full_name") val fullName: String, val role: String)
@Serializable data class LoginReq(val email: String, val password: String)
@Serializable data class RegisterReq(val email: String, val phone: String, val password: String, @SerialName("full_name") val fullName: String, val role: String = "CUSTOMER")

@Serializable data class DayScheduleDto(val closed: Boolean? = null, val open: String? = null, val close: String? = null)
@Serializable data class CustomScheduleDto(val date: String? = null, val closed: Boolean? = null, val open: String? = null, val close: String? = null)

@Serializable data class RestaurantDto(
    val id: String, val name: String, val status: String = "",
    @SerialName("minimum_order_amount") val minOrder: String = "0", @SerialName("delivery_fee") val deliveryFee: String = "0",
    @SerialName("opening_time") val opening: String = "", @SerialName("closing_time") val closing: String = "",
    val address: String = "", val street: String = "", val ward: String = "", val district: String = "", val city: String = "",
    val latitude: String? = null, val longitude: String? = null,
    @SerialName("busy_until") val busyUntil: String? = null,
    @SerialName("weekly_schedule") val weeklySchedule: Map<String, DayScheduleDto> = emptyMap(),
    @SerialName("custom_schedules") val customSchedules: List<CustomScheduleDto> = emptyList(),
)
@Serializable data class RestPatch(
    @SerialName("delivery_fee") val deliveryFee: Double? = null, @SerialName("minimum_order_amount") val minOrder: Double? = null,
    @SerialName("opening_time") val opening: String? = null, @SerialName("closing_time") val closing: String? = null,
    val status: String? = null, val address: String? = null, val latitude: String? = null, val longitude: String? = null,
    @SerialName("busy_until") val busyUntil: String? = null,
    @SerialName("weekly_schedule") val weeklySchedule: Map<String, DayScheduleDto>? = null,
    @SerialName("custom_schedules") val customSchedules: List<CustomScheduleDto>? = null,
)
@Serializable data class BusyReq(@SerialName("duration_minutes") val durationMinutes: Int? = null)
@Serializable data class RestaurantReq(
    val name: String, val address: String, val phone: String,
    @SerialName("opening_time") val opening: String, @SerialName("closing_time") val closing: String,
    @SerialName("delivery_radius_km") val radiusKm: Double = 10.0, @SerialName("minimum_order_amount") val minOrder: Double = 0.0,
    @SerialName("delivery_fee") val deliveryFee: Double = 0.0, val status: String = "ACTIVE",
    val latitude: String? = null, val longitude: String? = null,
    val street: String = "", val ward: String = "", val district: String = "", val city: String = "",
)

@Serializable data class CatReq(val name: String, @SerialName("display_order") val displayOrder: Int = 0)
@Serializable data class ModifierReq(val name: String, val price: Double)
@Serializable data class ModifierGroupReq(
    val name: String, @SerialName("min_selection") val minSelection: Int = 0,
    @SerialName("max_selection") val maxSelection: Int = 1, @SerialName("display_order") val displayOrder: Int = 0,
    val modifiers: List<ModifierReq> = emptyList(),
)
@Serializable data class ItemReq(
    @SerialName("category_id") val categoryId: String, val name: String, val description: String? = null, val price: Double,
    val status: String = "AVAILABLE", @SerialName("preparation_time_minutes") val prep: Int = 15,
    val allergens: List<String> = emptyList(), @SerialName("modifier_groups") val modifierGroups: List<ModifierGroupReq> = emptyList(),
)
@Serializable data class ItemPatch(
    val status: String? = null, val price: Double? = null, val allergens: List<String>? = null,
    @SerialName("modifier_groups") val modifierGroups: List<ModifierGroupReq>? = null,
)

@Serializable data class PromoReq(
    val code: String, val title: String, @SerialName("discount_type") val type: String, @SerialName("discount_value") val value: Double,
    @SerialName("minimum_order_amount") val minOrder: Double = 0.0, @SerialName("maximum_discount_amount") val maxDiscount: Double? = null,
    @SerialName("usage_limit") val usageLimit: Int? = null, @SerialName("user_usage_limit") val userUsageLimit: Int? = null,
    @SerialName("start_date") val start: String, @SerialName("end_date") val end: String,
    val status: String = "ACTIVE", @SerialName("applicable_item_ids") val itemIds: List<String> = emptyList(),
    @SerialName("applicable_category_ids") val categoryIds: List<String> = emptyList(),
)
@Serializable data class PromoPatch(val status: String)
@Serializable data class CategoryDto(val id: String, val name: String)
@Serializable data class ModifierDto(val id: String, val name: String, val price: String)
@Serializable data class ModifierGroupDto(
    val id: String, val name: String, @SerialName("min_selection") val minSelection: Int = 0,
    @SerialName("max_selection") val maxSelection: Int = 1, @SerialName("display_order") val displayOrder: Int = 0,
    val modifiers: List<ModifierDto> = emptyList(),
)
@Serializable data class MenuItemDto(
    val id: String, @SerialName("category_id") val categoryId: String, val name: String, val description: String? = null,
    val price: String, @SerialName("discounted_price") val discounted: String? = null, val status: String = "AVAILABLE",
    val allergens: List<String> = emptyList(), @SerialName("modifier_groups") val modifierGroups: List<ModifierGroupDto> = emptyList(),
)
@Serializable data class PromoDto(
    val id: String = "", @SerialName("start_date") val start: String = "", @SerialName("end_date") val end: String = "",
    @SerialName("usage_limit") val usageLimit: Int? = null, @SerialName("user_usage_limit") val userUsageLimit: Int? = null,
    val code: String, val title: String = "", @SerialName("discount_type") val type: String, @SerialName("discount_value") val value: String,
    @SerialName("minimum_order_amount") val minOrder: String = "0", @SerialName("maximum_discount_amount") val maxDiscount: String? = null,
    val status: String = "ACTIVE",
)

@Serializable data class AddressReq(
    val street: String, val ward: String, val district: String, val city: String,
    @SerialName("contact_name") val contactName: String? = null, @SerialName("contact_phone") val contactPhone: String? = null,
    val latitude: String? = null, val longitude: String? = null,
)
@Serializable data class AddressRes(
    val street: String = "", val ward: String = "", val district: String = "", val city: String = "",
    @SerialName("contact_name") val contactName: String? = null, @SerialName("contact_phone") val contactPhone: String? = null,
    val latitude: String? = null, val longitude: String? = null,
)
@Serializable data class DeliveryQuoteReq(
    val pickup: AddressReq, val dropoff: AddressReq, val provider: String = "AHAMOVE",
)
@Serializable data class DeliveryQuoteRes(
    val provider: String, val fee: String, @SerialName("distance_km") val distanceKm: String,
    @SerialName("estimated_duration_minutes") val estimatedDurationMinutes: Int,
)
@Serializable data class DeliveryDispatchReq(val provider: String)
@Serializable data class DeliveryDto(
    val status: String, val provider: String? = null, @SerialName("driver_name") val driverName: String? = null,
    @SerialName("driver_phone") val driverPhone: String? = null, @SerialName("driver_vehicle") val driverVehicle: String? = null,
    @SerialName("driver_license_plate") val driverLicensePlate: String? = null,
    @SerialName("distance_km") val distanceKm: String? = null,
    @SerialName("estimated_duration_minutes") val estimatedDurationMinutes: Int? = null,
    val fee: String? = null, @SerialName("tracking_url") val trackingUrl: String? = null,
    @SerialName("pickup_address") val pickupAddress: AddressRes? = null,
    @SerialName("dropoff_address") val dropoffAddress: AddressRes? = null,
)

@Serializable data class OrderItemReq(
    @SerialName("menu_item_id") val menuItemId: String, val quantity: Int,
    @SerialName("special_instructions") val note: String? = null, @SerialName("modifier_ids") val modifierIds: List<String> = emptyList(),
)
@Serializable data class OrderReq(
    @SerialName("restaurant_id") val restaurantId: String, val items: List<OrderItemReq>, @SerialName("delivery_address") val address: AddressReq,
    @SerialName("promotion_code") val promo: String? = null, val notes: String? = null,
    @SerialName("delivery_provider") val deliveryProvider: String = "AHAMOVE",
)
@Serializable data class OrderItemDto(
    @SerialName("menu_item_id") val menuItemId: String, @SerialName("menu_item_name") val name: String, val quantity: Int,
    val subtotal: String = "0", @SerialName("special_instructions") val note: String? = null,
    @SerialName("modifier_ids") val modifierIds: List<String> = emptyList(),
    val modifiers: List<ModifierDto> = emptyList(), val allergens: List<String> = emptyList(),
)
@Serializable data class OrderDto(
    val id: String, @SerialName("restaurant_name") val restaurantName: String = "", val status: String,
    @SerialName("payment_status") val paymentStatus: String = "PENDING", val items: List<OrderItemDto> = emptyList(),
    val subtotal: String = "0", @SerialName("discount_amount") val discount: String = "0",
    @SerialName("delivery_fee") val deliveryFee: String = "0", @SerialName("total_amount") val total: String = "0",
    @SerialName("delivery_address") val address: AddressRes? = null, val notes: String? = null,
    @SerialName("delivery_provider") val deliveryProvider: String = "AHAMOVE", @SerialName("created_at") val createdAt: String = "",
)
@Serializable data class StatusReq(val status: String, val reason: String? = null)
@Serializable data class PayReq(val method: String)
@Serializable data class PaymentDto(val id: String, val status: String = "")
@Serializable data class ReviewReq(val rating: Int, val comment: String? = null)
@Serializable data class ReviewDto(val id: String)
@Serializable data class NotificationEventDto(
    val id: String, @SerialName("user_id") val userId: String, @SerialName("order_id") val orderId: String,
    val type: String, val status: String, val message: String, @SerialName("created_at") val createdAt: String = "",
)