package com.smartmart.smartmart_backend.modules.catalog.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal

/**
 * Sản phẩm trong danh mục trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 */
@Entity
@Table(name = "Products")
class Product(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ProductID")
    var productId: Long? = null,

    @Column(name = "CategoryID")
    var categoryId: Int? = null,

    @Column(name = "SKU")
    var sku: String? = null,

    @Column(name = "ProductName", nullable = false)
    var productName: String = "",

    @Column(name = "Description")
    var description: String? = null,

    @Column(name = "Unit")
    var unit: String? = null,

    @Column(name = "Price", nullable = false)
    var price: BigDecimal = BigDecimal.ZERO,

    @Column(name = "IsActive", nullable = false)
    var isActive: Boolean = true
)
