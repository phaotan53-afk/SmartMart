package com.example.smartmart.feature.catalog.domain

/**
 * Danh mục dùng để lọc sản phẩm (SWA-17).
 *
 * @author Nguyễn Tấn Phao
 */
data class Category(val categoryId: Int, val categoryName: String, val description: String? = null)
