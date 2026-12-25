
package com.example.smartmart.service.checkout

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.CreateOrderRequest
import com.example.smartmart.model.CreateOrderResponse
import com.example.smartmart.model.VoucherQuoteResponse
import com.example.smartmart.model.VoucherRequest
import com.example.smartmart.model.VoucherValidationResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface CheckoutApiService {

    // SWA-72: Kiểm tra mã giảm giá
    @POST("api/vouchers/validate")
    suspend fun validateVoucher(
        @Body request: VoucherRequest
    ): Response<ApiResponse<VoucherValidationResponse>>

    // SWA-71: Áp dụng mã giảm giá
    @POST("api/vouchers/apply")
    suspend fun applyVoucher(
        @Body request: VoucherRequest
    ): Response<ApiResponse<VoucherQuoteResponse>>

    // SWA-24: Tạo đơn hàng
    @POST("api/orders")
    suspend fun createOrder(
        @Body request: CreateOrderRequest
    ): Response<ApiResponse<CreateOrderResponse>>
}
