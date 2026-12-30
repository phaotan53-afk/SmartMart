package com.smartmart.smartmart_backend.modules.cart.repository

import com.smartmart.smartmart_backend.modules.cart.entity.Cart
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu giỏ hàng của khách.
 *
 * @author Nguyễn Tấn Phao
 */
@Repository
interface CartRepository : JpaRepository<Cart, Long> {

    fun findByUserId(userId: Long): Cart?

    fun existsByUserId(userId: Long): Boolean
}
