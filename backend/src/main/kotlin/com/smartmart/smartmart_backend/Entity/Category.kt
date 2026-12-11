
package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*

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
