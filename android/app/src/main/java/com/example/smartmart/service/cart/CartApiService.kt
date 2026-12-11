
package com.example.smartmart.service.cart

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.CartItemRequest
import com.example.smartmart.model.CartResponse
import com.example.smartmart.model.UpdateCartItemRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface CartApiService {

    @GET("api/cart")
    suspend fun getCart(): Response<ApiResponse<CartResponse>>

    @POST("api/cart/items")
    suspend fun addItem(
        @Body request: CartItemRequest
    ): Response<ApiResponse<CartResponse>>

    @PUT("api/cart/items/{productId}")
    suspend fun updateItem(
        @Path("productId") productId: Long,
        @Body request: UpdateCartItemRequest
    ): Response<ApiResponse<CartResponse>>

    @DELETE("api/cart/items/{productId}")
    suspend fun removeItem(
        @Path("productId") productId: Long
    ): Response<ApiResponse<CartResponse>>
}
