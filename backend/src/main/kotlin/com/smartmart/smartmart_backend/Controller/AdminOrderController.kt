package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Dto.AdminOrderDetailResponse
import com.smartmart.smartmart_backend.Dto.ApiResponse
import com.smartmart.smartmart_backend.Service.OrderService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/orders")
class AdminOrderController(private val orderService: OrderService) {
    @GetMapping
    fun list(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
        @RequestParam(required = false) status: String?
    ): ResponseEntity<ApiResponse<Map<String, Any>>> = ResponseEntity.ok(
        ApiResponse(true, "Lấy danh sách đơn hàng thành công", orderService.getAdminOrders(page, size, status))
    )

    @GetMapping("/{orderId}")
    fun detail(@PathVariable orderId: Long): ResponseEntity<ApiResponse<AdminOrderDetailResponse>> = ResponseEntity.ok(
        ApiResponse(true, "Lấy chi tiết đơn hàng thành công", orderService.getAdminOrder(orderId))
    )

    @PostMapping("/{orderId}/confirm")
    fun confirm(authentication: Authentication, @PathVariable orderId: Long): ResponseEntity<ApiResponse<AdminOrderDetailResponse>> = ResponseEntity.ok(
        ApiResponse(true, "Đã xác nhận đơn hàng", orderService.confirmOrder(orderId, authentication.name))
    )

    @PostMapping("/{orderId}/cancel")
    fun cancel(authentication: Authentication, @PathVariable orderId: Long): ResponseEntity<ApiResponse<AdminOrderDetailResponse>> = ResponseEntity.ok(
        ApiResponse(true, "Đã hủy đơn hàng và hoàn kho", orderService.cancelOrder(orderId, authentication.name))
    )
}
