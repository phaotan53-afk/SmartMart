
package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Entity.Product
import com.smartmart.smartmart_backend.Repository.ProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service

@Service
class ProductService(
    private val productRepository: ProductRepository
) {

    private fun productToMap(p: Product): Map<String, Any?> {
        val imageUrl = p.productId?.let { id ->
            productRepository.findPrimaryImageUrlByProductId(id)
        }

        return mapOf(
            "productId" to p.productId,
            "categoryId" to p.categoryId,
            "sku" to p.sku,
            "productName" to p.productName,
            "description" to p.description,
            "unit" to p.unit,
            "price" to p.price,
            "isActive" to p.isActive,
            "imageUrl" to imageUrl
        )
    }

    fun getAllProducts(): List<Map<String, Any?>> {
        return productRepository.findAllActive().map { productToMap(it) }
    }

    fun searchProducts(
        tuKhoa: String?,
        maDanhMuc: Int?,
        giaToiThieu: Double?,
        giaToiDa: Double?,
        trang: Int,
        kichThuoc: Int
    ): ResponseEntity<Any> {

        if (trang < 0 || kichThuoc !in 1..100) {
            return ResponseEntity.badRequest().body(
                mapOf("message" to "Tham số phân trang không hợp lệ")
            )
        }

        if (
            (giaToiThieu != null && (!giaToiThieu.isFinite() || giaToiThieu < 0)) ||
            (giaToiDa != null && (!giaToiDa.isFinite() || giaToiDa < 0)) ||
            (giaToiThieu != null && giaToiDa != null && giaToiThieu > giaToiDa)
        ) {
            return ResponseEntity.badRequest().body(
                mapOf("message" to "Khoảng giá không hợp lệ")
            )
        }

        val tuKhoaClean = tuKhoa?.trim()?.ifEmpty { null }
        val pageable = PageRequest.of(trang, kichThuoc)

        val productPage = productRepository.searchAndFilter(
            tuKhoa = tuKhoaClean,
            maDanhMuc = maDanhMuc,
            giaMin = giaToiThieu?.toBigDecimal(),
            giaMax = giaToiDa?.toBigDecimal(),
            pageable = pageable
        )

        val productsMap = productPage.content.map { productToMap(it) }

        val result = mapOf(
            "content" to productsMap,
            "totalElements" to productPage.totalElements,
            "totalPages" to productPage.totalPages,
            "number" to trang,
            "size" to kichThuoc,
            "numberOfElements" to productsMap.size,
            "first" to productPage.isFirst,
            "last" to productPage.isLast,
            "empty" to productPage.isEmpty
        )

        return ResponseEntity.ok(result)
    }

    fun getProductById(id: Long): ResponseEntity<Map<String, Any?>> {
        val product = productRepository.findByProductIdAndIsActiveTrue(id)
            ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(productToMap(product))
    }
}
