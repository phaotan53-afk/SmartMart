
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Order
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface OrderRepository : JpaRepository<Order, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderId = :orderId")
    fun findByOrderIdForUpdate(@Param("orderId") orderId: Long): Order?

    fun findAllByOrderByCreatedAtDesc(pageable: Pageable): Page<Order>

    fun findByOrderStatusOrderByCreatedAtDesc(
        orderStatus: String,
        pageable: Pageable
    ): Page<Order>

    fun findByCustomer_Id(
        customerId: Long,
        pageable: Pageable
    ): Page<Order>

    fun findByCustomer_IdAndOrderStatus(
        customerId: Long,
        orderStatus: String,
        pageable: Pageable
    ): Page<Order>

    fun findByOrderIdAndCustomer_Id(orderId: Long, customerId: Long): Order?

    fun existsByAddress_AddressId(addressId: Long): Boolean
}
