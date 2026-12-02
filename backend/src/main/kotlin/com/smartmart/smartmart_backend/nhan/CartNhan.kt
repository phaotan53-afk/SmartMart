
package com.smartmart.smartmart_backend.nhan

import jakarta.persistence.*

@Entity
@Table(name = "Carts")
data class CartNhan(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CartID")
    var maGioHang: Long? = null,

    @Column(name = "CustomerID", nullable = false, unique = true)
    var maKhachHang: Long = 0
)
