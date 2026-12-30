package com.smartmart.smartmart_backend.modules.cart.dto

import java.math.BigDecimal

/**
 * Sản phẩm, số lượng và thành tiền của một dòng giỏ hàng.
 *
 * @author Nguyễn Tấn Phao
 */
data class CartItemResponse(
    val productId: Long,
    val productName: String,
    val price: BigDecimal,
    val unit: String?,
    val imageUrl: String?,
    val quantity: Int,
    val quantityOnHand: Int,
    val lineTotal: BigDecimal,
    val stockStatus: String
)

/**
 * Các dòng hàng và tổng giá trị của giỏ hàng (SWA-19).
 *
 * @author Nguyễn Tấn Phao
 */
data class CartResponse(val items: List<CartItemResponse>, val totalItems: Int, val subtotal: BigDecimal)
