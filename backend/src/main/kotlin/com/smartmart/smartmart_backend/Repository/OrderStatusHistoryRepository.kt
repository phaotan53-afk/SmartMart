package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.OrderStatusHistory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface OrderStatusHistoryRepository : JpaRepository<OrderStatusHistory, Long> {
    fun findByOrder_OrderIdOrderByChangedAtAsc(orderId: Long): List<OrderStatusHistory>
}
