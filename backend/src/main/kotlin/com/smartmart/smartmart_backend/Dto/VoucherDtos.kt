package com.smartmart.smartmart_backend.Dto

import java.math.BigDecimal

data class VoucherRequest(val code: String)

data class VoucherValidationResponse(
    val valid: Boolean,
    val message: String
)

data class VoucherQuoteResponse(
    val code: String,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val total: BigDecimal
)

data class AdminOrderSummaryResponse(
    val orderId: Long,
    val orderCode: String,
    val customerId: Long,
    val customerName: String,
    val customerEmail: String,
    val orderStatus: String,
    val paymentStatus: String,
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal,
    val shippingFee: BigDecimal,
    val totalAmount: BigDecimal,
    val createdAt: java.time.LocalDateTime
)

data class AdminOrderDetailResponse(
    val orderId: Long,
    val orderCode: String,
    val customerId: Long,
    val customerName: String,
    val customerEmail: String,
    val customerPhone: String,
    val items: List<OrderItemResponse>,
    val shippingAddress: String,
    val recipientName: String,
    val recipientPhone: String,
    val voucherId: Long?,
    val discountAmount: BigDecimal,
    val subtotal: BigDecimal,
    val shippingFee: BigDecimal,
    val totalAmount: BigDecimal,
    val orderStatus: String,
    val paymentStatus: String,
    val paymentMethod: String,
    val customerNote: String?,
    val createdAt: java.time.LocalDateTime
)
