package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Order
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface OrderRepository : JpaRepository<Order, Long> {
    fun findByCustomer_Id(customerId: Long, pageable: Pageable): Page<Order>
    fun findByCustomer_IdAndOrderStatus(customerId: Long, orderStatus: String, pageable: Pageable): Page<Order>
    fun findByOrderIdAndCustomer_Id(orderId: Long, customerId: Long): Order?
}
