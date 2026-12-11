
package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.math.BigDecimal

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
