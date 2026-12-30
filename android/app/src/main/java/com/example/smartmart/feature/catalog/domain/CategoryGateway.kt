package com.example.smartmart.feature.catalog.domain

/**
 * Lấy danh mục được dùng để lọc sản phẩm (SWA-17).
 *
 * @author Nguyễn Tấn Phao
 */
interface CategoryGateway {
    suspend fun getCategories(): Result<List<Category>>
}
