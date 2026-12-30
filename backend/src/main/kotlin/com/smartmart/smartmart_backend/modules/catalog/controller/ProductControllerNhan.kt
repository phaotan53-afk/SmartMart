package com.smartmart.smartmart_backend.modules.catalog.controller

import com.smartmart.smartmart_backend.modules.catalog.entity.ProductNhan
import com.smartmart.smartmart_backend.modules.catalog.service.ProductServiceNhan
import org.springframework.data.domain.Page
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * Tiếp nhận tham số tìm kiếm và chi tiết của API /api/nhan/products (SWA-17, SWA-36).
 *
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
@RestController
@RequestMapping("/api/nhan/products")
class ProductControllerNhan(private val productService: ProductServiceNhan) {

    /** Nguyễn Thanh Nhân giữ tên tham số và phân trang của API tìm kiếm (SWA-17). */
    @GetMapping("/search")
    fun timKiemSanPham(
        @RequestParam(required = false) tuKhoa: String?,
        @RequestParam(required = false) maDanhMuc: Int?,
        @RequestParam(required = false) giaMin: Double?,
        @RequestParam(required = false) giaMax: Double?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<Page<ProductNhan>> {
        if (page < 0 || size < 1 || size > 100) {
            return ResponseEntity.badRequest().build()
        }

        val result = productService.timKiemSanPham(
            tuKhoa,
            maDanhMuc,
            giaMin,
            giaMax,
            page,
            size
        )

        return ResponseEntity.ok(result)
    }

    /** Nguyễn Thanh Nhân trả chi tiết theo mã sản phẩm (SWA-36). */
    @GetMapping("/{id}")
    fun layChiTietSanPhamTheoId(@PathVariable id: Long): ResponseEntity<ProductNhan> {
        val product = productService.layChiTietSanPhamTheoId(id)
            ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(product)
    }
}
