package com.smartmart.smartmart_backend.modules.catalog.controller

import com.smartmart.smartmart_backend.modules.catalog.service.ProductService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * Cung cấp danh sách, tìm kiếm và chi tiết sản phẩm (SWA-35, SWA-17, SWA-36).
 *
 * @author Nguyễn Tấn Phao
 * @author Y Kyly Mlô
 */
@RestController
@RequestMapping("/api/products")
class ProductController(private val productService: ProductService) {

    /** Nguyễn Tấn Phao cung cấp danh sách sản phẩm đang kinh doanh (SWA-35). */
    @GetMapping
    fun getAllProducts(): List<Map<String, Any?>> = productService.getAllProducts()

    /** Nguyễn Tấn Phao tích hợp tìm kiếm theo tên, SKU và các bộ lọc (SWA-17). */
    @GetMapping("/search")
    fun searchProducts(
        @RequestParam(required = false) tuKhoa: String?,
        @RequestParam(required = false) maDanhMuc: Int?,
        @RequestParam(required = false) giaToiThieu: Double?,
        @RequestParam(required = false) giaToiDa: Double?,
        @RequestParam(defaultValue = "0") trang: Int,
        @RequestParam(defaultValue = "10") kichThuoc: Int
    ): ResponseEntity<Any> = productService.searchProducts(
        tuKhoa = tuKhoa,
        maDanhMuc = maDanhMuc,
        giaToiThieu = giaToiThieu,
        giaToiDa = giaToiDa,
        trang = trang,
        kichThuoc = kichThuoc
    )

    /** Nguyễn Tấn Phao tích hợp chi tiết sản phẩm theo mã (SWA-36). */
    @GetMapping("/{id}")
    fun getProductById(@PathVariable id: Long): ResponseEntity<Map<String, Any?>> = productService.getProductById(id)
}
