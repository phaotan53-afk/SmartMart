package com.smartmart.smartmart_backend.Dto

import java.math.BigDecimal
import java.time.LocalDateTime

data class OrderResponse(
    val orderId: Long,
    val orderCode: String,
    val orderStatus: String,
    val paymentStatus: String,
    val paymentMethod: String,
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal,
    val shippingFee: BigDecimal,
    val totalAmount: BigDecimal,
    val shippingAddress: String,
    val customerNote: String?,
    val createdAt: LocalDateTime,
    val items: List<OrderItemResponse>
)
