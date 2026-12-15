package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "OrderStatusHistory")
class OrderStatusHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OrderStatusHistoryID")
    var orderStatusHistoryId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OrderID", nullable = false)
    var order: Order,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ChangedByUserID")
    var changedByUser: User? = null,

    @Column(name = "OldStatus", length = 30)
    var oldStatus: String? = null,

    @Column(name = "NewStatus", nullable = false, length = 30)
    var newStatus: String = "PENDING",

    @Column(name = "Note", columnDefinition = "NVARCHAR(255)")
    var note: String? = null,

    @Column(name = "ChangedAt", nullable = false)
    var changedAt: LocalDateTime = LocalDateTime.now()
)
