package com.smartmart.smartmart_backend

import com.smartmart.smartmart_backend.Service.ProductService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/products")
class ProductController(
    private val productService: ProductService
) {

    // SWA-35: Danh sách sản phẩm
    @GetMapping
    fun getAllProducts(): List<Map<String, Any?>> {
        return productService.getAllProducts()
    }

    // SWA-17: Tìm kiếm, lọc và phân trang
    @GetMapping("/search")
    fun searchProducts(
        @RequestParam(required = false) tuKhoa: String?,
        @RequestParam(required = false) maDanhMuc: Long?,
        @RequestParam(required = false) giaToiThieu: Double?,
        @RequestParam(required = false) giaToiDa: Double?,
        @RequestParam(defaultValue = "0") trang: Int,
        @RequestParam(defaultValue = "10") kichThuoc: Int
    ): ResponseEntity<Any> {
        return productService.searchProducts(
            tuKhoa = tuKhoa,
            maDanhMuc = maDanhMuc,
            giaToiThieu = giaToiThieu,
            giaToiDa = giaToiDa,
            trang = trang,
            kichThuoc = kichThuoc
        )
    }

    // SWA-36: Chi tiết sản phẩm
    @GetMapping("/{id}")
    fun getProductById(
        @PathVariable id: Long
    ): ResponseEntity<Map<String, Any?>> {
        return productService.getProductById(id)
    }
}
