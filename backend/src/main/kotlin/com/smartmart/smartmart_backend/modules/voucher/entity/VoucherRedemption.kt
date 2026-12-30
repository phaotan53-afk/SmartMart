package com.smartmart.smartmart_backend.modules.voucher.entity

import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.user.entity.User
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

/**
 * Lượt sử dụng mã giảm giá trong hệ thống SmartMart.
 *
 * @author Nguyễn Thanh Nhân
 */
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
