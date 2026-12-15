
package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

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
