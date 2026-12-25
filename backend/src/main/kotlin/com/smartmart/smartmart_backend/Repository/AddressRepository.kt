
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Address
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface AddressRepository : JpaRepository<Address, Long> {

    fun findByAddressIdAndUser_Id(addressId: Long, userId: Long): Address?

    fun findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(userId: Long): List<Address>

    fun existsByUser_Id(userId: Long): Boolean
}
