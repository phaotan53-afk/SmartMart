package com.smartmart.smartmart_backend.modules.catalog.repository

import java.math.BigDecimal

/**
 * Dữ liệu giá, hình ảnh và tồn kho dùng khi lập giỏ hàng.
 *
 * @author Nguyễn Tấn Phao
 */
interface CartProductProjection {
    val productId: Long
    val productName: String
    val price: BigDecimal
    val unit: String?
    val imageUrl: String?
    val quantityOnHand: Int
}
