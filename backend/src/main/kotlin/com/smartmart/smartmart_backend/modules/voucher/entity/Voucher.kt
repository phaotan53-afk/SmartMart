package com.smartmart.smartmart_backend.modules.voucher.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Mã giảm giá trong hệ thống SmartMart.
 *
 * @author Nguyễn Thanh Nhân
 */
@Entity
@Table(name = "Vouchers")
class Voucher(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VoucherID")
    var voucherId: Long? = null,

    @Column(name = "Code", nullable = false, unique = true, length = 40)
    var code: String,

    @Column(name = "Description", columnDefinition = "NVARCHAR(300)")
    var description: String? = null,

    @Column(name = "DiscountType", nullable = false, length = 10)
    var discountType: String,

    @Column(name = "DiscountValue", nullable = false, precision = 12, scale = 2)
    var discountValue: BigDecimal,

    @Column(name = "MinOrderValue", nullable = false, precision = 12, scale = 2)
    var minOrderValue: BigDecimal = BigDecimal.ZERO,

    @Column(name = "StartAt", nullable = false)
    var startAt: LocalDateTime,

    @Column(name = "EndAt", nullable = false)
    var endAt: LocalDateTime,

    @Column(name = "UsageLimit")
    var usageLimit: Int? = null,

    @Column(name = "IsActive", nullable = false)
    var isActive: Boolean = true
)
