package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Dto.ApiResponse
import com.smartmart.smartmart_backend.Dto.CreateOrderRequest
import com.smartmart.smartmart_backend.Dto.OrderResponse
import com.smartmart.smartmart_backend.Dto.OrderStatusResponse
import com.smartmart.smartmart_backend.Service.OrderService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/orders")
class OrderController(
    private val orderService: OrderService
) {

    @PostMapping
    fun createOrder(
        authentication: Authentication,
        @RequestBody request: CreateOrderRequest
    ): ResponseEntity<ApiResponse<OrderResponse>> {
        val orderResponse = orderService.createOrder(authentication.name, request)
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(
                ApiResponse(
                    success = true,
                    message = "Tạo đơn hàng thành công",
                    data = orderResponse
                )
            )
    }

    @GetMapping
    fun getOrders(
        authentication: Authentication,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
        @RequestParam(required = false) status: String?
    ): ResponseEntity<ApiResponse<Map<String, Any>>> {
        val result = orderService.getOrders(authentication.name, page, size, status)
        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy lịch sử mua hàng thành công",
                data = result
            )
        )
    }

    @GetMapping("/{orderId}")
    fun getOrderById(
        authentication: Authentication,
        @PathVariable orderId: Long
    ): ResponseEntity<ApiResponse<OrderResponse>> {
        val order = orderService.getOrderById(authentication.name, orderId)
        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy chi tiết đơn hàng thành công",
                data = order
            )
        )
    }

    @GetMapping("/{orderId}/status")
    fun getOrderStatus(
        authentication: Authentication,
        @PathVariable orderId: Long
    ): ResponseEntity<ApiResponse<OrderStatusResponse>> {
        val statusResponse = orderService.getOrderStatus(authentication.name, orderId)
        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy trạng thái đơn hàng thành công",
                data = statusResponse
            )
        )
    }
}
