package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.math.BigDecimal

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
