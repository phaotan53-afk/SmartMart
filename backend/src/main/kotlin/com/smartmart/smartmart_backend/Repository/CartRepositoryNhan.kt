
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.CartNhan

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CartRepositoryNhan : JpaRepository<CartNhan, Long> {

    fun findByMaKhachHang(maKhachHang: Long): CartNhan?
}
