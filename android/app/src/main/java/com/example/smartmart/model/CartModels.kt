
package com.example.smartmart.model

import java.math.BigDecimal

data class CartItemRequest(
    val productId: Long,
    val quantity: Int
)

data class UpdateCartItemRequest(
    val quantity: Int
)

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
