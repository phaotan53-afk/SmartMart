package com.smartmart.smartmart_backend.modules.order.controller

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import com.smartmart.smartmart_backend.modules.order.dto.AdminOrderDetailResponse
import com.smartmart.smartmart_backend.modules.order.service.OrderService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * Tra cứu và xử lý đơn hàng của quản trị viên (SWA-199, SWA-202, SWA-205, SWA-208).
 *
 * @author Nguyễn Thanh Nhân
 */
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
    fun confirm(
        authentication: Authentication,
        @PathVariable orderId: Long
    ): ResponseEntity<ApiResponse<AdminOrderDetailResponse>> = ResponseEntity.ok(
        ApiResponse(true, "Đã xác nhận đơn hàng", orderService.confirmOrder(orderId, authentication.name))
    )

    @PostMapping("/{orderId}/cancel")
    fun cancel(
        authentication: Authentication,
        @PathVariable orderId: Long
    ): ResponseEntity<ApiResponse<AdminOrderDetailResponse>> = ResponseEntity.ok(
        ApiResponse(true, "Đã hủy đơn hàng và hoàn kho", orderService.cancelOrder(orderId, authentication.name))
    )
}
