package com.smartmart.smartmart_backend.modules.inventory.entity

import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

/**
 * Số lượng tồn kho trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 */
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
