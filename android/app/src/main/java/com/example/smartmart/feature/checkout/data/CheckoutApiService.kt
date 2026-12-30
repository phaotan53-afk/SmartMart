package com.example.smartmart.feature.checkout.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.checkout.domain.CreateOrderRequest
import com.example.smartmart.feature.checkout.domain.CreateOrderResponse
import com.example.smartmart.feature.checkout.domain.VoucherQuoteResponse
import com.example.smartmart.feature.checkout.domain.VoucherRequest
import com.example.smartmart.feature.checkout.domain.VoucherValidationResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Khai báo yêu cầu tạo đơn và áp dụng voucher (SWA-24, SWA-71, SWA-72).
 *
 * @author Phạm Hồng Phong
 */
interface CheckoutApiService {
    // SWA-72: Kiểm tra mã giảm giá
    @POST("api/vouchers/validate")
    suspend fun validateVoucher(@Body request: VoucherRequest): Response<ApiResponse<VoucherValidationResponse>>

    // SWA-71: Áp dụng mã giảm giá
    @POST("api/vouchers/apply")
    suspend fun applyVoucher(@Body request: VoucherRequest): Response<ApiResponse<VoucherQuoteResponse>>

    // SWA-24: Tạo đơn hàng
    @POST("api/orders")
    suspend fun createOrder(@Body request: CreateOrderRequest): Response<ApiResponse<CreateOrderResponse>>
}
