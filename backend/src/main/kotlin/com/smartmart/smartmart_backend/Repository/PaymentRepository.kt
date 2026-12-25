package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Payment
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface PaymentRepository : JpaRepository<Payment, Long> {
    fun findByOrder_OrderId(orderId: Long): Payment?
}
