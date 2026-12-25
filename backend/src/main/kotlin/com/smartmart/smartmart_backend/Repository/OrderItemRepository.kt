package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.OrderItem
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface OrderItemRepository : JpaRepository<OrderItem, Long>
