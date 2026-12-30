package com.smartmart.smartmart_backend.modules.inventory.entity

import com.smartmart.smartmart_backend.modules.user.entity.User
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

/**
 * Giao dịch biến động kho trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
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
