package com.smartmart.smartmart_backend.modules.address.repository

import com.smartmart.smartmart_backend.modules.address.entity.Address
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu địa chỉ nhận hàng.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 */
@Repository
interface AddressRepository : JpaRepository<Address, Long> {

    fun findByAddressIdAndUserId(addressId: Long, userId: Long): Address?

    fun findAllByUserIdOrderByIsDefaultDescCreatedAtDesc(userId: Long): List<Address>

    fun existsByUserId(userId: Long): Boolean
}
