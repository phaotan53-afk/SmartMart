package com.smartmart.smartmart_backend.modules.order.dto

import java.math.BigDecimal

/**
 * Thông tin tóm tắt trên danh sách đơn quản trị (SWA-199).
 *
 * @author Nguyễn Thanh Nhân
 */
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

/**
 * Thông tin người nhận, mặt hàng và thanh toán của đơn quản trị (SWA-202).
 *
 * @author Nguyễn Thanh Nhân
 */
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
