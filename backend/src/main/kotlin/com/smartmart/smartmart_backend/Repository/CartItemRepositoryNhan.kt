
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.CartItemNhan

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CartItemRepositoryNhan : JpaRepository<CartItemNhan, Long> {

    fun findByMaGioHang(maGioHang: Long): List<CartItemNhan>

    fun findByMaGioHangAndMaSanPham(
        maGioHang: Long,
        maSanPham: Long
    ): CartItemNhan?

    fun deleteByMaGioHangAndMaSanPham(
        maGioHang: Long,
        maSanPham: Long
    )
}
