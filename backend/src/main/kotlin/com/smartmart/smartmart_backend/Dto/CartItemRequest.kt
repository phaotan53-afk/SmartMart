
package com.smartmart.smartmart_backend.Dto

data class CartItemRequest(
    val productId: Long,
    val quantity: Int
)

data class UpdateCartItemRequest(
    val quantity: Int
)
