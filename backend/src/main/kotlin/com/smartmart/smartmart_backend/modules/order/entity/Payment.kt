package com.smartmart.smartmart_backend.modules.order.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Thông tin thanh toán trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 */
@Entity
@Table(name = "Payments")
class Payment(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PaymentID")
    var paymentId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OrderID", nullable = false)
    var order: Order,

    @Column(name = "PaymentMethod", nullable = false, length = 30)
    var paymentMethod: String = "COD",

    @Column(name = "Amount", nullable = false, precision = 12, scale = 2)
    var amount: BigDecimal,

    @Column(name = "PaymentStatus", nullable = false, length = 30)
    var paymentStatus: String = "PENDING",

    @Column(name = "TransactionRef", length = 100)
    var transactionRef: String? = null,

    @Column(name = "PaidAt")
    var paidAt: LocalDateTime? = null,

    @Column(name = "CreatedAt", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
)
