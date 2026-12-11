package com.smartmart.smartmart_backend.nhan

import jakarta.persistence.*
import java.math.BigDecimal

@Entity
@Table(name = "Products")
data class ProductNhan(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ProductID")
    var maSanPham: Long? = null,

    @Column(name = "ProductName", nullable = false)
    var tenSanPham: String = "",

    @Column(name = "Price", nullable = false)
    var giaBan: BigDecimal = BigDecimal.ZERO,

    @Column(name = "CategoryID")
    var maDanhMuc: Int? = null,

    @Column(name = "Description")
    var moTa: String? = null,

    @Column(name = "IsActive")
    var isActive: Boolean? = true
)
