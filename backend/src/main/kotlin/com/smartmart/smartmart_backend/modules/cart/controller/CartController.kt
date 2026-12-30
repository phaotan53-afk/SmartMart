package com.smartmart.smartmart_backend.modules.cart.controller

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import com.smartmart.smartmart_backend.modules.cart.dto.CartItemRequest
import com.smartmart.smartmart_backend.modules.cart.dto.CartResponse
import com.smartmart.smartmart_backend.modules.cart.dto.UpdateCartItemRequest
import com.smartmart.smartmart_backend.modules.cart.service.CartService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Tiếp nhận thao tác thêm, xem, sửa và xóa sản phẩm trong giỏ (SWA-18 đến SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
@RestController
@RequestMapping("/api/cart")
class CartController(private val cartService: CartService) {

    @GetMapping
    fun getCart(authentication: Authentication): ResponseEntity<ApiResponse<CartResponse>> {
        val result = cartService.getCart(authentication.name)

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy giỏ hàng thành công",
                data = result
            )
        )
    }

    @PostMapping("/items")
    fun addItem(
        authentication: Authentication,
        @RequestBody request: CartItemRequest
    ): ResponseEntity<ApiResponse<CartResponse>> {
        val result = cartService.addItem(authentication.name, request)

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Thêm sản phẩm vào giỏ hàng thành công",
                data = result
            )
        )
    }

    @PutMapping("/items/{productId}")
    fun updateItem(
        authentication: Authentication,
        @PathVariable productId: Long,
        @RequestBody request: UpdateCartItemRequest
    ): ResponseEntity<ApiResponse<CartResponse>> {
        val result = cartService.updateItem(
            authentication.name,
            productId,
            request
        )

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Cập nhật giỏ hàng thành công",
                data = result
            )
        )
    }

    @DeleteMapping("/items/{productId}")
    fun removeItem(
        authentication: Authentication,
        @PathVariable productId: Long
    ): ResponseEntity<ApiResponse<CartResponse>> {
        val result = cartService.removeItem(
            authentication.name,
            productId
        )

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Xóa sản phẩm khỏi giỏ hàng thành công",
                data = result
            )
        )
    }
}
