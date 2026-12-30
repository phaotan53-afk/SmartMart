package com.example.smartmart.feature.catalog.data

import com.example.smartmart.feature.catalog.domain.Product
import com.example.smartmart.feature.catalog.domain.ProductListGateway

/**
 * Tải danh sách sản phẩm cho màn hình duyệt rút gọn (SWA-35, SWA-144).
 *
 * @author Phạm Hồng Phong
 */
class ProductRepository(private val service: ProductApiService = ProductApiService()) : ProductListGateway {
    override suspend fun getProducts(): List<Product> = service.getProductList()
}
