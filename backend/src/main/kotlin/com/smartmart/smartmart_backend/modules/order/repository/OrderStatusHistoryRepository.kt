package com.smartmart.smartmart_backend.modules.order.repository

import com.smartmart.smartmart_backend.modules.order.entity.OrderStatusHistory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu lịch sử chuyển trạng thái đơn.
 *
 * @author Y Kyly Mlô
 */
@Repository
interface OrderStatusHistoryRepository : JpaRepository<OrderStatusHistory, Long> {
    fun findByOrderOrderIdOrderByChangedAtAsc(orderId: Long): List<OrderStatusHistory>
}
