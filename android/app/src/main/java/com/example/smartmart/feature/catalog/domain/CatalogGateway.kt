package com.example.smartmart.feature.catalog.domain

/**
 * Truy vấn sản phẩm cho màn hình mua sắm và kho (SWA-35, SWA-17, SWA-36).
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 */
interface CatalogGateway {
    suspend fun getProducts(): List<Product>

    suspend fun searchProductPage(
        keyword: String = "",
        categoryId: Int? = null,
        page: Int = 0,
        pageSize: Int = 8
    ): ProductPage

    suspend fun getProductById(productId: Long): Product
}
