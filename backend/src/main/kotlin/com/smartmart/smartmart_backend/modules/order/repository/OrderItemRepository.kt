package com.smartmart.smartmart_backend.modules.order.repository

import com.smartmart.smartmart_backend.modules.order.entity.OrderItem
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu dòng sản phẩm trong đơn.
 *
 * @author Y Kyly Mlô
 */
@Repository
interface OrderItemRepository : JpaRepository<OrderItem, Long>
