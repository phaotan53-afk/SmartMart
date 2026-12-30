package com.smartmart.smartmart_backend.modules.order.dto

import java.math.BigDecimal

/**
 * Chi tiết một mặt hàng trong đơn đã đặt (SWA-32).
 *
 * @author Y Kyly Mlô
 */
data class OrderItemResponse(
    val productId: Long,
    val productName: String,
    val unitPrice: BigDecimal,
    val quantity: Int,
    val lineTotal: BigDecimal
)
