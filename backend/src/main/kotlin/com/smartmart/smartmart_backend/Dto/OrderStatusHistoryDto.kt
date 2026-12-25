package com.smartmart.smartmart_backend.Dto

import java.time.LocalDateTime

data class OrderStatusHistoryDto(
    val oldStatus: String?,
    val newStatus: String,
    val note: String?,
    val changedAt: LocalDateTime
)
