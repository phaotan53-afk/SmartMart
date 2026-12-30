package com.smartmart.smartmart_backend.modules.order.entity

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
 * Lịch sử chuyển trạng thái đơn trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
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

    @Column(name = "OldStatus", length = 20)
    var oldStatus: String? = null,

    @Column(name = "NewStatus", nullable = false, length = 20)
    var newStatus: String = "PENDING",

    @Column(name = "Note", columnDefinition = "NVARCHAR(500)")
    var note: String? = null,

    @Column(name = "ChangedAt", nullable = false)
    var changedAt: LocalDateTime = LocalDateTime.now()
)
