package com.smartmart.smartmart_backend.modules.order.dto

import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Thông tin đơn hàng hiển thị cho khách (SWA-24, SWA-32).
 *
 * @author Y Kyly Mlô
 */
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
