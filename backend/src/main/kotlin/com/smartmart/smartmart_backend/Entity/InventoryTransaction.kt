package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "InventoryTransactions")
class InventoryTransaction(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "InventoryTransactionID")
    var inventoryTransactionId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "InventoryID", nullable = false)
    var inventory: Inventory,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID", nullable = false)
    var user: User,

    @Column(name = "TransactionType", nullable = false, length = 20)
    var transactionType: String = "SALE",

    @Column(name = "QuantityChange", nullable = false)
    var quantityChange: Int,

    @Column(name = "Note", columnDefinition = "NVARCHAR(300)")
    var note: String? = null,

    @Column(name = "CreatedAt", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
)
