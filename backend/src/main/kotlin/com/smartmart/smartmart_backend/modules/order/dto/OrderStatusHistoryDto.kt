package com.smartmart.smartmart_backend.modules.order.dto

import java.time.LocalDateTime

/**
 * Một lần chuyển trạng thái trong lịch sử xử lý đơn (SWA-29).
 *
 * @author Y Kyly Mlô
 */
data class OrderStatusHistoryDto(
    val oldStatus: String?,
    val newStatus: String,
    val note: String?,
    val changedAt: LocalDateTime
)
