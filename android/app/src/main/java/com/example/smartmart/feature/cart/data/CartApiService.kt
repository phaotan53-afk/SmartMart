package com.example.smartmart.feature.cart.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.cart.domain.CartItemRequest
import com.example.smartmart.feature.cart.domain.CartResponse
import com.example.smartmart.feature.cart.domain.UpdateCartItemRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Khai báo các yêu cầu xem, thêm, sửa và xóa mặt hàng trong giỏ (SWA-18, SWA-19, SWA-20, SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
interface CartApiService {
    @GET("api/cart")
    suspend fun getCart(): Response<ApiResponse<CartResponse>>

    @POST("api/cart/items")
    suspend fun addItem(@Body request: CartItemRequest): Response<ApiResponse<CartResponse>>

    @PUT("api/cart/items/{productId}")
    suspend fun updateItem(
        @Path("productId") productId: Long,
        @Body request: UpdateCartItemRequest
    ): Response<ApiResponse<CartResponse>>

    @DELETE("api/cart/items/{productId}")
    suspend fun removeItem(@Path("productId") productId: Long): Response<ApiResponse<CartResponse>>
}
