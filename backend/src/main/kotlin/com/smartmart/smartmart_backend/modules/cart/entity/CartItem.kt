package com.smartmart.smartmart_backend.modules.cart.entity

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
import jakarta.persistence.UniqueConstraint
import java.time.LocalDateTime

/**
 * Dòng sản phẩm trong giỏ trong hệ thống SmartMart.
 *
 * @author Nguyễn Tấn Phao
 */
@Entity
@Table(
    name = "CartItems",
    uniqueConstraints = [
        UniqueConstraint(
            name = "UQ_CartItems_Cart_Product",
            columnNames = ["CartID", "ProductID"]
        )
    ]
)
class CartItem(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CartItemID")
    var cartItemId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CartID", nullable = false)
    var cart: Cart,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ProductID", nullable = false)
    var product: Product,

    @Column(name = "Quantity", nullable = false)
    var quantity: Int,

    @Column(name = "AddedAt", nullable = false)
    var addedAt: LocalDateTime = LocalDateTime.now()
)
