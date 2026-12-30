package com.smartmart.smartmart_backend.modules.order.entity

import com.smartmart.smartmart_backend.modules.address.entity.Address
import com.smartmart.smartmart_backend.modules.user.entity.User
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Đơn hàng trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
@Entity
@Table(name = "Orders")
class Order(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OrderID")
    var orderId: Long? = null,

    @Column(name = "OrderCode", nullable = false, unique = true, length = 30)
    var orderCode: String,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CustomerID", nullable = false)
    var customer: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "AddressID", nullable = false)
    var address: Address,

    @Column(name = "VoucherID")
    var voucherId: Long? = null,

    @Column(name = "OrderStatus", nullable = false, length = 20)
    var orderStatus: String = "PENDING",

    @Column(name = "PaymentStatus", nullable = false, length = 30)
    var paymentStatus: String = "UNPAID",

    @Column(name = "Subtotal", nullable = false, precision = 12, scale = 2)
    var subtotal: BigDecimal,

    @Column(name = "DiscountAmount", nullable = false, precision = 12, scale = 2)
    var discountAmount: BigDecimal = BigDecimal.ZERO,

    @Column(name = "ShippingFee", nullable = false, precision = 12, scale = 2)
    var shippingFee: BigDecimal = BigDecimal.ZERO,

    @Column(name = "TotalAmount", nullable = false, precision = 12, scale = 2)
    var totalAmount: BigDecimal,

    @Column(name = "CustomerNote", columnDefinition = "NVARCHAR(500)")
    var customerNote: String? = null,

    @Column(name = "CreatedAt", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], orphanRemoval = true)
    var items: MutableList<OrderItem> = mutableListOf()
)
