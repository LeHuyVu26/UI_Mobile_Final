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
import java.time.Duration.ZERO

const val BASE_URL = "http://10.0.2.2:8000/v1/"  // emulator -> máy host; điện thoại thật: dùng IP LAN của máy tính

interface Api {
    @POST("auth/login") suspend fun login(@Body b: LoginReq): TokenDto
    @POST("auth/register") suspend fun register(@Body b: RegisterReq): UserDto
    @GET("auth/me") suspend fun me(): UserDto

    @GET("restaurant/") suspend fun restaurants(@Query("size") size: Int = 100): PageDto<RestaurantDto>
    @POST("restaurant/") suspend fun createRestaurant(@Body b: RestaurantReq): RestaurantDto
    @GET("restaurant/{id}") suspend fun restaurant(@Path("id") id: String): RestaurantDto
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
    @PATCH("restaurant/{id}/busy") suspend fun setBusy(@Path("id") id: String, @Body b: BusyReq): RestaurantDto
    @GET("payment/{id}/payments") suspend fun payment(@Path("id") id: String): PaymentDto
    @POST("payment/payments/{id}/confirm") suspend fun confirmPayment(@Path("id") id: String): PaymentDto
    @POST("payment/payments/{id}/refund") suspend fun refundPayment(@Path("id") id: String): PaymentDto

    @POST("order/") suspend fun createOrder(@Body b: OrderReq): OrderDto
    @GET("order/") suspend fun orders(@Query("size") size: Int = 50): PageDto<OrderDto>
    @GET("order/{id}") suspend fun order(@Path("id") id: String): OrderDto
    @PATCH("order/{id}/status") suspend fun setStatus(@Path("id") id: String, @Body b: StatusReq): OrderDto

    @POST("order/{id}/reorder") suspend fun reorder(@Path("id") id: String): OrderDto

    @POST("payment/{id}/payments") suspend fun pay(@Path("id") id: String, @Body b: PayReq): PaymentDto
    @POST("delivery/quote") suspend fun deliveryQuote(@Body b: DeliveryQuoteReq): DeliveryQuoteRes
    @GET("delivery/{id}/delivery") suspend fun delivery(@Path("id") id: String): DeliveryDto
    @POST("delivery/{id}/delivery/dispatch") suspend fun dispatchDelivery(@Path("id") id: String, @Body b: DeliveryDispatchReq): DeliveryDto
    @POST("review/{id}/reviews") suspend fun review(@Path("id") id: String, @Body b: ReviewReq): ReviewDto
}

object Net {
    @Volatile var token: String? = null
    @Volatile var baseUrl: String = BASE_URL
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true; encodeDefaults = true }
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder().readTimeout(ZERO).addInterceptor { chain ->
            val req = token?.let { chain.request().newBuilder().header("Authorization", "Bearer $it").build() } ?: chain.request()
            chain.proceed(req)
        }.build()
    }
    val api: Api by lazy {
        Retrofit.Builder().baseUrl(baseUrl).client(client)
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
        if (e is kotlinx.serialization.SerializationException) return "Dữ liệu từ máy chủ không khớp với app: ${e.message?.take(120)}"
        if (e is java.io.IOException) return "Không kết nối được máy chủ"
        return "Lỗi: ${e.message ?: e::class.simpleName}"
    }
}