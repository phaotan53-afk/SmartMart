package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Dto.ApiResponse
import com.smartmart.smartmart_backend.Dto.CreateOrderRequest
import com.smartmart.smartmart_backend.Dto.OrderResponse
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
}
