package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "VoucherRedemptions")
class VoucherRedemption(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VoucherRedemptionID")
    var voucherRedemptionId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "VoucherID", nullable = false)
    var voucher: Voucher,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CustomerID", nullable = false)
    var customer: User,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OrderID", nullable = false, unique = true)
    var order: Order,

    @Column(name = "RedeemedAt", nullable = false)
    var redeemedAt: LocalDateTime = LocalDateTime.now()
)
