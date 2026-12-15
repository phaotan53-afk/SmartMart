
package com.example.smartmart.model

import java.math.BigDecimal

// API contract đề xuất, cần thống nhất với Backend.

data class VoucherRequest(
    val code: String
)

data class VoucherValidationResponse(
    val valid: Boolean = false,
    val message: String? = null
)

data class VoucherQuoteResponse(
    val code: String? = null,
    val subtotal: BigDecimal? = null,
    val discount: BigDecimal? = null,
    val total: BigDecimal? = null
)

data class CreateOrderRequest(
    val recipientName: String,
    val phone: String,
    val address: String,
    val note: String,
    val voucherCode: String? = null
)

data class CreateOrderResponse(
    val orderId: Long? = null,
    val status: String? = null,
    val total: BigDecimal? = null
)
