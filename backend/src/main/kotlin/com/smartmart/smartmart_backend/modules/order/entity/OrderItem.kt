package com.smartmart.smartmart_backend.modules.order.entity

import com.smartmart.smartmart_backend.modules.catalog.entity.Product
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

/**
 * Dòng sản phẩm trong đơn trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 */
@Entity
@Table(name = "OrderItems")
class OrderItem(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OrderItemID")
    var orderItemId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OrderID", nullable = false)
    var order: Order,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ProductID", nullable = false)
    var product: Product,

    @Column(name = "Quantity", nullable = false)
    var quantity: Int,

    @Column(name = "UnitPrice", nullable = false, precision = 12, scale = 2)
    var unitPrice: BigDecimal,

    @Column(name = "LineTotal", insertable = false, updatable = false, precision = 12, scale = 2)
    var lineTotal: BigDecimal = BigDecimal.ZERO
)
