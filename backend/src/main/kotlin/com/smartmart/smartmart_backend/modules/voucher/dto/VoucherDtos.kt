package com.smartmart.smartmart_backend.modules.voucher.dto

import java.math.BigDecimal

/**
 * Mã giảm giá khách hàng nhập khi thanh toán.
 *
 * @author Nguyễn Thanh Nhân
 */
data class VoucherRequest(val code: String)

/**
 * Kết quả kiểm tra điều kiện sử dụng voucher (SWA-187).
 *
 * @author Nguyễn Thanh Nhân
 */
data class VoucherValidationResponse(val valid: Boolean, val message: String)

/**
 * Giá trị giỏ hàng trước và sau khi áp dụng voucher (SWA-184).
 *
 * @author Nguyễn Thanh Nhân
 */
data class VoucherQuoteResponse(
    val code: String,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val total: BigDecimal
)
