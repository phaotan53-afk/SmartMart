package com.smartmart.smartmart_backend.modules.catalog.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal

/**
 * Ánh xạ bảng Products sang các trường tiếng Việt của API tương thích (SWA-17, SWA-36).
 *
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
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
