package com.smartmart.smartmart_backend.modules.order.dto

/**
 * Trạng thái hiện tại và các mốc xử lý đơn hàng (SWA-29).
 *
 * @author Y Kyly Mlô
 */
data class OrderStatusResponse(
    val orderId: Long,
    val orderCode: String,
    val orderStatus: String,
    val paymentStatus: String,
    val history: List<OrderStatusHistoryDto>
)
