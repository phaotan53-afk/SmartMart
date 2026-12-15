package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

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
