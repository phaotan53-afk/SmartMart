package com.example.smartmart.model

import java.math.BigDecimal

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

/**
 * Request đúng với Backend CreateOrderRequest.
 *
 * Các trường recipientName, phone, address được giữ lại
 * để tương thích với bộ test Checkout cũ.
 *
 * @Transient giúp Gson không serialize các trường này.
 */
data class CreateOrderRequest(
    @Transient
    val recipientName: String = "",

    @Transient
    val phone: String = "",

    @Transient
    val address: String = "",

    val note: String = "",
    val voucherCode: String? = null,
    val shippingAddressId: Long = 0L,
    val paymentMethod: String = "COD",
    val voucherId: Long? = null
)

data class CreateOrderResponse(
    val orderId: Long? = null,
    val orderCode: String? = null,
    val orderStatus: String? = null,
    val paymentStatus: String? = null,
    val paymentMethod: String? = null,
    val subtotal: BigDecimal? = null,
    val discountAmount: BigDecimal? = null,
    val shippingFee: BigDecimal? = null,
    val totalAmount: BigDecimal? = null,
    val shippingAddress: String? = null,
    val customerNote: String? = null,
    val createdAt: String? = null
)