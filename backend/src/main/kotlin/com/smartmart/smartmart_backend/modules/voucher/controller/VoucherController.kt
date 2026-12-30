package com.smartmart.smartmart_backend.modules.voucher.controller

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import com.smartmart.smartmart_backend.modules.voucher.dto.VoucherQuoteResponse
import com.smartmart.smartmart_backend.modules.voucher.dto.VoucherRequest
import com.smartmart.smartmart_backend.modules.voucher.dto.VoucherValidationResponse
import com.smartmart.smartmart_backend.modules.voucher.service.VoucherService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Kiểm tra và áp dụng mã giảm giá trên giỏ hàng hiện tại (SWA-187, SWA-184).
 *
 * @author Nguyễn Thanh Nhân
 */
@RestController
@RequestMapping("/api/vouchers")
class VoucherController(private val voucherService: VoucherService) {
    @PostMapping("/validate")
    fun validate(
        authentication: Authentication,
        @RequestBody request: VoucherRequest
    ): ResponseEntity<ApiResponse<VoucherValidationResponse>> = ResponseEntity.ok(
        ApiResponse(
            true,
            "Đã kiểm tra mã giảm giá",
            voucherService.validateForCurrentCart(authentication.name, request.code)
        )
    )

    @PostMapping("/apply")
    fun apply(
        authentication: Authentication,
        @RequestBody request: VoucherRequest
    ): ResponseEntity<ApiResponse<VoucherQuoteResponse>> = ResponseEntity.ok(
        ApiResponse(
            true,
            "Đã áp dụng mã giảm giá",
            voucherService.quoteForCurrentCart(authentication.name, request.code)
        )
    )
}
