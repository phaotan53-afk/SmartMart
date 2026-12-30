package com.example.smartmart.feature.cart.domain

import java.math.BigDecimal

/**
 * Dữ liệu giỏ hàng, số lượng và tình trạng tồn của từng mặt hàng (SWA-18, SWA-19, SWA-20, SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
data class CartItemRequest(val productId: Long, val quantity: Int)

data class UpdateCartItemRequest(val quantity: Int)

data class CartResponse(
    val items: List<CartItemResponse> = emptyList(),
    val totalItems: Int = 0,
    val subtotal: BigDecimal = BigDecimal.ZERO
)

data class CartItemResponse(
    val productId: Long,
    val productName: String,
    val price: BigDecimal,
    val unit: String? = null,
    val imageUrl: String? = null,
    val quantity: Int,
    val quantityOnHand: Int,
    val lineTotal: BigDecimal,
    val stockStatus: String
)
