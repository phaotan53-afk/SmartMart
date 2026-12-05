
package com.smartmart.smartmart_backend.nhan

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "Carts")
data class CartNhan(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CartID")
    var maGioHang: Long? = null,

    @Column(name = "UserID", nullable = false, unique = true)
    var maKhachHang: Long = 0,

    @Column(name = "CreatedAt", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "UpdatedAt", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
) {

    @PrePersist
    fun truocKhiThem() {
        val now = LocalDateTime.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun truocKhiCapNhat() {
        updatedAt = LocalDateTime.now()
    }
}
