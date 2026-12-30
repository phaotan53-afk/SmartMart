package com.example.smartmart.feature.catalog.domain

/**
 * Đọc danh sách sản phẩm rút gọn (SWA-35).
 *
 * @author Phạm Hồng Phong
 */
interface ProductListGateway {
    suspend fun getProducts(): List<Product>
}
