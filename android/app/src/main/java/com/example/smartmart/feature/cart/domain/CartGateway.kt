package com.example.smartmart.feature.cart.domain

/**
 * Đọc giỏ hàng và thay đổi số lượng từng sản phẩm (SWA-18, SWA-19, SWA-20, SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
interface CartGateway {
    suspend fun getCart(): Result<CartResponse>

    suspend fun addItem(productId: Long, quantity: Int = 1): Result<CartResponse>

    suspend fun updateItem(productId: Long, quantity: Int): Result<CartResponse>

    suspend fun removeItem(productId: Long): Result<CartResponse>
}
