package vn.bunalone

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.*

const val BASE_URL = "http://10.0.2.2:8000/v1/"

@Serializable data class PageDto<T>(val items: List<T> = emptyList())
@Serializable data class TokenDto(@SerialName("access_token") val access: String, @SerialName("refresh_token") val refresh: String)
@Serializable data class UserDto(val id: String, val email: String, @SerialName("full_name") val fullName: String, val role: String)
@Serializable data class LoginReq(val email: String, val password: String)
@Serializable data class RegisterReq(val email: String, val phone: String, val password: String, @SerialName("full_name") val fullName: String, val role: String = "CUSTOMER")
@Serializable data class RestaurantDto(
    val id: String, val name: String, val status: String = "",
    @SerialName("minimum_order_amount") val minOrder: String = "0", @SerialName("delivery_fee") val deliveryFee: String = "0",
    @SerialName("opening_time") val opening: String = "", @SerialName("closing_time") val closing: String = "",
    val street: String = "", val ward: String = "", val district: String = "", val city: String = "",
)
@Serializable data class RestPatch(
    @SerialName("delivery_fee") val deliveryFee: Double? = null, @SerialName("minimum_order_amount") val minOrder: Double? = null,
    @SerialName("opening_time") val opening: String? = null, @SerialName("closing_time") val closing: String? = null, val status: String? = null,
)
@Serializable data class CatReq(val name: String, @SerialName("display_order") val displayOrder: Int = 0)
@Serializable data class ItemReq(@SerialName("category_id") val categoryId: String, val name: String, val description: String? = null, val price: Double,
    val status: String = "AVAILABLE", @SerialName("preparation_time_minutes") val prep: Int = 15)
@Serializable data class ItemPatch(val status: String? = null, val price: Double? = null)
@Serializable data class PromoReq(
    val code: String, val title: String, @SerialName("discount_type") val type: String, @SerialName("discount_value") val value: Double,
    @SerialName("minimum_order_amount") val minOrder: Double = 0.0, @SerialName("maximum_discount_amount") val maxDiscount: Double? = null,
    @SerialName("usage_limit") val usageLimit: Int? = null, @SerialName("start_date") val start: String, @SerialName("end_date") val end: String,
    val status: String = "ACTIVE", @SerialName("applicable_item_ids") val itemIds: List<String> = emptyList(),
    @SerialName("applicable_category_ids") val categoryIds: List<String> = emptyList(),
)
@Serializable data class PromoPatch(val status: String)
@Serializable data class RestaurantReq(val name: String, val street: String, val ward: String, val district: String, val city: String, val phone: String,
    @SerialName("opening_time") val opening: String, @SerialName("closing_time") val closing: String,
    @SerialName("delivery_radius_km") val radiusKm: Double = 10.0, @SerialName("minimum_order_amount") val minOrder: Double = 0.0,
    @SerialName("delivery_fee") val deliveryFee: Double = 0.0, val status: String = "ACTIVE")
@Serializable data class CategoryDto(val id: String, val name: String)
@Serializable data class MenuItemDto(val id: String, @SerialName("category_id") val categoryId: String, val name: String, val description: String? = null, val price: String, @SerialName("discounted_price") val discounted: String? = null, val status: String = "AVAILABLE")
@Serializable data class MenuPatch(val status: String)
@Serializable data class PromoDto(val id: String = "", @SerialName("start_date") val start: String = "", @SerialName("end_date") val end: String = "", @SerialName("usage_limit") val usageLimit: Int? = null, val code: String, val title: String = "", @SerialName("discount_type") val type: String, @SerialName("discount_value") val value: String, @SerialName("minimum_order_amount") val minOrder: String = "0", @SerialName("maximum_discount_amount") val maxDiscount: String? = null, val status: String = "ACTIVE")
@Serializable data class AddressReq(val street: String, val ward: String, val district: String, val city: String, @SerialName("contact_name") val contactName: String? = null, @SerialName("contact_phone") val contactPhone: String? = null)
@Serializable data class AddressRes(val street: String = "", val ward: String = "", val district: String = "", val city: String = "", @SerialName("contact_name") val contactName: String? = null, @SerialName("contact_phone") val contactPhone: String? = null)
@Serializable data class OrderItemReq(@SerialName("menu_item_id") val menuItemId: String, val quantity: Int, @SerialName("special_instructions") val note: String? = null)
@Serializable data class OrderReq(@SerialName("restaurant_id") val restaurantId: String, val items: List<OrderItemReq>, @SerialName("delivery_address") val address: AddressReq, @SerialName("promotion_code") val promo: String? = null, val notes: String? = null)
@Serializable data class OrderItemDto(@SerialName("menu_item_id") val menuItemId: String, @SerialName("menu_item_name") val name: String, val quantity: Int, val subtotal: String = "0", @SerialName("special_instructions") val note: String? = null)
@Serializable data class OrderDto(
    val id: String,
    @SerialName("restaurant_name") val restaurantName: String = "",
    val status: String,
    @SerialName("payment_status") val paymentStatus: String = "PENDING",
    val items: List<OrderItemDto> = emptyList(),
    val subtotal: String = "0",
    @SerialName("discount_amount") val discount: String = "0",
    @SerialName("delivery_fee") val deliveryFee: String = "0",
    @SerialName("total_amount") val total: String = "0",
    @SerialName("delivery_address") val address: AddressRes? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String = "",
)
@Serializable data class StatusReq(val status: String, val reason: String? = null)
@Serializable data class PayReq(val method: String)
@Serializable data class PaymentDto(val id: String, val status: String = "")
@Serializable data class DeliveryDto(val status: String, @SerialName("driver_name") val driverName: String? = null, @SerialName("driver_phone") val driverPhone: String? = null, @SerialName("tracking_url") val trackingUrl: String? = null)
@Serializable data class ReviewReq(val rating: Int, val comment: String? = null)
@Serializable data class ReviewDto(val id: String)

interface Api {
    @POST("auth/login") suspend fun login(@Body b: LoginReq): TokenDto
    @POST("auth/register") suspend fun register(@Body b: RegisterReq): UserDto
    @GET("auth/me") suspend fun me(): UserDto

    @GET("restaurant/") suspend fun restaurants(@Query("size") size: Int = 100): PageDto<RestaurantDto>
    @POST("restaurant/") suspend fun createRestaurant(@Body b: RestaurantReq): RestaurantDto
    @GET("restaurant/owner/mine") suspend fun myRestaurants(): List<RestaurantDto>

    @GET("menu/{id}/categories") suspend fun categories(@Path("id") id: String, @Query("size") size: Int = 100): PageDto<CategoryDto>
    @GET("menu/{id}/items") suspend fun items(@Path("id") id: String, @Query("size") size: Int = 100): PageDto<MenuItemDto>
    @GET("menu/{id}/promotions") suspend fun promotions(@Path("id") id: String, @Query("size") size: Int = 100): PageDto<PromoDto>
    @PATCH("menu/items/{id}") suspend fun patchItem(@Path("id") id: String, @Body b: ItemPatch): MenuItemDto
    @POST("menu/{id}/categories") suspend fun addCategory(@Path("id") id: String, @Body b: CatReq): CategoryDto
    @DELETE("menu/categories/{id}") suspend fun delCategory(@Path("id") id: String)
    @POST("menu/{id}/items") suspend fun addItem(@Path("id") id: String, @Body b: ItemReq): MenuItemDto
    @DELETE("menu/items/{id}") suspend fun delItem(@Path("id") id: String)
    @POST("menu/{id}/promotions") suspend fun addPromo(@Path("id") id: String, @Body b: PromoReq): PromoDto
    @PATCH("menu/promotions/{id}") suspend fun patchPromo(@Path("id") id: String, @Body b: PromoPatch): PromoDto
    @DELETE("menu/promotions/{id}") suspend fun delPromo(@Path("id") id: String)
    @PATCH("restaurant/{id}") suspend fun patchRestaurant(@Path("id") id: String, @Body b: RestPatch): RestaurantDto
    @GET("payment/{id}/payments") suspend fun payment(@Path("id") id: String): PaymentDto
    @POST("payment/payments/{id}/confirm") suspend fun confirmPayment(@Path("id") id: String): PaymentDto
    @POST("payment/payments/{id}/refund") suspend fun refundPayment(@Path("id") id: String): PaymentDto

    @POST("order/") suspend fun createOrder(@Body b: OrderReq): OrderDto
    @GET("order/") suspend fun orders(@Query("size") size: Int = 50): PageDto<OrderDto>
    @GET("order/{id}") suspend fun order(@Path("id") id: String): OrderDto
    @PATCH("order/{id}/status") suspend fun setStatus(@Path("id") id: String, @Body b: StatusReq): OrderDto

    @POST("payment/{id}/payments") suspend fun pay(@Path("id") id: String, @Body b: PayReq): PaymentDto
    @GET("delivery/{id}/delivery") suspend fun delivery(@Path("id") id: String): DeliveryDto
    @POST("review/{id}/reviews") suspend fun review(@Path("id") id: String, @Body b: ReviewReq): ReviewDto
}

object Net {
    @Volatile var token: String? = null
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true; encodeDefaults = true }
    val api: Api by lazy {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val req = token?.let { chain.request().newBuilder().header("Authorization", "Bearer $it").build() } ?: chain.request()
            chain.proceed(req)
        }.build()
        Retrofit.Builder().baseUrl(BASE_URL).client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(Api::class.java)
    }

    fun err(e: Throwable): String {
        if (e is HttpException) {
            val body = e.response()?.errorBody()?.string().orEmpty()
            Regex("\"detail\":\"([^\"]+)\"").find(body)?.let { return it.groupValues[1] }
            Regex("\"msg\":\"([^\"]+)\"").find(body)?.let { return it.groupValues[1] }
            return "Lỗi ${e.code()}"
        }
        return "Không kết nối được máy chủ"
    }
}