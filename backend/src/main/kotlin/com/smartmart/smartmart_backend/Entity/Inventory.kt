package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "Inventory")
class Inventory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "InventoryID")
    var inventoryId: Long? = null,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ProductID", nullable = false, unique = true)
    var product: Product,

    @Column(name = "QuantityOnHand", nullable = false)
    var quantityOnHand: Int = 0,

    @Column(name = "ReorderLevel", nullable = false)
    var reorderLevel: Int = 10,

    @Column(name = "UpdatedAt", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
)
