package com.smartmart.smartmart_backend.modules.cart.repository

import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu dòng sản phẩm trong giỏ.
 *
 * @author Nguyễn Tấn Phao
 */
@Repository
interface CartItemRepository : JpaRepository<CartItem, Long> {

    fun findByCartCartId(cartId: Long): List<CartItem>

    fun findByCartCartIdAndProductProductId(cartId: Long, productId: Long): CartItem?

    fun deleteByCartCartIdAndProductProductId(cartId: Long, productId: Long): Long
}
