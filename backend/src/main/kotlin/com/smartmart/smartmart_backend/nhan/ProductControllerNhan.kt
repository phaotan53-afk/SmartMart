
package com.smartmart.smartmart_backend.nhan

import java.math.BigDecimal
import org.springframework.data.domain.Page
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/nhan/products")
class ProductControllerNhan(
    private val productService: ProductServiceNhan
) {

    @GetMapping("/search")
    fun timKiemSanPham(
        @RequestParam(required = false) tuKhoa: String?,
        @RequestParam(required = false) maDanhMuc: Int?,
        @RequestParam(required = false) giaMin: BigDecimal?,
        @RequestParam(required = false) giaMax: BigDecimal?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<Page<ProductNhan>> {

        if (page < 0 || size < 1 || size > 100) {
            return ResponseEntity.badRequest().build()
        }

        if (giaMin != null && giaMax != null && giaMin > giaMax) {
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

    @GetMapping("/{id}")
    fun layChiTietSanPhamTheoId(
        @PathVariable id: Long
    ): ResponseEntity<ProductNhan> {

        val product = productService.layChiTietSanPhamTheoId(id)
            ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(product)
    }
}
