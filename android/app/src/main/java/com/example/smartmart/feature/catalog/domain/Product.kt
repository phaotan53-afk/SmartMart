package com.example.smartmart.feature.catalog.domain

/**
 * Thông tin sản phẩm dùng cho danh sách và màn hình chi tiết (SWA-35, SWA-36).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class Product(
    val productId: Long,
    val productName: String,
    val sku: String,
    val unit: String,
    val price: Double,
    val isActive: Boolean,
    val categoryId: Long? = null,
    val description: String = "",
    val imageUrl: String? = null
)
