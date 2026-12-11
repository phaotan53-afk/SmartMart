
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.CartItem
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CartItemRepository : JpaRepository<CartItem, Long> {

    fun findByCart_CartId(cartId: Long): List<CartItem>

    fun findByCart_CartIdAndProduct_ProductId(
        cartId: Long,
        productId: Long
    ): CartItem?

    fun deleteByCart_CartIdAndProduct_ProductId(
        cartId: Long,
        productId: Long
    ): Long
}
