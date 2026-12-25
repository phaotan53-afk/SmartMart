package com.smartmart.smartmart_backend.Dto

import java.math.BigDecimal

data class OrderItemResponse(
    val productId: Long,
    val productName: String,
    val unitPrice: BigDecimal,
    val quantity: Int,
    val lineTotal: BigDecimal
)
