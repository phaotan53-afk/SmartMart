package com.smartmart.smartmart_backend.modules.catalog.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

/**
 * Danh mục sản phẩm trong hệ thống SmartMart.
 *
 * @author Nguyễn Tấn Phao
 */
@Entity
@Table(name = "Categories")
class Category(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CategoryID")
    var categoryId: Int? = null,

    @Column(name = "CategoryName", nullable = false)
    var categoryName: String = "",

    @Column(name = "Description")
    var description: String? = null,

    @Column(name = "IsActive", nullable = false)
    var isActive: Boolean = true
)
