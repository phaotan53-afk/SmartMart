package com.smartmart.smartmart_backend.Dto

data class OrderStatusResponse(
    val orderId: Long,
    val orderCode: String,
    val orderStatus: String,
    val paymentStatus: String,
    val history: List<OrderStatusHistoryDto>
)
