
package com.smartmart.smartmart_backend.Repository

import java.math.BigDecimal

interface CartProductProjection {
    val productId: Long
    val productName: String
    val price: BigDecimal
    val unit: String?
    val imageUrl: String?
    val quantityOnHand: Int
}
