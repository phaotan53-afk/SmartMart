package com.smartmart.smartmart_backend.modules.order.repository

import com.smartmart.smartmart_backend.modules.order.entity.Payment
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu thông tin thanh toán.
 *
 * @author Y Kyly Mlô
 */
@Repository
interface PaymentRepository : JpaRepository<Payment, Long> {
    fun findByOrderOrderId(orderId: Long): Payment?
}
