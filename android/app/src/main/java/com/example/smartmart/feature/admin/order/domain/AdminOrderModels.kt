package com.example.smartmart.feature.admin.order.domain

import com.example.smartmart.feature.order.domain.OrderItemDto
import java.math.BigDecimal

/**
 * Thông tin đơn hàng và người nhận dành cho quản trị viên (SWA-54, SWA-55).
 *
 * @author Lê Tuấn Thành
 */
data class AdminOrderSummaryDto(
    val orderId: Long = 0L,
    val orderCode: String = "",
    val customerId: Long = 0L,
    val customerName: String = "",
    val customerEmail: String = "",
    val orderStatus: String = "PENDING",
    val paymentStatus: String = "UNPAID",
    val subtotal: BigDecimal = BigDecimal.ZERO,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val shippingFee: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = BigDecimal.ZERO,
    val createdAt: String = ""
)

/**
 * Chi tiết đầy đủ của đơn hàng phục vụ Quản trị viên kiểm tra và xử lý (SWA-55, SWA-56, SWA-57).
 * Khớp 100% với AdminOrderDetailResponse của Nhân (GET/POST /api/admin/orders/{orderId}...).
 */
data class AdminOrderDetailDto(
    val orderId: Long = 0L,
    val orderCode: String = "",
    val customerId: Long = 0L,
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String? = null,
    val items: List<OrderItemDto> = emptyList(),
    val shippingAddress: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val voucherId: Long? = null,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val subtotal: BigDecimal = BigDecimal.ZERO,
    val shippingFee: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = BigDecimal.ZERO,
    val orderStatus: String = "PENDING",
    val paymentStatus: String = "UNPAID",
    val paymentMethod: String = "COD",
    val customerNote: String? = null,
    val createdAt: String = ""
)
