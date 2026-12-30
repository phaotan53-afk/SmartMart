package com.example.smartmart.feature.checkout.domain

/**
 * Kiểm tra voucher, tính số tiền giảm và gửi yêu cầu đặt hàng (SWA-24, SWA-71, SWA-72).
 *
 * @author Phạm Hồng Phong
 */
interface CheckoutGateway {
    suspend fun validateVoucher(code: String): Result<VoucherValidationResponse>

    suspend fun applyVoucher(code: String): Result<VoucherQuoteResponse>

    suspend fun createOrder(request: CreateOrderRequest): Result<CreateOrderResponse>
}
