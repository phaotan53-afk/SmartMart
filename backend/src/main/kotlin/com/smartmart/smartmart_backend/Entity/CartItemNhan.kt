package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(
    name = "CartItems",
    uniqueConstraints = [
        UniqueConstraint(
            name = "UQ_CartItems_Cart_Product",
            columnNames = ["CartID", "ProductID"]
        )
    ]
)
data class CartItemNhan(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CartItemID")
    var maChiTietGioHang: Long? = null,

    @Column(name = "CartID", nullable = false)
    var maGioHang: Long = 0,

    @Column(name = "ProductID", nullable = false)
    var maSanPham: Long = 0,

    @Column(name = "Quantity", nullable = false)
    var soLuong: Int = 1,

    @Column(name = "AddedAt", nullable = false)
    var addedAt: LocalDateTime = LocalDateTime.now()
)
