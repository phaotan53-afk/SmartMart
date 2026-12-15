package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Order
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface OrderRepository : JpaRepository<Order, Long> {
    fun findByCustomer_Id(customerId: Long): List<Order>
    fun findByOrderIdAndCustomer_Id(orderId: Long, customerId: Long): Order?
}
