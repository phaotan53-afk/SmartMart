
package com.smartmart.smartmart_backend.Dto

import java.math.BigDecimal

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

data class CartResponse(
    val items: List<CartItemResponse>,
    val totalItems: Int,
    val subtotal: BigDecimal
)
