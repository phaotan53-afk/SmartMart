package com.smartmart.smartmart_backend.modules.cart.dto

/**
 * Yêu cầu thêm sản phẩm vào giỏ (SWA-18).
 *
 * @author Nguyễn Tấn Phao
 */
data class CartItemRequest(val productId: Long, val quantity: Int)

/**
 * Số lượng mới của một dòng giỏ hàng (SWA-20).
 *
 * @author Nguyễn Tấn Phao
 */
data class UpdateCartItemRequest(val quantity: Int)
