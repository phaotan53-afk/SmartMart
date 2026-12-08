
package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Service.CartServiceNhan

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/nhan/cart")
class CartControllerNhan(
    private val cartService: CartServiceNhan
) {

    // SWA-167: Thêm sản phẩm
    @PostMapping("/{maKhachHang}/items")
    fun themSanPham(
        @PathVariable maKhachHang: Long,
        @RequestParam maSanPham: Long,
        @RequestParam(defaultValue = "1") soLuong: Int
    ): ResponseEntity<Any> {
        return try {
            ResponseEntity.ok(
                cartService.themSanPham(maKhachHang, maSanPham, soLuong)
            )
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(mapOf("message" to e.message))
        }
    }

    // SWA-170: Xem giỏ hàng
    @GetMapping("/{maKhachHang}")
    fun xemGioHang(
        @PathVariable maKhachHang: Long
    ): ResponseEntity<Any> {
        return ResponseEntity.ok(cartService.xemGioHang(maKhachHang))
    }

    // SWA-173: Cập nhật số lượng
    @PutMapping("/{maKhachHang}/items/{maSanPham}")
    fun capNhatSoLuong(
        @PathVariable maKhachHang: Long,
        @PathVariable maSanPham: Long,
        @RequestParam soLuong: Int
    ): ResponseEntity<Any> {
        return try {
            ResponseEntity.ok(
                cartService.capNhatSoLuong(maKhachHang, maSanPham, soLuong)
            )
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(mapOf("message" to e.message))
        }
    }

    // SWA-176: Xóa sản phẩm
    @DeleteMapping("/{maKhachHang}/items/{maSanPham}")
    fun xoaSanPham(
        @PathVariable maKhachHang: Long,
        @PathVariable maSanPham: Long
    ): ResponseEntity<Any> {
        return try {
            cartService.xoaSanPham(maKhachHang, maSanPham)
            ResponseEntity.ok(mapOf("message" to "Đã xóa sản phẩm khỏi giỏ hàng"))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(mapOf("message" to e.message))
        }
    }
}
