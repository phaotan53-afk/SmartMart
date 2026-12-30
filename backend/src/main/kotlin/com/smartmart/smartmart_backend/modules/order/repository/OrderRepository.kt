package com.smartmart.smartmart_backend.modules.order.repository

import com.smartmart.smartmart_backend.modules.order.entity.Order
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu đơn hàng.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
@Repository
interface OrderRepository : JpaRepository<Order, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderId = :orderId")
    fun findByOrderIdForUpdate(@Param("orderId") orderId: Long): Order?

    fun findAllByOrderByCreatedAtDesc(pageable: Pageable): Page<Order>

    fun findByOrderStatusOrderByCreatedAtDesc(orderStatus: String, pageable: Pageable): Page<Order>

    fun findByCustomerId(customerId: Long, pageable: Pageable): Page<Order>

    fun findByCustomerIdAndOrderStatus(customerId: Long, orderStatus: String, pageable: Pageable): Page<Order>

    fun findByOrderIdAndCustomerId(orderId: Long, customerId: Long): Order?

    fun existsByAddressAddressId(addressId: Long): Boolean
}
