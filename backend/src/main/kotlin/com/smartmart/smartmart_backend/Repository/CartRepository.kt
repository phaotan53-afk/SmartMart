
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Cart
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CartRepository : JpaRepository<Cart, Long> {

    fun findByUser_Id(userId: Long): Cart?

    fun existsByUser_Id(userId: Long): Boolean
}
